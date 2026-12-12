package com.clearhome.launcher.data

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.asImageBitmap
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import com.clearhome.launcher.model.AppCategory
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.IconOverride
import com.clearhome.launcher.model.WorkProfileState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads launchable apps across Personal and Android Work Profiles using LauncherApps + UserManager,
 * watches for package changes & work profile quiet-mode broadcasts, and controls Work Profile pause/resume.
 */
class AppRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val myUserHandle: UserHandle = Process.myUserHandle()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _workProfileState = MutableStateFlow(WorkProfileState())
    val workProfileState: StateFlow<WorkProfileState> = _workProfileState.asStateFlow()

    private val _newlyInstalledApps = MutableSharedFlow<AppEntry>(extraBufferCapacity = 16)
    val newlyInstalledApps: SharedFlow<AppEntry> = _newlyInstalledApps.asSharedFlow()

    val iconPackManager = IconPackManager(context)

    private val _installedIconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    val installedIconPacks: StateFlow<List<InstalledIconPack>> = _installedIconPacks.asStateFlow()

    @Volatile private var globalIconPack: String? = null
    @Volatile private var maskUnthemed: Boolean = true
    @Volatile private var customIcons: Map<String, IconOverride> = emptyMap()

    fun setIconPackSettings(
        packPackage: String?,
        maskUnthemedIcons: Boolean,
        overrides: Map<String, IconOverride>,
    ) {
        val changed = globalIconPack != packPackage ||
            maskUnthemed != maskUnthemedIcons ||
            customIcons != overrides
        globalIconPack = packPackage
        maskUnthemed = maskUnthemedIcons
        customIcons = overrides
        if (changed) {
            refreshJob?.cancel()
            iconCache.evictAll()
            refresh()
        }
    }

    fun refreshIconPacks() {
        scope.launch(Dispatchers.IO) {
            _installedIconPacks.value = iconPackManager.discoverIconPacks()
        }
    }

    private var registered = false

    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            iconPackManager.clearLoadedCache()
            refreshIconPacks()
            refresh()
        }
        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            iconPackManager.clearLoadedCache()
            refreshIconPacks()
            refresh()
            if (packageName != null && user != null && packageName != context.packageName) {
                emitNewlyInstalled(packageName, user)
            }
        }
        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            iconPackManager.clearLoadedCache()
            refreshIconPacks()
            refresh()
        }
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshIconPacks()
            refresh()
        }
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshIconPacks()
            refresh()
        }
    }

    private fun emitNewlyInstalled(packageName: String, user: UserHandle) {
        scope.launch(Dispatchers.IO) {
            val serial = userManager.getSerialNumberForUser(user)
            val isWork = user != myUserHandle
            val density = android.util.DisplayMetrics.DENSITY_XHIGH.coerceAtMost(context.resources.displayMetrics.densityDpi)
            val activities = runCatching { launcherApps.getActivityList(packageName, user) }
                .getOrDefault(emptyList())
            for (info in activities) {
                val component = info.componentName
                val entryKey = "${component.packageName}|${component.className}|$serial"
                val entry = AppEntry(
                    key = entryKey,
                    packageName = component.packageName,
                    className = component.className,
                    label = info.label?.toString().orEmpty().ifBlank { component.packageName },
                    userHandle = user,
                    userSerial = serial,
                    isWorkProfile = isWork,
                    icon = runCatching { info.getBadgedIcon(density) }.getOrNull()?.toCachedBitmap(entryKey, forceRefresh = true),
                )
                _newlyInstalledApps.tryEmit(entry)
            }
        }
    }

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun start() {
        if (!registered) {
            registered = true
            launcherApps.registerCallback(launcherAppsCallback)
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
                addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(profileReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(profileReceiver, filter)
            }
        }
        refreshIconPacks()
        refresh()
    }

    fun stop() {
        if (registered) {
            registered = false
            runCatching { launcherApps.unregisterCallback(launcherAppsCallback) }
            runCatching { context.unregisterReceiver(profileReceiver) }
        }
    }

    private var refreshJob: kotlinx.coroutines.Job? = null
    private val iconCache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(256)

    private fun Drawable.toCachedBitmap(cacheKey: String, forceRefresh: Boolean = false): androidx.compose.ui.graphics.ImageBitmap? {
        if (!forceRefresh) {
            iconCache.get(cacheKey)?.let { return it }
        }
        return runCatching {
            val sizePx = 128
            val width = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
            val height = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
            val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            val img = bitmap.asImageBitmap()
            iconCache.put(cacheKey, img)
            img
        }.getOrNull()
    }

    fun refreshWorkProfileStateOnly() {
        scope.launch(Dispatchers.IO) {
            val profiles = userManager.userProfiles
            val workHandle = profiles.firstOrNull { it != myUserHandle }
            val isPaused = workHandle?.let { userManager.isQuietModeEnabled(it) } ?: false
            val workSerial = workHandle?.let { userManager.getSerialNumberForUser(it) }
            val next = WorkProfileState(
                hasWorkProfile = workHandle != null,
                isWorkProfilePaused = isPaused,
                workUserHandle = workHandle,
                workUserSerial = workSerial,
            )
            if (_workProfileState.value != next) {
                _workProfileState.value = next
            }
        }
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch(Dispatchers.IO) {
            val profiles = userManager.userProfiles
            val workHandle = profiles.firstOrNull { it != myUserHandle }
            val isPaused = workHandle?.let { userManager.isQuietModeEnabled(it) } ?: false
            val workSerial = workHandle?.let { userManager.getSerialNumberForUser(it) }

            _workProfileState.value = WorkProfileState(
                hasWorkProfile = workHandle != null,
                isWorkProfilePaused = isPaused,
                workUserHandle = workHandle,
                workUserSerial = workSerial,
            )

            val density = android.util.DisplayMetrics.DENSITY_XHIGH.coerceAtMost(context.resources.displayMetrics.densityDpi)
            val activePack = globalIconPack
            val activeMask = maskUnthemed
            val activeOverrides = customIcons
            val loaded = mutableListOf<AppEntry>()

            for (profile in profiles) {
                val isWork = profile != myUserHandle
                val serial = userManager.getSerialNumberForUser(profile)
                val activities = runCatching { launcherApps.getActivityList(null, profile) }
                    .getOrDefault(emptyList())

                for (info in activities) {
                    val component = info.componentName
                    // Hide ClearHome itself from the drawer so users don't accidentally nest it.
                    if (component.packageName == context.packageName) continue
                    val key = "${component.packageName}|${component.className}|$serial"
                    val appOverride = activeOverrides[key]
                    val iconCacheKey = "$key|${activePack.orEmpty()}|$activeMask|${appOverride?.packPackage.orEmpty()}|${appOverride?.drawableName.orEmpty()}"
                    val cachedIcon = iconCache.get(iconCacheKey)
                    val badgedIcon = cachedIcon ?: run {
                        val rawDrawable = runCatching { info.getBadgedIcon(density) }.getOrNull()
                        val themed = iconPackManager.resolveAppIcon(
                            component = component,
                            fallbackDrawable = rawDrawable,
                            globalPackPackage = activePack,
                            maskUnthemed = activeMask,
                            customOverride = appOverride,
                        )
                        if (themed != null) {
                            iconCache.put(iconCacheKey, themed)
                            themed
                        } else {
                            rawDrawable?.toCachedBitmap(iconCacheKey)
                        }
                    }
                    val label = info.label?.toString().orEmpty().ifBlank { component.packageName }
                    val category = classifyApp(info.applicationInfo, component.packageName, label)
                    loaded.add(
                        AppEntry(
                            key = key,
                            packageName = component.packageName,
                            className = component.className,
                            label = label,
                            userHandle = profile,
                            userSerial = serial,
                            isWorkProfile = isWork,
                            icon = badgedIcon,
                            category = category,
                        )
                    )
                }
            }

            // Inject a built-in "Horizon Settings" entry so users can always reach customization from the app list or pin it to Home/Dock
            val horizonIcon = runCatching { context.packageManager.getApplicationIcon(context.packageName) }
                .getOrNull()?.toCachedBitmap(HORIZON_SETTINGS_KEY)
            loaded.add(
                AppEntry(
                    key = HORIZON_SETTINGS_KEY,
                    packageName = context.packageName,
                    className = "HORIZON_SETTINGS",
                    label = "Horizon Settings",
                    userHandle = myUserHandle,
                    userSerial = userManager.getSerialNumberForUser(myUserHandle),
                    isWorkProfile = false,
                    icon = horizonIcon,
                    category = AppCategory.UTILITIES,
                )
            )

            loaded.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            if (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) {
                _apps.value = loaded
            }
        }
    }

    fun launchApp(entry: AppEntry): Boolean {
        return runCatching {
            val component = ComponentName(entry.packageName, entry.className)
            launcherApps.startMainActivity(component, entry.userHandle, null, null)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(entry: AppEntry) {
        runCatching {
            val component = ComponentName(entry.packageName, entry.className)
            launcherApps.startAppDetailsActivity(component, entry.userHandle, null, null)
        }
    }

    fun requestUninstall(entry: AppEntry) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${entry.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(Intent.EXTRA_USER, entry.userHandle)
            }
            context.startActivity(intent)
        }
    }

    fun isDefaultLauncher(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(homeIntent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun openDefaultHomeSettings() {
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                runCatching {
                    context.startActivity(intent)
                    return
                }
            }
        }
    }

    /**
     * Uses Android's built-in Work Profile quiet mode API to pause or resume work apps.
     * Note: Android only allows the active default Home launcher to call requestQuietModeEnabled.
     */
    fun setWorkProfilePaused(paused: Boolean): Result<Boolean> {
        val workHandle = _workProfileState.value.workUserHandle
            ?: return Result.failure(IllegalStateException("No Work Profile configured on this device."))
        return runCatching {
            val changed = userManager.requestQuietModeEnabled(paused, workHandle)
            refresh()
            changed
        }
    }

    fun openSystemWorkProfileSettings() {
        val candidates = listOf(
            Intent(Settings.ACTION_SYNC_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return
            }
        }
    }

    fun getAppShortcuts(entry: AppEntry): List<ShortcutInfo> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(entry.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, entry.userHandle).orEmpty().take(4)
        }.getOrDefault(emptyList())
    }

    fun getShortcutIcon(shortcut: ShortcutInfo): Drawable? {
        return runCatching {
            launcherApps.getShortcutIconDrawable(shortcut, context.resources.displayMetrics.densityDpi)
        }.getOrNull()
    }

    fun launchShortcut(shortcut: ShortcutInfo): Boolean {
        return runCatching {
            launcherApps.startShortcut(shortcut, null, null)
            true
        }.getOrDefault(false)
    }

    fun openDigitalWellbeing() {
        val candidates = listOf(
            // Samsung Digital Wellbeing
            context.packageManager.getLaunchIntentForPackage("com.samsung.android.forest"),
            // Google Digital Wellbeing
            context.packageManager.getLaunchIntentForPackage("com.google.android.apps.wellbeing"),
            Intent("com.android.settings.action.DIGITAL_WELLBEING"),
            Intent(Settings.ACTION_SETTINGS),
        ).filterNotNull()

        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                runCatching {
                    context.startActivity(intent)
                    return
                }
            }
        }
    }

    private fun classifyApp(appInfo: ApplicationInfo?, pkg: String, label: String): AppCategory {
        val lower = "$pkg $label".lowercase()
        when (appInfo?.category) {
            ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
            ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_MAPS -> return AppCategory.MAPS
            ApplicationInfo.CATEGORY_NEWS -> return AppCategory.NEWS
        }
        return when {
            listOf("whatsapp", "telegram", "signal", "discord", "messenger", "messages", "dialer", "phone", "contacts", "mail", "gmail", "outlook", "slack", "teams", "instagram", "facebook", "reddit", "tiktok", "snapchat", "twitter", "threads").any { it in lower } ->
                AppCategory.COMMUNICATION
            listOf("youtube", "spotify", "music", "camera", "gallery", "photos", "netflix", "disney", "plex", "twitch", "podcast", "vlc", "player", "radio").any { it in lower } ->
                AppCategory.MEDIA
            listOf("game", "xbox", "steam", "playstation", "roblox", "minecraft").any { it in lower } ->
                AppCategory.GAMES
            listOf("maps", "waze", "uber", "lyft", "transit", "navigation", "travel", "flight", "train").any { it in lower } ->
                AppCategory.MAPS
            listOf("calendar", "docs", "sheets", "drive", "notes", "keep", "notion", "office", "word", "excel", "clock", "files", "chrome", "browser", "firefox", "brave", "calculator").any { it in lower } ->
                AppCategory.PRODUCTIVITY
            listOf("news", "bbc", "guardian", "kindle", "audible", "book", "weather").any { it in lower } ->
                AppCategory.NEWS
            else -> AppCategory.UTILITIES
        }
    }

    companion object {
        const val HORIZON_SETTINGS_KEY = "com.clearhome.launcher|HORIZON_SETTINGS|0"
    }
}
