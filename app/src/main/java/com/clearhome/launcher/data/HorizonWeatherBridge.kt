package com.clearhome.launcher.data

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

data class CompanionWeatherData(
    val locationName: String,
    val tempDisplay: String,
    val highDisplay: String,
    val lowDisplay: String,
    val feelsLikeDisplay: String,
    val conditionCode: String,
    val conditionLabel: String,
    val conditionShort: String,
    val isDay: Boolean,
)

/**
 * Local IPC bridge to companion app Horizon Weather (com.horizon.weather).
 * Zero network or location permissions are used by Horizon Phone Launcher itself;
 * weather data is read strictly from Horizon Weather's local ContentProvider when installed.
 */
object HorizonWeatherBridge {
    const val WEATHER_PACKAGE = "com.horizon.weather"
    private val URI_CURRENT: Uri = Uri.parse("content://com.horizon.weather.provider/current")

    fun isInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(WEATHER_PACKAGE, 0) != null
        }.getOrDefault(false)
    }

    fun queryCurrent(context: Context): CompanionWeatherData? {
        if (!isInstalled(context)) return null
        return runCatching {
            context.contentResolver.query(URI_CURRENT, null, null, null, null)?.use { c ->
                if (!c.moveToFirst()) return@use null
                fun col(name: String): String {
                    val idx = c.getColumnIndex(name)
                    return if (idx >= 0) c.getString(idx).orEmpty() else ""
                }
                val isDayIdx = c.getColumnIndex("is_day")
                val isDay = if (isDayIdx >= 0) c.getInt(isDayIdx) != 0 else true
                val temp = col("temp_display")
                if (temp.isBlank()) return@use null
                CompanionWeatherData(
                    locationName = col("location_name"),
                    tempDisplay = temp,
                    highDisplay = col("high_display"),
                    lowDisplay = col("low_display"),
                    feelsLikeDisplay = col("feels_like_display"),
                    conditionCode = col("condition_code"),
                    conditionLabel = col("condition_label"),
                    conditionShort = col("condition_short"),
                    isDay = isDay,
                )
            }
        }.getOrNull()
    }

    fun openWeatherApp(context: Context) {
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(WEATHER_PACKAGE)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) context.startActivity(intent)
        }
    }

    fun conditionGlyph(code: String, isDay: Boolean): String = when (code) {
        "SUNNY" -> if (isDay) "☀" else "☾"
        "GOLDEN_HOUR" -> "☀"
        "CLEAR_NIGHT" -> "☾"
        "MOSTLY_CLOUDY" -> "☁"
        "RAINY" -> "☂"
        "THUNDERSTORM" -> "⚡"
        "SNOWY" -> "❄"
        "FOGGY" -> "≈"
        else -> if (isDay) "☀" else "☾"
    }
}

@Composable
fun rememberCompanionWeather(enabled: Boolean): State<CompanionWeatherData?> {
    val context = LocalContext.current
    val state = remember { mutableStateOf<CompanionWeatherData?>(null) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            state.value = null
            return@DisposableEffect onDispose {}
        }
        val scope = CoroutineScope(Dispatchers.IO)
        fun refreshAsync() {
            scope.launch {
                val data = HorizonWeatherBridge.queryCurrent(context)
                withContext(Dispatchers.Main) {
                    state.value = data
                }
            }
        }
        refreshAsync()
        val observer = object : ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshAsync()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Uri.parse("content://com.horizon.weather.provider/current"),
                true,
                observer,
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
    return state
}
