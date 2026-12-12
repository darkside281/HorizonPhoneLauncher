package com.clearhome.launcher.ui

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearhome.launcher.data.CompanionWeatherData
import com.clearhome.launcher.data.HorizonWeatherBridge
import com.clearhome.launcher.data.rememberCompanionWeather
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.model.DockItem
import com.clearhome.launcher.model.GestureAction
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.model.HomeLayoutMode
import com.clearhome.launcher.model.IconShapeStyle
import com.clearhome.launcher.model.MinimalAlignment
import com.clearhome.launcher.model.MinimalClockAlignment
import com.clearhome.launcher.model.MinimalClockFormat
import com.clearhome.launcher.model.MinimalClockStyle
import com.clearhome.launcher.model.MinimalClockWeight
import com.clearhome.launcher.model.MinimalFontStyle
import com.clearhome.launcher.model.MinimalScrubberSide
import com.clearhome.launcher.model.MinimalVerticalPosition
import com.clearhome.launcher.model.MinimalWeatherStyle
import com.clearhome.launcher.service.ActiveMediaState
import com.clearhome.launcher.service.EmbeddedNotificationItem
import com.clearhome.launcher.ui.components.toComposeShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * One-handed Minimal List Home Screen with customizable Clock/Date header, dedicated Favorites list,
 * left/right/hidden A–Z alphabet scrubber, alignment & vertical reach controls, and text-only mode.
 */
@Composable
fun MinimalHomeScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val visibleApps by viewModel.visibleApps.collectAsState()
    val appsByKey by viewModel.appsByKey.collectAsState()
    val workState by viewModel.workProfileState.collectAsState()
    val badgeCounts by viewModel.badgeCounts.collectAsState()
    val embeddedNotifications by viewModel.embeddedNotifications.collectAsState()
    val activeMedia by viewModel.activeMedia.collectAsState()

    val effectiveBadgeStyle = if (config.focusModeEnabled && config.focusModeHideBadges) {
        BadgeStyle.OFF
    } else config.badgeStyle

    var showingAllApps by remember { mutableStateOf(false) }
    var quickSearchOpen by remember { mutableStateOf(false) }
    var quickSearchQuery by remember { mutableStateOf("") }
    var scrubbingLetter by remember { mutableStateOf<String?>(null) }
    var scrubTouchY by remember { mutableStateOf<Float?>(null) }
    var expandedNotifKey by remember { mutableStateOf<String?>(null) }
    var expandedShortcutAppKey by remember { mutableStateOf<String?>(null) }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val searchFocusRequester = remember { FocusRequester() }

    val fontFamily = when (config.minimalFontStyle) {
        MinimalFontStyle.DEFAULT -> FontFamily.Default
        MinimalFontStyle.SERIF -> FontFamily.Serif
        MinimalFontStyle.MONOSPACE -> FontFamily.Monospace
    }
    val clockWeight = when (config.minimalClockWeight) {
        MinimalClockWeight.THIN -> FontWeight.Thin
        MinimalClockWeight.LIGHT -> FontWeight.Light
        MinimalClockWeight.REGULAR -> FontWeight.Normal
        MinimalClockWeight.BOLD -> FontWeight.Bold
    }

    val listState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val homeReturnNonce by viewModel.homeReturnNonce.collectAsState()
    var handledReturnNonce by remember { mutableStateOf(homeReturnNonce) }

    // Pressing Home button while browsing All Apps or Quick Search returns cleanly to Favorites
    LaunchedEffect(homeReturnNonce) {
        if (homeReturnNonce != handledReturnNonce) {
            handledReturnNonce = homeReturnNonce
            showingAllApps = false
            quickSearchOpen = false
            quickSearchQuery = ""
            scrubbingLetter = null
            scrubTouchY = null
        }
    }

    LaunchedEffect(quickSearchOpen) {
        if (quickSearchOpen) {
            delay(80L)
            runCatching { searchFocusRequester.requestFocus() }
        } else {
            quickSearchQuery = ""
        }
    }

    // Seamless scroll transitions:
    // - Scrolling up on Favorites (past end or anywhere on non-overflowing list) transitions into All Apps A–Z.
    // - Scrolling down at the very top of All Apps returns cleanly to Clock + Favorites.
    val favoritesScrollConnection = remember(favoritesListState, config.minimalScrollToAllApps) {
        object : NestedScrollConnection {
            var accumUp = 0f
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!config.minimalScrollToAllApps) return Offset.Zero
                if (source == NestedScrollSource.UserInput && available.y < 0f) {
                    accumUp += -available.y
                    if (accumUp > 72f) {
                        accumUp = 0f
                        showingAllApps = true
                        scope.launch { listState.scrollToItem(0) }
                        return Offset(0f, available.y)
                    }
                } else if (available.y > 0f) {
                    accumUp = 0f
                }
                return Offset.Zero
            }
        }
    }

    val allAppsScrollConnection = remember(listState) {
        object : NestedScrollConnection {
            var accumDown = 0f
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (atTop && source == NestedScrollSource.UserInput && available.y > 0f) {
                    accumDown += available.y
                    if (accumDown > 90f) {
                        accumDown = 0f
                        showingAllApps = false
                        scrubbingLetter = null
                        return Offset(0f, available.y)
                    }
                } else if (available.y < 0f) {
                    accumDown = 0f
                }
                return Offset.Zero
            }
        }
    }

    // Keep clock/date/battery updated via zero-drain system broadcasts (zero wakeups when screen is off)
    DisposableEffect(context) {
        currentTimeMillis = System.currentTimeMillis()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                currentTimeMillis = System.currentTimeMillis()
            }
        }
        runCatching { context.registerReceiver(receiver, filter) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Pressing Back while browsing all apps or Quick Search returns cleanly to Favorites
    BackHandler(enabled = showingAllApps || quickSearchOpen) {
        showingAllApps = false
        quickSearchOpen = false
        quickSearchQuery = ""
        scrubbingLetter = null
        scrubTouchY = null
    }

    // Use dedicated Minimal List favorites if configured; otherwise fall back to Dock + Page 0
    val favoriteKeys = remember(config.minimalFavoriteAppKeys, config.dockItems, config.homeItems) {
        if (config.minimalFavoriteAppKeys.isNotEmpty()) {
            config.minimalFavoriteAppKeys.toCollection(LinkedHashSet())
        } else {
            val keys = linkedSetOf<String>()
            config.dockItems.sortedBy { it.position }.forEach { item ->
                if (item is DockItem.DockApp) keys.add(item.appKey)
            }
            config.homeItems.filter { it.page == 0 }.sortedWith(compareBy({ it.row }, { it.col })).forEach { item ->
                if (item is HomeItem.AppShortcut) keys.add(item.appKey)
            }
            keys
        }
    }

    val maxFavs = config.minimalMaxFavorites.coerceIn(4, 24)
    val favoriteApps = remember(favoriteKeys, appsByKey, config.focusModeEnabled, config.focusBlockedAppKeys, maxFavs, config.minimalFavoriteAppKeys) {
        val resolved = favoriteKeys.mapNotNull { appsByKey[it] }
            .filterNot { config.focusModeEnabled && it.key in config.focusBlockedAppKeys }
        if (config.minimalFavoriteAppKeys.isNotEmpty()) resolved else resolved.take(maxFavs)
    }

    val availableLetters = remember(visibleApps) {
        val letters = visibleApps.mapNotNull {
            it.label.firstOrNull()?.uppercaseChar()?.takeIf(Char::isLetter)?.toString()
        }.distinct().sorted()
        listOf("★") + letters
    }

    val use24Hour = when (config.minimalClockFormat) {
        MinimalClockFormat.H24 -> true
        MinimalClockFormat.H12 -> false
        MinimalClockFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    }
    val timeStr = remember(currentTimeMillis, use24Hour) {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val hourStr = remember(currentTimeMillis, use24Hour) {
        SimpleDateFormat(if (use24Hour) "HH" else "hh", Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val minuteStr = remember(currentTimeMillis) {
        SimpleDateFormat("mm", Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val shortDayUpper = remember(currentTimeMillis) {
        SimpleDateFormat("EEE", Locale.getDefault()).format(Date(currentTimeMillis))
            .uppercase(Locale.getDefault())
            .trimEnd('.')
    }
    val shortDateUpper = remember(currentTimeMillis) {
        SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(currentTimeMillis)).uppercase(Locale.getDefault())
    }
    val dateStr = remember(currentTimeMillis) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val nextAlarmStr = remember(currentTimeMillis, use24Hour) {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val triggerMs = am?.nextAlarmClock?.triggerTime ?: return@runCatching null
            val pattern = if (use24Hour) "EEE HH:mm" else "EEE h:mm a"
            SimpleDateFormat(pattern, Locale.getDefault()).format(Date(triggerMs))
        }.getOrNull()
    }
    val batteryPct = remember(currentTimeMillis) {
        runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 }
        }.getOrNull()
    }
    val companionWeather by rememberCompanionWeather(enabled = config.minimalShowWeather)
    val weatherCompactText = companionWeather?.let { w ->
        "${HorizonWeatherBridge.conditionGlyph(w.conditionCode, w.isDay)} ${w.tempDisplay}"
    }
    val weatherExtraLine = companionWeather?.let { w ->
        val showDetail = config.minimalWeatherStyle == MinimalWeatherStyle.DETAILED
        val showCity = config.minimalWeatherShowCity && w.locationName.isNotBlank()
        when {
            showDetail && showCity -> "${w.locationName}  •  ${w.conditionShort}  •  H:${w.highDisplay} L:${w.lowDisplay}"
            showDetail -> "${w.conditionLabel}  •  H:${w.highDisplay} L:${w.lowDisplay}"
            showCity -> w.locationName
            else -> null
        }
    }

    val iconSizeDp = (38f * config.minimalIconScalePercent.coerceIn(70, 125) / 100f).dp
    val scrimAlpha = (config.minimalScrimPercent.coerceIn(0, 85) / 100f)
    val colAlignment = when (config.minimalAlignment) {
        MinimalAlignment.LEFT -> Alignment.Start
        MinimalAlignment.CENTER -> Alignment.CenterHorizontally
        MinimalAlignment.RIGHT -> Alignment.End
    }
    val rowArrangement = when (config.minimalAlignment) {
        MinimalAlignment.LEFT -> Arrangement.Start
        MinimalAlignment.CENTER -> Arrangement.Center
        MinimalAlignment.RIGHT -> Arrangement.End
    }
    val listVerticalArrangement = when (config.minimalVerticalPosition) {
        MinimalVerticalPosition.TOP -> Arrangement.spacedBy(config.minimalRowSpacing.dp.dp, Alignment.Top)
        MinimalVerticalPosition.CENTER -> Arrangement.spacedBy(config.minimalRowSpacing.dp.dp, Alignment.CenterVertically)
        MinimalVerticalPosition.BOTTOM -> Arrangement.spacedBy(config.minimalRowSpacing.dp.dp, Alignment.Bottom)
    }

    @Composable
    fun AlphabetScrubberRail() {
        val isLeftRail = config.minimalScrubberSide == MinimalScrubberSide.LEFT
        val waveRadiusPx = with(density) { 96.dp.toPx() }
        val maxWaveShiftPx = with(density) { 26.dp.toPx() }

        BoxWithConstraints(
            modifier = Modifier
                .width(38.dp)
                .fillMaxHeight()
                .padding(vertical = 52.dp, horizontal = 2.dp),
        ) {
            val railHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            fun handleRailTouch(yPx: Float) {
                if (availableLetters.isEmpty()) return
                scrubTouchY = yPx.coerceIn(0f, railHeightPx)
                quickSearchOpen = false
                val idx = ((yPx / railHeightPx) * (availableLetters.size - 1))
                    .roundToInt()
                    .coerceIn(0, availableLetters.size - 1)
                val letter = availableLetters[idx]
                if (scrubbingLetter != letter) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scrubbingLetter = letter
                }
                if (letter == "★") {
                    showingAllApps = false
                } else {
                    showingAllApps = true
                    val targetIdx = visibleApps.indexOfFirst {
                        it.label.firstOrNull()?.uppercaseChar()?.toString() == letter
                    }
                    if (targetIdx >= 0) {
                        scope.launch { listState.scrollToItem(targetIdx) }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(availableLetters, railHeightPx) {
                        detectTapGestures { offset ->
                            handleRailTouch(offset.y)
                            scrubbingLetter = null
                            scrubTouchY = null
                        }
                    }
                    .pointerInput(availableLetters, railHeightPx) {
                        detectVerticalDragGestures(
                            onDragStart = { offset -> handleRailTouch(offset.y) },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                handleRailTouch(change.position.y)
                            },
                            onDragEnd = {
                                scrubbingLetter = null
                                scrubTouchY = null
                            },
                            onDragCancel = {
                                scrubbingLetter = null
                                scrubTouchY = null
                            },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                val count = availableLetters.size.coerceAtLeast(1)
                availableLetters.forEachIndexed { idx, letter ->
                    val active = scrubbingLetter == letter
                    val itemCenterY = if (count <= 1) railHeightPx / 2f else (idx.toFloat() / (count - 1)) * railHeightPx
                    val touchY = scrubTouchY
                    val wave = if (touchY != null) {
                        val dist = abs(itemCenterY - touchY)
                        if (dist < waveRadiusPx) cos((dist / waveRadiusPx) * (PI / 2.0)).toFloat().coerceIn(0f, 1f) else 0f
                    } else 0f
                    val shiftX = (if (isLeftRail) 1f else -1f) * wave * maxWaveShiftPx
                    val scale = 1f + wave * 0.55f

                    Text(
                        text = letter,
                        fontSize = 11.sp,
                        fontWeight = if (active || wave > 0.5f) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = (0.72f + wave * 0.28f).coerceAtMost(1f)),
                        modifier = Modifier.graphicsLayer {
                            translationX = shiftX
                            scaleX = scale
                            scaleY = scale
                        },
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = (if (showingAllApps) 0.72f else scrimAlpha * 0.85f).coerceAtMost(0.92f)),
                        Color.Black.copy(alpha = (if (showingAllApps) 0.86f else (scrimAlpha + 0.14f).coerceAtMost(0.95f))),
                    )
                )
            )
            .pointerInput(config.swipeUpAction, config.swipeDownAction, showingAllApps, config.minimalScrollToAllApps) {
                var totalDy = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDy = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDy += dragAmount
                        if (!triggered && !showingAllApps && totalDy < -72f) {
                            triggered = true
                            if (config.minimalScrollToAllApps) {
                                showingAllApps = true
                                scope.launch { listState.scrollToItem(0) }
                            } else {
                                viewModel.executeGesture(config.swipeUpAction)
                            }
                        } else if (!triggered && !showingAllApps && totalDy > 90f) {
                            triggered = true
                            viewModel.executeGesture(config.swipeDownAction)
                        }
                    },
                )
            }
            .pointerInput(config.doubleTapAction) {
                detectTapGestures(
                    onDoubleTap = { viewModel.executeGesture(config.doubleTapAction) },
                    onLongPress = { viewModel.openSettings() },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (config.minimalScrubberSide == MinimalScrubberSide.LEFT) {
                AlphabetScrubberRail()
            }

            // Main vertical column: Clock + Favorites OR Full A–Z App List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(
                        start = if (config.minimalScrubberSide == MinimalScrubberSide.LEFT) 8.dp else 24.dp,
                        end = if (config.minimalScrubberSide == MinimalScrubberSide.RIGHT) 8.dp else 24.dp,
                    ),
                horizontalAlignment = colAlignment,
            ) {
                if (!showingAllApps) {
                    val showBatteryLine = config.minimalShowTodayInfo || config.minimalHideStatusBar
                    if (config.minimalShowClock || config.minimalShowDate || showBatteryLine) {
                        val clockHeaderAlign = when (config.minimalClockAlignment) {
                            MinimalClockAlignment.LEFT -> Alignment.Start
                            MinimalClockAlignment.CENTER, MinimalClockAlignment.FULL_WIDTH -> Alignment.CenterHorizontally
                            MinimalClockAlignment.RIGHT -> Alignment.End
                        }
                        val hasIntegratedMeta = config.minimalClockStyle == MinimalClockStyle.EDITORIAL ||
                            config.minimalClockStyle == MinimalClockStyle.HORIZON
                        val hasDateOrTodayNonIntegrated = !hasIntegratedMeta && (
                            config.minimalShowDate ||
                                (showBatteryLine && (nextAlarmStr != null || batteryPct != null)) ||
                                weatherCompactText != null
                        )
                        Spacer(modifier = Modifier.height(if (config.minimalHideStatusBar) 16.dp else 24.dp))
                        if (config.minimalClockAlignment == MinimalClockAlignment.FULL_WIDTH &&
                            !hasIntegratedMeta &&
                            config.minimalShowClock &&
                            hasDateOrTodayNonIntegrated
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = if (config.minimalClockStyle == MinimalClockStyle.STACKED) {
                                    Alignment.CenterVertically
                                } else {
                                    Alignment.Bottom
                                },
                            ) {
                                MinimalCustomClockHeader(
                                    style = config.minimalClockStyle,
                                    timeStr = timeStr,
                                    hourStr = hourStr,
                                    minuteStr = minuteStr,
                                    shortDayUpper = shortDayUpper,
                                    shortDateUpper = shortDateUpper,
                                    batteryPct = if (showBatteryLine) batteryPct else null,
                                    weatherCompact = weatherCompactText,
                                    clockSp = config.minimalClockSize.sp,
                                    clockWeight = clockWeight,
                                    fontFamily = fontFamily,
                                    clockAlignment = MinimalClockAlignment.LEFT,
                                )
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (config.minimalShowDate) {
                                        Text(
                                            text = shortDateUpper,
                                            fontFamily = fontFamily,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = Color.White.copy(alpha = 0.90f),
                                                shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 4f),
                                            ),
                                        )
                                    }
                                    if (weatherCompactText != null || (showBatteryLine && (nextAlarmStr != null || batteryPct != null))) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (weatherCompactText != null) {
                                                Text(
                                                    text = weatherCompactText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = fontFamily,
                                                    color = Color.White.copy(alpha = 0.90f),
                                                    modifier = Modifier.clickable { HorizonWeatherBridge.openWeatherApp(context) },
                                                )
                                            }
                                            if (showBatteryLine && nextAlarmStr != null) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Alarm,
                                                        contentDescription = "Next alarm",
                                                        tint = Color.White.copy(alpha = 0.78f),
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = nextAlarmStr,
                                                        fontSize = 12.sp,
                                                        fontFamily = fontFamily,
                                                        color = Color.White.copy(alpha = 0.82f),
                                                    )
                                                }
                                            }
                                            if (showBatteryLine && batteryPct != null) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.BatteryStd,
                                                        contentDescription = "Battery",
                                                        tint = Color.White.copy(alpha = 0.78f),
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = "$batteryPct%",
                                                        fontSize = 12.sp,
                                                        fontFamily = fontFamily,
                                                        color = Color.White.copy(alpha = 0.82f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (weatherExtraLine != null) {
                                        Text(
                                            text = weatherExtraLine,
                                            fontSize = 11.sp,
                                            fontFamily = fontFamily,
                                            color = Color.White.copy(alpha = 0.76f),
                                            modifier = Modifier.clickable { HorizonWeatherBridge.openWeatherApp(context) },
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = clockHeaderAlign,
                            ) {
                                if (config.minimalShowClock) {
                                    MinimalCustomClockHeader(
                                        style = config.minimalClockStyle,
                                        timeStr = timeStr,
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        shortDayUpper = shortDayUpper,
                                        shortDateUpper = shortDateUpper,
                                        batteryPct = if (showBatteryLine) batteryPct else null,
                                        weatherCompact = weatherCompactText,
                                        clockSp = config.minimalClockSize.sp,
                                        clockWeight = clockWeight,
                                        fontFamily = fontFamily,
                                        clockAlignment = config.minimalClockAlignment,
                                        onWeatherClick = { HorizonWeatherBridge.openWeatherApp(context) },
                                    )
                                }
                                if (config.minimalShowDate && !hasIntegratedMeta) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = dateStr,
                                        fontFamily = fontFamily,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = Color.White.copy(alpha = 0.88f),
                                            shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 4f),
                                        ),
                                    )
                                }
                                if ((showBatteryLine && (nextAlarmStr != null || (batteryPct != null && !hasIntegratedMeta))) ||
                                    (weatherCompactText != null && !hasIntegratedMeta)
                                ) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (weatherCompactText != null && !hasIntegratedMeta) {
                                            Text(
                                                text = weatherCompactText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = fontFamily,
                                                color = Color.White.copy(alpha = 0.92f),
                                                modifier = Modifier.clickable { HorizonWeatherBridge.openWeatherApp(context) },
                                            )
                                        }
                                        if (showBatteryLine && nextAlarmStr != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Alarm,
                                                    contentDescription = "Next alarm",
                                                    tint = Color.White.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = nextAlarmStr,
                                                    fontSize = 12.sp,
                                                    fontFamily = fontFamily,
                                                    color = Color.White.copy(alpha = 0.82f),
                                                )
                                            }
                                        }
                                        if (showBatteryLine && batteryPct != null && !hasIntegratedMeta) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.BatteryStd,
                                                    contentDescription = "Battery",
                                                    tint = Color.White.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "$batteryPct%",
                                                    fontSize = 12.sp,
                                                    fontFamily = fontFamily,
                                                    color = Color.White.copy(alpha = 0.82f),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (weatherExtraLine != null) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = weatherExtraLine,
                                        fontSize = 12.sp,
                                        fontFamily = fontFamily,
                                        color = Color.White.copy(alpha = 0.80f),
                                        modifier = Modifier.clickable { HorizonWeatherBridge.openWeatherApp(context) },
                                    )
                                }
                            }
                        }
                    }

                    // Auto-Hiding Media Card (appears only while music or podcast is active)
                    val media = activeMedia
                    if (config.minimalShowMediaCard && media != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MinimalMediaCard(
                            media = media,
                            fontFamily = fontFamily,
                            onPrev = { viewModel.mediaSkipPrevious() },
                            onPlayPause = { viewModel.mediaPlayPause() },
                            onNext = { viewModel.mediaSkipNext() },
                        )
                    }

                    // Optional Focus / Work Profile status pills
                    if ((workState.hasWorkProfile && config.showWorkProfileHomePill) || config.focusModeEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, colAlignment),
                        ) {
                            if (config.focusModeEnabled) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { viewModel.toggleFocusMode(false) },
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Default.DoNotDisturbOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Focus On", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (workState.hasWorkProfile && config.showWorkProfileHomePill) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { viewModel.toggleWorkProfile() },
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            if (workState.isWorkProfilePaused) Icons.Default.WorkOff else Icons.Default.Work,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            if (workState.isWorkProfilePaused) "Work Off" else "Work On",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Vertical Favorites List (scrolling up transitions seamlessly into All Apps A–Z)
                    LazyColumn(
                        state = favoritesListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(favoritesScrollConnection),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = listVerticalArrangement,
                        horizontalAlignment = colAlignment,
                    ) {
                        items(favoriteApps, key = { it.key }) { app ->
                            val appNotifs = if (config.minimalShowEmbeddedNotifications && !(config.focusModeEnabled && config.focusModeHideBadges)) {
                                embeddedNotifications[app.badgeKey].orEmpty()
                            } else emptyList()

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = colAlignment,
                            ) {
                                MinimalAppRow(
                                    entry = app,
                                    iconSizeDp = iconSizeDp,
                                    iconShape = config.iconShape,
                                    showIcon = config.minimalShowIcons,
                                    textSizeSp = config.minimalTextSize.sp,
                                    fontFamily = fontFamily,
                                    alignment = config.minimalAlignment,
                                    isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                    badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                    badgeStyle = effectiveBadgeStyle,
                                    onClick = { viewModel.launchApp(app) },
                                    onLongClick = { menuApp = app },
                                    onSwipeRight = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        expandedShortcutAppKey = if (expandedShortcutAppKey == app.key) null else app.key
                                    },
                                )
                                if (expandedShortcutAppKey == app.key) {
                                    val inlineShortcuts = remember(app.key) {
                                        viewModel.appRepository.getAppShortcuts(app)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = if (inlineShortcuts.isEmpty()) "No app shortcuts" else "Shortcuts",
                                                    fontSize = 11.sp,
                                                    fontFamily = fontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White.copy(alpha = 0.72f),
                                                )
                                                IconButton(
                                                    onClick = { expandedShortcutAppKey = null },
                                                    modifier = Modifier.size(22.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Close shortcuts",
                                                        tint = Color.White.copy(alpha = 0.7f),
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                            inlineShortcuts.forEach { sc ->
                                                val label = sc.shortLabel?.toString()
                                                    ?: sc.longLabel?.toString()
                                                    ?: "Shortcut"
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            expandedShortcutAppKey = null
                                                            viewModel.appRepository.launchShortcut(sc)
                                                        },
                                                    color = Color.White.copy(alpha = 0.12f),
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = Color.White,
                                                        fontSize = 13.sp,
                                                        fontFamily = fontFamily,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                appNotifs.forEach { notif ->
                                    EmbeddedNotificationCard(
                                        item = notif,
                                        expanded = expandedNotifKey == notif.key,
                                        onToggleExpand = {
                                            expandedNotifKey = if (expandedNotifKey == notif.key) null else notif.key
                                        },
                                        onReply = { text ->
                                            if (viewModel.replyToNotification(notif.key, text)) {
                                                expandedNotifKey = null
                                            }
                                        },
                                        onDismiss = {
                                            viewModel.dismissNotification(notif.key)
                                            if (expandedNotifKey == notif.key) expandedNotifKey = null
                                        },
                                        onOpenApp = { viewModel.launchApp(app) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Full Alphabetical Scrollable App List + inline Quick Search (apps + quick actions)
                    val q = quickSearchQuery.trim()
                    val quickActions = remember(config.focusModeEnabled, workState.hasWorkProfile, workState.isWorkProfilePaused) {
                        buildList<Pair<String, () -> Unit>> {
                            add("Horizon Settings" to { viewModel.openSettings() })
                            add("Wallpaper & Style" to { viewModel.openWallpaperPicker() })
                            add((if (config.focusModeEnabled) "Turn Off Focus Mode" else "Turn On Focus Mode") to { viewModel.toggleFocusMode() })
                            if (workState.hasWorkProfile) {
                                add((if (workState.isWorkProfilePaused) "Turn On Work Profile" else "Pause Work Profile") to { viewModel.toggleWorkProfile() })
                            }
                            add("Switch to Classic Grid" to { viewModel.updateConfig { it.copy(homeLayoutMode = HomeLayoutMode.CLASSIC_GRID, hideStatusBar = false) } })
                            add("Lock Screen" to { viewModel.executeGesture(GestureAction.LockScreen) })
                        }
                    }
                    val matchingActions = remember(quickActions, q) {
                        if (q.isBlank()) emptyList()
                        else quickActions.filter { (label, _) -> label.contains(q, ignoreCase = true) }
                    }
                    val filteredAllApps = remember(visibleApps, q) {
                        if (q.isBlank()) visibleApps
                        else visibleApps.filter {
                            it.label.contains(q, ignoreCase = true) ||
                                it.packageName.contains(q, ignoreCase = true)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = quickSearchQuery,
                            onValueChange = { quickSearchQuery = it },
                            placeholder = { Text("Search apps & quick actions...", color = Color.White.copy(alpha = 0.65f)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) },
                            trailingIcon = {
                                if (quickSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { quickSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White.copy(alpha = 0.55f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                focusedContainerColor = Color.White.copy(alpha = 0.12f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                                cursorColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                        )
                        IconButton(
                            onClick = {
                                showingAllApps = false
                                quickSearchOpen = false
                                quickSearchQuery = ""
                            },
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Back to Favorites", tint = Color.White)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(allAppsScrollConnection),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (matchingActions.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Quick Actions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            items(matchingActions, key = { "qa_${it.first}" }) { (label, action) ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            showingAllApps = false
                                            quickSearchOpen = false
                                            quickSearchQuery = ""
                                            action()
                                        },
                                    color = Color.White.copy(alpha = 0.12f),
                                ) {
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        items(filteredAllApps, key = { it.key }) { app ->
                            MinimalAppRow(
                                entry = app,
                                iconSizeDp = iconSizeDp,
                                iconShape = config.iconShape,
                                showIcon = config.minimalShowIcons,
                                textSizeSp = config.minimalTextSize.sp,
                                fontFamily = fontFamily,
                                alignment = MinimalAlignment.LEFT,
                                isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                badgeStyle = effectiveBadgeStyle,
                                onClick = {
                                    showingAllApps = false
                                    quickSearchOpen = false
                                    quickSearchQuery = ""
                                    viewModel.launchApp(app)
                                },
                                onLongClick = { menuApp = app },
                            )
                        }
                    }
                }

                // Bottom quick bar: Search & Settings (optional)
                if (config.minimalShowBottomBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = rowArrangement,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        showingAllApps = true
                                        quickSearchOpen = true
                                    },
                                color = Color.White.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Search", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { viewModel.openSettings() },
                                color = Color.White.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Settings", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            if (config.minimalScrubberSide == MinimalScrubberSide.RIGHT) {
                AlphabetScrubberRail()
            }
        }

        // Floating letter bubble while gliding along the A–Z edge
        if (scrubbingLetter != null) {
            val isLeft = config.minimalScrubberSide == MinimalScrubberSide.LEFT
            Surface(
                modifier = Modifier
                    .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(start = if (isLeft) 52.dp else 0.dp, end = if (isLeft) 0.dp else 52.dp)
                    .size(64.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 8.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = scrubbingLetter.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }

    // Long-press app options (with native App Shortcuts & Pin/Unpin Minimal Favorite)
    menuApp?.let { app ->
        val isFavorite = app.key in favoriteKeys
        val appShortcuts = remember(app.key) { viewModel.appRepository.getAppShortcuts(app) }
        AlertDialog(
            onDismissRequest = { menuApp = null },
            title = { Text(app.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (appShortcuts.isNotEmpty()) {
                        Text(
                            text = "App Shortcuts",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        appShortcuts.forEach { sc ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.appRepository.launchShortcut(sc)
                                    menuApp = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: "Shortcut")
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.toggleMinimalFavorite(app.key)
                            viewModel.showMessage(
                                if (isFavorite) "Removed ${app.label} from Favorites" else "Pinned ${app.label} to Favorites",
                            )
                            menuApp = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(if (isFavorite) Icons.Default.StarBorder else Icons.Default.Star, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isFavorite) "Remove from Favorites" else "Pin to Favorites")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.toggleHiddenApp(app.key)
                            menuApp = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Hide App")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.appRepository.openAppInfo(app)
                            menuApp = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("App Info")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuApp = null }) { Text("Close") }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalAppRow(
    entry: AppEntry,
    iconSizeDp: androidx.compose.ui.unit.Dp,
    iconShape: IconShapeStyle,
    showIcon: Boolean,
    textSizeSp: Int,
    fontFamily: FontFamily = FontFamily.Default,
    alignment: MinimalAlignment,
    isDimmed: Boolean,
    badgeCount: Int,
    badgeStyle: BadgeStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeRight: (() -> Unit)? = null,
) {
    val bitmap = entry.icon
    val clipShape = iconShape.toComposeShape()
    val horizontalArrangement = when (alignment) {
        MinimalAlignment.LEFT -> Arrangement.spacedBy(14.dp, Alignment.Start)
        MinimalAlignment.CENTER -> Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        MinimalAlignment.RIGHT -> Arrangement.spacedBy(14.dp, Alignment.End)
    }
    val textAlign = when (alignment) {
        MinimalAlignment.LEFT -> TextAlign.Start
        MinimalAlignment.CENTER -> TextAlign.Center
        MinimalAlignment.RIGHT -> TextAlign.End
    }
    val swipeModifier = if (onSwipeRight != null) {
        Modifier.pointerInput(entry.key) {
            var totalDx = 0f
            var fired = false
            detectHorizontalDragGestures(
                onDragStart = {
                    totalDx = 0f
                    fired = false
                },
                onHorizontalDrag = { _, dragAmount ->
                    totalDx += dragAmount
                    if (!fired && totalDx > 72f) {
                        fired = true
                        onSwipeRight()
                    }
                },
            )
        }
    } else Modifier

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(swipeModifier)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .alpha(if (isDimmed) 0.45f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement,
    ) {
        if (showIcon && alignment != MinimalAlignment.RIGHT) {
            MinimalAppIconBox(bitmap = bitmap, label = entry.label, iconSizeDp = iconSizeDp, clipShape = clipShape)
        }

        Text(
            text = entry.label,
            fontSize = textSizeSp.sp,
            fontFamily = fontFamily,
            textAlign = textAlign,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 4f),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (alignment == MinimalAlignment.LEFT) Modifier.weight(1f) else Modifier,
        )

        if (badgeStyle != BadgeStyle.OFF && badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = if (badgeStyle == BadgeStyle.COUNT) 6.dp else 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (badgeStyle == BadgeStyle.COUNT) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Spacer(Modifier.size(4.dp))
                }
            }
        }

        if (showIcon && alignment == MinimalAlignment.RIGHT) {
            MinimalAppIconBox(bitmap = bitmap, label = entry.label, iconSizeDp = iconSizeDp, clipShape = clipShape)
        }
    }
}

@Composable
private fun MinimalCustomClockHeader(
    style: MinimalClockStyle,
    timeStr: String,
    hourStr: String,
    minuteStr: String,
    shortDayUpper: String,
    shortDateUpper: String,
    batteryPct: Int?,
    weatherCompact: String? = null,
    clockSp: Int,
    clockWeight: FontWeight,
    fontFamily: FontFamily,
    clockAlignment: MinimalClockAlignment,
    onWeatherClick: (() -> Unit)? = null,
) {
    val shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 6f)
    val editorialFullWidth = clockAlignment == MinimalClockAlignment.FULL_WIDTH
    when (style) {
        MinimalClockStyle.CLASSIC -> {
            Text(
                text = timeStr,
                fontSize = clockSp.sp,
                fontWeight = clockWeight,
                fontFamily = fontFamily,
                color = Color.White,
                style = MaterialTheme.typography.displayMedium.copy(shadow = shadow),
            )
        }

        MinimalClockStyle.HORIZON -> {
            val isFullWidth = clockAlignment == MinimalClockAlignment.FULL_WIDTH
            val colAlign = when (clockAlignment) {
                MinimalClockAlignment.LEFT -> Alignment.Start
                MinimalClockAlignment.CENTER, MinimalClockAlignment.FULL_WIDTH -> Alignment.CenterHorizontally
                MinimalClockAlignment.RIGHT -> Alignment.End
            }
            val metaText = buildString {
                append(shortDayUpper)
                append("  •  ")
                append(shortDateUpper)
                if (batteryPct != null) {
                    append("  •  ")
                    append("$batteryPct%")
                }
                if (weatherCompact != null) {
                    append("  •  ")
                    append(weatherCompact)
                }
            }
            val accentColor = MaterialTheme.colorScheme.primary
            val horizonBrush = when (clockAlignment) {
                MinimalClockAlignment.LEFT -> Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.95f), Color.White.copy(alpha = 0.75f), Color.Transparent),
                )
                MinimalClockAlignment.RIGHT -> Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.75f), accentColor.copy(alpha = 0.95f)),
                )
                MinimalClockAlignment.CENTER, MinimalClockAlignment.FULL_WIDTH -> Brush.horizontalGradient(
                    listOf(Color.Transparent, accentColor.copy(alpha = 0.9f), Color.White.copy(alpha = 0.95f), accentColor.copy(alpha = 0.9f), Color.Transparent),
                )
            }
            Column(
                modifier = if (isFullWidth) Modifier.fillMaxWidth() else Modifier,
                horizontalAlignment = colAlign,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = timeStr,
                    fontSize = (clockSp * 1.08f).sp,
                    fontWeight = clockWeight,
                    fontFamily = fontFamily,
                    letterSpacing = 2.sp,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        shadow = shadow,
                    ),
                )
                Box(
                    modifier = Modifier
                        .then(if (isFullWidth) Modifier.fillMaxWidth() else Modifier.width(168.dp))
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(horizonBrush),
                )
                Text(
                    text = metaText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                    letterSpacing = 2.2.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(shadow = shadow),
                    modifier = if (weatherCompact != null && onWeatherClick != null) {
                        Modifier.clickable(onClick = onWeatherClick)
                    } else Modifier,
                )
            }
        }

        MinimalClockStyle.DUAL_TONE -> {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = hourStr,
                    fontSize = (clockSp * 1.18f).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    letterSpacing = (-1.5).sp,
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(shadow = shadow),
                )
                Text(
                    text = minuteStr,
                    fontSize = (clockSp * 1.18f).sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = fontFamily,
                    letterSpacing = (-1.5).sp,
                    color = Color.White.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.displayMedium.copy(shadow = shadow),
                )
            }
        }

        MinimalClockStyle.EDITORIAL -> {
            val infoItems = buildList {
                add(timeStr)
                add(shortDateUpper)
                if (batteryPct != null) add("$batteryPct%")
                if (weatherCompact != null) add(weatherCompact)
            }
            Box(
                modifier = if (editorialFullWidth) Modifier.fillMaxWidth() else Modifier,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = shortDayUpper,
                    fontSize = (clockSp * if (editorialFullWidth) 1.75f else 1.55f).sp,
                    fontWeight = FontWeight.ExtraLight,
                    fontFamily = fontFamily,
                    letterSpacing = if (editorialFullWidth) 12.sp else 8.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        shadow = shadow,
                    ),
                    modifier = Modifier
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            val bandHeight = (size.height * 0.34f).coerceAtLeast(24.dp.toPx())
                            val topY = (size.height - bandHeight) / 2f
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(0f, topY),
                                size = Size(size.width, bandHeight),
                                blendMode = BlendMode.DstOut,
                            )
                            val ruleColor = Color.White.copy(alpha = 0.28f)
                            val ruleH = 0.8.dp.toPx()
                            drawRect(color = ruleColor, topLeft = Offset(0f, topY), size = Size(size.width, ruleH))
                            drawRect(color = ruleColor, topLeft = Offset(0f, topY + bandHeight - ruleH), size = Size(size.width, ruleH))
                        },
                )
                Row(
                    modifier = if (editorialFullWidth) {
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    } else {
                        Modifier
                    },
                    horizontalArrangement = if (editorialFullWidth) {
                        Arrangement.SpaceEvenly
                    } else {
                        Arrangement.spacedBy(12.dp)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    infoItems.forEach { item ->
                        Text(
                            text = item,
                            fontSize = if (editorialFullWidth) 14.sp else 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily,
                            letterSpacing = if (editorialFullWidth) 1.8.sp else 1.4.sp,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            style = TextStyle(shadow = shadow),
                            modifier = if (item == weatherCompact && onWeatherClick != null) {
                                Modifier.clickable(onClick = onWeatherClick)
                            } else Modifier,
                        )
                    }
                }
            }
        }

        MinimalClockStyle.STACKED -> {
            val colAlign = when (clockAlignment) {
                MinimalClockAlignment.LEFT, MinimalClockAlignment.FULL_WIDTH -> Alignment.Start
                MinimalClockAlignment.CENTER -> Alignment.CenterHorizontally
                MinimalClockAlignment.RIGHT -> Alignment.End
            }
            Column(
                horizontalAlignment = colAlign,
                verticalArrangement = Arrangement.spacedBy((-8).dp),
            ) {
                Text(
                    text = hourStr,
                    fontSize = (clockSp * 1.1f).sp,
                    fontWeight = clockWeight,
                    fontFamily = fontFamily,
                    letterSpacing = 4.sp,
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(shadow = shadow),
                )
                Text(
                    text = minuteStr,
                    fontSize = (clockSp * 1.1f).sp,
                    fontWeight = clockWeight,
                    fontFamily = fontFamily,
                    letterSpacing = 4.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.displayMedium.copy(shadow = shadow),
                )
            }
        }
    }
}

@Composable
private fun MinimalMediaCard(
    media: ActiveMediaState,
    fontFamily: FontFamily,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (media.artwork != null) {
                Image(
                    bitmap = media.artwork,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (media.artist.isNotBlank()) {
                    Text(
                        text = media.artist,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (media.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun EmbeddedNotificationCard(
    item: EmbeddedNotificationItem,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onReply: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
) {
    var replyDraft by remember(item.key) { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggleExpand() },
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = if (expanded) 0.18f else 0.12f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (item.title.isNotBlank()) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item.text.isNotBlank()) {
                        Text(
                            text = item.text,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            maxLines = if (expanded) 4 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(26.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss notification",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            if (expanded) {
                if (item.hasReply) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            placeholder = { Text(item.replyLabel, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White.copy(alpha = 0.55f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                cursorColor = Color.White,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (replyDraft.isNotBlank()) {
                                    onReply(replyDraft)
                                    replyDraft = ""
                                }
                            },
                            enabled = replyDraft.isNotBlank(),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send reply",
                                tint = if (replyDraft.isNotBlank()) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f),
                            )
                        }
                    }
                } else {
                    TextButton(
                        onClick = onOpenApp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text("Open App", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalAppIconBox(
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    label: String,
    iconSizeDp: androidx.compose.ui.unit.Dp,
    clipShape: androidx.compose.ui.graphics.Shape,
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier
                .size(iconSizeDp)
                .clip(clipShape),
        )
    } else {
        Surface(
            modifier = Modifier.size(iconSizeDp),
            shape = clipShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Icon(
                imageVector = Icons.Default.Android,
                contentDescription = label,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}
