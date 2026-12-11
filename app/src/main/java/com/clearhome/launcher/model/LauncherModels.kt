package com.clearhome.launcher.model

import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AppCategory(val displayName: String) {
    COMMUNICATION("Social & Chat"),
    MEDIA("Media & Audio"),
    PRODUCTIVITY("Productivity"),
    GAMES("Games"),
    MAPS("Maps & Travel"),
    NEWS("News & Reading"),
    UTILITIES("Utilities & Tools"),
}

/**
 * Runtime representation of an installed launchable activity across Personal or Work profiles.
 */
data class AppEntry(
    val key: String, // "packageName|className|userSerial"
    val packageName: String,
    val className: String,
    val label: String,
    val userHandle: UserHandle,
    val userSerial: Long,
    val isWorkProfile: Boolean,
    val icon: ImageBitmap?,
    val category: AppCategory = AppCategory.UTILITIES,
) {
    val badgeKey: String
        get() = "$packageName|$userSerial"
}

data class WorkProfileState(
    val hasWorkProfile: Boolean = false,
    val isWorkProfilePaused: Boolean = false,
    val workUserHandle: UserHandle? = null,
    val workUserSerial: Long? = null,
)

@Serializable
enum class BadgeStyle(val displayName: String) {
    OFF("Off"),
    DOT("Notification dot"),
    COUNT("Numeric count"),
}

@Serializable
enum class IconSizeOption(val displayName: String, val iconDp: Int) {
    SMALL("Small", 46),
    MEDIUM("Medium", 54),
    LARGE("Large", 62),
}

@Serializable
enum class PaddingOption(val displayName: String, val dp: Int) {
    NONE("None", 0),
    SMALL("Small", 8),
    MEDIUM("Medium", 16),
    LARGE("Large", 24),
}

@Serializable
enum class SearchBarPlacement(val displayName: String) {
    NONE("None"),
    TOP("Top"),
    ABOVE_DOCK("Above Dock"),
    BELOW_DOCK("Below Dock"),
}

@Serializable
enum class PageIndicatorStyle(val displayName: String) {
    NONE("None"),
    DOTS("Dots"),
    LINE("Line"),
    DASHES("Dashes"),
    NUMBERS("Numbers"),
}

@Serializable
enum class WidgetFrameStyle(val displayName: String) {
    TRANSPARENT("Transparent"),
    FROSTED("Frosted"),
    CARD("Card"),
}

@Serializable
enum class WidgetCornerStyle(val displayName: String, val radiusDp: Int) {
    SQUARE("Square", 0),
    SUBTLE("Subtle", 12),
    ROUNDED("Rounded", 24),
    EXTRA_ROUNDED("Extra Rounded", 34),
}

@Serializable
enum class DrawerScrollDirection(val displayName: String) {
    VERTICAL("Vertical (Up & Down)"),
    HORIZONTAL("Horizontal (Left & Right)"),
}

@Serializable
enum class DrawerViewMode(val displayName: String) {
    GRID("Icon Grid"),
    CATEGORIES("Auto-Categories"),
    MINIMAL_LIST("Minimal Text List"),
}

@Serializable
enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    OLED_BLACK("OLED Black"),
}

@Serializable
enum class HomeLayoutMode(val displayName: String) {
    CLASSIC_GRID("Classic Grid"),
    MINIMAL_LIST("Minimal List"),
}

@Serializable
enum class MinimalClockFormat(val displayName: String) {
    SYSTEM("System"),
    H24("24-Hour"),
    H12("12-Hour"),
}

@Serializable
enum class MinimalClockSize(val displayName: String, val sp: Int) {
    COMPACT("Compact", 38),
    NORMAL("Normal", 48),
    LARGE("Large", 60),
}

@Serializable
enum class MinimalAlignment(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

@Serializable
enum class MinimalVerticalPosition(val displayName: String) {
    TOP("Top"),
    CENTER("Centered"),
    BOTTOM("Bottom"),
}

@Serializable
enum class MinimalScrubberSide(val displayName: String) {
    RIGHT("Right Edge"),
    LEFT("Left Edge"),
    HIDDEN("Hidden"),
}

@Serializable
enum class MinimalTextSize(val displayName: String, val sp: Int) {
    SMALL("Small", 15),
    MEDIUM("Medium", 18),
    LARGE("Large", 22),
}

@Serializable
enum class MinimalRowSpacing(val displayName: String, val dp: Int) {
    COMPACT("Compact", 4),
    NORMAL("Normal", 10),
    RELAXED("Relaxed", 18),
}

@Serializable
enum class MinimalFontStyle(val displayName: String) {
    DEFAULT("Default"),
    SERIF("Serif"),
    MONOSPACE("Mono"),
}

@Serializable
enum class MinimalClockWeight(val displayName: String) {
    THIN("Thin"),
    LIGHT("Light"),
    REGULAR("Regular"),
    BOLD("Bold"),
}

@Serializable
enum class MinimalClockStyle(val displayName: String) {
    CLASSIC("Classic"),
    HORIZON("Horizon"),
    DUAL_TONE("Dual-Tone"),
    EDITORIAL("Editorial"),
    STACKED("Stacked"),
}

@Serializable
enum class MinimalClockAlignment(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    FULL_WIDTH("Full Width"),
}

@Serializable
enum class MinimalWeatherStyle(val displayName: String) {
    COMPACT("Compact"),
    DETAILED("Detailed"),
}

@Serializable
enum class IconShapeStyle(val displayName: String) {
    ROUNDED_SQUARE("Rounded Square"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    TEARDROP("Teardrop"),
    SHARP("Sharp Square"),
}

@Serializable
enum class StatusBarIconMode(val displayName: String) {
    AUTO("Auto (Follow Theme)"),
    LIGHT("Light Icons"),
    DARK("Dark Icons"),
}

@Serializable
enum class AuthUnlockMethod(val displayName: String, val shortLabel: String) {
    ALL("Biometric + PIN", "All"),
    BIOMETRIC_ONLY("Biometric Only", "Biometric"),
    PIN_ONLY("PIN Only", "PIN Only"),
}

@Serializable
enum class UpdateCheckMode(val displayName: String, val intervalMs: Long) {
    MANUAL("Manual Only", Long.MAX_VALUE),
    AUTOMATIC("Automatic (Daily)", 24L * 60 * 60 * 1000),
    WEEKLY("Every 7 Days", 7L * 24 * 60 * 60 * 1000),
}

@Serializable
enum class SurfaceTintOption(val displayName: String, val colorHex: Long?) {
    THEME_DEFAULT("Theme Default", null),
    OLED_BLACK("OLED Black", 0xFF000000),
    HORIZON_MIDNIGHT("Horizon Midnight", 0xFF0F172A),
    COOL_SLATE("Cool Slate", 0xFF1E293B),
    WARM_CHARCOAL("Warm Charcoal", 0xFF1C1917),
    FROSTED_LIGHT("Frosted Light", 0xFFF4F6FA),
}

@Serializable
sealed interface GestureAction {
    val displayName: String

    @Serializable
    @SerialName("none")
    data object None : GestureAction {
        override val displayName: String = "None"
    }

    @Serializable
    @SerialName("open_drawer")
    data object OpenAppDrawer : GestureAction {
        override val displayName: String = "Open App Drawer"
    }

    @Serializable
    @SerialName("search_apps")
    data object SearchApps : GestureAction {
        override val displayName: String = "Search Apps"
    }

    @Serializable
    @SerialName("expand_notifications")
    data object ExpandNotifications : GestureAction {
        override val displayName: String = "Expand Notifications"
    }

    @Serializable
    @SerialName("lock_screen")
    data object LockScreen : GestureAction {
        override val displayName: String = "Lock Screen"
    }

    @Serializable
    @SerialName("toggle_work_profile")
    data object ToggleWorkProfile : GestureAction {
        override val displayName: String = "Pause / Resume Work Profile"
    }

    @Serializable
    @SerialName("toggle_focus_mode")
    data object ToggleFocusMode : GestureAction {
        override val displayName: String = "Toggle Focus Mode"
    }

    @Serializable
    @SerialName("open_settings")
    data object OpenSettings : GestureAction {
        override val displayName: String = "Horizon Settings"
    }

    @Serializable
    @SerialName("launch_app")
    data class LaunchApp(
        val appKey: String,
        val appLabel: String = "App",
    ) : GestureAction {
        override val displayName: String
            get() = "Launch $appLabel"
    }

    companion object {
        val standardOptions: List<GestureAction> = listOf(
            None,
            OpenAppDrawer,
            SearchApps,
            ExpandNotifications,
            LockScreen,
            ToggleWorkProfile,
            ToggleFocusMode,
            OpenSettings,
        )
    }
}

@Serializable
sealed interface HomeItem {
    val id: String
    val page: Int
    val col: Int
    val row: Int
    val colSpan: Int
    val rowSpan: Int

    @Serializable
    @SerialName("app")
    data class AppShortcut(
        override val id: String,
        override val page: Int,
        override val col: Int,
        override val row: Int,
        val appKey: String,
        val customLabel: String? = null,
        val swipeUpAction: GestureAction = GestureAction.None,
    ) : HomeItem {
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
    }

    @Serializable
    @SerialName("folder")
    data class FolderItem(
        override val id: String,
        override val page: Int,
        override val col: Int,
        override val row: Int,
        val name: String,
        val appKeys: List<String>,
        val swipeUpAction: GestureAction = GestureAction.None,
    ) : HomeItem {
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
    }

    @Serializable
    @SerialName("widget")
    data class WidgetItem(
        override val id: String,
        override val page: Int,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 4,
        override val rowSpan: Int = 2,
        val appWidgetId: Int,
        val providerComponent: String = "",
        val frameStyle: WidgetFrameStyle = WidgetFrameStyle.TRANSPARENT,
        val topAlign: Boolean = false,
    ) : HomeItem
}

@Serializable
sealed interface DockItem {
    val id: String
    val position: Int

    @Serializable
    @SerialName("dock_app")
    data class DockApp(
        override val id: String,
        override val position: Int,
        val appKey: String,
        val customLabel: String? = null,
        val swipeUpAction: GestureAction = GestureAction.None,
    ) : DockItem

    @Serializable
    @SerialName("dock_folder")
    data class DockFolder(
        override val id: String,
        override val position: Int,
        val name: String,
        val appKeys: List<String>,
        val swipeUpAction: GestureAction = GestureAction.None,
    ) : DockItem
}

@Serializable
data class IconOverride(
    val packPackage: String,
    val drawableName: String,
)

@Serializable
data class LauncherConfig(
    val schemaVersion: Int = 1,
    val homeLayoutMode: HomeLayoutMode = HomeLayoutMode.CLASSIC_GRID,
    val homeColumns: Int = 5,
    val homeRows: Int = 5,
    val pageCount: Int = 2,
    val dockColumns: Int = 5,
    val showDock: Boolean = true,
    val showDockLabels: Boolean = false,
    val transparentDock: Boolean = false,
    val drawerColumns: Int = 4,
    val drawerRows: Int = 5,
    val drawerIconSize: IconSizeOption = IconSizeOption.MEDIUM,
    val drawerIconScalePercent: Int = 100,
    val drawerScrollDirection: DrawerScrollDirection = DrawerScrollDirection.VERTICAL,
    val drawerViewMode: DrawerViewMode = DrawerViewMode.GRID,
    val showDrawerSearchBar: Boolean = true,
    val showDrawerFrequentApps: Boolean = true,
    val showHomeLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val showHomeSearchBar: Boolean = true,
    val searchBarPlacement: SearchBarPlacement = SearchBarPlacement.TOP,
    val homeHorizontalPadding: PaddingOption = PaddingOption.SMALL,
    val homeVerticalPadding: PaddingOption = PaddingOption.SMALL,
    val wallpaperScrolling: Boolean = true,
    val infiniteScrolling: Boolean = false,
    val lockHomeRotation: Boolean = true,
    val lockHomeLayout: Boolean = false,
    val pageIndicatorStyle: PageIndicatorStyle = PageIndicatorStyle.DOTS,
    val addNewAppsToHome: Boolean = false,
    val widgetCornerStyle: WidgetCornerStyle = WidgetCornerStyle.ROUNDED,
    val iconShape: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    val wallpaperDimPercent: Int = 0,
    val statusBarIconMode: StatusBarIconMode = StatusBarIconMode.AUTO,
    val drawerBgTint: SurfaceTintOption = SurfaceTintOption.THEME_DEFAULT,
    val drawerBgOpacityPercent: Int = 96,
    val dockBgTint: SurfaceTintOption = SurfaceTintOption.THEME_DEFAULT,
    val folderBgTint: SurfaceTintOption = SurfaceTintOption.THEME_DEFAULT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val iconSize: IconSizeOption = IconSizeOption.MEDIUM,
    val homeIconScalePercent: Int = 100,
    val iconPackPackage: String? = null,
    val iconPackMaskUnthemed: Boolean = true,
    val customAppIcons: Map<String, IconOverride> = emptyMap(),
    val focusModeEnabled: Boolean = false,
    val focusModeHideBadges: Boolean = true,
    val focusModeMinimalDrawer: Boolean = true,
    val focusBlockedAppKeys: Set<String> = emptySet(),
    val lockedAppKeys: Set<String> = emptySet(),
    val appLockUseBiometric: Boolean = true,
    val appLockAuthMethod: AuthUnlockMethod = AuthUnlockMethod.ALL,
    val appLockPinHash: String? = null,
    val kidsModeFeatureEnabled: Boolean = false,
    val kidsModeEnabled: Boolean = false,
    val kidsAllowedAppKeys: Set<String> = emptySet(),
    val kidsModeUseBiometric: Boolean = true,
    val kidsModeAuthMethod: AuthUnlockMethod = AuthUnlockMethod.ALL,
    val kidsModePinHash: String? = null,
    val kidsModeHideStatusBar: Boolean = false,
    // Dedicated Minimal List Home settings
    val minimalFavoriteAppKeys: List<String> = emptyList(),
    val minimalMaxFavorites: Int = 8,
    val minimalShowIcons: Boolean = true,
    val minimalShowClock: Boolean = true,
    val minimalShowDate: Boolean = true,
    val minimalClockFormat: MinimalClockFormat = MinimalClockFormat.SYSTEM,
    val minimalClockSize: MinimalClockSize = MinimalClockSize.NORMAL,
    val minimalAlignment: MinimalAlignment = MinimalAlignment.LEFT,
    val minimalVerticalPosition: MinimalVerticalPosition = MinimalVerticalPosition.CENTER,
    val minimalScrubberSide: MinimalScrubberSide = MinimalScrubberSide.RIGHT,
    val minimalTextSize: MinimalTextSize = MinimalTextSize.MEDIUM,
    val minimalRowSpacing: MinimalRowSpacing = MinimalRowSpacing.NORMAL,
    val minimalShowBottomBar: Boolean = true,
    val minimalShowEmbeddedNotifications: Boolean = true,
    val minimalScrollToAllApps: Boolean = true,
    val minimalShowMediaCard: Boolean = true,
    val minimalShowTodayInfo: Boolean = true,
    val minimalFontStyle: MinimalFontStyle = MinimalFontStyle.DEFAULT,
    val minimalClockWeight: MinimalClockWeight = MinimalClockWeight.LIGHT,
    val minimalClockStyle: MinimalClockStyle = MinimalClockStyle.CLASSIC,
    val minimalClockAlignment: MinimalClockAlignment = MinimalClockAlignment.LEFT,
    val minimalHideStatusBar: Boolean = false,
    val minimalIconScalePercent: Int = 100,
    val minimalShowWeather: Boolean = true,
    val minimalWeatherStyle: MinimalWeatherStyle = MinimalWeatherStyle.COMPACT,
    val minimalWeatherShowCity: Boolean = false,
    val hideStatusBar: Boolean = false,
    val minimalScrimPercent: Int = 35,
    val showWorkProfileHomePill: Boolean = false,
    val updateCheckMode: UpdateCheckMode = UpdateCheckMode.WEEKLY,
    val lastUpdateCheckMs: Long = 0L,
    val badgeStyle: BadgeStyle = BadgeStyle.DOT,
    val swipeUpAction: GestureAction = GestureAction.OpenAppDrawer,
    val swipeDownAction: GestureAction = GestureAction.ExpandNotifications,
    val doubleTapAction: GestureAction = GestureAction.LockScreen,
    val faceDownAutoLock: Boolean = false,
    val hiddenAppKeys: Set<String> = emptySet(),
    val appLaunchCounts: Map<String, Int> = emptyMap(),
    val homeItems: List<HomeItem> = emptyList(),
    val dockItems: List<DockItem> = emptyList(),
    val isInitialized: Boolean = false,
)
