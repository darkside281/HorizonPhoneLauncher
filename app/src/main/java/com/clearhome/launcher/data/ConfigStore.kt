package com.clearhome.launcher.data

import android.content.Context
import com.clearhome.launcher.model.LauncherConfig
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Local-only JSON configuration persistence and backup/restore store.
 */
class ConfigStore(context: Context) {
    private val configFile = File(context.filesDir, "clearhome_config.json")
    private val tmpFile = File(context.filesDir, "clearhome_config.json.tmp")

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): LauncherConfig {
        if (!configFile.exists()) return LauncherConfig()
        return runCatching {
            json.decodeFromString(LauncherConfig.serializer(), configFile.readText())
        }.getOrDefault(LauncherConfig())
    }

    fun save(config: LauncherConfig) {
        runCatching {
            val encoded = json.encodeToString(LauncherConfig.serializer(), config)
            tmpFile.writeText(encoded)
            if (!tmpFile.renameTo(configFile)) {
                configFile.writeText(encoded)
                tmpFile.delete()
            }
        }
    }

    fun exportBackupJson(config: LauncherConfig): String {
        return json.encodeToString(LauncherConfig.serializer(), config)
    }

    fun importBackupJson(rawJson: String): Result<LauncherConfig> {
        return runCatching {
            val parsed = json.decodeFromString(LauncherConfig.serializer(), rawJson)
            // Sanitize ranges so a hand-edited backup can never break layout grids.
            parsed.copy(
                homeColumns = parsed.homeColumns.coerceIn(3, 10),
                homeRows = parsed.homeRows.coerceIn(3, 10),
                pageCount = parsed.pageCount.coerceIn(1, 7),
                dockColumns = parsed.dockColumns.coerceIn(3, 10),
                drawerColumns = parsed.drawerColumns.coerceIn(2, 10),
                isInitialized = true,
            )
        }
    }
}
