package com.clearhome.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.model.DockItem
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.model.IconShapeStyle
import com.clearhome.launcher.ui.components.rememberDrawableBitmap
import com.clearhome.launcher.ui.components.toComposeShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * One-handed Minimal List Home Screen with live Clock/Date header, vertical Favorites list,
 * and an interactive right-edge A–Z alphabet scrubber that reveals the full scrollable app list inline.
 */
@Composable
fun MinimalHomeScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val config by viewModel.config.collectAsState()
    val visibleApps by viewModel.visibleApps.collectAsState()
    val appsByKey by viewModel.appsByKey.collectAsState()
    val workState by viewModel.workProfileState.collectAsState()
    val badgeCounts by viewModel.badgeCounts.collectAsState()

    val effectiveBadgeStyle = if (config.focusModeEnabled && config.focusModeHideBadges) {
        BadgeStyle.OFF
    } else config.badgeStyle

    var showingAllApps by remember { mutableStateOf(false) }
    var scrubbingLetter by remember { mutableStateOf<String?>(null) }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Keep clock/date updated cleanly
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    // Pressing Back while browsing all apps returns cleanly to Favorites
    BackHandler(enabled = showingAllApps) {
        showingAllApps = false
        scrubbingLetter = null
    }

    // Build Favorites list from Dock + Page 0 shortcuts (deduplicated)
    val favoriteKeys = remember(config.dockItems, config.homeItems) {
        val keys = linkedSetOf<String>()
        config.dockItems.sortedBy { it.position }.forEach { item ->
            if (item is DockItem.DockApp) keys.add(item.appKey)
        }
        config.homeItems.filter { it.page == 0 }.sortedWith(compareBy({ it.row }, { it.col })).forEach { item ->
            if (item is HomeItem.AppShortcut) keys.add(item.appKey)
        }
        keys
    }

    val favoriteApps = remember(favoriteKeys, appsByKey, config.focusModeEnabled, config.focusBlockedAppKeys) {
        favoriteKeys.mapNotNull { appsByKey[it] }
            .filterNot { config.focusModeEnabled && it.key in config.focusBlockedAppKeys }
            .take(10)
    }

    val availableLetters = remember(visibleApps) {
        val letters = visibleApps.mapNotNull {
            it.label.firstOrNull()?.uppercaseChar()?.takeIf(Char::isLetter)?.toString()
        }.distinct().sorted()
        listOf("★") + letters
    }

    val timeStr = remember(currentTimeMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val dateStr = remember(currentTimeMillis) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val iconSizeDp = (40f * config.homeIconScalePercent.coerceIn(70, 125) / 100f).dp

    val baseDim = (config.wallpaperDimPercent.coerceIn(0, 65) / 100f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = (if (showingAllApps) 0.72f else 0.25f + baseDim * 0.6f).coerceAtMost(0.92f)),
                        Color.Black.copy(alpha = (if (showingAllApps) 0.86f else 0.45f + baseDim * 0.6f).coerceAtMost(0.96f)),
                    )
                )
            )
            .pointerInput(config.doubleTapAction) {
                detectTapGestures(
                    onDoubleTap = { viewModel.executeGesture(config.doubleTapAction) },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left / Main vertical column: Clock + Favorites OR Full A–Z App List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 24.dp, end = 8.dp),
            ) {
                if (!showingAllApps) {
                    Spacer(modifier = Modifier.height(36.dp))

                    // Clean Clock & Date Header
                    Text(
                        text = timeStr,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        style = MaterialTheme.typography.displayMedium.copy(
                            shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 6f)
                        ),
                    )
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White.copy(alpha = 0.88f),
                            shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 4f),
                        ),
                    )

                    // Optional Focus / Work Profile status pills
                    if ((workState.hasWorkProfile && config.showWorkProfileHomePill) || config.focusModeEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                    Spacer(modifier = Modifier.height(28.dp))

                    // Vertical Favorites List
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(favoriteApps, key = { it.key }) { app ->
                            MinimalAppRow(
                                entry = app,
                                iconSizeDp = iconSizeDp,
                                iconShape = config.iconShape,
                                showLabel = config.showHomeLabels,
                                isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                badgeStyle = effectiveBadgeStyle,
                                onClick = { viewModel.launchApp(app) },
                                onLongClick = { menuApp = app },
                            )
                        }
                    }
                } else {
                    // Full Alphabetical Scrollable App List (triggered by touching the A–Z edge scrubber)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "All Apps",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        IconButton(onClick = { showingAllApps = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Back to Favorites", tint = Color.White)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(visibleApps, key = { it.key }) { app ->
                            MinimalAppRow(
                                entry = app,
                                iconSizeDp = iconSizeDp,
                                iconShape = config.iconShape,
                                showLabel = true,
                                isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                badgeStyle = effectiveBadgeStyle,
                                onClick = {
                                    showingAllApps = false
                                    viewModel.launchApp(app)
                                },
                                onLongClick = { menuApp = app },
                            )
                        }
                    }
                }

                // Bottom quick bar: Search & Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { viewModel.openDrawer(focusSearch = true) },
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

            // Right-edge Interactive ★ + A–Z Alphabet Scrubber
            BoxWithConstraints(
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .padding(vertical = 56.dp, horizontal = 2.dp),
            ) {
                val railHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                fun handleRailTouch(yPx: Float) {
                    if (availableLetters.isEmpty()) return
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
                            }
                        }
                        .pointerInput(availableLetters, railHeightPx) {
                            detectVerticalDragGestures(
                                onDragStart = { offset -> handleRailTouch(offset.y) },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    handleRailTouch(change.position.y)
                                },
                                onDragEnd = { scrubbingLetter = null },
                                onDragCancel = { scrubbingLetter = null },
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    availableLetters.forEach { letter ->
                        val active = scrubbingLetter == letter
                        Text(
                            text = letter,
                            fontSize = if (active) 14.sp else 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.78f),
                        )
                    }
                }
            }
        }

        // Floating letter bubble while gliding along the A–Z edge
        if (scrubbingLetter != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 52.dp)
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

    // Long-press app options (with native App Shortcuts & Pin/Unpin Favorite)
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
                    if (!config.lockHomeLayout) {
                        FilledTonalButton(
                            onClick = {
                                if (isFavorite) {
                                    config.dockItems.filterIsInstance<DockItem.DockApp>()
                                        .filter { it.appKey == app.key }
                                        .forEach { viewModel.removeDockItem(it.id) }
                                    config.homeItems.filterIsInstance<HomeItem.AppShortcut>()
                                        .filter { it.appKey == app.key }
                                        .forEach { viewModel.removeHomeItem(it.id) }
                                    viewModel.showMessage("Removed ${app.label} from Favorites")
                                } else {
                                    viewModel.addAppToHome(app.key, preferredPage = 0)
                                }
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
    showLabel: Boolean,
    isDimmed: Boolean,
    badgeCount: Int,
    badgeStyle: BadgeStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bitmap = rememberDrawableBitmap(entry.icon, entry.key)
    val clipShape = iconShape.toComposeShape()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .alpha(if (isDimmed) 0.45f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = entry.label,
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
                    contentDescription = entry.label,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }

        if (showLabel) {
            Text(
                text = entry.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 4f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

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
    }
}
