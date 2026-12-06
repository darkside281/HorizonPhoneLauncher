package com.clearhome.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearhome.launcher.data.AppRepository
import com.clearhome.launcher.data.HorizonWeatherBridge
import com.clearhome.launcher.data.rememberCompanionWeather
import com.clearhome.launcher.model.DockItem
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.model.HomeLayoutMode
import com.clearhome.launcher.model.LauncherConfig
import com.clearhome.launcher.model.MinimalAlignment
import com.clearhome.launcher.model.MinimalClockAlignment
import com.clearhome.launcher.model.MinimalClockFormat
import com.clearhome.launcher.model.MinimalClockSize
import com.clearhome.launcher.model.MinimalClockStyle
import com.clearhome.launcher.model.MinimalClockWeight
import com.clearhome.launcher.model.MinimalFontStyle
import com.clearhome.launcher.model.MinimalRowSpacing
import com.clearhome.launcher.model.MinimalScrubberSide
import com.clearhome.launcher.model.MinimalTextSize
import com.clearhome.launcher.model.MinimalVerticalPosition
import com.clearhome.launcher.model.MinimalWeatherStyle
import kotlin.math.roundToInt

private enum class MinimalSettingsTab(val label: String) {
    CLOCK("Clock"),
    FAVORITES("Favorites"),
    LAYOUT("Layout"),
    FEATURES("Features"),
}

/**
 * Dedicated settings page for Minimal List Home, with a pinned live preview at the top
 * and clean tabbed sections for Clock, Favorites, Layout, and Features.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinimalHomeSettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
    onSwitchedToClassicGrid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val appsByKey by viewModel.appsByKey.collectAsState()
    val weatherInstalled = remember { HorizonWeatherBridge.isInstalled(context) }
    val liveWeather by rememberCompanionWeather(enabled = weatherInstalled && config.minimalShowWeather)
    var activeTab by remember { mutableStateOf(MinimalSettingsTab.CLOCK) }
    var favSearch by remember { mutableStateOf("") }

    val selectedFavKeys = remember(config.minimalFavoriteAppKeys, config.dockItems, config.homeItems) {
        if (config.minimalFavoriteAppKeys.isNotEmpty()) {
            config.minimalFavoriteAppKeys
        } else {
            buildList {
                config.dockItems.sortedBy { it.position }.forEach { item ->
                    if (item is DockItem.DockApp) add(item.appKey)
                }
                config.homeItems.filter { it.page == 0 }.sortedWith(compareBy({ it.row }, { it.col })).forEach { item ->
                    if (item is HomeItem.AppShortcut && item.appKey !in this) add(item.appKey)
                }
            }
        }
    }
    val selectedFavSet = remember(selectedFavKeys) { selectedFavKeys.toSet() }
    val filteredPinnedKeys = remember(selectedFavKeys, appsByKey, favSearch) {
        val q = favSearch.trim()
        if (q.isBlank()) selectedFavKeys
        else selectedFavKeys.filter { key -> appsByKey[key]?.label?.contains(q, ignoreCase = true) == true }
    }
    val filteredOtherApps = remember(allApps, selectedFavSet, favSearch) {
        val q = favSearch.trim()
        allApps.filter { it.key !in selectedFavSet && it.key != AppRepository.HORIZON_SETTINGS_KEY }
            .let { list -> if (q.isBlank()) list else list.filter { it.label.contains(q, ignoreCase = true) } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Minimal List Home") },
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
                .padding(innerPadding),
        ) {
            // Pinned Live Minimal List Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                MinimalLivePreviewCard(
                    config = config,
                    weatherPreviewText = if (weatherInstalled && config.minimalShowWeather) {
                        liveWeather?.let { w -> "${HorizonWeatherBridge.conditionGlyph(w.conditionCode, w.isDay)} ${w.tempDisplay}" }
                            ?: "☀ 14°C"
                    } else null,
                )
            }

            // Segmented Category Tabs directly under the Live Preview
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MinimalSettingsTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeTab = tab },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeTab) {
                    MinimalSettingsTab.CLOCK -> {
                        item {
                            MinimalSettingsCard(title = "Header Elements") {
                                MinimalSwitchRow(
                                    title = "Show Clock",
                                    checked = config.minimalShowClock,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowClock = on) } },
                                )
                                MinimalSwitchRow(
                                    title = "Show Date",
                                    checked = config.minimalShowDate,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowDate = on) } },
                                )
                                MinimalSwitchRow(
                                    title = "Show Today Info (Next Alarm & Battery)",
                                    subtitle = "100% local status strip right below the date",
                                    checked = config.minimalShowTodayInfo,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowTodayInfo = on) } },
                                )
                                HorizontalDivider()
                                MinimalSwitchRow(
                                    title = "Hide Status Bar",
                                    subtitle = "Full-screen look in Minimal List — automatically shows battery % under your clock (status bar returns in Classic Grid)",
                                    checked = config.minimalHideStatusBar,
                                    onCheckedChange = { hide -> viewModel.updateConfig { it.copy(minimalHideStatusBar = hide) } },
                                )
                            }
                        }
                        if (config.minimalShowClock) {
                            item {
                                MinimalSettingsCard(title = "Clock Style & Placement") {
                                    MinimalChoiceRow(
                                        label = "Clock Style",
                                        options = MinimalClockStyle.entries,
                                        selected = config.minimalClockStyle,
                                        labelOf = { it.displayName },
                                        onSelect = { st -> viewModel.updateConfig { it.copy(minimalClockStyle = st) } },
                                    )
                                    MinimalChoiceRow(
                                        label = "Clock Alignment",
                                        options = MinimalClockAlignment.entries,
                                        selected = config.minimalClockAlignment,
                                        labelOf = { it.displayName },
                                        onSelect = { align -> viewModel.updateConfig { it.copy(minimalClockAlignment = align) } },
                                    )
                                    HorizontalDivider()
                                    MinimalChoiceRow(
                                        label = "Clock Format",
                                        options = MinimalClockFormat.entries,
                                        selected = config.minimalClockFormat,
                                        labelOf = { it.displayName },
                                        onSelect = { fmt -> viewModel.updateConfig { it.copy(minimalClockFormat = fmt) } },
                                    )
                                    MinimalChoiceRow(
                                        label = "Clock Size",
                                        options = MinimalClockSize.entries,
                                        selected = config.minimalClockSize,
                                        labelOf = { it.displayName },
                                        onSelect = { sz -> viewModel.updateConfig { it.copy(minimalClockSize = sz) } },
                                    )
                                    MinimalChoiceRow(
                                        label = "Clock Weight",
                                        options = MinimalClockWeight.entries,
                                        selected = config.minimalClockWeight,
                                        labelOf = { it.displayName },
                                        onSelect = { w -> viewModel.updateConfig { it.copy(minimalClockWeight = w) } },
                                    )
                                }
                            }
                        }
                        item {
                            MinimalSettingsCard(title = "Typography") {
                                MinimalChoiceRow(
                                    label = "Font Style",
                                    options = MinimalFontStyle.entries,
                                    selected = config.minimalFontStyle,
                                    labelOf = { it.displayName },
                                    onSelect = { f -> viewModel.updateConfig { it.copy(minimalFontStyle = f) } },
                                )
                            }
                        }
                        if (weatherInstalled) {
                            item {
                                MinimalSettingsCard(title = "Horizon Weather Companion") {
                                    MinimalSwitchRow(
                                        title = "Show Weather by Clock",
                                        subtitle = liveWeather?.let { "Live from Horizon Weather: ${it.tempDisplay} ${it.conditionShort}" }
                                            ?: "Auto-detected Horizon Weather — zero network permission in launcher",
                                        checked = config.minimalShowWeather,
                                        onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowWeather = on) } },
                                    )
                                    if (config.minimalShowWeather) {
                                        HorizontalDivider()
                                        MinimalChoiceRow(
                                            label = "Weather Detail",
                                            options = MinimalWeatherStyle.entries,
                                            selected = config.minimalWeatherStyle,
                                            labelOf = { it.displayName },
                                            onSelect = { st -> viewModel.updateConfig { it.copy(minimalWeatherStyle = st) } },
                                        )
                                        MinimalSwitchRow(
                                            title = "Show City Name",
                                            subtitle = "Display your current Horizon Weather location under the clock",
                                            checked = config.minimalWeatherShowCity,
                                            onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalWeatherShowCity = on) } },
                                        )
                                        OutlinedButton(
                                            onClick = { HorizonWeatherBridge.openWeatherApp(context) },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { Text("Open Horizon Weather") }
                                    }
                                }
                            }
                        }
                    }

                    MinimalSettingsTab.FAVORITES -> {
                        item {
                            MinimalSettingsCard(title = "Display") {
                                MinimalSwitchRow(
                                    title = "Show App Icons",
                                    subtitle = "Turn off for pure text-only minimal mode",
                                    checked = config.minimalShowIcons,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowIcons = on) } },
                                )
                                if (config.minimalFavoriteAppKeys.isEmpty()) {
                                    HorizontalDivider()
                                    MinimalSliderRow(
                                        label = "Max Auto-Filled Apps",
                                        value = config.minimalMaxFavorites.coerceIn(4, 20),
                                        range = 4..20,
                                        onValueChange = { n -> viewModel.updateConfig { it.copy(minimalMaxFavorites = n) } },
                                    )
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = favSearch,
                                onValueChange = { favSearch = it },
                                placeholder = { Text("Search apps to pin or unpin...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (favSearch.isNotEmpty()) {
                                        IconButton(onClick = { favSearch = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (filteredPinnedKeys.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Pinned Order (${selectedFavKeys.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                            items(filteredPinnedKeys, key = { "fav_$it" }) { key ->
                                val app = appsByKey[key] ?: return@items
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    app.icon?.let { bmp ->
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { viewModel.moveMinimalFavorite(key, -1) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.moveMinimalFavorite(key, 1) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                    Checkbox(
                                        checked = true,
                                        onCheckedChange = { viewModel.toggleMinimalFavorite(key) },
                                    )
                                }
                            }
                        }
                        if (filteredOtherApps.isNotEmpty()) {
                            item {
                                Text(
                                    text = "All Other Apps",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                                )
                            }
                            items(filteredOtherApps, key = { "other_${it.key}" }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .clickable { viewModel.toggleMinimalFavorite(app.key) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    app.icon?.let { bmp ->
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Checkbox(
                                        checked = false,
                                        onCheckedChange = { viewModel.toggleMinimalFavorite(app.key) },
                                    )
                                }
                            }
                        }
                    }

                    MinimalSettingsTab.LAYOUT -> {
                        item {
                            MinimalSettingsCard(title = "One-Handed Reach & Alignment") {
                                MinimalChoiceRow(
                                    label = "Alphabet Scrubber",
                                    options = MinimalScrubberSide.entries,
                                    selected = config.minimalScrubberSide,
                                    labelOf = { it.displayName },
                                    onSelect = { side -> viewModel.updateConfig { it.copy(minimalScrubberSide = side) } },
                                )
                                HorizontalDivider()
                                MinimalChoiceRow(
                                    label = "List Alignment",
                                    options = MinimalAlignment.entries,
                                    selected = config.minimalAlignment,
                                    labelOf = { it.displayName },
                                    onSelect = { align -> viewModel.updateConfig { it.copy(minimalAlignment = align) } },
                                )
                                MinimalChoiceRow(
                                    label = "Vertical Position",
                                    options = MinimalVerticalPosition.entries,
                                    selected = config.minimalVerticalPosition,
                                    labelOf = { it.displayName },
                                    onSelect = { pos -> viewModel.updateConfig { it.copy(minimalVerticalPosition = pos) } },
                                )
                            }
                        }
                        item {
                            MinimalSettingsCard(title = "Sizing & Backdrop") {
                                MinimalChoiceRow(
                                    label = "App Label Size",
                                    options = MinimalTextSize.entries,
                                    selected = config.minimalTextSize,
                                    labelOf = { it.displayName },
                                    onSelect = { sz -> viewModel.updateConfig { it.copy(minimalTextSize = sz) } },
                                )
                                MinimalChoiceRow(
                                    label = "Row Spacing",
                                    options = MinimalRowSpacing.entries,
                                    selected = config.minimalRowSpacing,
                                    labelOf = { it.displayName },
                                    onSelect = { sp -> viewModel.updateConfig { it.copy(minimalRowSpacing = sp) } },
                                )
                                if (config.minimalShowIcons) {
                                    HorizontalDivider()
                                    MinimalSliderRow(
                                        label = "App Icon Size",
                                        value = config.minimalIconScalePercent.coerceIn(70, 125),
                                        range = 70..125,
                                        suffix = "%",
                                        onValueChange = { pct -> viewModel.updateConfig { it.copy(minimalIconScalePercent = pct) } },
                                    )
                                }
                                HorizontalDivider()
                                MinimalSliderRow(
                                    label = "Background Overlay Darkness",
                                    value = config.minimalScrimPercent.coerceIn(0, 85),
                                    range = 0..85,
                                    suffix = "%",
                                    onValueChange = { pct -> viewModel.updateConfig { it.copy(minimalScrimPercent = pct) } },
                                )
                            }
                        }
                    }

                    MinimalSettingsTab.FEATURES -> {
                        item {
                            MinimalSettingsCard(title = "Smart Cards & Notifications") {
                                MinimalSwitchRow(
                                    title = "Auto-Hiding Media Card",
                                    subtitle = "Shows playback controls below the clock only while music or podcasts play",
                                    checked = config.minimalShowMediaCard,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowMediaCard = on) } },
                                )
                                HorizontalDivider()
                                MinimalSwitchRow(
                                    title = "Embedded Notifications & Inline Reply",
                                    subtitle = "Read and reply to messages right under your favorites (requires Notification Access)",
                                    checked = config.minimalShowEmbeddedNotifications,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowEmbeddedNotifications = on) } },
                                )
                            }
                        }
                        item {
                            MinimalSettingsCard(title = "Navigation & Controls") {
                                MinimalSwitchRow(
                                    title = "Scroll Up for All Apps",
                                    subtitle = "Scroll up on Favorites to browse all apps inline (turn off to keep screen fixed to Favorites)",
                                    checked = config.minimalScrollToAllApps,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalScrollToAllApps = on) } },
                                )
                                HorizontalDivider()
                                MinimalSwitchRow(
                                    title = "Show Bottom Search & Settings Bar",
                                    subtitle = "When hidden, long-press empty space for Settings or swipe up for Drawer",
                                    checked = config.minimalShowBottomBar,
                                    onCheckedChange = { on -> viewModel.updateConfig { it.copy(minimalShowBottomBar = on) } },
                                )
                            }
                        }
                        item {
                            MinimalSettingsCard(title = "Home Layout Mode") {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateConfig { it.copy(homeLayoutMode = HomeLayoutMode.CLASSIC_GRID, hideStatusBar = false) }
                                        onSwitchedToClassicGrid()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("Switch Back to Classic Grid") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalLivePreviewCard(
    config: LauncherConfig,
    weatherPreviewText: String? = null,
) {
    val scrimAlpha = (config.minimalScrimPercent.coerceIn(0, 85) / 100f)
    val previewFont = when (config.minimalFontStyle) {
        MinimalFontStyle.DEFAULT -> FontFamily.Default
        MinimalFontStyle.SERIF -> FontFamily.Serif
        MinimalFontStyle.MONOSPACE -> FontFamily.Monospace
    }
    val previewClockWeight = when (config.minimalClockWeight) {
        MinimalClockWeight.THIN -> FontWeight.Thin
        MinimalClockWeight.LIGHT -> FontWeight.Light
        MinimalClockWeight.REGULAR -> FontWeight.Normal
        MinimalClockWeight.BOLD -> FontWeight.Bold
    }
    val colAlign = when (config.minimalAlignment) {
        MinimalAlignment.LEFT -> Alignment.Start
        MinimalAlignment.CENTER -> Alignment.CenterHorizontally
        MinimalAlignment.RIGHT -> Alignment.End
    }
    val vArr = when (config.minimalVerticalPosition) {
        MinimalVerticalPosition.TOP -> Arrangement.spacedBy((config.minimalRowSpacing.dp / 3).coerceAtLeast(2).dp, Alignment.Top)
        MinimalVerticalPosition.CENTER -> Arrangement.spacedBy((config.minimalRowSpacing.dp / 3).coerceAtLeast(2).dp, Alignment.CenterVertically)
        MinimalVerticalPosition.BOTTOM -> Arrangement.spacedBy((config.minimalRowSpacing.dp / 3).coerceAtLeast(2).dp, Alignment.Bottom)
    }
    val sampleApps = listOf(
        "Phone" to Color(0xFF22C55E),
        "Messages" to Color(0xFF3B82F6),
        "Camera" to Color(0xFFEC4899),
        "Maps" to Color(0xFF10B981),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1D2847), Color(0xFF332152), Color(0xFF141B2D)),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha)),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (config.minimalScrubberSide == MinimalScrubberSide.LEFT) {
                MiniScrubberPreview()
                Spacer(Modifier.width(8.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = colAlign,
            ) {
                val clockHeaderAlign = when (config.minimalClockAlignment) {
                    MinimalClockAlignment.LEFT -> Alignment.Start
                    MinimalClockAlignment.CENTER, MinimalClockAlignment.FULL_WIDTH -> Alignment.CenterHorizontally
                    MinimalClockAlignment.RIGHT -> Alignment.End
                }
                val hasIntegratedMeta = config.minimalClockStyle == MinimalClockStyle.EDITORIAL ||
                    config.minimalClockStyle == MinimalClockStyle.HORIZON
                val isFullWidthNonIntegrated = config.minimalClockAlignment == MinimalClockAlignment.FULL_WIDTH &&
                    !hasIntegratedMeta &&
                    config.minimalShowClock &&
                    config.minimalShowDate
                val timeLabel = if (config.minimalClockFormat == MinimalClockFormat.H12) "9:41 AM" else "09:41"
                if (isFullWidthNonIntegrated) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = if (config.minimalClockStyle == MinimalClockStyle.STACKED) Alignment.CenterVertically else Alignment.Bottom,
                    ) {
                        when (config.minimalClockStyle) {
                            MinimalClockStyle.CLASSIC -> {
                                Text(
                                    text = timeLabel,
                                    fontSize = (config.minimalClockSize.sp * 0.42f).sp,
                                    fontWeight = previewClockWeight,
                                    fontFamily = previewFont,
                                    color = Color.White,
                                )
                            }
                            MinimalClockStyle.DUAL_TONE -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("09", fontSize = (config.minimalClockSize.sp * 0.46f).sp, fontWeight = FontWeight.SemiBold, fontFamily = previewFont, color = Color.White)
                                    Text("41", fontSize = (config.minimalClockSize.sp * 0.46f).sp, fontWeight = FontWeight.Light, fontFamily = previewFont, color = Color.White.copy(alpha = 0.55f))
                                }
                            }
                            MinimalClockStyle.STACKED -> {
                                Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy((-4).dp)) {
                                    Text("09", fontSize = (config.minimalClockSize.sp * 0.38f).sp, fontWeight = previewClockWeight, fontFamily = previewFont, color = Color.White)
                                    Text("41", fontSize = (config.minimalClockSize.sp * 0.38f).sp, fontWeight = previewClockWeight, fontFamily = previewFont, color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                            MinimalClockStyle.EDITORIAL, MinimalClockStyle.HORIZON -> {}
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("DEC 06", fontSize = 10.sp, fontFamily = previewFont, color = Color.White.copy(alpha = 0.88f))
                            if (config.minimalShowTodayInfo || config.minimalHideStatusBar) {
                                Text("07:00 • 88%", fontSize = 8.sp, fontFamily = previewFont, color = Color.White.copy(alpha = 0.72f))
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = clockHeaderAlign,
                    ) {
                        if (config.minimalShowClock) {
                            when (config.minimalClockStyle) {
                                MinimalClockStyle.CLASSIC -> {
                                    Text(
                                        text = timeLabel,
                                        fontSize = (config.minimalClockSize.sp * 0.42f).sp,
                                        fontWeight = previewClockWeight,
                                        fontFamily = previewFont,
                                        color = Color.White,
                                    )
                                }
                                MinimalClockStyle.HORIZON -> {
                                    val fullWidth = config.minimalClockAlignment == MinimalClockAlignment.FULL_WIDTH
                                    val accent = MaterialTheme.colorScheme.primary
                                    val lineBrush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, accent.copy(alpha = 0.9f), Color.White, accent.copy(alpha = 0.9f), Color.Transparent),
                                    )
                                    Column(
                                        modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                                        horizontalAlignment = clockHeaderAlign,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = timeLabel,
                                            fontSize = (config.minimalClockSize.sp * 0.44f).sp,
                                            fontWeight = previewClockWeight,
                                            fontFamily = previewFont,
                                            letterSpacing = 1.sp,
                                            color = Color.White,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(86.dp))
                                                .height(1.5.dp)
                                                .clip(CircleShape)
                                                .background(lineBrush),
                                        )
                                        Text(
                                            text = if (weatherPreviewText != null) "SUN • DEC 06 • 88% • $weatherPreviewText" else "SUN • DEC 06 • 88%",
                                            fontSize = 7.5.sp,
                                            fontFamily = previewFont,
                                            letterSpacing = 1.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                                MinimalClockStyle.DUAL_TONE -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("09", fontSize = (config.minimalClockSize.sp * 0.46f).sp, fontWeight = FontWeight.SemiBold, fontFamily = previewFont, color = Color.White)
                                        Text("41", fontSize = (config.minimalClockSize.sp * 0.46f).sp, fontWeight = FontWeight.Light, fontFamily = previewFont, color = Color.White.copy(alpha = 0.55f))
                                    }
                                }
                                MinimalClockStyle.EDITORIAL -> {
                                    val fullWidth = config.minimalClockAlignment == MinimalClockAlignment.FULL_WIDTH
                                    Box(
                                        modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "SUN",
                                            fontSize = if (fullWidth) 34.sp else 30.sp,
                                            fontWeight = FontWeight.ExtraLight,
                                            fontFamily = previewFont,
                                            letterSpacing = if (fullWidth) 5.sp else 4.sp,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1,
                                            softWrap = false,
                                            style = TextStyle(
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            modifier = Modifier
                                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                                .drawWithContent {
                                                    drawContent()
                                                    val bandHeight = (size.height * 0.36f).coerceAtLeast(11.dp.toPx())
                                                    val topY = (size.height - bandHeight) / 2f
                                                    drawRect(
                                                        color = Color.Black,
                                                        topLeft = Offset(0f, topY),
                                                        size = Size(size.width, bandHeight),
                                                        blendMode = BlendMode.DstOut,
                                                    )
                                                    val ruleColor = Color.White.copy(alpha = 0.28f)
                                                    val ruleH = 0.6.dp.toPx()
                                                    drawRect(color = ruleColor, topLeft = Offset(0f, topY), size = Size(size.width, ruleH))
                                                    drawRect(color = ruleColor, topLeft = Offset(0f, topY + bandHeight - ruleH), size = Size(size.width, ruleH))
                                                },
                                        )
                                        Row(
                                            modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                                            horizontalArrangement = if (fullWidth) Arrangement.SpaceEvenly else Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val previewItems = buildList {
                                                add(timeLabel)
                                                add("DEC 06")
                                                add("88%")
                                                if (weatherPreviewText != null) add(weatherPreviewText)
                                            }
                                            previewItems.forEach { item ->
                                                Text(
                                                    text = item,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = previewFont,
                                                    letterSpacing = 0.8.sp,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                                MinimalClockStyle.STACKED -> {
                                    Column(horizontalAlignment = clockHeaderAlign, verticalArrangement = Arrangement.spacedBy((-4).dp)) {
                                        Text("09", fontSize = (config.minimalClockSize.sp * 0.38f).sp, fontWeight = previewClockWeight, fontFamily = previewFont, color = Color.White)
                                        Text("41", fontSize = (config.minimalClockSize.sp * 0.38f).sp, fontWeight = previewClockWeight, fontFamily = previewFont, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                        if (config.minimalShowDate && !hasIntegratedMeta) {
                            val baseDate = if (config.minimalShowTodayInfo || config.minimalHideStatusBar) "Sun, 6 Dec  •  88%" else "Sunday, 6 December"
                            Text(
                                text = if (weatherPreviewText != null) "$baseDate  •  $weatherPreviewText" else baseDate,
                                fontSize = 10.sp,
                                fontFamily = previewFont,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = vArr,
                    horizontalAlignment = colAlign,
                ) {
                    sampleApps.forEach { (name, dotColor) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val previewIconDp = (14f * config.minimalIconScalePercent.coerceIn(70, 125) / 100f).dp
                            if (config.minimalShowIcons && config.minimalAlignment != MinimalAlignment.RIGHT) {
                                Box(
                                    modifier = Modifier
                                        .size(previewIconDp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(dotColor),
                                )
                            }
                            Text(
                                text = name,
                                fontSize = (config.minimalTextSize.sp * 0.65f).sp,
                                fontFamily = previewFont,
                                color = Color.White,
                            )
                            if (config.minimalShowIcons && config.minimalAlignment == MinimalAlignment.RIGHT) {
                                Box(
                                    modifier = Modifier
                                        .size(previewIconDp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(dotColor),
                                )
                            }
                        }
                    }
                }
                if (config.minimalShowBottomBar) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                            Text("Search", fontSize = 9.sp, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                            Text("Settings", fontSize = 9.sp, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
            }
            if (config.minimalScrubberSide == MinimalScrubberSide.RIGHT) {
                Spacer(Modifier.width(8.dp))
                MiniScrubberPreview()
            }
        }
    }
}

@Composable
private fun MiniScrubberPreview() {
    Column(
        modifier = Modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        listOf("★", "A", "G", "M", "S", "Z").forEach { ch ->
            Text(ch, fontSize = 8.sp, color = Color.White.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun MinimalSettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun MinimalSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MinimalSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    suffix: String = "",
    onValueChange: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$value$suffix", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
        )
    }
}

@Composable
private fun <T> MinimalChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val rows = if (options.size > 4) options.chunked(3) else listOf(options)
        rows.forEach { rowOpts ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowOpts.forEach { opt ->
                    val isSelected = opt == selected
                    if (isSelected) {
                        FilledTonalButton(
                            onClick = { onSelect(opt) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(labelOf(opt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSelect(opt) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(labelOf(opt), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
