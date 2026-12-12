package com.clearhome.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.model.DrawerScrollDirection
import com.clearhome.launcher.model.DrawerViewMode
import com.clearhome.launcher.model.GestureAction
import com.clearhome.launcher.model.HomeLayoutMode
import com.clearhome.launcher.model.IconShapeStyle
import com.clearhome.launcher.model.IconSizeOption
import com.clearhome.launcher.model.PaddingOption
import com.clearhome.launcher.model.PageIndicatorStyle
import com.clearhome.launcher.model.SearchBarPlacement
import com.clearhome.launcher.model.StatusBarIconMode
import com.clearhome.launcher.model.SurfaceTintOption
import com.clearhome.launcher.model.ThemeMode
import com.clearhome.launcher.model.WidgetCornerStyle
import com.clearhome.launcher.service.ClearHomeAccessibilityService
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import com.clearhome.launcher.service.ClearHomeNotificationListener
import com.clearhome.launcher.ui.components.toComposeShape
import kotlin.math.roundToInt

private enum class SettingsPage(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: String,
) {
    WORKSPACE(
        title = "Workspace & Dock",
        subtitle = "Grid layout, padding, scrolling, rotation, labels & dock",
        icon = Icons.Default.DashboardCustomize,
        keywords = "home grid columns rows pages padding width height dock infinite wallpaper rotation portrait landscape labels new apps",
    ),
    MINIMAL_HOME(
        title = "Minimal List Home",
        subtitle = "Favorites order, clock & date, scrubber side, alignment & text-only mode",
        icon = Icons.Default.Home,
        keywords = "minimal list favorites clock date 12h 24h scrubber left right alignment bottom text size spacing scrim",
    ),
    DRAWER(
        title = "App Drawer",
        subtitle = "View style, categories, scaling, scroll direction & hidden apps",
        icon = Icons.Default.Apps,
        keywords = "drawer apps columns labels icon scale size vertical horizontal categories minimal text list scroll search bar quick launch hidden",
    ),
    FOCUS(
        title = "Focus & Wellbeing",
        subtitle = "Focus Mode, distracting apps, minimal mode & Digital Wellbeing",
        icon = Icons.Default.DoNotDisturbOn,
        keywords = "focus mode digital wellbeing limits minimal distraction badges pause",
    ),
    APP_LOCK(
        title = "App Lock",
        subtitle = "Lock sensitive apps with Fingerprint, Face, or a 4-digit PIN",
        icon = Icons.Default.Lock,
        keywords = "app lock biometric fingerprint face pin password security privacy banking",
    ),
    KIDS_MODE(
        title = "Kids Mode",
        subtitle = "Restrict phone to chosen apps with parent biometric / PIN exit",
        icon = Icons.Default.ChildCare,
        keywords = "kids mode child family allowed apps parent pin lock restrict",
    ),
    PROFILES(
        title = "Work & Personal",
        subtitle = "Android Work Profile pause toggle & profile separation",
        icon = Icons.Default.Work,
        keywords = "work personal profile quiet mode pause resume accounts",
    ),
    GESTURES(
        title = "Gestures & Actions",
        subtitle = "Swipe up/down, double-tap lock, and icon swipes",
        icon = Icons.Default.TouchApp,
        keywords = "gestures swipe up down double tap lock notifications accessibility",
    ),
    BADGES(
        title = "Notification Badges",
        subtitle = "Dots, numeric counts, and notification access",
        icon = Icons.Default.Notifications,
        keywords = "badges dots count notifications listener access",
    ),
    BACKUP(
        title = "Backup & Reset",
        subtitle = "Export or restore local JSON layout backups",
        icon = Icons.Default.Backup,
        keywords = "backup restore export import json reset defaults",
    ),
    ABOUT(
        title = "About & Updates",
        subtitle = "Version 1.0.14, GitHub auto-updater & privacy",
        icon = Icons.Default.Info,
        keywords = "about version logo privacy updates check download github automatic weekly manual",
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    onClose: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onImportOtherLauncherBackup: () -> Unit,
    onOpenWallpaperPicker: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val workState by viewModel.workProfileState.collectAsState()

    val notifGranted = ClearHomeNotificationListener.isPermissionGranted(context)
    val a11yGranted = ClearHomeAccessibilityService.isEnabled(context)

    var selectedBottomTab by remember { mutableIntStateOf(0) } // 0 = Settings, 1 = Appearance
    var appearancePreviewMode by remember { mutableIntStateOf(0) } // 0 = Home, 1 = Drawer
    var activeSubPage by remember { mutableStateOf<SettingsPage?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val installedIconPacks by viewModel.installedIconPacks.collectAsState()
    val isTablet = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600
    val maxHomeCols = if (isTablet) 10 else 7
    val maxHomeRows = if (isTablet) 10 else 8
    val maxDockCols = if (isTablet) 10 else 7
    val maxDrawerGrid = if (isTablet) 8 else 6

    var gestureDialogSlot by remember { mutableStateOf<String?>(null) }
    var homeChoiceDialog by remember { mutableStateOf<String?>(null) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showHiddenAppsDialog by remember { mutableStateOf(false) }
    var showFocusAppsDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showImportLauncherDialog by remember { mutableStateOf(false) }
    var importLauncherStatus by remember { mutableStateOf<String?>(null) }

    // Back button returns from sub-page to Settings Hub first
    BackHandler(enabled = activeSubPage != null) {
        activeSubPage = null
    }

    // Sub-pages
    if (activeSubPage != null) {
        val page = activeSubPage!!
        if (page == SettingsPage.ABOUT) {
            AboutScreen(viewModel = viewModel, onBack = { activeSubPage = null }, modifier = modifier)
            return
        }
        if (page == SettingsPage.APP_LOCK) {
            AppLockSettingsScreen(viewModel = viewModel, onBack = { activeSubPage = null }, modifier = modifier)
            return
        }
        if (page == SettingsPage.KIDS_MODE) {
            KidsModeSettingsScreen(viewModel = viewModel, onBack = { activeSubPage = null }, modifier = modifier)
            return
        }
        if (page == SettingsPage.MINIMAL_HOME) {
            MinimalHomeSettingsScreen(
                viewModel = viewModel,
                onBack = { activeSubPage = null },
                onSwitchedToClassicGrid = { activeSubPage = null },
                modifier = modifier,
            )
            return
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(page.title) },
                    navigationIcon = {
                        IconButton(onClick = { activeSubPage = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
            ) {
                if (page == SettingsPage.WORKSPACE || page == SettingsPage.DRAWER) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        HorizonStylePreviewCard(
                            config = config,
                            previewMode = if (page == SettingsPage.DRAWER) 1 else 0,
                            onPreviewModeChange = {},
                            showModeToggle = false,
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                when (page) {
                    SettingsPage.WORKSPACE -> {
                        item {
                            SettingsGroupCard(title = "Home Screen Style") {
                                SettingsActionRow(
                                    title = "Home Layout Mode",
                                    value = config.homeLayoutMode.displayName,
                                    onClick = { homeChoiceDialog = "homeLayoutMode" },
                                )
                                Text(
                                    text = "Switch between Classic Grid (pages, widgets & dock) and Minimal List (one-handed vertical favorites with right-edge A–Z app scrubber).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Home Grid") {
                                SettingsSliderRow(
                                    label = "Columns",
                                    value = config.homeColumns.coerceIn(3, maxHomeCols),
                                    range = 3..maxHomeCols,
                                    onValueChange = { c -> viewModel.updateGridDimensions(columns = c) },
                                )
                                SettingsSliderRow(
                                    label = "Rows",
                                    value = config.homeRows.coerceIn(4, maxHomeRows),
                                    range = 4..maxHomeRows,
                                    onValueChange = { r -> viewModel.updateGridDimensions(rows = r) },
                                )
                                SettingsSliderRow(
                                    label = "Home Pages",
                                    value = config.pageCount,
                                    range = 1..6,
                                    onValueChange = { p -> viewModel.updateGridDimensions(pageCount = p) },
                                )
                                HorizontalDivider()
                                SettingsActionRow(
                                    title = "Width Padding",
                                    value = config.homeHorizontalPadding.displayName,
                                    onClick = { homeChoiceDialog = "padH" },
                                )
                                SettingsActionRow(
                                    title = "Height Padding",
                                    value = config.homeVerticalPadding.displayName,
                                    onClick = { homeChoiceDialog = "padV" },
                                )
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Scrolling & Behavior") {
                                SettingsSwitchRow(
                                    title = "Wallpaper Scrolling",
                                    subtitle = "Pan wallpaper smoothly across home pages",
                                    checked = config.wallpaperScrolling,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(wallpaperScrolling = on) } },
                                )
                                SettingsSwitchRow(
                                    title = "Infinite Scrolling",
                                    subtitle = "Loop seamlessly between last and first page",
                                    checked = config.infiniteScrolling,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(infiniteScrolling = on) } },
                                )
                                SettingsSwitchRow(
                                    title = "Lock Home Screen Layout",
                                    subtitle = "Prevent moving, resizing, or removing items; holding an app shows its shortcuts & options",
                                    checked = config.lockHomeLayout,
                                    onCheckedChange = { locked -> viewModel.updateConfig { it.copy(lockHomeLayout = locked) } },
                                )
                                SettingsSwitchRow(
                                    title = "Lock Home Screen Rotation",
                                    subtitle = "Keep Home Screen in portrait (turn off to allow landscape rotation)",
                                    checked = config.lockHomeRotation,
                                    onCheckedChange = { locked -> viewModel.updateConfig { it.copy(lockHomeRotation = locked) } },
                                )
                                SettingsSwitchRow(
                                    title = "Show Home Icon Labels",
                                    subtitle = "Turn off to hide app and folder names on Home",
                                    checked = config.showHomeLabels,
                                    onCheckedChange = { show -> viewModel.updateConfig { it.copy(showHomeLabels = show) } },
                                )
                                SettingsSwitchRow(
                                    title = "Add New Apps to Home Screen",
                                    subtitle = "Automatically place newly installed apps on Home",
                                    checked = config.addNewAppsToHome,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(addNewAppsToHome = on) } },
                                )
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Bottom Dock") {
                                SettingsSwitchRow(
                                    title = "Show Bottom Dock",
                                    checked = config.showDock,
                                    onCheckedChange = { show -> viewModel.updateConfig { it.copy(showDock = show) } },
                                )
                                SettingsSwitchRow(
                                    title = "Transparent Dock",
                                    subtitle = "Hide the dock background pill for a clean floating look",
                                    checked = config.transparentDock,
                                    onCheckedChange = { trans -> viewModel.updateConfig { it.copy(transparentDock = trans) } },
                                )
                                SettingsSliderRow(
                                    label = "Dock Icons",
                                    value = config.dockColumns.coerceIn(3, maxDockCols),
                                    range = 3..maxDockCols,
                                    onValueChange = { cols -> viewModel.updateConfig { it.copy(dockColumns = cols) } },
                                )
                                SettingsSwitchRow(
                                    title = "Show Dock Labels",
                                    checked = config.showDockLabels,
                                    onCheckedChange = { show -> viewModel.updateConfig { it.copy(showDockLabels = show) } },
                                )
                            }
                        }
                    }

                    SettingsPage.DRAWER -> {
                        item {
                            SettingsGroupCard(title = "Drawer Layout & Style") {
                                SettingsActionRow(
                                    title = "Drawer View Style",
                                    value = config.drawerViewMode.displayName,
                                    onClick = { homeChoiceDialog = "drawerViewMode" },
                                )
                                HorizontalDivider()
                                InteractiveGridSizePicker(
                                    title = "Drawer Grid Size",
                                    subtitle = "Tap or drag on the ${maxDrawerGrid}×${maxDrawerGrid} grid to draw your preferred layout",
                                    selectedCols = config.drawerColumns.coerceIn(2, maxDrawerGrid),
                                    selectedRows = config.drawerRows.coerceIn(2, maxDrawerGrid),
                                    maxCols = maxDrawerGrid,
                                    maxRows = maxDrawerGrid,
                                    minCols = 2,
                                    minRows = 2,
                                    onSizeChanged = { c, r ->
                                        viewModel.updateConfig { it.copy(drawerColumns = c, drawerRows = r) }
                                    },
                                )
                                HorizontalDivider()
                                SettingsPercentSliderRow(
                                    label = "Drawer Icon Scale",
                                    percent = config.drawerIconScalePercent,
                                    onPercentChange = { pct -> viewModel.updateConfig { it.copy(drawerIconScalePercent = pct) } },
                                )
                                HorizontalDivider()
                                SettingsActionRow(
                                    title = "Scroll Direction",
                                    value = config.drawerScrollDirection.displayName,
                                    onClick = { homeChoiceDialog = "drawerScroll" },
                                )
                                HorizontalDivider()
                                SettingsSwitchRow(
                                    title = "Show Quick Launch Row",
                                    subtitle = "Pin your most commonly used apps at the top of the drawer",
                                    checked = config.showDrawerFrequentApps,
                                    onCheckedChange = { show -> viewModel.updateConfig { it.copy(showDrawerFrequentApps = show) } },
                                )
                                SettingsSwitchRow(
                                    title = "Show Search Bar",
                                    subtitle = "Display app search box at top of App Drawer",
                                    checked = config.showDrawerSearchBar,
                                    onCheckedChange = { show -> viewModel.updateConfig { it.copy(showDrawerSearchBar = show) } },
                                )
                                SettingsSwitchRow(
                                    title = "Show App Labels",
                                    checked = config.showDrawerLabels,
                                    onCheckedChange = { show -> viewModel.updateConfig { it.copy(showDrawerLabels = show) } },
                                )
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Hidden Apps") {
                                Text(
                                    text = "Long-press any app in the App Drawer to hide it. Manage hidden apps below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FilledTonalButton(
                                    onClick = { showHiddenAppsDialog = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Manage Hidden Apps (${config.hiddenAppKeys.size})")
                                }
                            }
                        }
                    }

                    SettingsPage.FOCUS -> {
                        item {
                            SettingsGroupCard(title = "Focus Mode") {
                                SettingsSwitchRow(
                                    title = "Enable Focus Mode",
                                    subtitle = "Pause distracting apps & switch to a calmer launcher",
                                    checked = config.focusModeEnabled,
                                    onCheckedChange = { on -> viewModel.toggleFocusMode(on) },
                                )
                                HorizontalDivider()
                                SettingsSwitchRow(
                                    title = "Hide Notification Badges",
                                    subtitle = "Silence dots and counts while Focus Mode is active",
                                    checked = config.focusModeHideBadges,
                                    onCheckedChange = { hide -> viewModel.updateConfig { it.copy(focusModeHideBadges = hide) } },
                                )
                                SettingsSwitchRow(
                                    title = "Minimal Text App Drawer",
                                    subtitle = "Automatically switch the App Drawer to a text-only list during Focus Mode",
                                    checked = config.focusModeMinimalDrawer,
                                    onCheckedChange = { min -> viewModel.updateConfig { it.copy(focusModeMinimalDrawer = min) } },
                                )
                                FilledTonalButton(
                                    onClick = { showFocusAppsDialog = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Distracting Apps to Pause (${config.focusBlockedAppKeys.size})")
                                }
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Digital Wellbeing") {
                                Text(
                                    text = "Configure app timers, bedtime schedules, and screen-time limits using Android's built-in Digital Wellbeing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = { viewModel.appRepository.openDigitalWellbeing() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Open Android Digital Wellbeing")
                                }
                            }
                        }
                    }

                    SettingsPage.PROFILES -> {
                        item {
                            SettingsGroupCard(title = "Android Work Profile") {
                                if (workState.hasWorkProfile) {
                                    SettingsSwitchRow(
                                        title = "Work Profile Active",
                                        subtitle = if (workState.isWorkProfilePaused) {
                                            "Work apps are paused via Android quiet mode"
                                        } else {
                                            "Work apps & notifications are active"
                                        },
                                        checked = !workState.isWorkProfilePaused,
                                        onCheckedChange = { active -> viewModel.toggleWorkProfile(explicitPause = !active) },
                                    )
                                    HorizontalDivider()
                                    SettingsSwitchRow(
                                        title = "Show Work Toggle on Home Screen",
                                        subtitle = "Display a quick Work On/Off pill at the top of the Home Screen",
                                        checked = config.showWorkProfileHomePill,
                                        onCheckedChange = { show -> viewModel.updateConfig { it.copy(showWorkProfileHomePill = show) } },
                                    )
                                } else {
                                    Text(
                                        text = "No Android Work Profile is configured on this device yet. Once added in Android Settings, Horizon automatically adds a Work tab in the App Drawer and a quick pause/resume toggle.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.appRepository.openSystemWorkProfileSettings() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Open Android Work Profile Settings")
                                }
                            }
                        }
                    }

                    SettingsPage.GESTURES -> {
                        item {
                            SettingsGroupCard(title = "Home Screen Gestures") {
                                SettingsActionRow(
                                    title = "Swipe Up",
                                    value = config.swipeUpAction.displayName,
                                    onClick = { gestureDialogSlot = "swipeUp" },
                                )
                                HorizontalDivider()
                                SettingsActionRow(
                                    title = "Swipe Down",
                                    value = config.swipeDownAction.displayName,
                                    onClick = { gestureDialogSlot = "swipeDown" },
                                )
                                HorizontalDivider()
                                SettingsActionRow(
                                    title = "Double Tap",
                                    value = config.doubleTapAction.displayName,
                                    onClick = { gestureDialogSlot = "doubleTap" },
                                )
                                HorizontalDivider()
                                SettingsSwitchRow(
                                    title = "Face-Down Auto-Lock",
                                    subtitle = "Lock screen automatically when placing phone face-down (uses local sensors + Gesture Service)",
                                    checked = config.faceDownAutoLock,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(faceDownAutoLock = on) } },
                                )
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Icon Swipes & System Service") {
                                Text(
                                    text = "Hold and release any Home or Dock icon to assign an Icon Swipe-Up action. Double-tap lock and swipe-down notifications use Horizon's local-only Gesture Service.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FilledTonalButton(
                                    onClick = onOpenAccessibilitySettings,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        if (a11yGranted) "Horizon Gesture Service Enabled"
                                        else "Enable Horizon Gesture Service"
                                    )
                                }
                            }
                        }
                    }

                    SettingsPage.BADGES -> {
                        item {
                            SettingsGroupCard(title = "Badge Style") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BadgeStyle.entries.forEach { style ->
                                        val selected = config.badgeStyle == style
                                        if (selected) {
                                            FilledTonalButton(
                                                onClick = {},
                                                modifier = Modifier.weight(1f),
                                            ) { Text(style.displayName, maxLines = 1) }
                                        } else {
                                            OutlinedButton(
                                                onClick = { viewModel.updateConfig { it.copy(badgeStyle = style) } },
                                                modifier = Modifier.weight(1f),
                                            ) { Text(style.displayName, maxLines = 1) }
                                        }
                                    }
                                }
                                FilledTonalButton(
                                    onClick = onOpenNotificationAccessSettings,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        if (notifGranted) "Notification Access Granted"
                                        else "Grant Notification Access"
                                    )
                                }
                            }
                        }
                    }

                    SettingsPage.BACKUP -> {
                        item {
                            SettingsGroupCard(title = "Import from Another Launcher") {
                                Text(
                                    text = "Bring over your home screen apps, folders, and dock from a backup file exported by another Android launcher (.zip, .db, .xml, or .json), or scan installed home apps.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FilledTonalButton(
                                    onClick = onImportOtherLauncherBackup,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Import Launcher Backup File")
                                }
                                OutlinedButton(
                                    onClick = {
                                        importLauncherStatus = null
                                        showImportLauncherDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Home, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Scan Installed Launchers")
                                }
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Local JSON Backup") {
                                Text(
                                    text = "Save your entire layout, folders, dock, hidden apps, and gesture bindings to a local JSON file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = onExportBackup,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Backup, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export")
                                    }
                                    OutlinedButton(
                                        onClick = onImportBackup,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restore")
                                    }
                                }
                            }
                        }
                        item {
                            SettingsGroupCard(title = "Reset") {
                                Text(
                                    text = "Restore Horizon Phone Launcher to its default home grid, dock, and gesture configuration.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = { showResetConfirm = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Reset Layout to Defaults", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    SettingsPage.ABOUT -> Unit
                }
                }
            }
        }
    } else {
        // Main Horizon Settings Hub with Search + Bottom Navigation (Settings | Appearance)
        Scaffold(
            modifier = modifier.fillMaxSize(),
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    NavigationBarItem(
                        selected = selectedBottomTab == 0,
                        onClick = { selectedBottomTab = 0 },
                        icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        label = { Text("Settings") },
                    )
                    NavigationBarItem(
                        selected = selectedBottomTab == 1,
                        onClick = { selectedBottomTab = 1 },
                        icon = { Icon(Icons.Default.Palette, contentDescription = null) },
                        label = { Text("Appearance") },
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                // Unique Horizon Header with aurora accent pill & back button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Horizon",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFFF472B6))
                                        )
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "v1.0.14",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF090D1C),
                                )
                            }
                        }
                        Text(
                            text = if (selectedBottomTab == 0) "Phone Launcher Settings" else "Visuals & Layout Style",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenDefaultHomeSettings,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Default", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (selectedBottomTab == 0) {
                    // Instant Settings Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )

                    val isMinimalMode = config.homeLayoutMode == HomeLayoutMode.MINIMAL_LIST
                    val modeVisibleCategories = remember(isMinimalMode) {
                        SettingsPage.entries.filter { page ->
                            when (page) {
                                SettingsPage.WORKSPACE -> !isMinimalMode
                                SettingsPage.MINIMAL_HOME -> isMinimalMode
                                else -> true
                            }
                        }
                    }
                    val filteredCategories = remember(searchQuery, modeVisibleCategories) {
                        val q = searchQuery.trim()
                        if (q.isEmpty()) modeVisibleCategories
                        else modeVisibleCategories.filter {
                            it.title.contains(q, ignoreCase = true) ||
                                it.subtitle.contains(q, ignoreCase = true) ||
                                it.keywords.contains(q, ignoreCase = true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Compact privacy strip + Quick Home Mode Switcher when not searching
                        if (searchQuery.isBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (!isMinimalMode) {
                                            FilledTonalButton(
                                                onClick = {},
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) { Text("Classic Grid", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge) }
                                            OutlinedButton(
                                                onClick = { viewModel.updateConfig { it.copy(homeLayoutMode = HomeLayoutMode.MINIMAL_LIST) } },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) { Text("Minimal List", style = MaterialTheme.typography.labelLarge) }
                                        } else {
                                            OutlinedButton(
                                                onClick = { viewModel.updateConfig { it.copy(homeLayoutMode = HomeLayoutMode.CLASSIC_GRID, hideStatusBar = false) } },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) { Text("Classic Grid", style = MaterialTheme.typography.labelLarge) }
                                            FilledTonalButton(
                                                onClick = {},
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) { Text("Minimal List", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge) }
                                        }
                                    }
                                }
                            }
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "100% Free • Offline • Zero Trackers • No Paywalls",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredCategories, key = { it.name }) { category ->
                            SettingsCategoryTile(
                                title = category.title,
                                subtitle = category.subtitle,
                                icon = category.icon,
                                onClick = {
                                    if (category == SettingsPage.APP_LOCK && config.lockedAppKeys.isNotEmpty()) {
                                        viewModel.requestAuth(
                                            AuthRequest.UnlockAppLockSettings { activeSubPage = SettingsPage.APP_LOCK },
                                        )
                                    } else {
                                        activeSubPage = category
                                    }
                                },
                            )
                        }
                    }
                } else {
                    // Unique Horizon "Appearance" Tab — Pinned Live Preview stays visible while scrolling settings!
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            HorizonStylePreviewCard(
                                config = config,
                                previewMode = appearancePreviewMode,
                                onPreviewModeChange = { appearancePreviewMode = it },
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Theme Mode & Home Layout Style
                            item {
                                SettingsGroupCard(title = "Theme & Layout Style") {
                                    SettingsActionRow(
                                        title = "Home Layout Mode",
                                        value = config.homeLayoutMode.displayName,
                                        onClick = {
                                            appearancePreviewMode = 0
                                            homeChoiceDialog = "homeLayoutMode"
                                        },
                                    )
                                    HorizontalDivider()
                                    SettingsActionRow(
                                        title = "App Theme",
                                        value = config.themeMode.displayName,
                                        onClick = { homeChoiceDialog = "themeMode" },
                                    )
                                    Text(
                                        text = "Choose Classic Grid or Minimal List, and System, Light, Dark, or pure OLED Black.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            item {
                                SettingsGroupCard(title = "Icon Pack, Shape & Labels") {
                                    val activePackLabel = config.iconPackPackage?.let { pkg ->
                                        installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                    } ?: "System Default"
                                    SettingsActionRow(
                                        title = "Icon Pack",
                                        value = activePackLabel,
                                        onClick = {
                                            viewModel.refreshIconPacks()
                                            showIconPackDialog = true
                                        },
                                    )
                                    if (config.iconPackPackage != null) {
                                        SettingsSwitchRow(
                                            title = "Theme Unthemed Apps",
                                            subtitle = "Apply the icon pack's fallback mask to apps not included in the pack",
                                            checked = config.iconPackMaskUnthemed,
                                            onCheckedChange = { viewModel.setIconPackMaskUnthemed(it) },
                                        )
                                    }
                                    HorizontalDivider()
                                    SettingsActionRow(
                                        title = "Adaptive Icon Shape",
                                        value = config.iconShape.displayName,
                                        onClick = { homeChoiceDialog = "iconShape" },
                                    )
                                    HorizontalDivider()
                                    SettingsPercentSliderRow(
                                        label = "Home & Dock Icon Scale",
                                        percent = config.homeIconScalePercent,
                                        onPercentChange = { pct ->
                                            appearancePreviewMode = 0
                                            viewModel.updateConfig { it.copy(homeIconScalePercent = pct) }
                                        },
                                    )
                                    SettingsPercentSliderRow(
                                        label = "App Drawer Icon Scale",
                                        percent = config.drawerIconScalePercent,
                                        onPercentChange = { pct ->
                                            appearancePreviewMode = 1
                                            viewModel.updateConfig { it.copy(drawerIconScalePercent = pct) }
                                        },
                                    )
                                    HorizontalDivider()
                                    if (config.homeLayoutMode == HomeLayoutMode.CLASSIC_GRID) {
                                        SettingsSwitchRow(
                                            title = "Home Screen Labels",
                                            checked = config.showHomeLabels,
                                            onCheckedChange = { show ->
                                                appearancePreviewMode = 0
                                                viewModel.updateConfig { it.copy(showHomeLabels = show) }
                                            },
                                        )
                                        SettingsSwitchRow(
                                            title = "Dock Labels",
                                            checked = config.showDockLabels,
                                            onCheckedChange = { show ->
                                                appearancePreviewMode = 0
                                                viewModel.updateConfig { it.copy(showDockLabels = show) }
                                            },
                                        )
                                    }
                                    SettingsSwitchRow(
                                        title = "App Drawer Labels",
                                        checked = config.showDrawerLabels,
                                        onCheckedChange = { show ->
                                            appearancePreviewMode = 1
                                            viewModel.updateConfig { it.copy(showDrawerLabels = show) }
                                        },
                                    )
                                }
                            }

                            item {
                                SettingsGroupCard(title = "Surfaces, Dimming & Status Bar") {
                                    SettingsActionRow(
                                        title = "Horizon Wallpaper Picker",
                                        value = "Browse & Set",
                                        onClick = onOpenWallpaperPicker,
                                    )
                                    HorizontalDivider()
                                    SettingsRangeSliderRow(
                                        label = "Wallpaper Dimming",
                                        value = config.wallpaperDimPercent,
                                        range = 0..65,
                                        step = 5,
                                        suffix = "%",
                                        onValueChange = { pct ->
                                            appearancePreviewMode = 0
                                            viewModel.updateConfig { it.copy(wallpaperDimPercent = pct) }
                                        },
                                    )
                                    HorizontalDivider()
                                    SettingsActionRow(
                                        title = "Status Bar & Nav Icons",
                                        value = config.statusBarIconMode.displayName,
                                        onClick = {
                                            appearancePreviewMode = 0
                                            homeChoiceDialog = "statusBarMode"
                                        },
                                    )
                                    if (config.homeLayoutMode == HomeLayoutMode.CLASSIC_GRID) {
                                        SettingsSwitchRow(
                                            title = "Hide Status Bar on Home",
                                            subtitle = "Full-screen Home Screen (swipe down from top edge to peek)",
                                            checked = config.hideStatusBar,
                                            onCheckedChange = { hide -> viewModel.updateConfig { it.copy(hideStatusBar = hide) } },
                                        )
                                    }
                                    HorizontalDivider()
                                    SettingsActionRow(
                                        title = "App Drawer Background",
                                        value = config.drawerBgTint.displayName,
                                        onClick = {
                                            appearancePreviewMode = 1
                                            homeChoiceDialog = "drawerBgTint"
                                        },
                                    )
                                    SettingsRangeSliderRow(
                                        label = "App Drawer Opacity",
                                        value = config.drawerBgOpacityPercent,
                                        range = 45..100,
                                        step = 5,
                                        suffix = "%",
                                        onValueChange = { pct ->
                                            appearancePreviewMode = 1
                                            viewModel.updateConfig { it.copy(drawerBgOpacityPercent = pct) }
                                        },
                                    )
                                    if (config.homeLayoutMode == HomeLayoutMode.CLASSIC_GRID) {
                                        HorizontalDivider()
                                        SettingsActionRow(
                                            title = "Dock Background Tint",
                                            value = config.dockBgTint.displayName,
                                            onClick = {
                                                appearancePreviewMode = 0
                                                homeChoiceDialog = "dockBgTint"
                                            },
                                        )
                                        HorizontalDivider()
                                        SettingsActionRow(
                                            title = "Folder Background Tint",
                                            value = config.folderBgTint.displayName,
                                            onClick = {
                                                appearancePreviewMode = 0
                                                homeChoiceDialog = "folderBgTint"
                                            },
                                        )
                                    }
                                }
                            }

                            item {
                                SettingsGroupCard(
                                    title = if (config.homeLayoutMode == HomeLayoutMode.CLASSIC_GRID) {
                                        "Home Chrome & Indicators"
                                    } else {
                                        "App Drawer Chrome"
                                    },
                                ) {
                                    if (config.homeLayoutMode == HomeLayoutMode.CLASSIC_GRID) {
                                        SettingsActionRow(
                                            title = "Search Bar Placement",
                                            value = config.searchBarPlacement.displayName,
                                            onClick = {
                                                appearancePreviewMode = 0
                                                homeChoiceDialog = "searchPlacement"
                                            },
                                        )
                                        HorizontalDivider()
                                        SettingsActionRow(
                                            title = "Page Indicator Style",
                                            value = config.pageIndicatorStyle.displayName,
                                            onClick = {
                                                appearancePreviewMode = 0
                                                homeChoiceDialog = "pageIndicator"
                                            },
                                        )
                                        HorizontalDivider()
                                        SettingsActionRow(
                                            title = "Widget Corners",
                                            value = config.widgetCornerStyle.displayName,
                                            onClick = {
                                                appearancePreviewMode = 0
                                                homeChoiceDialog = "widgetCorners"
                                            },
                                        )
                                        HorizontalDivider()
                                        SettingsSwitchRow(
                                            title = "Transparent Dock",
                                            subtitle = "Hide dock background pill",
                                            checked = config.transparentDock,
                                            onCheckedChange = { trans ->
                                                appearancePreviewMode = 0
                                                viewModel.updateConfig { it.copy(transparentDock = trans) }
                                            },
                                        )
                                        HorizontalDivider()
                                    }
                                    SettingsSwitchRow(
                                        title = "App Drawer Search Bar",
                                        subtitle = "Turn off to hide search in the app list",
                                        checked = config.showDrawerSearchBar,
                                        onCheckedChange = { show ->
                                            appearancePreviewMode = 1
                                            viewModel.updateConfig { it.copy(showDrawerSearchBar = show) }
                                        },
                                    )
                                    HorizontalDivider()
                                    SettingsSwitchRow(
                                        title = "App Drawer Quick Launch",
                                        subtitle = "Show frequently used apps at the top of the app list",
                                        checked = config.showDrawerFrequentApps,
                                        onCheckedChange = { show ->
                                            appearancePreviewMode = 1
                                            viewModel.updateConfig { it.copy(showDrawerFrequentApps = show) }
                                        },
                                    )
                                    HorizontalDivider()
                                    SettingsActionRow(
                                        title = "Width Padding",
                                        value = config.homeHorizontalPadding.displayName,
                                        onClick = {
                                            appearancePreviewMode = 0
                                            homeChoiceDialog = "padH"
                                        },
                                    )
                                    HorizontalDivider()
                                    SettingsActionRow(
                                        title = "Height Padding",
                                        value = config.homeVerticalPadding.displayName,
                                        onClick = {
                                            appearancePreviewMode = 0
                                            homeChoiceDialog = "padV"
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIconPackDialog) {
        GlobalIconPackDialog(
            installedPacks = installedIconPacks,
            selectedPackPackage = config.iconPackPackage,
            customOverrideCount = config.customAppIcons.size,
            onSelectPack = { pkg -> viewModel.setGlobalIconPack(pkg) },
            onClearAllOverrides = { viewModel.clearAllCustomAppIcons() },
            onDismiss = { showIconPackDialog = false },
        )
    }

    // Home screen option picker dialog
    homeChoiceDialog?.let { slot ->
        AlertDialog(
            onDismissRequest = { homeChoiceDialog = null },
            title = {
                Text(
                    when (slot) {
                        "padH" -> "Width Padding"
                        "padV" -> "Height Padding"
                        "searchPlacement" -> "Search Bar Placement"
                        "drawerScroll" -> "Drawer Scroll Direction"
                        "drawerViewMode" -> "Drawer View Style"
                        "themeMode" -> "Theme Mode"
                        "homeLayoutMode" -> "Home Layout Mode"
                        "widgetCorners" -> "Widget Corners"
                        "iconShape" -> "Adaptive Icon Shape"
                        "statusBarMode" -> "Status Bar & Nav Icons"
                        "drawerBgTint" -> "App Drawer Background"
                        "dockBgTint" -> "Dock Background Tint"
                        "folderBgTint" -> "Folder Background Tint"
                        else -> "Page Indicator Style"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (slot) {
                        "padH" -> PaddingOption.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(homeHorizontalPadding = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("${opt.displayName} (${opt.dp}dp)") }
                        }
                        "padV" -> PaddingOption.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(homeVerticalPadding = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("${opt.displayName} (${opt.dp}dp)") }
                        }
                        "searchPlacement" -> SearchBarPlacement.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig {
                                        it.copy(
                                            searchBarPlacement = opt,
                                            showHomeSearchBar = opt != SearchBarPlacement.NONE,
                                        )
                                    }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "drawerScroll" -> DrawerScrollDirection.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(drawerScrollDirection = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "drawerViewMode" -> DrawerViewMode.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(drawerViewMode = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "themeMode" -> ThemeMode.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(themeMode = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "homeLayoutMode" -> HomeLayoutMode.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(homeLayoutMode = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "widgetCorners" -> WidgetCornerStyle.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(widgetCornerStyle = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("${opt.displayName} (${opt.radiusDp}dp)") }
                        }
                        "iconShape" -> IconShapeStyle.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(iconShape = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "statusBarMode" -> StatusBarIconMode.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(statusBarIconMode = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "drawerBgTint" -> SurfaceTintOption.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(drawerBgTint = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "dockBgTint" -> SurfaceTintOption.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(dockBgTint = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        "folderBgTint" -> SurfaceTintOption.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(folderBgTint = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                        else -> PageIndicatorStyle.entries.forEach { opt ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { it.copy(pageIndicatorStyle = opt) }
                                    homeChoiceDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(opt.displayName) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { homeChoiceDialog = null }) { Text("Cancel") }
            },
        )
    }

    // Gesture Action Picker (with Launch Any App option)
    gestureDialogSlot?.let { slot ->
        var pickingApp by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { gestureDialogSlot = null },
            title = {
                Text(
                    if (pickingApp) {
                        "Choose App to Launch"
                    } else when (slot) {
                        "swipeUp" -> "Swipe Up Action"
                        "swipeDown" -> "Swipe Down Action"
                        else -> "Double Tap Action"
                    }
                )
            },
            text = {
                if (pickingApp) {
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(allApps, key = { it.key }) { app ->
                            TextButton(
                                onClick = {
                                    val action = GestureAction.LaunchApp(app.key, app.label)
                                    viewModel.updateConfig { cfg ->
                                        when (slot) {
                                            "swipeUp" -> cfg.copy(swipeUpAction = action)
                                            "swipeDown" -> cfg.copy(swipeDownAction = action)
                                            else -> cfg.copy(doubleTapAction = action)
                                        }
                                    }
                                    gestureDialogSlot = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(app.label, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { pickingApp = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Launch an App...") }
                        GestureAction.standardOptions.forEach { action ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateConfig { cfg ->
                                        when (slot) {
                                            "swipeUp" -> cfg.copy(swipeUpAction = action)
                                            "swipeDown" -> cfg.copy(swipeDownAction = action)
                                            else -> cfg.copy(doubleTapAction = action)
                                        }
                                    }
                                    gestureDialogSlot = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(action.displayName) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { gestureDialogSlot = null }) { Text("Cancel") }
            },
        )
    }

    // Focus Mode Distracting Apps Dialog
    if (showFocusAppsDialog) {
        AlertDialog(
            onDismissRequest = { showFocusAppsDialog = false },
            title = { Text("Distracting Apps") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(allApps, key = { it.key }) { app ->
                        val blocked = app.key in config.focusBlockedAppKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleFocusBlockedApp(app.key) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = blocked,
                                onCheckedChange = { viewModel.toggleFocusBlockedApp(app.key) },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(app.label, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFocusAppsDialog = false }) { Text("Done") }
            },
        )
    }

    // Hidden Apps Dialog
    if (showHiddenAppsDialog) {
        val hiddenList = allApps.filter { it.key in config.hiddenAppKeys }
        AlertDialog(
            onDismissRequest = { showHiddenAppsDialog = false },
            title = { Text("Hidden Apps") },
            text = {
                if (hiddenList.isEmpty()) {
                    Text("No hidden apps. Long-press any app in the App Drawer to hide it.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        hiddenList.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(app.label, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.toggleHiddenApp(app.key) }) {
                                    Text("Unhide")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenAppsDialog = false }) { Text("Done") }
            },
        )
    }

    // Import from Installed Launchers Dialog
    if (showImportLauncherDialog) {
        val detectedLaunchers = remember { viewModel.detectInstalledLaunchers() }
        AlertDialog(
            onDismissRequest = { showImportLauncherDialog = false },
            title = { Text("Import from Installed Launcher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (detectedLaunchers.isEmpty()) {
                        Text(
                            text = "No other home screen launchers were detected on this device. You can still import a backup file exported from another launcher.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Text(
                            text = "Tap an installed home app to check if Android allows direct layout import. Most system launchers restrict direct database access — if blocked, export a backup file from that launcher and use 'Import Backup File'.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        detectedLaunchers.forEach { launcher ->
                            FilledTonalButton(
                                onClick = {
                                    importLauncherStatus = "Checking ${launcher.label}..."
                                    viewModel.tryDirectImportFromLauncher(launcher) { success, msg ->
                                        if (success) {
                                            showImportLauncherDialog = false
                                        } else {
                                            importLauncherStatus = msg
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(launcher.label)
                            }
                        }
                    }
                    importLauncherStatus?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        showImportLauncherDialog = false
                        onImportOtherLauncherBackup()
                    },
                ) {
                    Text("Import Backup File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportLauncherDialog = false }) { Text("Close") }
            },
        )
    }

    // Reset confirm dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Horizon Phone Launcher?") },
            text = { Text("This will restore the default home grid, dock, and gesture settings.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        showResetConfirm = false
                    },
                ) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsCategoryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HorizonStylePreviewCard(
    config: com.clearhome.launcher.model.LauncherConfig,
    previewMode: Int, // 0 = Home, 1 = Drawer
    onPreviewModeChange: (Int) -> Unit,
    showModeToggle: Boolean = true,
) {
    val iconShape = config.iconShape.toComposeShape()
    val homeDotSize = (22f * config.homeIconScalePercent.coerceIn(70, 125) / 100f).dp
    val drawerDotSize = (20f * config.drawerIconScalePercent.coerceIn(70, 125) / 100f).dp
    val dockDotSize = (16f * config.homeIconScalePercent.coerceIn(70, 125) / 100f).dp
    val widgetCornerDp = (config.widgetCornerStyle.radiusDp * 0.5f).dp
    val hPad = (8 + (config.homeHorizontalPadding.dp / 2)).dp
    val statusDark = when (config.statusBarIconMode) {
        StatusBarIconMode.DARK -> true
        StatusBarIconMode.LIGHT -> false
        StatusBarIconMode.AUTO -> config.themeMode == ThemeMode.LIGHT
    }
    val statusTint = if (statusDark) Color(0xFF0F172A) else Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF2D1E5F), Color(0xFF14284B), Color(0xFF0A4A47))
                )
            ),
    ) {
        // Live wallpaper dimming scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = config.wallpaperDimPercent.coerceIn(0, 65) / 100f)),
        )

        if (previewMode == 1) {
            // Live App Drawer Preview
            val drawerBg = config.drawerBgTint.colorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
            val drawerAlpha = config.drawerBgOpacityPercent.coerceIn(45, 100) / 100f
            val isLightDrawer = config.drawerBgTint == SurfaceTintOption.FROSTED_LIGHT ||
                (config.drawerBgTint == SurfaceTintOption.THEME_DEFAULT && config.themeMode == ThemeMode.LIGHT)
            val drawerText = if (isLightDrawer) Color(0xFF0F172A) else Color.White

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(drawerBg.copy(alpha = drawerAlpha))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Status + mode switcher header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${config.drawerColumns}×${config.drawerRows} • ${config.drawerViewMode.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = drawerText.copy(alpha = 0.85f),
                    )
                    if (showModeToggle) {
                        PreviewModeToggle(previewMode = previewMode, onChange = onPreviewModeChange)
                    } else {
                        Text(
                            text = config.drawerScrollDirection.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = drawerText.copy(alpha = 0.65f),
                        )
                    }
                }

                if (config.showDrawerSearchBar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(drawerText.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = "Search apps...",
                            style = MaterialTheme.typography.labelSmall,
                            color = drawerText.copy(alpha = 0.55f),
                        )
                    }
                }

                if (config.drawerViewMode == DrawerViewMode.CATEGORIES) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("All", "Social", "Media", "Tools").forEachIndexed { idx, chip ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (idx == 0) Color(0xFF38BDF8).copy(alpha = 0.35f) else drawerText.copy(alpha = 0.1f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = drawerText.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                } else if (config.showDrawerFrequentApps && config.drawerViewMode == DrawerViewMode.GRID) {
                    val quickSamples = listOf(
                        Color(0xFF22C55E), Color(0xFF38BDF8), Color(0xFFF59E0B),
                        Color(0xFFEC4899), Color(0xFFA855F7), Color(0xFF2DD4BF),
                    ).take(config.drawerColumns.coerceIn(3, 6))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(drawerText.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        quickSamples.forEach { tint ->
                            Box(
                                modifier = Modifier
                                    .size(drawerDotSize * 0.88f)
                                    .clip(iconShape)
                                    .background(tint),
                            )
                        }
                    }
                }

                if (config.drawerViewMode == DrawerViewMode.MINIMAL_LIST) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        listOf("Calendar", "Camera", "Chrome", "Clock").forEach { appName ->
                            Text(
                                text = appName,
                                style = MaterialTheme.typography.labelMedium,
                                color = drawerText.copy(alpha = 0.9f),
                            )
                        }
                    }
                } else {
                    val drawerCols = config.drawerColumns.coerceIn(2, 6)
                    val drawerPreviewRows = config.drawerRows.coerceIn(2, 6).coerceAtMost(
                        if (config.showDrawerSearchBar || config.showDrawerFrequentApps) 3 else 4
                    )
                    val palette = listOf(
                        "Mail" to Color(0xFFEF4444),
                        "Maps" to Color(0xFF2DD4BF),
                        "Music" to Color(0xFFA855F7),
                        "Photos" to Color(0xFF3B82F6),
                        "Notes" to Color(0xFFF59E0B),
                        "Files" to Color(0xFF22C55E),
                    )
                    val compactDot = (drawerDotSize * if (drawerPreviewRows >= 3) 0.72f else 0.9f)

                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            repeat(drawerPreviewRows) { rIdx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(drawerCols) { cIdx ->
                                        val (name, tint) = palette[(rIdx * drawerCols + cIdx) % palette.size]
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(compactDot)
                                                    .clip(iconShape)
                                                    .background(tint),
                                            )
                                            if (config.showDrawerLabels && drawerPreviewRows <= 2) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = drawerText.copy(alpha = 0.88f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (config.drawerScrollDirection == DrawerScrollDirection.VERTICAL) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(drawerText.copy(alpha = 0.45f)),
                            )
                        }
                    }
                    if (config.drawerScrollDirection == DrawerScrollDirection.HORIZONTAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(3) { idx ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == 0) Color(0xFF38BDF8) else drawerText.copy(alpha = 0.3f)),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Live Home Screen Preview (Classic Grid OR Minimal List)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Mini Status Bar + Home/Drawer Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (config.homeLayoutMode == HomeLayoutMode.MINIMAL_LIST) {
                            "Minimal List"
                        } else {
                            "${config.homeColumns}×${config.homeRows} Grid • ${config.pageCount}p"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusTint,
                    )
                    if (showModeToggle) {
                        PreviewModeToggle(previewMode = previewMode, onChange = onPreviewModeChange)
                    } else {
                        Text(
                            text = if (config.lockHomeLayout) "Locked" else "9:41",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTint.copy(alpha = 0.8f),
                        )
                    }
                }

                if (config.homeLayoutMode == HomeLayoutMode.MINIMAL_LIST) {
                    // Minimal List Home Preview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "09:41",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Light,
                                color = Color.White,
                            )
                            listOf(
                                "Phone" to Color(0xFF22C55E),
                                "Messages" to Color(0xFF38BDF8),
                                "Browser" to Color(0xFFA855F7),
                            ).forEach { (name, tint) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(homeDotSize * 0.72f)
                                            .clip(iconShape)
                                            .background(tint),
                                    )
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            listOf("★", "A", "C", "M", "S", "Z").forEach { ch ->
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                } else {
                    // Classic Grid Home Preview
                    if (config.searchBarPlacement == SearchBarPlacement.TOP) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                        )
                    }

                    // Mini Weather Widget showing live Widget Corner roundness!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(widgetCornerDp))
                            .background(Color(0xFF1E293B).copy(alpha = 0.78f))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "☀ 18°  Clear",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text(
                                text = "Widget",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                        }
                    }

                    // Home Icons + Live Folder Preview (reflects homeColumns, iconShape, scale, labels, folderBgTint)
                    val folderTint = config.folderBgTint.colorHex?.let { Color(it).copy(alpha = 0.85f) }
                        ?: Color.White.copy(alpha = 0.22f)
                    val homeSampleCount = (config.homeColumns.coerceIn(4, 6) - 1).coerceAtLeast(1)
                    val homeSamples = listOf(
                        "Mail" to Color(0xFF2DD4BF),
                        "Photos" to Color(0xFF38BDF8),
                        "Music" to Color(0xFFF472B6),
                        "Notes" to Color(0xFFF59E0B),
                        "Maps" to Color(0xFF22C55E),
                    ).take(homeSampleCount)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        homeSamples.forEach { (name, tint) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(homeDotSize)
                                        .clip(iconShape)
                                        .background(tint),
                                )
                                if (config.showHomeLabels) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                    )
                                }
                            }
                        }
                        // Mini Folder tile
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(homeDotSize)
                                    .clip(iconShape)
                                    .background(folderTint)
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF38BDF8)))
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFF472B6)))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF2DD4BF)))
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFA855F7)))
                                    }
                                }
                            }
                            if (config.showHomeLabels) {
                                Text(
                                    text = "Folder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }

                    // Page indicator + Search + Dock
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (config.pageIndicatorStyle != PageIndicatorStyle.NONE) {
                            val dots = config.pageCount.coerceIn(1, 7)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(dots) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(
                                                width = if (idx == 0 && config.pageIndicatorStyle == PageIndicatorStyle.DASHES) 16.dp else 5.dp,
                                                height = 5.dp,
                                            )
                                            .clip(CircleShape)
                                            .background(if (idx == 0) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.4f)),
                                    )
                                }
                            }
                        }
                        if (config.searchBarPlacement == SearchBarPlacement.ABOVE_DOCK) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.22f)),
                            )
                        }
                        if (config.showDock) {
                            val dockBg = when {
                                config.transparentDock -> Color.Transparent
                                config.dockBgTint.colorHex != null -> Color(config.dockBgTint.colorHex).copy(alpha = 0.78f)
                                else -> Color.White.copy(alpha = 0.16f)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(dockBg)
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    listOf(
                                        "Call" to Color(0xFF22C55E),
                                        "Msg" to Color(0xFF38BDF8),
                                        "Web" to Color(0xFFF59E0B),
                                        "Cam" to Color(0xFFE2E8F0),
                                        "Mail" to Color(0xFFEF4444),
                                        "Apps" to Color(0xFFA855F7),
                                    ).take(config.dockColumns.coerceIn(3, 6)).forEach { (name, tint) ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(dockDotSize)
                                                    .clip(iconShape)
                                                    .background(tint),
                                            )
                                            if (config.showDockLabels) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.85f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (config.searchBarPlacement == SearchBarPlacement.BELOW_DOCK) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.22f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewModeToggle(
    previewMode: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf("Home" to 0, "Drawer" to 1).forEach { (label, idx) ->
            val selected = previewMode == idx
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                    .clickable { onChange(idx) }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = Color.White.copy(alpha = if (selected) 1f else 0.7f),
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsRangeSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    step: Int = 5,
    suffix: String = "",
    onValueChange: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$value$suffix",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.first, range.last).toFloat(),
            onValueChange = { raw ->
                val snapped = ((raw / step).roundToInt() * step).coerceIn(range.first, range.last)
                onValueChange(snapped)
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = ((range.last - range.first) / step - 1).coerceAtLeast(0),
        )
    }
}

@Composable
private fun SettingsPercentSliderRow(
    label: String,
    percent: Int,
    onPercentChange: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = percent.coerceIn(70, 125).toFloat(),
            onValueChange = { raw ->
                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(70, 125)
                onPercentChange(snapped)
            },
            valueRange = 70f..125f,
            steps = 10,
        )
    }
}

@Composable
private fun InteractiveGridSizePicker(
    title: String,
    subtitle: String,
    selectedCols: Int,
    selectedRows: Int,
    maxCols: Int = 6,
    maxRows: Int = 6,
    minCols: Int = 2,
    minRows: Int = 2,
    onSizeChanged: (Int, Int) -> Unit,
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var lastReported by remember(selectedCols, selectedRows) { mutableStateOf(selectedCols to selectedRows) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "${selectedCols} × ${selectedRows}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // Interactive 6x6 drawable grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                .padding(8.dp)
                .pointerInput(maxCols, maxRows, minCols, minRows) {
                    fun updateFromOffset(offset: androidx.compose.ui.geometry.Offset) {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val c = ((offset.x / w) * maxCols).toInt().plus(1).coerceIn(minCols, maxCols)
                        val r = ((offset.y / h) * maxRows).toInt().plus(1).coerceIn(minRows, maxRows)
                        if (lastReported.first != c || lastReported.second != r) {
                            lastReported = c to r
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onSizeChanged(c, r)
                        }
                    }
                    detectDragGestures(
                        onDragStart = { start -> updateFromOffset(start) },
                        onDrag = { change, _ ->
                            change.consume()
                            updateFromOffset(change.position)
                        },
                    )
                },
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (r in 1..maxRows) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (c in 1..maxCols) {
                            val isSelected = c <= selectedCols && r <= selectedRows
                            val isCorner = c == selectedCols && r == selectedRows
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isCorner -> MaterialTheme.colorScheme.primary
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f)
                                        }
                                    )
                                    .clickable {
                                        val nextC = c.coerceIn(minCols, maxCols)
                                        val nextR = r.coerceIn(minRows, maxRows)
                                        if (lastReported.first != nextC || lastReported.second != nextR) {
                                            lastReported = nextC to nextR
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            onSizeChanged(nextC, nextR)
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isCorner) {
                                    Text(
                                        text = "${selectedCols}×${selectedRows}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    var showFullChangelogDialog by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.14"
        }.getOrDefault("1.0.14")
    }
    val appIconBitmap = remember {
        runCatching {
            val drawable: Drawable = context.packageManager.getApplicationIcon(context.packageName)
            val size = 256
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("About & Updates") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (appIconBitmap != null) {
                Image(
                    bitmap = appIconBitmap,
                    contentDescription = "Horizon Phone Launcher Logo",
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp)),
                )
            }

            Text(
                text = "Horizon Phone Launcher",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Version $versionName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFFF472B6))
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "STABLE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF090D1C),
                    )
                }
            }

            // GitHub Auto-Updater Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "App Updates (GitHub)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Text(
                        text = "Update Check Schedule",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        com.clearhome.launcher.model.UpdateCheckMode.entries.forEach { mode ->
                            val selected = config.updateCheckMode == mode
                            val shortLabel = when (mode) {
                                com.clearhome.launcher.model.UpdateCheckMode.MANUAL -> "Manual"
                                com.clearhome.launcher.model.UpdateCheckMode.AUTOMATIC -> "Auto"
                                com.clearhome.launcher.model.UpdateCheckMode.WEEKLY -> "7 Days"
                            }
                            if (selected) {
                                FilledTonalButton(
                                    onClick = { viewModel.updateConfig { it.copy(updateCheckMode = mode) } },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(shortLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.updateConfig { it.copy(updateCheckMode = mode) } },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(shortLabel, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                viewModel.onResumeAfterInstallPermission()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    when (val state = updateState) {
                        UpdateUiState.Idle -> {
                            Text(
                                text = "Schedule: ${config.updateCheckMode.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        UpdateUiState.Checking -> {
                            Text(
                                text = "Checking GitHub releases...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        is UpdateUiState.UpToDate -> {
                            Text(
                                text = "You're up to date (${state.release.tagName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (state.release.fullChangelog.isNotEmpty()) {
                                TextButton(
                                    onClick = { showFullChangelogDialog = true },
                                    modifier = Modifier.align(Alignment.End),
                                ) {
                                    Text("View Full Changelog")
                                }
                            }
                        }
                        is UpdateUiState.Available -> {
                            val sizeMb = if (state.release.apkSizeBytes > 0L) {
                                String.format(java.util.Locale.US, " • %.1f MB", state.release.apkSizeBytes / (1024f * 1024f))
                            } else ""
                            Text(
                                text = "Update available: ${state.release.releaseName}$sizeMb",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (state.release.notes.isNotBlank()) {
                                val changelogHeader = if (state.release.missedReleaseCount > 1) {
                                    "Changes since v$versionName (${state.release.missedReleaseCount} releases)"
                                } else {
                                    "What's New in ${state.release.tagName}"
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = changelogHeader,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        FormattedReleaseNotes(raw = state.release.notes)
                                    }
                                }
                                if (state.release.fullChangelog.isNotEmpty()) {
                                    TextButton(
                                        onClick = { showFullChangelogDialog = true },
                                        modifier = Modifier.align(Alignment.End),
                                    ) {
                                        Text("View Full Changelog")
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = { viewModel.downloadAndInstallUpdate(state.release) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Download & Install Update")
                            }
                        }
                        is UpdateUiState.Downloading -> {
                            val progressLabel = if (state.totalBytes > 0L) {
                                val dlMb = state.downloadedBytes / (1024f * 1024f)
                                val totMb = state.totalBytes / (1024f * 1024f)
                                String.format(java.util.Locale.US, "Downloading... %.1f / %.1f MB (%d%%)", dlMb, totMb, state.progress)
                            } else {
                                "Downloading ${state.release.apkName}... ${state.progress}%"
                            }
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { state.progress / 100f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        is UpdateUiState.NeedsInstallPermission -> {
                            Text(
                                text = "Enable 'Allow from this source' for Horizon — the installer will launch automatically when you return.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            FilledTonalButton(
                                onClick = { viewModel.installReadyUpdate() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Allow & Install Now")
                            }
                        }
                        is UpdateUiState.ReadyToInstall -> {
                            Text(
                                text = "Downloaded ${state.release.tagName} — ready to install",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            FilledTonalButton(
                                onClick = { viewModel.installReadyUpdate() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Install Now")
                            }
                        }
                        is UpdateUiState.Error -> {
                            Text(
                                text = "Update failed: ${state.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            if (state.release != null) {
                                FilledTonalButton(
                                    onClick = { viewModel.downloadAndInstallUpdate(state.release) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Retry Download")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.checkForUpdates(manual = true) },
                        enabled = updateState !is UpdateUiState.Checking && updateState !is UpdateUiState.Downloading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (updateState is UpdateUiState.Checking) "Checking..." else "Check for Updates Now")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Private by Design",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = "Horizon Phone Launcher is built for deep customization with zero paywalls, zero ads, and zero telemetry. Network access is used strictly for optional GitHub Release update checks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Release Channel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Stable Release • Local Backup Supported",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Tip: Use Settings → Backup & Reset to save your layout anytime before testing new updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    val changelogEntries = when (val st = updateState) {
        is UpdateUiState.Available -> st.release.fullChangelog
        is UpdateUiState.UpToDate -> st.release.fullChangelog
        is UpdateUiState.Downloading -> st.release.fullChangelog
        is UpdateUiState.ReadyToInstall -> st.release.fullChangelog
        is UpdateUiState.NeedsInstallPermission -> st.release.fullChangelog
        else -> emptyList()
    }
    if (showFullChangelogDialog && changelogEntries.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showFullChangelogDialog = false },
            title = { Text("Full Changelog") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    changelogEntries.forEachIndexed { idx, entry ->
                        if (idx > 0) HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (entry.isNewerThanInstalled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                ) {
                                    Text(
                                        text = entry.tagName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (entry.isNewerThanInstalled) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                if (entry.isNewerThanInstalled) {
                                    Text(
                                        text = "NEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (entry.publishedDate.isNotBlank()) {
                                    Text(
                                        text = entry.publishedDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            FormattedReleaseNotes(raw = entry.body)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFullChangelogDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun FormattedReleaseNotes(raw: String) {
    val lines = remember(raw) { raw.lines() }
    val boldColor = MaterialTheme.colorScheme.onSurface
    val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isBlank()) {
                Spacer(Modifier.height(2.dp))
            } else if (line.startsWith("#")) {
                val heading = line.trimStart('#').trim()
                if (heading.isNotBlank()) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            } else {
                val isBullet = line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ")
                val content = if (isBullet) line.drop(2).trim() else line
                val annotated = remember(content, boldColor, bodyColor) {
                    androidx.compose.ui.text.buildAnnotatedString {
                        if (isBullet) append("• ")
                        var i = 0
                        while (i < content.length) {
                            val startBold = content.indexOf("**", i)
                            if (startBold < 0) {
                                append(content.substring(i).replace("`", ""))
                                break
                            }
                            if (startBold > i) {
                                append(content.substring(i, startBold).replace("`", ""))
                            }
                            val endBold = content.indexOf("**", startBold + 2)
                            if (endBold < 0) {
                                append(content.substring(startBold + 2).replace("`", ""))
                                break
                            }
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold, color = boldColor))
                            append(content.substring(startBold + 2, endBold).replace("`", ""))
                            pop()
                            i = endBold + 2
                        }
                    }
                }
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodySmall,
                    color = bodyColor,
                )
            }
        }
    }
}
