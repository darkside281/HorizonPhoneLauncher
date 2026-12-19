package com.clearhome.launcher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import com.clearhome.launcher.service.ClearHomeAccessibilityService
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.clearhome.launcher.model.StatusBarIconMode
import com.clearhome.launcher.model.ThemeMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.clearhome.launcher.ui.WallpaperPickerDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.clearhome.launcher.data.AuthHelper
import com.clearhome.launcher.model.HomeLayoutMode
import com.clearhome.launcher.ui.AppDrawerSheet
import com.clearhome.launcher.ui.HomeScreen
import com.clearhome.launcher.ui.LauncherViewModel
import com.clearhome.launcher.ui.MinimalHomeScreen
import com.clearhome.launcher.ui.SettingsScreen
import com.clearhome.launcher.ui.theme.ClearHomeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetSpan: Pair<Int, Int>? = null
    private var pendingRestoreWidgetItemId: String? = null

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId,
        ) ?: pendingWidgetId

        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configureOrAddWidget(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId,
        ) ?: pendingWidgetId

        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configureOrAddWidget(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId,
        ) ?: pendingWidgetId

        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            finalizeAddWidget(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(viewModel.exportBackupJson().toByteArray(Charsets.UTF_8))
            }
            viewModel.showMessage("Backup saved")
        }.onFailure {
            viewModel.showMessage("Failed to save backup")
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val content = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content != null) {
                viewModel.importBackupJson(content)
            }
        }.onFailure {
            viewModel.showMessage("Failed to read backup file")
        }
    }

    private val importOtherLauncherBackup = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        viewModel.importFromLauncherBackupUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        appWidgetHost = AppWidgetHost(applicationContext, APPWIDGET_HOST_ID)
        // Start listening BEFORE Compose creates any AppWidgetHostView so widgets restore cleanly after app restarts/updates
        runCatching { appWidgetHost.startListening() }

        setContent {
            val launcherConfig by viewModel.config.collectAsState()
            val isSysDark = isSystemInDarkTheme()
            LaunchedEffect(launcherConfig.statusBarIconMode, launcherConfig.themeMode, isSysDark) {
                val useDarkIcons = when (launcherConfig.statusBarIconMode) {
                    StatusBarIconMode.DARK -> true
                    StatusBarIconMode.LIGHT -> false
                    StatusBarIconMode.AUTO -> when (launcherConfig.themeMode) {
                        ThemeMode.LIGHT -> true
                        ThemeMode.DARK, ThemeMode.OLED_BLACK -> false
                        ThemeMode.SYSTEM -> !isSysDark
                    }
                }
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = useDarkIcons
                controller.isAppearanceLightNavigationBars = useDarkIcons
            }
            val isSettingsOpenForBars by viewModel.isSettingsOpen.collectAsState()
            val shouldHideStatusBar = when {
                launcherConfig.kidsModeEnabled -> launcherConfig.kidsModeHideStatusBar
                launcherConfig.homeLayoutMode == com.clearhome.launcher.model.HomeLayoutMode.MINIMAL_LIST -> launcherConfig.minimalHideStatusBar
                else -> launcherConfig.hideStatusBar
            }
            LaunchedEffect(shouldHideStatusBar, isSettingsOpenForBars) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (shouldHideStatusBar && !isSettingsOpenForBars) {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }
            LaunchedEffect(launcherConfig.lockHomeRotation) {
                requestedOrientation = if (launcherConfig.lockHomeRotation) {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_USER
                }
            }
            // Optional local-only Face-Down Auto-Lock sensor listener (active ONLY while Home is resumed & screen is on)
            DisposableEffect(launcherConfig.faceDownAutoLock) {
                if (!launcherConfig.faceDownAutoLock) {
                    onDispose { }
                } else {
                    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                    val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                    var wasFaceUp = false
                    var faceDownSinceMs = 0L
                    var registered = false
                    val listener = object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent?) {
                            val z = event?.values?.getOrNull(2) ?: return
                            if (z > 5.5f) {
                                wasFaceUp = true
                                faceDownSinceMs = 0L
                            } else if (wasFaceUp && z < -8.0f) {
                                val now = SystemClock.uptimeMillis()
                                if (faceDownSinceMs == 0L) {
                                    faceDownSinceMs = now
                                } else if (now - faceDownSinceMs >= 550L) {
                                    wasFaceUp = false
                                    faceDownSinceMs = 0L
                                    ClearHomeAccessibilityService.lockScreen()
                                }
                            } else {
                                faceDownSinceMs = 0L
                            }
                        }

                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                    }
                    fun startSensor() {
                        if (!registered && sensorManager != null && accel != null) {
                            wasFaceUp = false
                            faceDownSinceMs = 0L
                            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_NORMAL)
                            registered = true
                        }
                    }
                    fun stopSensor() {
                        if (registered) {
                            sensorManager?.unregisterListener(listener)
                            registered = false
                        }
                    }
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        startSensor()
                    }
                    val lifecycleObserver = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> startSensor()
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> stopSensor()
                            else -> Unit
                        }
                    }
                    lifecycle.addObserver(lifecycleObserver)
                    onDispose {
                        lifecycle.removeObserver(lifecycleObserver)
                        stopSensor()
                    }
                }
            }
            ClearHomeTheme(themeMode = launcherConfig.themeMode) {
                val isDrawerOpen by viewModel.isDrawerOpen.collectAsState()
                val drawerDragState by viewModel.drawerDragState.collectAsState()
                val drawerAutoFocus by viewModel.drawerAutoFocusSearch.collectAsState()
                val isSettingsOpen by viewModel.isSettingsOpen.collectAsState()
                val isWallpaperPickerOpen by viewModel.isWallpaperPickerOpen.collectAsState()
                val pendingAuth by viewModel.pendingAuthRequest.collectAsState()
                var showPinDialogFor by remember { mutableStateOf<com.clearhome.launcher.ui.AuthRequest?>(null) }

                LaunchedEffect(pendingAuth) {
                    val req = pendingAuth ?: run {
                        showPinDialogFor = null
                        return@LaunchedEffect
                    }
                    val method = if (req.isKidsModeAuth) launcherConfig.kidsModeAuthMethod else launcherConfig.appLockAuthMethod
                    val pinHash = if (req.isKidsModeAuth) launcherConfig.kidsModePinHash else launcherConfig.appLockPinHash
                    val hasPin = !pinHash.isNullOrBlank()

                    when (method) {
                        com.clearhome.launcher.model.AuthUnlockMethod.PIN_ONLY -> {
                            if (hasPin) {
                                showPinDialogFor = req
                            } else {
                                // Fallback to device credential if user selected PIN Only without setting a Horizon PIN yet
                                AuthHelper.authenticateBiometric(
                                    activity = this@MainActivity,
                                    title = req.title,
                                    subtitle = req.subtitle,
                                    hasPinFallback = false,
                                    allowDeviceCredential = true,
                                    onSuccess = { viewModel.completeAuthRequest(req) },
                                    onUsePinFallback = { viewModel.clearAuthRequest() },
                                    onCancelOrError = { err ->
                                        if (err != null) viewModel.showMessage(err)
                                        viewModel.clearAuthRequest()
                                    },
                                )
                            }
                        }

                        com.clearhome.launcher.model.AuthUnlockMethod.BIOMETRIC_ONLY -> {
                            showPinDialogFor = null
                            AuthHelper.authenticateBiometric(
                                activity = this@MainActivity,
                                title = req.title,
                                subtitle = req.subtitle,
                                hasPinFallback = false,
                                allowDeviceCredential = false,
                                onSuccess = { viewModel.completeAuthRequest(req) },
                                onUsePinFallback = { viewModel.clearAuthRequest() },
                                onCancelOrError = { err ->
                                    if (err != null) viewModel.showMessage(err)
                                    viewModel.clearAuthRequest()
                                },
                            )
                        }

                        com.clearhome.launcher.model.AuthUnlockMethod.ALL -> {
                            if (AuthHelper.canUseBiometricOrCredential(this@MainActivity)) {
                                showPinDialogFor = null
                                AuthHelper.authenticateBiometric(
                                    activity = this@MainActivity,
                                    title = req.title,
                                    subtitle = req.subtitle,
                                    hasPinFallback = hasPin,
                                    allowDeviceCredential = !hasPin,
                                    onSuccess = { viewModel.completeAuthRequest(req) },
                                    onUsePinFallback = { showPinDialogFor = req },
                                    onCancelOrError = { err ->
                                        if (err != null) viewModel.showMessage(err)
                                        viewModel.clearAuthRequest()
                                    },
                                )
                            } else if (hasPin) {
                                showPinDialogFor = req
                            } else {
                                viewModel.clearAuthRequest()
                            }
                        }
                    }
                }
                val openFolderId by viewModel.openFolderId.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.snackbarMessages.collect { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                // Smooth back navigation: Settings -> Drawer -> Folder -> stay on Home
                BackHandler(enabled = !launcherConfig.kidsModeEnabled && (isSettingsOpen || isDrawerOpen || openFolderId != null)) {
                    when {
                        isSettingsOpen -> viewModel.closeSettings()
                        isDrawerOpen -> viewModel.closeDrawer()
                        openFolderId != null -> viewModel.openFolder(null)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (launcherConfig.kidsModeEnabled) {
                        com.clearhome.launcher.ui.KidsModeHomeScreen(viewModel = viewModel)
                    } else if (launcherConfig.homeLayoutMode == HomeLayoutMode.MINIMAL_LIST) {
                        MinimalHomeScreen(viewModel = viewModel)
                    } else {
                        HomeScreen(
                            viewModel = viewModel,
                            appWidgetHost = appWidgetHost,
                            appWidgetManager = appWidgetManager,
                            onSelectWidgetProvider = { info, cols, rows -> bindSelectedWidget(info, cols, rows) },
                            onRestoreWidgetItem = { item -> restoreWidgetItem(item) },
                            onOpenWallpaperPicker = { viewModel.openWallpaperPicker() },
                            onDeleteWidgetId = { id -> appWidgetHost.deleteAppWidgetId(id) },
                        )
                    }

                    AnimatedVisibility(
                        visible = (isDrawerOpen || drawerDragState != null) && !launcherConfig.kidsModeEnabled,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    ) {
                        AppDrawerSheet(
                            viewModel = viewModel,
                            autoFocusSearch = drawerAutoFocus,
                            onClose = { viewModel.closeDrawer() },
                            modifier = Modifier.graphicsLayer {
                                alpha = if (drawerDragState != null) 0f else 1f
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = isSettingsOpen && !launcherConfig.kidsModeEnabled,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onClose = { viewModel.closeSettings() },
                            onOpenDefaultHomeSettings = { openSystemSettings(Settings.ACTION_HOME_SETTINGS) },
                            onOpenNotificationAccessSettings = { openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                            onOpenAccessibilitySettings = { openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                            onExportBackup = { exportBackupLauncher.launch("horizon-phone-backup.json") },
                            onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                            onImportOtherLauncherBackup = { importOtherLauncherBackup.launch(arrayOf("*/*")) },
                            onOpenWallpaperPicker = { viewModel.openWallpaperPicker() },
                        )
                    }

                    if (isWallpaperPickerOpen && !launcherConfig.kidsModeEnabled) {
                        WallpaperPickerDialog(
                            isInfiniteWallpaper = launcherConfig.infiniteScrolling,
                            onOpenSystemWallpaperPicker = { openWallpaperPicker() },
                            onWallpaperApplied = { msg -> viewModel.showMessage(msg) },
                            onDismiss = { viewModel.closeWallpaperPicker() },
                        )
                    }

                    showPinDialogFor?.let { req ->
                        val pinHash = if (req.isKidsModeAuth) launcherConfig.kidsModePinHash else launcherConfig.appLockPinHash
                        val method = if (req.isKidsModeAuth) launcherConfig.kidsModeAuthMethod else launcherConfig.appLockAuthMethod
                        if (!pinHash.isNullOrBlank()) {
                            com.clearhome.launcher.ui.PinVerifyDialog(
                                title = req.title,
                                subtitle = req.subtitle,
                                storedPinHash = pinHash,
                                canRetryBiometric = method == com.clearhome.launcher.model.AuthUnlockMethod.ALL &&
                                    AuthHelper.canUseBiometricOrCredential(this@MainActivity),
                                onRetryBiometric = {
                                    showPinDialogFor = null
                                    AuthHelper.authenticateBiometric(
                                        activity = this@MainActivity,
                                        title = req.title,
                                        subtitle = req.subtitle,
                                        hasPinFallback = true,
                                        onSuccess = { viewModel.completeAuthRequest(req) },
                                        onUsePinFallback = { showPinDialogFor = req },
                                        onCancelOrError = { err ->
                                            if (err != null) viewModel.showMessage(err)
                                            viewModel.clearAuthRequest()
                                        },
                                    )
                                },
                                onVerified = {
                                    showPinDialogFor = null
                                    viewModel.completeAuthRequest(req)
                                },
                                onDismiss = {
                                    showPinDialogFor = null
                                    viewModel.clearAuthRequest()
                                },
                            )
                        }
                    }

                    val pendingPausedWorkApp by viewModel.pendingPausedWorkApp.collectAsState()
                    pendingPausedWorkApp?.let { pausedApp ->
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { viewModel.dismissPausedWorkAppPrompt() },
                            title = { androidx.compose.material3.Text("Work apps are paused") },
                            text = {
                                androidx.compose.material3.Text(
                                    "Turn on your Work Profile to open ${pausedApp.label}?",
                                )
                            },
                            confirmButton = {
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = { viewModel.enableWorkProfileAndLaunch(pausedApp) },
                                ) {
                                    androidx.compose.material3.Text("Turn On & Open")
                                }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(
                                    onClick = { viewModel.dismissPausedWorkAppPrompt() },
                                ) {
                                    androidx.compose.material3.Text("Cancel")
                                }
                            },
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp),
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Re-sync AppWidgetHost on every return Home so Android flushes all latest RemoteViews
        // updates that occurred while the launcher was backgrounded or frozen.
        runCatching { appWidgetHost.startListening() }
        // AppRepository already receives live LauncherApps.Callback events; only refresh Work Profile quiet state here
        viewModel.appRepository.refreshWorkProfileStateOnly()
        viewModel.checkForUpdates(manual = false)
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        super.onStop()
    }

    override fun onDestroy() {
        runCatching { appWidgetHost.stopListening() }
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            viewModel.appRepository.iconPackManager.trimPreviewCache()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home button returns cleanly to Page 1 of the Home Screen
        if (Intent.ACTION_MAIN == intent.action) {
            viewModel.closeWallpaperPicker()
            viewModel.closeDrawer()
            viewModel.closeSettings()
            viewModel.openFolder(null)
            viewModel.returnToFirstPage()
        }
    }

    private fun launchWidgetPicker() {
        val widgetId = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = widgetId
        val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        runCatching { pickWidgetLauncher.launch(pickIntent) }.onFailure {
            appWidgetHost.deleteAppWidgetId(widgetId)
            viewModel.showMessage("Widget picker unavailable on this device")
        }
    }

    private fun bindSelectedWidget(info: AppWidgetProviderInfo, chosenCols: Int, chosenRows: Int) {
        pendingRestoreWidgetItemId = null
        val widgetId = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetSpan = chosenCols to chosenRows
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.profile, info.provider, null)
        }.getOrDefault(false)

        if (bound) {
            configureOrAddWidget(widgetId)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            }
            runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                appWidgetHost.deleteAppWidgetId(widgetId)
                pendingWidgetSpan = null
                viewModel.showMessage("Could not bind widget")
            }
        }
    }

    private fun restoreWidgetItem(item: com.clearhome.launcher.model.HomeItem.WidgetItem) {
        val targetComponent = item.providerComponent
        if (targetComponent.isBlank()) {
            viewModel.removeHomeItem(item.id)
            viewModel.showMessage("Removed unavailable widget")
            return
        }
        val userManager = getSystemService(Context.USER_SERVICE) as android.os.UserManager
        val matchedInfo = userManager.userProfiles.asSequence().flatMap { profile ->
            runCatching { appWidgetManager.getInstalledProvidersForProfile(profile) }
                .getOrDefault(emptyList())
                .asSequence()
        }.firstOrNull { info ->
            info.provider?.flattenToShortString() == targetComponent ||
                info.provider?.flattenToString() == targetComponent
        }

        if (matchedInfo == null) {
            viewModel.removeHomeItem(item.id)
            viewModel.showMessage("Widget app is no longer installed — removed placeholder")
            return
        }

        val widgetId = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetSpan = item.colSpan to item.rowSpan
        pendingRestoreWidgetItemId = item.id

        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, matchedInfo.profile, matchedInfo.provider, null)
        }.getOrDefault(false)

        if (bound) {
            configureOrAddWidget(widgetId)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, matchedInfo.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, matchedInfo.profile)
            }
            runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                appWidgetHost.deleteAppWidgetId(widgetId)
                pendingWidgetSpan = null
                pendingRestoreWidgetItemId = null
                viewModel.showMessage("Could not restore widget")
            }
        }
    }

    private fun configureOrAddWidget(widgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(widgetId)
        if (info == null) {
            appWidgetHost.deleteAppWidgetId(widgetId)
            return
        }
        if (info.configure != null) {
            pendingWidgetId = widgetId
            val configIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            runCatching { configureWidgetLauncher.launch(configIntent) }.onFailure {
                finalizeAddWidget(widgetId)
            }
        } else {
            finalizeAddWidget(widgetId)
        }
    }

    private fun finalizeAddWidget(widgetId: Int) {
        val restoreItemId = pendingRestoreWidgetItemId
        pendingRestoreWidgetItemId = null
        if (restoreItemId != null) {
            pendingWidgetSpan = null
            viewModel.updateWidgetId(restoreItemId, widgetId)
            return
        }
        val info = appWidgetManager.getAppWidgetInfo(widgetId) ?: return
        val maxCols = viewModel.config.value.homeColumns
        val maxRows = viewModel.config.value.homeRows
        val densityScale = resources.displayMetrics.density.coerceAtLeast(1f)
        val minWidthDp = (info.minWidth / densityScale).toInt()
        val minHeightDp = (info.minHeight / densityScale).toInt()
        val chosen = pendingWidgetSpan
        pendingWidgetSpan = null
        val cols = chosen?.first?.coerceIn(1, maxCols) ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
            info.targetCellWidth.coerceIn(1, maxCols)
        } else {
            ((minWidthDp + 30) / 70).coerceIn(1, maxCols)
        }
        val rows = chosen?.second?.coerceIn(1, maxRows) ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
            info.targetCellHeight.coerceIn(1, maxRows)
        } else {
            ((minHeightDp + 30) / 70).coerceIn(1, maxRows.coerceAtMost(3))
        }
        viewModel.addWidgetToHome(
            appWidgetId = widgetId,
            providerComponent = info.provider?.flattenToShortString().orEmpty(),
            colSpan = cols,
            rowSpan = rows,
        )
    }

    private fun openWallpaperPicker() {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER)
        runCatching { startActivity(Intent.createChooser(intent, "Choose Wallpaper")) }
            .onFailure { viewModel.showMessage("No wallpaper picker found") }
    }

    private fun openSystemSettings(action: String) {
        runCatching {
            startActivity(Intent(action))
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
    }
}
