package com.clearhome.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clearhome.launcher.data.AppRepository
import com.clearhome.launcher.data.AuthHelper
import com.clearhome.launcher.data.ConfigStore
import com.clearhome.launcher.data.GitHubReleaseInfo
import com.clearhome.launcher.data.GitHubUpdater
import com.clearhome.launcher.data.InstalledIconPack
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.DockItem
import com.clearhome.launcher.model.GestureAction
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.model.IconOverride
import com.clearhome.launcher.model.LauncherConfig
import com.clearhome.launcher.model.UpdateCheckMode
import com.clearhome.launcher.model.WorkProfileState
import com.clearhome.launcher.service.ClearHomeAccessibilityService
import com.clearhome.launcher.service.ClearHomeNotificationListener
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AuthRequest {
    val isKidsModeAuth: Boolean
    val title: String
    val subtitle: String

    data class UnlockApp(val app: AppEntry) : AuthRequest {
        override val isKidsModeAuth: Boolean = false
        override val title: String = "Unlock ${app.label}"
        override val subtitle: String = "Verify to open this locked app"
    }

    data class UnlockAppLockSettings(val onUnlocked: () -> Unit) : AuthRequest {
        override val isKidsModeAuth: Boolean = false
        override val title: String = "Unlock App Lock Settings"
        override val subtitle: String = "Verify to manage locked apps and PIN"
    }

    data class UnlockAppFromDrawer(val app: AppEntry) : AuthRequest {
        override val isKidsModeAuth: Boolean = false
        override val title: String = "Unlock ${app.label}"
        override val subtitle: String = "Verify to remove app lock"
    }

    data object ExitKidsMode : AuthRequest {
        override val isKidsModeAuth: Boolean = true
        override val title: String = "Exit Kids Mode"
        override val subtitle: String = "Parent verification required"
    }
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val release: GitHubReleaseInfo) : UpdateUiState
    data class Available(val release: GitHubReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progress: Int,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = 0L,
    ) : UpdateUiState
    data class NeedsInstallPermission(val release: GitHubReleaseInfo, val apkFile: java.io.File) : UpdateUiState
    data class ReadyToInstall(val release: GitHubReleaseInfo, val apkFile: java.io.File) : UpdateUiState
    data class Error(val message: String, val release: GitHubReleaseInfo? = null) : UpdateUiState
}

data class DrawerDragState(
    val app: AppEntry,
    val rootPos: androidx.compose.ui.geometry.Offset,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val configStore = ConfigStore(application)
    val appRepository = AppRepository(application, viewModelScope)

    private val _config = MutableStateFlow(configStore.load())
    val config: StateFlow<LauncherConfig> = _config.asStateFlow()

    val allApps: StateFlow<List<AppEntry>> = appRepository.apps
    val workProfileState: StateFlow<WorkProfileState> = appRepository.workProfileState
    val badgeCounts: StateFlow<Map<String, Int>> = ClearHomeNotificationListener.badgeCounts
    val embeddedNotifications = ClearHomeNotificationListener.embeddedNotifications
    val activeMedia = ClearHomeNotificationListener.activeMedia

    fun mediaPlayPause() = ClearHomeNotificationListener.mediaPlayPause()
    fun mediaSkipNext() = ClearHomeNotificationListener.mediaSkipNext()
    fun mediaSkipPrevious() = ClearHomeNotificationListener.mediaSkipPrevious()

    fun replyToNotification(notificationKey: String, replyText: String): Boolean {
        val ok = ClearHomeNotificationListener.sendDirectReply(getApplication(), notificationKey, replyText)
        showMessage(if (ok) "Reply sent" else "Could not send reply")
        return ok
    }

    fun dismissNotification(notificationKey: String) {
        ClearHomeNotificationListener.dismissNotification(notificationKey)
    }

    val appsByKey: StateFlow<Map<String, AppEntry>> = allApps
        .map { list -> list.associateBy { it.key } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val visibleApps: StateFlow<List<AppEntry>> = combine(allApps, config) { apps, cfg ->
        apps.filterNot { app ->
            app.key in cfg.hiddenAppKeys || (cfg.focusModeEnabled && app.key in cfg.focusBlockedAppKeys)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _drawerAutoFocusSearch = MutableStateFlow(false)
    val drawerAutoFocusSearch: StateFlow<Boolean> = _drawerAutoFocusSearch.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isWallpaperPickerOpen = MutableStateFlow(false)
    val isWallpaperPickerOpen: StateFlow<Boolean> = _isWallpaperPickerOpen.asStateFlow()

    private val _openFolderId = MutableStateFlow<String?>(null)
    val openFolderId: StateFlow<String?> = _openFolderId.asStateFlow()

    private val _drawerDragState = MutableStateFlow<DrawerDragState?>(null)
    val drawerDragState: StateFlow<DrawerDragState?> = _drawerDragState.asStateFlow()

    private val _drawerDropRequest = MutableStateFlow<DrawerDragState?>(null)
    val drawerDropRequest: StateFlow<DrawerDragState?> = _drawerDropRequest.asStateFlow()

    fun startDrawerDrag(app: AppEntry, rootPos: androidx.compose.ui.geometry.Offset) {
        if (_config.value.lockHomeLayout) {
            showMessage("Home layout is locked — unlock in Workspace & Dock")
            return
        }
        _drawerDropRequest.value = null
        _drawerDragState.value = DrawerDragState(app, rootPos)
    }

    fun updateDrawerDrag(rootPos: androidx.compose.ui.geometry.Offset) {
        val cur = _drawerDragState.value ?: return
        _drawerDragState.value = cur.copy(rootPos = rootPos)
    }

    fun requestDrawerDrop(rootPos: androidx.compose.ui.geometry.Offset) {
        val cur = _drawerDragState.value ?: return
        _drawerDropRequest.value = cur.copy(rootPos = rootPos)
        _drawerDragState.value = null
        _isDrawerOpen.value = false
    }

    fun cancelDrawerDrag() {
        _drawerDragState.value = null
        _drawerDropRequest.value = null
    }

    fun clearDrawerDropRequest() {
        _drawerDropRequest.value = null
    }

    fun placeAppAtCell(appKey: String, page: Int, col: Int, row: Int) {
        if (_config.value.lockHomeLayout) {
            showMessage("Home layout is locked — unlock in Workspace & Dock")
            return
        }
        val app = appsByKey.value[appKey] ?: return
        updateConfig { cfg ->
            val targetCol = col.coerceIn(0, cfg.homeColumns - 1)
            val targetRow = row.coerceIn(0, cfg.homeRows - 1)
            val occupant = cfg.homeItems.firstOrNull { item ->
                item.page == page &&
                    targetCol in item.col until (item.col + item.colSpan) &&
                    targetRow in item.row until (item.row + item.rowSpan)
            }
            when (occupant) {
                null -> {
                    val shortcut = HomeItem.AppShortcut(
                        id = UUID.randomUUID().toString(),
                        page = page,
                        col = targetCol,
                        row = targetRow,
                        appKey = appKey,
                    )
                    cfg.copy(homeItems = cfg.homeItems + shortcut)
                }
                is HomeItem.FolderItem -> {
                    if (appKey in occupant.appKeys) return@updateConfig cfg
                    val updated = cfg.homeItems.map { item ->
                        if (item.id == occupant.id) occupant.copy(appKeys = occupant.appKeys + appKey) else item
                    }
                    cfg.copy(homeItems = updated)
                }
                is HomeItem.AppShortcut -> {
                    if (occupant.appKey == appKey) return@updateConfig cfg
                    val folder = HomeItem.FolderItem(
                        id = UUID.randomUUID().toString(),
                        page = page,
                        col = occupant.col,
                        row = occupant.row,
                        name = "Folder",
                        appKeys = listOf(occupant.appKey, appKey),
                    )
                    val updated = cfg.homeItems.filterNot { it.id == occupant.id } + folder
                    cfg.copy(homeItems = updated)
                }
                is HomeItem.WidgetItem -> {
                    // Cell is occupied by a widget; place in nearest open cell on this page
                    var freeCell: Pair<Int, Int>? = null
                    outer@ for (r in 0 until cfg.homeRows) {
                        for (c in 0 until cfg.homeColumns) {
                            val busy = cfg.homeItems.any { it.page == page && c in it.col until (it.col + it.colSpan) && r in it.row until (it.row + it.rowSpan) }
                            if (!busy) {
                                freeCell = c to r
                                break@outer
                            }
                        }
                    }
                    if (freeCell == null) {
                        showMessage("No open space on this page")
                        return@updateConfig cfg
                    }
                    val shortcut = HomeItem.AppShortcut(
                        id = UUID.randomUUID().toString(),
                        page = page,
                        col = freeCell.first,
                        row = freeCell.second,
                        appKey = appKey,
                    )
                    cfg.copy(homeItems = cfg.homeItems + shortcut)
                }
            }
        }
        showMessage("Added ${app.label} to Home")
    }

    fun placeAppInDockAt(appKey: String, position: Int) {
        if (_config.value.lockHomeLayout) {
            showMessage("Home layout is locked — unlock in Workspace & Dock")
            return
        }
        val app = appsByKey.value[appKey] ?: return
        updateConfig { cfg ->
            val maxSlots = cfg.dockColumns.coerceIn(3, 10)
            val targetPos = position.coerceIn(0, maxSlots - 1)
            val existingAtSlot = cfg.dockItems.firstOrNull { it.position == targetPos }
            val nextDock = when (existingAtSlot) {
                null -> cfg.dockItems + DockItem.DockApp(
                    id = UUID.randomUUID().toString(),
                    position = targetPos,
                    appKey = appKey,
                )
                is DockItem.DockFolder -> {
                    if (appKey in existingAtSlot.appKeys) return@updateConfig cfg
                    cfg.dockItems.map {
                        if (it.id == existingAtSlot.id) existingAtSlot.copy(appKeys = existingAtSlot.appKeys + appKey) else it
                    }
                }
                is DockItem.DockApp -> {
                    if (existingAtSlot.appKey == appKey) return@updateConfig cfg
                    val folder = DockItem.DockFolder(
                        id = UUID.randomUUID().toString(),
                        position = targetPos,
                        name = "Folder",
                        appKeys = listOf(existingAtSlot.appKey, appKey),
                    )
                    cfg.dockItems.filterNot { it.id == existingAtSlot.id } + folder
                }
            }
            cfg.copy(dockItems = nextDock)
        }
        showMessage("Pinned ${app.label} to Dock")
    }

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val installedIconPacks: StateFlow<List<InstalledIconPack>> = appRepository.installedIconPacks

    private val _pendingAuthRequest = MutableStateFlow<AuthRequest?>(null)
    val pendingAuthRequest: StateFlow<AuthRequest?> = _pendingAuthRequest.asStateFlow()

    private val _pendingPausedWorkApp = MutableStateFlow<AppEntry?>(null)
    val pendingPausedWorkApp: StateFlow<AppEntry?> = _pendingPausedWorkApp.asStateFlow()

    private val _homeReturnNonce = MutableStateFlow(0L)
    val homeReturnNonce: StateFlow<Long> = _homeReturnNonce.asStateFlow()

    private val saveQueue = MutableSharedFlow<LauncherConfig>(
        replay = 1,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            saveQueue.collect { cfgToSave ->
                configStore.save(cfgToSave)
            }
        }
        val initialCfg = _config.value
        appRepository.setIconPackSettings(
            packPackage = initialCfg.iconPackPackage,
            maskUnthemedIcons = initialCfg.iconPackMaskUnthemed,
            overrides = initialCfg.customAppIcons,
        )
        appRepository.start()
        viewModelScope.launch {
            _config.collect { cfg ->
                appRepository.setIconPackSettings(
                    packPackage = cfg.iconPackPackage,
                    maskUnthemedIcons = cfg.iconPackMaskUnthemed,
                    overrides = cfg.customAppIcons,
                )
            }
        }
        viewModelScope.launch {
            allApps.collect { apps ->
                if (apps.isNotEmpty() && !_config.value.isInitialized) {
                    seedInitialLayout(apps)
                }
            }
        }
        viewModelScope.launch {
            appRepository.newlyInstalledApps.collect { newApp ->
                if (_config.value.addNewAppsToHome && !_config.value.lockHomeLayout) {
                    val cfg = _config.value
                    val alreadyPlaced = cfg.homeItems.any { item ->
                        when (item) {
                            is HomeItem.AppShortcut -> item.appKey == newApp.key
                            is HomeItem.FolderItem -> newApp.key in item.appKeys
                            is HomeItem.WidgetItem -> false
                        }
                    } || cfg.dockItems.any { dock ->
                        when (dock) {
                            is DockItem.DockApp -> dock.appKey == newApp.key
                            is DockItem.DockFolder -> newApp.key in dock.appKeys
                        }
                    }
                    if (!alreadyPlaced) {
                        addAppToHome(newApp.key, preferredPage = 0)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        appRepository.stop()
    }

    private fun seedInitialLayout(apps: List<AppEntry>) {
        val personalApps = apps.filter { !it.isWorkProfile && it.key != AppRepository.HORIZON_SETTINGS_KEY }
        val preferredDockMatchers = listOf("dialer", "phone", "messaging", "messages", "chrome", "browser", "camera", "settings")
        val dockSelected = mutableListOf<AppEntry>()
        for (matcher in preferredDockMatchers) {
            if (dockSelected.size >= _config.value.dockColumns) break
            val match = personalApps.firstOrNull { app ->
                app !in dockSelected && (
                    app.packageName.contains(matcher, ignoreCase = true) ||
                        app.label.contains(matcher, ignoreCase = true)
                    )
            }
            if (match != null) dockSelected.add(match)
        }
        // Fill remaining dock slots if fewer than 4 matched
        if (dockSelected.size < 4) {
            for (app in personalApps) {
                if (dockSelected.size >= _config.value.dockColumns.coerceAtMost(4)) break
                if (app !in dockSelected) dockSelected.add(app)
            }
        }

        val dockItems = dockSelected.mapIndexed { idx, app ->
            DockItem.DockApp(
                id = UUID.randomUUID().toString(),
                position = idx,
                appKey = app.key,
            )
        }

        // Seed a couple of starter icons on Page 0 bottom row
        val starterApps = personalApps.filter { it !in dockSelected }.take(4)
        val homeItems = starterApps.mapIndexed { idx, app ->
            HomeItem.AppShortcut(
                id = UUID.randomUUID().toString(),
                page = 0,
                col = idx % _config.value.homeColumns,
                row = (_config.value.homeRows - 1).coerceAtLeast(0),
                appKey = app.key,
            )
        }

        val isTablet = getApplication<Application>().resources.configuration.smallestScreenWidthDp >= 600
        updateConfig {
            it.copy(
                homeColumns = if (isTablet) 8 else it.homeColumns,
                dockColumns = if (isTablet) 7 else it.dockColumns,
                drawerColumns = if (isTablet) 7 else it.drawerColumns,
                lockHomeRotation = if (isTablet) false else it.lockHomeRotation,
                dockItems = dockItems,
                homeItems = homeItems,
                isInitialized = true,
            )
        }
    }

    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        val updated = transform(_config.value)
        _config.value = updated
        saveQueue.tryEmit(updated)
    }

    fun updateGridDimensions(columns: Int? = null, rows: Int? = null, pageCount: Int? = null) {
        updateConfig { cfg ->
            val nextCols = (columns ?: cfg.homeColumns).coerceIn(3, 10)
            val nextRows = (rows ?: cfg.homeRows).coerceIn(4, 10)
            val nextPages = (pageCount ?: cfg.pageCount).coerceIn(1, 6)
            val resizedBase = cfg.copy(homeColumns = nextCols, homeRows = nextRows, pageCount = nextPages, homeItems = emptyList())
            val placed = mutableListOf<HomeItem>()
            for (item in cfg.homeItems) {
                val cSpan = item.colSpan.coerceIn(1, nextCols)
                val rSpan = item.rowSpan.coerceIn(1, nextRows)
                val p = item.page.coerceIn(0, nextPages - 1)
                val c = item.col.coerceIn(0, (nextCols - cSpan).coerceAtLeast(0))
                val r = item.row.coerceIn(0, (nextRows - rSpan).coerceAtLeast(0))
                val collides = placed.any { other ->
                    other.page == p && cellsOverlap(c, r, cSpan, rSpan, other.col, other.row, other.colSpan, other.rowSpan)
                }
                val (finalP, finalC, finalR) = if (!collides) {
                    Triple(p, c, r)
                } else {
                    findFreeArea(resizedBase.copy(homeItems = placed), p, cSpan, rSpan) ?: Triple(p, c, r)
                }
                placed.add(
                    when (item) {
                        is HomeItem.AppShortcut -> item.copy(page = finalP, col = finalC, row = finalR)
                        is HomeItem.FolderItem -> item.copy(page = finalP, col = finalC, row = finalR)
                        is HomeItem.WidgetItem -> item.copy(page = finalP, col = finalC, row = finalR, colSpan = cSpan, rowSpan = rSpan)
                    }
                )
            }
            resizedBase.copy(homeItems = placed)
        }
    }

    fun setCurrentPage(page: Int) {
        _currentPage.value = page.coerceIn(0, (_config.value.pageCount - 1).coerceAtLeast(0))
    }

    fun openDrawer(focusSearch: Boolean = false) {
        _drawerAutoFocusSearch.value = focusSearch
        _isDrawerOpen.value = true
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
        _drawerAutoFocusSearch.value = false
    }

    fun openSettings() {
        _isDrawerOpen.value = false
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun openWallpaperPicker() {
        _isWallpaperPickerOpen.value = true
    }

    fun closeWallpaperPicker() {
        _isWallpaperPickerOpen.value = false
    }

    fun openFolder(folderId: String?) {
        _openFolderId.value = folderId
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    fun refreshIconPacks() {
        appRepository.refreshIconPacks()
    }

    fun setGlobalIconPack(packPackage: String?) {
        updateConfig { it.copy(iconPackPackage = packPackage) }
        val packName = if (packPackage == null) "System Default"
        else installedIconPacks.value.firstOrNull { it.packageName == packPackage }?.label ?: "Icon Pack"
        showMessage("Icon Pack: $packName")
    }

    fun setIconPackMaskUnthemed(enabled: Boolean) {
        updateConfig { it.copy(iconPackMaskUnthemed = enabled) }
    }

    fun setCustomAppIcon(appKey: String, override: IconOverride?) {
        updateConfig { cfg ->
            val updated = cfg.customAppIcons.toMutableMap()
            if (override == null) {
                updated.remove(appKey)
            } else {
                updated[appKey] = override
            }
            cfg.copy(customAppIcons = updated)
        }
        val label = appsByKey.value[appKey]?.label ?: "App"
        showMessage(if (override == null) "Reset $label icon to default" else "Updated $label icon")
    }

    fun clearAllCustomAppIcons() {
        updateConfig { it.copy(customAppIcons = emptyMap()) }
        showMessage("Reset all custom app icons to default")
    }

    fun toggleMinimalFavorite(appKey: String) {
        updateConfig { cfg ->
            val current = if (cfg.minimalFavoriteAppKeys.isNotEmpty()) {
                cfg.minimalFavoriteAppKeys.toMutableList()
            } else {
                // Seed from existing Dock + Page 0 favorites the first time user customizes
                buildList {
                    cfg.dockItems.sortedBy { it.position }.forEach { item ->
                        if (item is DockItem.DockApp) add(item.appKey)
                    }
                    cfg.homeItems.filter { it.page == 0 }.sortedWith(compareBy({ it.row }, { it.col })).forEach { item ->
                        if (item is HomeItem.AppShortcut && item.appKey !in this) add(item.appKey)
                    }
                }.toMutableList()
            }
            if (appKey in current) current.remove(appKey) else current.add(appKey)
            val nextMax = maxOf(cfg.minimalMaxFavorites, current.size).coerceAtMost(24)
            cfg.copy(minimalFavoriteAppKeys = current, minimalMaxFavorites = nextMax)
        }
    }

    fun moveMinimalFavorite(appKey: String, delta: Int) {
        updateConfig { cfg ->
            val list = cfg.minimalFavoriteAppKeys.toMutableList()
            val idx = list.indexOf(appKey)
            if (idx < 0) return@updateConfig cfg
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@updateConfig cfg
            val item = list.removeAt(idx)
            list.add(target, item)
            cfg.copy(minimalFavoriteAppKeys = list)
        }
    }

    fun returnToFirstPage() {
        _currentPage.value = 0
        _homeReturnNonce.value += 1L
    }

    fun checkForUpdates(manual: Boolean = false) {
        val cfg = _config.value
        val now = System.currentTimeMillis()
        if (!manual) {
            if (cfg.updateCheckMode == UpdateCheckMode.MANUAL) return
            if (now - cfg.lastUpdateCheckMs < cfg.updateCheckMode.intervalMs) return
            if (_updateState.value is UpdateUiState.Checking || _updateState.value is UpdateUiState.Downloading) return
        }
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val result = GitHubUpdater.checkLatestRelease(getApplication())
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                updateConfig { it.copy(lastUpdateCheckMs = System.currentTimeMillis()) }
                result.onSuccess { release ->
                    if (release.isUpdateAvailable) {
                        _updateState.value = UpdateUiState.Available(release)
                        if (!manual) {
                            showMessage("Update available (${release.tagName}) — open Horizon Settings → About & Updates")
                        }
                    } else {
                        _updateState.value = UpdateUiState.UpToDate(release)
                        if (manual) {
                            showMessage("Horizon Phone Launcher is up to date (${release.tagName})")
                        }
                    }
                }.onFailure { err ->
                    val msg = err.message ?: "Could not check for updates"
                    _updateState.value = if (manual) UpdateUiState.Error(msg) else UpdateUiState.Idle
                    if (manual) {
                        showMessage("Update check failed: $msg")
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate(release: GitHubReleaseInfo) {
        if (_updateState.value is UpdateUiState.Downloading) return
        _updateState.value = UpdateUiState.Downloading(release, 0, 0L, release.apkSizeBytes)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val result = GitHubUpdater.downloadApk(
                context = getApplication(),
                release = release,
                onProgress = { pct, downloaded, total ->
                    _updateState.value = UpdateUiState.Downloading(release, pct, downloaded, total)
                },
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                result.onSuccess { file ->
                    if (!GitHubUpdater.canInstallPackages(getApplication())) {
                        _updateState.value = UpdateUiState.NeedsInstallPermission(release, file)
                        GitHubUpdater.openInstallPermissionSettings(getApplication())
                        showMessage("Enable 'Allow from this source' — installer will launch automatically when you return")
                    } else {
                        _updateState.value = UpdateUiState.ReadyToInstall(release, file)
                        GitHubUpdater.launchApkInstaller(getApplication(), file)
                    }
                }.onFailure { err ->
                    val msg = err.message ?: "Download failed"
                    _updateState.value = UpdateUiState.Error(msg, release)
                    showMessage("Update download failed: $msg")
                }
            }
        }
    }

    fun onResumeAfterInstallPermission() {
        val pending = _updateState.value as? UpdateUiState.NeedsInstallPermission ?: return
        if (GitHubUpdater.canInstallPackages(getApplication()) && pending.apkFile.exists()) {
            _updateState.value = UpdateUiState.ReadyToInstall(pending.release, pending.apkFile)
            GitHubUpdater.launchApkInstaller(getApplication(), pending.apkFile)
        }
    }

    fun installReadyUpdate() {
        when (val current = _updateState.value) {
            is UpdateUiState.ReadyToInstall -> {
                if (!GitHubUpdater.canInstallPackages(getApplication())) {
                    _updateState.value = UpdateUiState.NeedsInstallPermission(current.release, current.apkFile)
                    GitHubUpdater.openInstallPermissionSettings(getApplication())
                } else {
                    GitHubUpdater.launchApkInstaller(getApplication(), current.apkFile)
                }
            }
            is UpdateUiState.NeedsInstallPermission -> {
                if (GitHubUpdater.canInstallPackages(getApplication())) {
                    _updateState.value = UpdateUiState.ReadyToInstall(current.release, current.apkFile)
                    GitHubUpdater.launchApkInstaller(getApplication(), current.apkFile)
                } else {
                    GitHubUpdater.openInstallPermissionSettings(getApplication())
                }
            }
            else -> Unit
        }
    }

    fun launchApp(entry: AppEntry) {
        if (entry.key == AppRepository.HORIZON_SETTINGS_KEY) {
            if (_config.value.kidsModeEnabled) return
            openSettings()
            return
        }
        if (entry.isWorkProfile && workProfileState.value.isWorkProfilePaused) {
            _pendingPausedWorkApp.value = entry
            return
        }
        val cfg = _config.value
        if (!cfg.kidsModeEnabled && entry.key in cfg.lockedAppKeys) {
            _pendingAuthRequest.value = AuthRequest.UnlockApp(entry)
            return
        }
        launchAppDirect(entry)
    }

    fun dismissPausedWorkAppPrompt() {
        _pendingPausedWorkApp.value = null
    }

    fun enableWorkProfileAndLaunch(entry: AppEntry) {
        _pendingPausedWorkApp.value = null
        val res = appRepository.setWorkProfilePaused(false)
        res.onFailure {
            showMessage("Set Horizon as your Default Home app to turn on Work apps")
            return
        }
        showMessage("Turning on Work apps…")
        viewModelScope.launch {
            // Wait briefly for Android to unpause the Work Profile before launching the app
            repeat(20) {
                kotlinx.coroutines.delay(150L)
                appRepository.refreshWorkProfileStateOnly()
                if (!workProfileState.value.isWorkProfilePaused) {
                    kotlinx.coroutines.delay(250L)
                    val cfg = _config.value
                    if (!cfg.kidsModeEnabled && entry.key in cfg.lockedAppKeys) {
                        _pendingAuthRequest.value = AuthRequest.UnlockApp(entry)
                    } else {
                        launchAppDirect(entry)
                    }
                    return@launch
                }
            }
            // Fallback launch attempt if system quiet-mode broadcast lagged
            launchAppDirect(entry)
        }
    }

    fun launchAppDirect(entry: AppEntry) {
        val launched = appRepository.launchApp(entry)
        if (launched) {
            updateConfig { cfg ->
                val nextCounts = cfg.appLaunchCounts.toMutableMap()
                nextCounts[entry.key] = (nextCounts[entry.key] ?: 0) + 1
                cfg.copy(appLaunchCounts = nextCounts)
            }
            closeDrawer()
            openFolder(null)
        } else {
            showMessage("Unable to launch ${entry.label}")
        }
    }

    fun requestAuth(request: AuthRequest) {
        _pendingAuthRequest.value = request
    }

    fun clearAuthRequest() {
        _pendingAuthRequest.value = null
    }

    fun completeAuthRequest(request: AuthRequest) {
        _pendingAuthRequest.value = null
        when (request) {
            is AuthRequest.UnlockApp -> launchAppDirect(request.app)
            is AuthRequest.UnlockAppLockSettings -> request.onUnlocked()
            is AuthRequest.UnlockAppFromDrawer -> toggleLockedApp(request.app.key)
            is AuthRequest.ExitKidsMode -> {
                updateConfig { it.copy(kidsModeEnabled = false) }
                showMessage("Exited Kids Mode")
            }
        }
    }

    // --- App Lock (completely separate from Kids Mode) ---

    fun toggleLockedApp(appKey: String) {
        var nowLocked = false
        updateConfig { cfg ->
            val next = cfg.lockedAppKeys.toMutableSet()
            if (appKey in next) {
                next.remove(appKey)
                nowLocked = false
            } else {
                next.add(appKey)
                nowLocked = true
            }
            cfg.copy(lockedAppKeys = next)
        }
        val label = appsByKey.value[appKey]?.label ?: "App"
        showMessage(if (nowLocked) "Locked $label" else "Unlocked $label")
    }

    fun setAppLockUseBiometric(enabled: Boolean) {
        updateConfig { it.copy(appLockUseBiometric = enabled) }
    }

    fun setAppLockAuthMethod(method: com.clearhome.launcher.model.AuthUnlockMethod) {
        updateConfig {
            it.copy(
                appLockAuthMethod = method,
                appLockUseBiometric = method != com.clearhome.launcher.model.AuthUnlockMethod.PIN_ONLY,
            )
        }
    }

    fun setAppLockPin(pin: String?) {
        val hashed = pin?.takeIf { it.length == 4 }?.let { AuthHelper.hashPin(it) }
        updateConfig { it.copy(appLockPinHash = hashed) }
        showMessage(if (hashed != null) "App Lock 4-digit PIN saved" else "App Lock PIN cleared")
    }

    // --- Kids Mode (completely separate from App Lock) ---

    fun setKidsModeFeatureEnabled(enabled: Boolean) {
        updateConfig { cfg ->
            cfg.copy(
                kidsModeFeatureEnabled = enabled,
                kidsModeEnabled = if (!enabled) false else cfg.kidsModeEnabled,
            )
        }
    }

    fun toggleKidsAllowedApp(appKey: String) {
        updateConfig { cfg ->
            val next = cfg.kidsAllowedAppKeys.toMutableSet()
            if (appKey in next) next.remove(appKey) else next.add(appKey)
            cfg.copy(kidsAllowedAppKeys = next)
        }
    }

    fun setKidsModeUseBiometric(enabled: Boolean) {
        updateConfig { it.copy(kidsModeUseBiometric = enabled) }
    }

    fun setKidsModeAuthMethod(method: com.clearhome.launcher.model.AuthUnlockMethod) {
        updateConfig {
            it.copy(
                kidsModeAuthMethod = method,
                kidsModeUseBiometric = method != com.clearhome.launcher.model.AuthUnlockMethod.PIN_ONLY,
            )
        }
    }

    fun setKidsModePin(pin: String?) {
        val hashed = pin?.takeIf { it.length == 4 }?.let { AuthHelper.hashPin(it) }
        updateConfig { it.copy(kidsModePinHash = hashed) }
        showMessage(if (hashed != null) "Kids Mode Parent PIN saved" else "Kids Mode Parent PIN cleared")
    }

    fun enterKidsMode() {
        val cfg = _config.value
        if (cfg.kidsAllowedAppKeys.isEmpty()) {
            showMessage("Select at least one allowed app in Kids Mode settings first")
            return
        }
        closeWallpaperPicker()
        closeDrawer()
        closeSettings()
        openFolder(null)
        updateConfig { it.copy(kidsModeEnabled = true) }
    }

    fun launchAppByKey(appKey: String) {
        val entry = appsByKey.value[appKey]
        if (entry != null) {
            launchApp(entry)
        } else {
            showMessage("App is no longer installed")
        }
    }

    fun executeGesture(action: GestureAction) {
        when (action) {
            GestureAction.None -> Unit
            GestureAction.OpenAppDrawer -> openDrawer(focusSearch = false)
            GestureAction.SearchApps -> openDrawer(focusSearch = true)
            GestureAction.OpenSettings -> openSettings()
            GestureAction.ToggleWorkProfile -> toggleWorkProfile()
            GestureAction.ToggleFocusMode -> toggleFocusMode()
            is GestureAction.LaunchApp -> launchAppByKey(action.appKey)
            GestureAction.ExpandNotifications -> {
                val ok = ClearHomeAccessibilityService.expandNotifications()
                if (!ok) {
                    showMessage("Enable Horizon Gestures in Settings > Gestures to expand notifications")
                }
            }
            GestureAction.LockScreen -> {
                val ok = ClearHomeAccessibilityService.lockScreen()
                if (!ok) {
                    showMessage("Enable Horizon Gestures in Settings > Gestures for double-tap lock")
                }
            }
        }
    }

    fun toggleFocusMode(explicitEnabled: Boolean? = null) {
        val next = explicitEnabled ?: !_config.value.focusModeEnabled
        updateConfig { it.copy(focusModeEnabled = next) }
        showMessage(if (next) "Focus Mode enabled" else "Focus Mode turned off")
    }

    fun toggleFocusBlockedApp(appKey: String) {
        updateConfig { cfg ->
            val next = if (appKey in cfg.focusBlockedAppKeys) {
                cfg.focusBlockedAppKeys - appKey
            } else {
                cfg.focusBlockedAppKeys + appKey
            }
            cfg.copy(focusBlockedAppKeys = next)
        }
    }

    fun toggleWorkProfile(explicitPause: Boolean? = null) {
        val state = workProfileState.value
        if (!state.hasWorkProfile) {
            showMessage("No Android Work Profile found. You can add one in system Settings.")
            return
        }
        if (!appRepository.isDefaultLauncher()) {
            showMessage("Set Horizon as your Default Home app to pause/resume Work apps")
            appRepository.openDefaultHomeSettings()
            return
        }
        val targetPause = explicitPause ?: !state.isWorkProfilePaused
        val result = appRepository.setWorkProfilePaused(targetPause)
        result.onSuccess { changed ->
            if (changed) {
                showMessage(if (targetPause) "Work profile paused" else "Work profile turned on")
            } else {
                showMessage("Set Horizon as your Default Home app to toggle Work Profile")
                appRepository.openDefaultHomeSettings()
            }
        }.onFailure { err ->
            if (err is SecurityException) {
                showMessage("Android requires Horizon to be your Default Home app to toggle Work apps")
                appRepository.openDefaultHomeSettings()
            } else {
                showMessage(err.message ?: "Could not toggle Work Profile")
            }
        }
    }

    fun addAppToHome(appKey: String, preferredPage: Int = _currentPage.value) {
        val cfg = _config.value
        if (cfg.lockHomeLayout) {
            showMessage("Home layout is locked")
            return
        }
        val slot = findFirstFreeCell(cfg, preferredPage)
        if (slot == null) {
            showMessage("Home screen is full. Add a page or increase grid size in Settings.")
            return
        }
        val (page, col, row) = slot
        val item = HomeItem.AppShortcut(
            id = UUID.randomUUID().toString(),
            page = page,
            col = col,
            row = row,
            appKey = appKey,
        )
        updateConfig { it.copy(homeItems = it.homeItems + item) }
        val label = appsByKey.value[appKey]?.label ?: "App"
        showMessage("Added $label to Home")
    }

    fun addAppToDock(appKey: String) {
        val cfg = _config.value
        if (cfg.lockHomeLayout) {
            showMessage("Home layout is locked")
            return
        }
        val usedPositions = cfg.dockItems.map { it.position }.toSet()
        val freePos = (0 until cfg.dockColumns).firstOrNull { it !in usedPositions }
        if (freePos == null) {
            showMessage("Dock is full (${cfg.dockColumns} slots). Remove a dock icon or increase dock columns.")
            return
        }
        val item = DockItem.DockApp(
            id = UUID.randomUUID().toString(),
            position = freePos,
            appKey = appKey,
        )
        updateConfig { it.copy(dockItems = it.dockItems + item) }
        val label = appsByKey.value[appKey]?.label ?: "App"
        showMessage("Pinned $label to Dock")
    }

    fun createFolderOnHome(name: String, appKeys: List<String>, preferredPage: Int = _currentPage.value) {
        val cfg = _config.value
        if (cfg.lockHomeLayout) {
            showMessage("Home layout is locked")
            return
        }
        val slot = findFirstFreeCell(cfg, preferredPage)
        if (slot == null) {
            showMessage("No free space on Home screen for a new folder.")
            return
        }
        val (page, col, row) = slot
        val folder = HomeItem.FolderItem(
            id = UUID.randomUUID().toString(),
            page = page,
            col = col,
            row = row,
            name = name.ifBlank { "Folder" },
            appKeys = appKeys.distinct(),
        )
        updateConfig { it.copy(homeItems = it.homeItems + folder) }
        showMessage("Created folder \"${folder.name}\"")
    }

    fun addAppToFolder(folderId: String, appKey: String) {
        if (_config.value.lockHomeLayout) {
            showMessage("Home layout is locked")
            return
        }
        updateConfig { cfg ->
            val updatedHome = cfg.homeItems.map { item ->
                if (item is HomeItem.FolderItem && item.id == folderId) {
                    item.copy(appKeys = (item.appKeys + appKey).distinct())
                } else item
            }
            val updatedDock = cfg.dockItems.map { item ->
                if (item is DockItem.DockFolder && item.id == folderId) {
                    item.copy(appKeys = (item.appKeys + appKey).distinct())
                } else item
            }
            cfg.copy(homeItems = updatedHome, dockItems = updatedDock)
        }
    }

    fun moveAppOutOfFolderToCell(
        folderId: String,
        appKey: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
    ) {
        val cfg = _config.value
        val updatedHome = cfg.homeItems.mapNotNull { item ->
            if (item is HomeItem.FolderItem && item.id == folderId) {
                val remaining = item.appKeys - appKey
                if (remaining.isEmpty()) null else item.copy(appKeys = remaining)
            } else item
        }
        val updatedDock = cfg.dockItems.mapNotNull { item ->
            if (item is DockItem.DockFolder && item.id == folderId) {
                val remaining = item.appKeys - appKey
                if (remaining.isEmpty()) null else item.copy(appKeys = remaining)
            } else item
        }

        val clampedCol = targetCol.coerceIn(0, (cfg.homeColumns - 1).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (cfg.homeRows - 1).coerceAtLeast(0))
        val tempCfg = cfg.copy(homeItems = updatedHome, dockItems = updatedDock)

        val occupiedAtTarget = updatedHome.any { other ->
            other.page == targetPage && cellsOverlap(
                clampedCol, clampedRow, 1, 1,
                other.col, other.row, other.colSpan, other.rowSpan,
            )
        }

        val finalSlot = if (!occupiedAtTarget) {
            Triple(targetPage, clampedCol, clampedRow)
        } else {
            findFirstFreeCell(tempCfg, targetPage)
        }

        val finalHome = if (finalSlot != null) {
            val (p, c, r) = finalSlot
            updatedHome + HomeItem.AppShortcut(
                id = UUID.randomUUID().toString(),
                page = p,
                col = c,
                row = r,
                appKey = appKey,
            )
        } else updatedHome

        updateConfig { tempCfg.copy(homeItems = finalHome) }
        val label = appsByKey.value[appKey]?.label ?: "App"
        if (finalSlot != null) {
            showMessage("Placed $label on Home Screen")
        } else {
            showMessage("Removed $label from folder (Home Screen is full)")
        }
    }

    fun moveAppOutOfFolderToHome(folderId: String, appKey: String) {
        val cfg = _config.value
        val sourceFolder = cfg.homeItems.filterIsInstance<HomeItem.FolderItem>().firstOrNull { it.id == folderId }
        val preferredPage = sourceFolder?.page ?: _currentPage.value

        // Remove from folder first (and dissolve empty home folders cleanly)
        val updatedHome = cfg.homeItems.mapNotNull { item ->
            if (item is HomeItem.FolderItem && item.id == folderId) {
                val remaining = item.appKeys - appKey
                if (remaining.isEmpty()) null else item.copy(appKeys = remaining)
            } else item
        }
        val updatedDock = cfg.dockItems.mapNotNull { item ->
            if (item is DockItem.DockFolder && item.id == folderId) {
                val remaining = item.appKeys - appKey
                if (remaining.isEmpty()) null else item.copy(appKeys = remaining)
            } else item
        }

        val tempCfg = cfg.copy(homeItems = updatedHome, dockItems = updatedDock)
        val slot = findFirstFreeCell(tempCfg, preferredPage)
        val finalHome = if (slot != null) {
            val (page, col, row) = slot
            updatedHome + HomeItem.AppShortcut(
                id = UUID.randomUUID().toString(),
                page = page,
                col = col,
                row = row,
                appKey = appKey,
            )
        } else updatedHome

        updateConfig { tempCfg.copy(homeItems = finalHome) }
        val label = appsByKey.value[appKey]?.label ?: "App"
        if (slot != null) {
            showMessage("Moved $label to Home Screen")
        } else {
            showMessage("Removed $label from folder (Home Screen is full)")
        }
    }

    fun removeAppFromFolder(folderId: String, appKey: String) {
        updateConfig { cfg ->
            val updatedHome = cfg.homeItems.map { item ->
                if (item is HomeItem.FolderItem && item.id == folderId) {
                    item.copy(appKeys = item.appKeys - appKey)
                } else item
            }
            val updatedDock = cfg.dockItems.map { item ->
                if (item is DockItem.DockFolder && item.id == folderId) {
                    item.copy(appKeys = item.appKeys - appKey)
                } else item
            }
            cfg.copy(homeItems = updatedHome, dockItems = updatedDock)
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        val clean = newName.trim().ifBlank { "Folder" }
        updateConfig { cfg ->
            cfg.copy(
                homeItems = cfg.homeItems.map { item ->
                    if (item is HomeItem.FolderItem && item.id == folderId) item.copy(name = clean) else item
                },
                dockItems = cfg.dockItems.map { item ->
                    if (item is DockItem.DockFolder && item.id == folderId) item.copy(name = clean) else item
                },
            )
        }
    }

    fun addWidgetToHome(
        appWidgetId: Int,
        providerComponent: String,
        colSpan: Int,
        rowSpan: Int,
        preferredPage: Int = _currentPage.value,
    ) {
        val cfg = _config.value
        if (cfg.lockHomeLayout) {
            showMessage("Home layout is locked")
            return
        }
        val clampedCols = colSpan.coerceIn(1, cfg.homeColumns)
        val clampedRows = rowSpan.coerceIn(1, cfg.homeRows)
        val slot = findFreeArea(cfg, preferredPage, clampedCols, clampedRows)
            ?: Triple(preferredPage, 0, 0)
        val (page, col, row) = slot
        val widget = HomeItem.WidgetItem(
            id = UUID.randomUUID().toString(),
            page = page,
            col = col,
            row = row,
            colSpan = clampedCols,
            rowSpan = clampedRows,
            appWidgetId = appWidgetId,
            providerComponent = providerComponent,
        )
        updateConfig { it.copy(homeItems = it.homeItems + widget) }
        showMessage("Added widget to Home")
    }

    fun updateWidgetId(itemId: String, newAppWidgetId: Int) {
        updateConfig { cfg ->
            cfg.copy(
                homeItems = cfg.homeItems.map { item ->
                    if (item is HomeItem.WidgetItem && item.id == itemId) {
                        item.copy(appWidgetId = newAppWidgetId)
                    } else item
                }
            )
        }
        showMessage("Widget restored")
    }

    fun updateWidgetBounds(
        widgetId: String,
        newCol: Int,
        newRow: Int,
        newColSpan: Int,
        newRowSpan: Int,
    ) {
        val cfg = _config.value
        updateConfig { current ->
            current.copy(
                homeItems = current.homeItems.map { item ->
                    if (item is HomeItem.WidgetItem && item.id == widgetId) {
                        val cSpan = newColSpan.coerceIn(1, cfg.homeColumns)
                        val rSpan = newRowSpan.coerceIn(1, cfg.homeRows)
                        val col = newCol.coerceIn(0, (cfg.homeColumns - cSpan).coerceAtLeast(0))
                        val row = newRow.coerceIn(0, (cfg.homeRows - rSpan).coerceAtLeast(0))
                        item.copy(col = col, row = row, colSpan = cSpan, rowSpan = rSpan)
                    } else item
                }
            )
        }
    }

    fun toggleWidgetTopAlign(widgetId: String) {
        updateConfig { current ->
            current.copy(
                homeItems = current.homeItems.map { item ->
                    if (item is HomeItem.WidgetItem && item.id == widgetId) {
                        item.copy(topAlign = !item.topAlign)
                    } else item
                },
            )
        }
    }

    fun setWidgetFrameStyle(widgetId: String, style: com.clearhome.launcher.model.WidgetFrameStyle) {
        updateConfig { current ->
            current.copy(
                homeItems = current.homeItems.map { item ->
                    if (item is HomeItem.WidgetItem && item.id == widgetId) {
                        item.copy(frameStyle = style)
                    } else item
                }
            )
        }
    }

    fun resizeWidget(widgetId: String, newColSpan: Int, newRowSpan: Int) {
        val cfg = _config.value
        updateConfig { current ->
            current.copy(
                homeItems = current.homeItems.map { item ->
                    if (item is HomeItem.WidgetItem && item.id == widgetId) {
                        val cSpan = newColSpan.coerceIn(1, cfg.homeColumns)
                        val rSpan = newRowSpan.coerceIn(1, cfg.homeRows)
                        val maxCol = (cfg.homeColumns - cSpan).coerceAtLeast(0)
                        val maxRow = (cfg.homeRows - rSpan).coerceAtLeast(0)
                        item.copy(
                            col = item.col.coerceAtMost(maxCol),
                            row = item.row.coerceAtMost(maxRow),
                            colSpan = cSpan,
                            rowSpan = rSpan,
                        )
                    } else item
                }
            )
        }
    }

    fun removeHomeItem(itemId: String): Int? {
        val removed = _config.value.homeItems.firstOrNull { it.id == itemId }
        updateConfig { it.copy(homeItems = it.homeItems.filterNot { item -> item.id == itemId }) }
        if (_openFolderId.value == itemId) _openFolderId.value = null
        return (removed as? HomeItem.WidgetItem)?.appWidgetId
    }

    fun moveDockItemToPosition(dockItemId: String, targetPos: Int) {
        val cfg = _config.value
        val clampedPos = targetPos.coerceIn(0, (cfg.dockColumns - 1).coerceAtLeast(0))
        val item = cfg.dockItems.firstOrNull { it.id == dockItemId } ?: return
        if (item.position == clampedPos) return
        val existingAtTarget = cfg.dockItems.firstOrNull { it.position == clampedPos && it.id != dockItemId }
        updateConfig { current ->
            current.copy(
                dockItems = current.dockItems.map { d ->
                    when {
                        d.id == item.id -> d.withPosition(clampedPos)
                        existingAtTarget != null && d.id == existingAtTarget.id -> d.withPosition(item.position)
                        else -> d
                    }
                }
            )
        }
    }

    fun moveHomeItemToDock(itemId: String, targetPos: Int) {
        val cfg = _config.value
        val clampedPos = targetPos.coerceIn(0, (cfg.dockColumns - 1).coerceAtLeast(0))
        val homeItem = cfg.homeItems.firstOrNull { it.id == itemId } ?: return
        val displacedDock = cfg.dockItems.firstOrNull { it.position == clampedPos }

        // Dropping a Home app onto an existing Dock Folder merges it into that Dock Folder
        if (homeItem is HomeItem.AppShortcut && displacedDock is DockItem.DockFolder) {
            val updatedDock = cfg.dockItems.map { d ->
                if (d is DockItem.DockFolder && d.id == displacedDock.id) {
                    d.copy(appKeys = (d.appKeys + homeItem.appKey).distinct())
                } else d
            }
            val updatedHome = cfg.homeItems.filterNot { it.id == itemId }
            updateConfig { it.copy(homeItems = updatedHome, dockItems = updatedDock) }
            showMessage("Added to \"${displacedDock.name}\"")
            return
        }

        val newDockItem: DockItem = when (homeItem) {
            is HomeItem.AppShortcut -> DockItem.DockApp(
                id = UUID.randomUUID().toString(),
                position = clampedPos,
                appKey = homeItem.appKey,
                customLabel = homeItem.customLabel,
                swipeUpAction = homeItem.swipeUpAction,
            )
            is HomeItem.FolderItem -> DockItem.DockFolder(
                id = UUID.randomUUID().toString(),
                position = clampedPos,
                name = homeItem.name,
                appKeys = homeItem.appKeys,
                swipeUpAction = homeItem.swipeUpAction,
            )
            is HomeItem.WidgetItem -> return
        }

        val updatedDock = cfg.dockItems.filterNot { it.position == clampedPos } + newDockItem
        var updatedHome = cfg.homeItems.filterNot { it.id == itemId }

        // If another Dock icon was in that slot, swap it cleanly onto the Home item's old cell
        if (displacedDock != null) {
            val swappedHome: HomeItem = when (displacedDock) {
                is DockItem.DockApp -> HomeItem.AppShortcut(
                    id = UUID.randomUUID().toString(),
                    page = homeItem.page,
                    col = homeItem.col,
                    row = homeItem.row,
                    appKey = displacedDock.appKey,
                    customLabel = displacedDock.customLabel,
                    swipeUpAction = displacedDock.swipeUpAction,
                )
                is DockItem.DockFolder -> HomeItem.FolderItem(
                    id = UUID.randomUUID().toString(),
                    page = homeItem.page,
                    col = homeItem.col,
                    row = homeItem.row,
                    name = displacedDock.name,
                    appKeys = displacedDock.appKeys,
                    swipeUpAction = displacedDock.swipeUpAction,
                )
            }
            updatedHome = updatedHome + swappedHome
        }

        updateConfig { it.copy(homeItems = updatedHome, dockItems = updatedDock) }
    }

    fun moveDockItemToHome(dockItemId: String, targetPage: Int, targetCol: Int, targetRow: Int) {
        val cfg = _config.value
        val dockItem = cfg.dockItems.firstOrNull { it.id == dockItemId } ?: return
        val clampedCol = targetCol.coerceIn(0, (cfg.homeColumns - 1).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (cfg.homeRows - 1).coerceAtLeast(0))
        val remainingDock = cfg.dockItems.filterNot { it.id == dockItemId }
        val tempCfg = cfg.copy(dockItems = remainingDock)

        val occupied = cfg.homeItems.any { other ->
            other.page == targetPage && cellsOverlap(
                clampedCol, clampedRow, 1, 1,
                other.col, other.row, other.colSpan, other.rowSpan,
            )
        }
        val slot = if (!occupied) Triple(targetPage, clampedCol, clampedRow) else findFirstFreeCell(tempCfg, targetPage)
        if (slot == null) {
            showMessage("Home Screen is full")
            return
        }
        val (p, c, r) = slot
        val newHomeItem: HomeItem = when (dockItem) {
            is DockItem.DockApp -> HomeItem.AppShortcut(
                id = UUID.randomUUID().toString(),
                page = p,
                col = c,
                row = r,
                appKey = dockItem.appKey,
                customLabel = dockItem.customLabel,
                swipeUpAction = dockItem.swipeUpAction,
            )
            is DockItem.DockFolder -> HomeItem.FolderItem(
                id = UUID.randomUUID().toString(),
                page = p,
                col = c,
                row = r,
                name = dockItem.name,
                appKeys = dockItem.appKeys,
                swipeUpAction = dockItem.swipeUpAction,
            )
        }
        updateConfig { it.copy(dockItems = remainingDock, homeItems = it.homeItems + newHomeItem) }
    }

    private fun DockItem.withPosition(pos: Int): DockItem = when (this) {
        is DockItem.DockApp -> copy(position = pos)
        is DockItem.DockFolder -> copy(position = pos)
    }

    fun removeDockItem(itemId: String) {
        updateConfig { it.copy(dockItems = it.dockItems.filterNot { item -> item.id == itemId }) }
        if (_openFolderId.value == itemId) _openFolderId.value = null
    }

    fun moveHomeItemToCell(itemId: String, targetCol: Int, targetRow: Int, targetPage: Int? = null) {
        val cfg = _config.value
        val item = cfg.homeItems.firstOrNull { it.id == itemId } ?: return
        val destPage = (targetPage ?: item.page).coerceIn(0, (cfg.pageCount - 1).coerceAtLeast(0))
        val clampedCol = targetCol.coerceIn(0, (cfg.homeColumns - item.colSpan).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (cfg.homeRows - item.rowSpan).coerceAtLeast(0))
        if (item.page == destPage && item.col == clampedCol && item.row == clampedRow) return

        val othersOnPage = cfg.homeItems.filter { it.page == destPage && it.id != item.id }
        val overlapping = othersOnPage.filter { other ->
            cellsOverlap(
                clampedCol, clampedRow, item.colSpan, item.rowSpan,
                other.col, other.row, other.colSpan, other.rowSpan,
            )
        }

        // Dropping a 1x1 AppShortcut onto another AppShortcut creates a Folder; dropping onto a Folder adds it to that Folder
        if (overlapping.size == 1 && item is HomeItem.AppShortcut) {
            val target = overlapping.first()
            if (target is HomeItem.AppShortcut) {
                val targetLabel = appsByKey.value[target.appKey]?.category?.displayName ?: "Folder"
                val newFolder = HomeItem.FolderItem(
                    id = UUID.randomUUID().toString(),
                    page = target.page,
                    col = target.col,
                    row = target.row,
                    name = targetLabel,
                    appKeys = listOf(target.appKey, item.appKey).distinct(),
                )
                updateConfig { current ->
                    current.copy(
                        homeItems = current.homeItems
                            .filterNot { it.id == item.id || it.id == target.id } + newFolder
                    )
                }
                showMessage("Created folder \"$targetLabel\"")
                return
            } else if (target is HomeItem.FolderItem) {
                updateConfig { current ->
                    current.copy(
                        homeItems = current.homeItems
                            .filterNot { it.id == item.id }
                            .map { existing ->
                                if (existing is HomeItem.FolderItem && existing.id == target.id) {
                                    existing.copy(appKeys = (existing.appKeys + item.appKey).distinct())
                                } else existing
                            }
                    )
                }
                showMessage("Added to \"${target.name}\"")
                return
            }
        }

        // If dragging a 1x1 Folder onto another single 1x1 item, swap them cleanly (even across pages)
        if (overlapping.size == 1 && item.colSpan == 1 && item.rowSpan == 1) {
            val target = overlapping.first()
            if (target.colSpan == 1 && target.rowSpan == 1) {
                updateConfig { current ->
                    current.copy(
                        homeItems = current.homeItems.map { existing ->
                            when (existing.id) {
                                item.id -> existing.withPageAndPosition(destPage, clampedCol, clampedRow)
                                target.id -> existing.withPageAndPosition(item.page, item.col, item.row)
                                else -> existing
                            }
                        }
                    )
                }
                return
            }
        }

        // Move if target cells are free
        if (overlapping.isEmpty()) {
            updateConfig { current ->
                current.copy(
                    homeItems = current.homeItems.map { existing ->
                        if (existing.id == item.id) existing.withPageAndPosition(destPage, clampedCol, clampedRow) else existing
                    }
                )
            }
            return
        }

        // If dragging to another page and the exact cells overlap, snap to nearest free space on that page
        if (destPage != item.page) {
            val tempCfg = cfg.copy(homeItems = cfg.homeItems.filterNot { it.id == item.id })
            val fallbackSlot = findFreeArea(tempCfg, destPage, item.colSpan, item.rowSpan)
            if (fallbackSlot != null && fallbackSlot.first == destPage) {
                updateConfig { current ->
                    current.copy(
                        homeItems = current.homeItems.map { existing ->
                            if (existing.id == item.id) {
                                existing.withPageAndPosition(fallbackSlot.first, fallbackSlot.second, fallbackSlot.third)
                            } else existing
                        }
                    )
                }
            } else {
                showMessage("Not enough space on that page")
            }
        }
    }

    private fun HomeItem.withPageAndPosition(page: Int, col: Int, row: Int): HomeItem = when (this) {
        is HomeItem.AppShortcut -> copy(page = page, col = col, row = row)
        is HomeItem.FolderItem -> copy(page = page, col = col, row = row)
        is HomeItem.WidgetItem -> copy(page = page, col = col, row = row)
    }

    private fun HomeItem.withPosition(col: Int, row: Int): HomeItem = when (this) {
        is HomeItem.AppShortcut -> copy(col = col, row = row)
        is HomeItem.FolderItem -> copy(col = col, row = row)
        is HomeItem.WidgetItem -> copy(col = col, row = row)
    }

    private fun cellsOverlap(
        c1: Int, r1: Int, cs1: Int, rs1: Int,
        c2: Int, r2: Int, cs2: Int, rs2: Int,
    ): Boolean {
        return c1 < c2 + cs2 && c1 + cs1 > c2 && r1 < r2 + rs2 && r1 + rs1 > r2
    }

    fun moveHomeItemToPage(itemId: String, targetPage: Int) {
        val cfg = _config.value
        val item = cfg.homeItems.firstOrNull { it.id == itemId } ?: return
        val clampedPage = targetPage.coerceIn(0, (cfg.pageCount - 1).coerceAtLeast(0))
        val slot = findFreeArea(
            cfg.copy(homeItems = cfg.homeItems.filterNot { it.id == itemId }),
            clampedPage,
            item.colSpan,
            item.rowSpan,
        )
        if (slot == null) {
            showMessage("No room on Page ${clampedPage + 1}")
            return
        }
        val (page, col, row) = slot
        updateConfig { current ->
            current.copy(
                homeItems = current.homeItems.map { existing ->
                    if (existing.id != itemId) existing else when (existing) {
                        is HomeItem.AppShortcut -> existing.copy(page = page, col = col, row = row)
                        is HomeItem.FolderItem -> existing.copy(page = page, col = col, row = row)
                        is HomeItem.WidgetItem -> existing.copy(page = page, col = col, row = row)
                    }
                }
            )
        }
        showMessage("Moved to Page ${page + 1}")
    }

    fun setHomeItemSwipeUpAction(itemId: String, action: GestureAction) {
        updateConfig { current ->
            current.copy(
                homeItems = current.homeItems.map { item ->
                    if (item.id != itemId) item else when (item) {
                        is HomeItem.AppShortcut -> item.copy(swipeUpAction = action)
                        is HomeItem.FolderItem -> item.copy(swipeUpAction = action)
                        is HomeItem.WidgetItem -> item
                    }
                }
            )
        }
    }

    fun setDockItemSwipeUpAction(itemId: String, action: GestureAction) {
        updateConfig { current ->
            current.copy(
                dockItems = current.dockItems.map { item ->
                    if (item.id != itemId) item else when (item) {
                        is DockItem.DockApp -> item.copy(swipeUpAction = action)
                        is DockItem.DockFolder -> item.copy(swipeUpAction = action)
                    }
                }
            )
        }
    }

    fun toggleHiddenApp(appKey: String) {
        val isHidden = appKey in _config.value.hiddenAppKeys
        updateConfig { current ->
            val next = if (isHidden) current.hiddenAppKeys - appKey else current.hiddenAppKeys + appKey
            current.copy(hiddenAppKeys = next)
        }
        val label = appsByKey.value[appKey]?.label ?: "App"
        showMessage(if (isHidden) "Unhid $label" else "Hidden $label from drawer")
    }

    fun exportBackupJson(): String = configStore.exportBackupJson(_config.value)

    fun detectInstalledLaunchers(): List<com.clearhome.launcher.data.DetectedLauncher> {
        return com.clearhome.launcher.data.LauncherImporter.detectInstalledLaunchers(getApplication())
    }

    fun tryDirectImportFromLauncher(
        launcher: com.clearhome.launcher.data.DetectedLauncher,
        onResult: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val result = com.clearhome.launcher.data.LauncherImporter.tryDirectImport(
                context = getApplication(),
                launcher = launcher,
                installedApps = allApps.value,
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                result.onSuccess { layout ->
                    val summary = applyImportedLayout(layout)
                    showMessage(summary)
                    onResult(true, summary)
                }.onFailure { err ->
                    val msg = err.message ?: "Could not import directly from ${launcher.label}"
                    onResult(false, msg)
                }
            }
        }
    }

    fun importFromLauncherBackupUri(uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val result = com.clearhome.launcher.data.LauncherImporter.importFromBackupUri(
                context = getApplication(),
                uri = uri,
                installedApps = allApps.value,
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                result.onSuccess { layout ->
                    val summary = applyImportedLayout(layout)
                    showMessage(summary)
                }.onFailure { err ->
                    showMessage(err.message ?: "Could not import launcher backup file")
                }
            }
        }
    }

    private fun applyImportedLayout(layout: com.clearhome.launcher.data.ImportedLayout): String {
        val nextConfig = if (layout.fullConfig != null) {
            layout.fullConfig
        } else {
            val cur = _config.value
            // Preserve existing widgets on home screen if any, replace apps & folders with imported layout
            cur.copy(
                homeColumns = layout.suggestedColumns.coerceIn(4, 6),
                homeRows = layout.suggestedRows.coerceIn(4, 7),
                pageCount = layout.pageCount.coerceIn(2, 7),
                dockColumns = layout.suggestedDockColumns.coerceIn(4, 6),
                homeItems = layout.homeItems,
                dockItems = if (layout.dockItems.isNotEmpty()) layout.dockItems else cur.dockItems,
                isInitialized = true,
            )
        }
        _config.value = nextConfig
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { configStore.save(nextConfig) }
        val parts = buildList {
            if (layout.importedAppsCount > 0) add("${layout.importedAppsCount} apps")
            if (layout.importedFoldersCount > 0) add("${layout.importedFoldersCount} folders")
            if (layout.importedDockCount > 0) add("${layout.importedDockCount} dock items")
        }
        val detail = if (parts.isEmpty()) "layout" else parts.joinToString(", ")
        return "Imported $detail from ${layout.sourceLabel}"
    }

    fun importBackupJson(rawJson: String): Boolean {
        val result = configStore.importBackupJson(rawJson)
        return result.fold(
            onSuccess = { restored ->
                val sanitized = deduplicateItemIds(restored)
                _config.value = sanitized
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { configStore.save(sanitized) }
                showMessage("Backup restored successfully")
                true
            },
            onFailure = {
                showMessage("Invalid backup file")
                false
            },
        )
    }

    private fun deduplicateItemIds(cfg: LauncherConfig): LauncherConfig {
        val seenIds = mutableSetOf<String>()
        val safeHome = cfg.homeItems.map { item ->
            if (seenIds.add(item.id)) item else {
                val freshId = UUID.randomUUID().toString()
                seenIds.add(freshId)
                when (item) {
                    is HomeItem.AppShortcut -> item.copy(id = freshId)
                    is HomeItem.FolderItem -> item.copy(id = freshId)
                    is HomeItem.WidgetItem -> item.copy(id = freshId)
                }
            }
        }
        val safeDock = cfg.dockItems.map { item ->
            if (seenIds.add(item.id)) item else {
                val freshId = UUID.randomUUID().toString()
                seenIds.add(freshId)
                when (item) {
                    is DockItem.DockApp -> item.copy(id = freshId)
                    is DockItem.DockFolder -> item.copy(id = freshId)
                }
            }
        }
        return cfg.copy(homeItems = safeHome, dockItems = safeDock)
    }

    fun resetToDefaults() {
        val fresh = LauncherConfig()
        _config.value = fresh
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { configStore.save(fresh) }
        val apps = allApps.value
        if (apps.isNotEmpty()) {
            seedInitialLayout(apps)
        }
        showMessage("Reset Horizon Phone Launcher to default layout")
    }

    fun badgeCountForApp(entry: AppEntry): Int {
        return badgeCounts.value[entry.badgeKey] ?: 0
    }

    fun badgeCountForFolder(appKeys: List<String>): Int {
        val map = appsByKey.value
        val counts = badgeCounts.value
        return appKeys.sumOf { key ->
            val app = map[key] ?: return@sumOf 0
            counts[app.badgeKey] ?: 0
        }
    }

    private fun findFirstFreeCell(cfg: LauncherConfig, preferredPage: Int): Triple<Int, Int, Int>? {
        return findFreeArea(cfg, preferredPage, 1, 1)
    }

    private fun findFreeArea(
        cfg: LauncherConfig,
        preferredPage: Int,
        colSpan: Int,
        rowSpan: Int,
    ): Triple<Int, Int, Int>? {
        val pageOrder = listOf(preferredPage.coerceIn(0, (cfg.pageCount - 1).coerceAtLeast(0))) +
            (0 until cfg.pageCount).filter { it != preferredPage }

        for (page in pageOrder) {
            val occupied = Array(cfg.homeRows) { BooleanArray(cfg.homeColumns) }
            cfg.homeItems.filter { it.page == page }.forEach { item ->
                for (r in item.row until (item.row + item.rowSpan).coerceAtMost(cfg.homeRows)) {
                    for (c in item.col until (item.col + item.colSpan).coerceAtMost(cfg.homeColumns)) {
                        if (r >= 0 && c >= 0) occupied[r][c] = true
                    }
                }
            }
            for (r in 0..(cfg.homeRows - rowSpan)) {
                for (c in 0..(cfg.homeColumns - colSpan)) {
                    var fits = true
                    for (dr in 0 until rowSpan) {
                        for (dc in 0 until colSpan) {
                            if (occupied[r + dr][c + dc]) {
                                fits = false
                                break
                            }
                        }
                        if (!fits) break
                    }
                    if (fits) return Triple(page, c, r)
                }
            }
        }
        return null
    }
}
