package com.clearhome.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import com.clearhome.launcher.model.AppCategory
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.model.DrawerViewMode
import com.clearhome.launcher.model.HomeLayoutMode
import kotlin.math.ceil
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.clearhome.launcher.model.DrawerScrollDirection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.ui.components.AppIconTile
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AppDrawerSheet(
    viewModel: LauncherViewModel,
    autoFocusSearch: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config by viewModel.config.collectAsState()
    val visibleApps by viewModel.visibleApps.collectAsState()
    val workState by viewModel.workProfileState.collectAsState()
    val badgeCounts by viewModel.badgeCounts.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Personal, 1 = Work
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) } // null = All
    var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
    var folderPickerApp by remember { mutableStateOf<AppEntry?>(null) }
    var editIconApp by remember { mutableStateOf<AppEntry?>(null) }
    val installedIconPacks by viewModel.installedIconPacks.collectAsState()

    val drawerIconDp = (54f * config.drawerIconScalePercent.coerceIn(70, 125) / 100f).dp
    val effectiveViewMode = if (config.focusModeEnabled && config.focusModeMinimalDrawer) {
        DrawerViewMode.MINIMAL_LIST
    } else config.drawerViewMode
    val effectiveBadgeStyle = if (config.focusModeEnabled && config.focusModeHideBadges) {
        BadgeStyle.OFF
    } else config.badgeStyle

    val isDrawerOpen by viewModel.isDrawerOpen.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val minimalListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 64.dp.toPx() }
    var pullAccumulatedY by remember { mutableFloatStateOf(0f) }
    var dismissTriggered by remember { mutableStateOf(false) }

    // Always reset swipe-down state cleanly whenever the drawer opens
    LaunchedEffect(isDrawerOpen) {
        if (isDrawerOpen) {
            pullAccumulatedY = 0f
            dismissTriggered = false
        }
    }

    val canDragToHome = config.homeLayoutMode == HomeLayoutMode.CLASSIC_GRID && !config.lockHomeLayout
    val pullToDismissConnection = remember(gridState, minimalListState, dismissThresholdPx, effectiveViewMode) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullAccumulatedY > 0f && available.y < 0f) {
                    pullAccumulatedY = (pullAccumulatedY + available.y).coerceAtLeast(0f)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // When at the very top of the grid or minimal list, a downward swipe closes the drawer
                // using the exact same slide + fade transition as opening it.
                val atTop = if (effectiveViewMode == DrawerViewMode.MINIMAL_LIST) {
                    minimalListState.firstVisibleItemIndex == 0 && minimalListState.firstVisibleItemScrollOffset == 0
                } else {
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                }
                if (atTop && available.y > 0f && source == NestedScrollSource.UserInput && !dismissTriggered) {
                    pullAccumulatedY += available.y
                    if (pullAccumulatedY >= dismissThresholdPx) {
                        dismissTriggered = true
                        onClose()
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullAccumulatedY > 0f) {
                    if (!dismissTriggered && (pullAccumulatedY >= dismissThresholdPx || available.y > 700f)) {
                        dismissTriggered = true
                        onClose()
                    }
                    pullAccumulatedY = 0f
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                pullAccumulatedY = 0f
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(workState.hasWorkProfile) {
        if (!workState.hasWorkProfile && selectedTab != 0) {
            selectedTab = 0
        }
    }

    val personalApps = remember(visibleApps) { visibleApps.filter { !it.isWorkProfile } }
    val workApps = remember(visibleApps) { visibleApps.filter { it.isWorkProfile } }

    val activeList = remember(searchQuery, selectedTab, personalApps, workApps, workState.hasWorkProfile) {
        val base = when {
            searchQuery.isNotBlank() -> visibleApps
            workState.hasWorkProfile && selectedTab == 1 -> workApps
            else -> personalApps
        }
        if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim()
            base.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    val showSearchField = config.showDrawerSearchBar || autoFocusSearch
    var isDraggingScrollbar by remember { mutableStateOf(false) }
    var dragThumbFraction by remember { mutableFloatStateOf(0f) }
    var scrollbarPreviewLetter by remember { mutableStateOf<String?>(null) }

    val quickLaunchApps = remember(activeList, config.appLaunchCounts, config.drawerColumns, config.showDrawerFrequentApps, searchQuery) {
        if (!config.showDrawerFrequentApps || searchQuery.isNotBlank() || activeList.size <= config.drawerColumns) {
            emptyList()
        } else {
            val counts = config.appLaunchCounts
            val used = activeList
                .filter { (counts[it.key] ?: 0) > 0 }
                .sortedByDescending { counts[it.key] ?: 0 }
                .take(config.drawerColumns)
            if (used.size >= config.drawerColumns) {
                used
            } else {
                // Fill remaining slots with common everyday apps until launch history builds up
                val fallbackMatchers = listOf("phone", "dialer", "messages", "chrome", "camera", "whatsapp", "youtube", "settings")
                val combined = used.toMutableList()
                for (m in fallbackMatchers) {
                    if (combined.size >= config.drawerColumns) break
                    val match = activeList.firstOrNull { app ->
                        app !in combined &&
                            app.key != com.clearhome.launcher.data.AppRepository.HORIZON_SETTINGS_KEY && (
                            app.packageName.contains(m, ignoreCase = true) ||
                                app.label.contains(m, ignoreCase = true)
                            )
                    }
                    if (match != null) combined.add(match)
                }
                for (app in activeList) {
                    if (combined.size >= config.drawerColumns) break
                    if (app !in combined) combined.add(app)
                }
                combined
            }
        }
    }

    val drawerBaseBg = config.drawerBgTint.colorHex?.let { androidx.compose.ui.graphics.Color(it) }
        ?: MaterialTheme.colorScheme.surface
    val drawerAlpha = (config.drawerBgOpacityPercent.coerceIn(45, 100) / 100f)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(pullToDismissConnection),
        color = drawerBaseBg.copy(alpha = drawerAlpha),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Pull-down drag handle at top of App Drawer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(dismissThresholdPx) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f && !dismissTriggered) {
                                    pullAccumulatedY += dragAmount
                                    if (pullAccumulatedY >= dismissThresholdPx) {
                                        dismissTriggered = true
                                        onClose()
                                    }
                                } else if (dragAmount < 0f) {
                                    pullAccumulatedY = (pullAccumulatedY + dragAmount).coerceAtLeast(0f)
                                }
                            },
                            onDragEnd = {
                                pullAccumulatedY = 0f
                            },
                            onDragCancel = {
                                pullAccumulatedY = 0f
                            },
                        )
                    }
                    .padding(top = 10.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )
            }

            // Top search bar (completely hidden when "Show Search Bar" is turned off)
            if (showSearchField) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search apps...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                    )
                    IconButton(onClick = { viewModel.openSettings() }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close drawer",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Personal / Work segmented tabs — only shown when a Work Profile is set up
            if (searchQuery.isBlank() && workState.hasWorkProfile) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    ) {
                        Text("Personal")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                if (workState.isWorkProfilePaused) Icons.Default.WorkOff else Icons.Default.Work,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    ) {
                        Text("Work")
                    }
                }
            }

            // Work Profile Header / Paused State
            if (searchQuery.isBlank() && selectedTab == 1) {
                if (!workState.hasWorkProfile) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.Work, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "No Android Work Profile Detected",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "When your device has an Android Work Profile set up, all work apps appear here separately and can be paused/resumed using Android's built-in Work Profile toggle.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = { viewModel.appRepository.openSystemWorkProfileSettings() },
                            ) {
                                Text("Open Android Accounts & Work Settings")
                            }
                        }
                    }
                } else {
                    // Built-in Android Work Profile Pause/Resume Banner
                    val workBannerContentColor = if (workState.isWorkProfilePaused) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (workState.isWorkProfilePaused) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            },
                            contentColor = workBannerContentColor,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (workState.isWorkProfilePaused) "Work apps are paused" else "Work apps are active",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = workBannerContentColor,
                                )
                                Text(
                                    text = if (workState.isWorkProfilePaused) {
                                        "Notifications & background activity are off"
                                    } else {
                                        "Toggle off to pause work apps via Android"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = workBannerContentColor.copy(alpha = 0.82f),
                                )
                            }
                            Switch(
                                checked = !workState.isWorkProfilePaused,
                                onCheckedChange = { turnOn -> viewModel.toggleWorkProfile(explicitPause = !turnOn) },
                            )
                        }
                    }

                    if (workState.isWorkProfilePaused) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Work Profile Paused",
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text(
                                    text = "Work apps and notifications are turned off using Android's built-in work profile quiet mode.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Button(onClick = { viewModel.toggleWorkProfile(explicitPause = false) }) {
                                    Text("Turn On Work Apps")
                                }
                                TextButton(onClick = { viewModel.appRepository.openSystemWorkProfileSettings() }) {
                                    Text("System Work Profile Settings")
                                }
                            }
                        }
                    }
                }
            }

            // App Grid / Auto-Categories / Minimal Text List
            val showGrid = !(searchQuery.isBlank() && selectedTab == 1 && (!workState.hasWorkProfile || workState.isWorkProfilePaused))
            if (showGrid) {
                val presentCategories = remember(activeList) {
                    AppCategory.entries.filter { cat -> activeList.any { it.category == cat } }
                }
                val displayedApps = remember(activeList, effectiveViewMode, selectedCategory) {
                    if (effectiveViewMode == DrawerViewMode.CATEGORIES && selectedCategory != null) {
                        activeList.filter { it.category == selectedCategory }
                    } else activeList
                }

                if (effectiveViewMode == DrawerViewMode.CATEGORIES && searchQuery.isBlank() && presentCategories.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${activeList.size})") },
                            )
                        }
                        items(presentCategories, key = { it.name }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.displayName) },
                            )
                        }
                    }
                }

                if (effectiveViewMode == DrawerViewMode.MINIMAL_LIST) {
                    // Distraction-free Minimal Text List Mode
                    LazyColumn(
                        state = minimalListState,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        if (config.focusModeEnabled) {
                            item(key = "focus_banner") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Focus Mode active • Distractions hidden",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                        TextButton(onClick = { viewModel.toggleFocusMode(false) }) {
                                            Text("Exit")
                                        }
                                    }
                                }
                            }
                        }

                        items(displayedApps, key = { it.key }) { app ->
                            val badgeCount = badgeCounts[app.badgeKey] ?: 0
                            DrawerDragToHomeBox(
                                app = app,
                                enabled = canDragToHome,
                                onLongPressMenu = { contextMenuApp = app },
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                @OptIn(ExperimentalFoundationApi::class)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = {
                                                onClose()
                                                viewModel.launchApp(app)
                                            },
                                            onLongClick = if (canDragToHome) null else { { contextMenuApp = app } },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (effectiveBadgeStyle != BadgeStyle.OFF && badgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (config.drawerScrollDirection == DrawerScrollDirection.HORIZONTAL && effectiveViewMode == DrawerViewMode.GRID) {
                    val itemsPerPage = (config.drawerColumns.coerceIn(2, 10) * config.drawerRows.coerceIn(2, 10)).coerceAtLeast(1)
                    val pages = remember(displayedApps, itemsPerPage) {
                        if (displayedApps.isEmpty()) listOf(emptyList()) else displayedApps.chunked(itemsPerPage)
                    }
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size })

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(dismissThresholdPx) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        if (dragAmount > 0f && !dismissTriggered) {
                                            pullAccumulatedY += dragAmount
                                            if (pullAccumulatedY >= dismissThresholdPx) {
                                                dismissTriggered = true
                                                onClose()
                                            }
                                        } else if (dragAmount < 0f) {
                                            pullAccumulatedY = (pullAccumulatedY + dragAmount).coerceAtLeast(0f)
                                        }
                                    },
                                    onDragEnd = {
                                        pullAccumulatedY = 0f
                                    },
                                    onDragCancel = {
                                        pullAccumulatedY = 0f
                                    },
                                )
                            },
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) { pageIdx ->
                            val pageApps = pages[pageIdx]
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(config.drawerColumns),
                                userScrollEnabled = false,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(pageApps, key = { it.key }) { app ->
                                    DrawerDragToHomeBox(
                                        app = app,
                                        enabled = canDragToHome,
                                        onLongPressMenu = { contextMenuApp = app },
                                        viewModel = viewModel,
                                    ) {
                                        AppIconTile(
                                            entry = app,
                                            iconSize = drawerIconDp,
                                            iconShape = config.iconShape,
                                            showLabel = config.showDrawerLabels,
                                            onWallpaper = false,
                                            isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                            badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                            badgeStyle = effectiveBadgeStyle,
                                            onClick = {
                                                onClose()
                                                viewModel.launchApp(app)
                                            },
                                            onLongClick = if (canDragToHome) null else { { contextMenuApp = app } },
                                        )
                                    }
                                }
                            }
                        }

                        if (pages.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                repeat(pages.size) { idx ->
                                    val active = idx == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .size(if (active) 8.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Vertical App List with Quick Launch row & smooth interactive right-side scrollbar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val hasQuickLaunch = quickLaunchApps.isNotEmpty() && selectedCategory == null
                        val headerCount = if (hasQuickLaunch) 1 else 0

                        val verticalRowSpacing = when (config.drawerRows.coerceIn(2, 10)) {
                            2 -> 40.dp
                            3 -> 28.dp
                            4 -> 18.dp
                            5 -> 12.dp
                            6 -> 8.dp
                            else -> 6.dp
                        }
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(config.drawerColumns.coerceIn(2, 10)),
                            contentPadding = PaddingValues(start = 8.dp, end = 22.dp, top = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(verticalRowSpacing),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (hasQuickLaunch) {
                                item(
                                    key = "quick_launch_row",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = "Quick Launch",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(start = 6.dp),
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                                ) {
                                                    quickLaunchApps.forEach { app ->
                                                        DrawerDragToHomeBox(
                                                            app = app,
                                                            enabled = canDragToHome,
                                                            onLongPressMenu = { contextMenuApp = app },
                                                            viewModel = viewModel,
                                                            modifier = Modifier.weight(1f),
                                                        ) {
                                                            AppIconTile(
                                                                entry = app,
                                                                iconSize = drawerIconDp,
                                                                iconShape = config.iconShape,
                                                                showLabel = config.showDrawerLabels,
                                                                onWallpaper = false,
                                                                isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                                                badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                                                badgeStyle = effectiveBadgeStyle,
                                                                onClick = {
                                                                    onClose()
                                                                    viewModel.launchApp(app)
                                                                },
                                                                onLongClick = if (canDragToHome) null else { { contextMenuApp = app } },
                                                                modifier = Modifier.fillMaxWidth(),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        )
                                    }
                                }
                            }

                            items(displayedApps, key = { it.key }) { app ->
                                DrawerDragToHomeBox(
                                    app = app,
                                    enabled = canDragToHome,
                                    onLongPressMenu = { contextMenuApp = app },
                                    viewModel = viewModel,
                                ) {
                                    AppIconTile(
                                        entry = app,
                                        iconSize = drawerIconDp,
                                        iconShape = config.iconShape,
                                        showLabel = config.showDrawerLabels,
                                        onWallpaper = false,
                                        isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                        badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                        badgeStyle = effectiveBadgeStyle,
                                        onClick = {
                                            onClose()
                                            viewModel.launchApp(app)
                                        },
                                        onLongClick = if (canDragToHome) null else { { contextMenuApp = app } },
                                    )
                                }
                            }
                        }

                        // Buttery-smooth Right-Side Scrollbar (sub-pixel row tracking + direct finger drag)
                        if (displayedApps.size > config.drawerColumns) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .width(24.dp)
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                            ) {
                                val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                                val cols = config.drawerColumns.coerceAtLeast(1)
                                val totalAppRows = ceil(displayedApps.size / cols.toFloat()).toInt().coerceAtLeast(1)
                                val totalRows = totalAppRows + headerCount

                                val smoothGridFraction by remember(gridState, totalRows, cols, headerCount) {
                                    derivedStateOf {
                                        val layoutInfo = gridState.layoutInfo
                                        val visibleItems = layoutInfo.visibleItemsInfo
                                        if (visibleItems.isEmpty()) return@derivedStateOf 0f

                                        val avgRowHeight = visibleItems
                                            .filter { it.index >= headerCount }
                                            .map { it.size.height }
                                            .average()
                                            .takeIf { !it.isNaN() && it > 0.0 }
                                            ?.toFloat()
                                            ?: visibleItems.first().size.height.coerceAtLeast(1).toFloat()

                                        val firstIdx = gridState.firstVisibleItemIndex
                                        val firstRow = if (firstIdx < headerCount) {
                                            0
                                        } else {
                                            headerCount + ((firstIdx - headerCount) / cols)
                                        }
                                        val firstHeight = visibleItems.first().size.height.coerceAtLeast(1).toFloat()
                                        val subRow = (gridState.firstVisibleItemScrollOffset.toFloat() / firstHeight)
                                            .coerceIn(0f, 1f)

                                        val viewportRows = (layoutInfo.viewportSize.height.toFloat() / avgRowHeight)
                                            .coerceAtLeast(1f)
                                        val maxScrollRows = (totalRows - viewportRows).coerceAtLeast(1f)
                                        ((firstRow + subRow) / maxScrollRows).coerceIn(0f, 1f)
                                    }
                                }

                                val displayFraction = if (isDraggingScrollbar) dragThumbFraction else smoothGridFraction
                                val thumbHeightDp = (maxHeight * (6f / totalRows.coerceAtLeast(6).toFloat()))
                                    .coerceIn(48.dp, 120.dp)
                                val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
                                val maxThumbTravelPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                                val thumbOffsetPx = (displayFraction * maxThumbTravelPx).roundToInt()

                                fun scrubToY(yPx: Float) {
                                    val fraction = ((yPx - thumbHeightPx / 2f) / maxThumbTravelPx).coerceIn(0f, 1f)
                                    dragThumbFraction = fraction
                                    val appIdx = (fraction * (displayedApps.size - 1)).roundToInt()
                                        .coerceIn(0, displayedApps.size - 1)
                                    scrollbarPreviewLetter = displayedApps.getOrNull(appIdx)?.label
                                        ?.firstOrNull()?.uppercaseChar()?.toString()

                                    // Scroll smoothly to the exact row + sub-row pixel offset
                                    val targetRowFloat = fraction * (totalAppRows - 1).coerceAtLeast(0)
                                    val targetRow = targetRowFloat.toInt()
                                    val rowHeightPx = gridState.layoutInfo.visibleItemsInfo
                                        .lastOrNull()?.size?.height ?: 180
                                    val subOffsetPx = ((targetRowFloat - targetRow) * rowHeightPx).roundToInt()
                                    val targetGridIndex = (headerCount + targetRow * cols)
                                        .coerceIn(0, headerCount + displayedApps.size - 1)
                                    scope.launch {
                                        gridState.scrollToItem(targetGridIndex, subOffsetPx)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(displayedApps.size, trackHeightPx, headerCount) {
                                            detectTapGestures { offset ->
                                                scrubToY(offset.y)
                                            }
                                        }
                                        .pointerInput(displayedApps.size, trackHeightPx, headerCount) {
                                            detectVerticalDragGestures(
                                                onDragStart = { offset ->
                                                    isDraggingScrollbar = true
                                                    scrubToY(offset.y)
                                                },
                                                onVerticalDrag = { change, _ ->
                                                    change.consume()
                                                    scrubToY(change.position.y)
                                                },
                                                onDragEnd = {
                                                    isDraggingScrollbar = false
                                                    scrollbarPreviewLetter = null
                                                },
                                                onDragCancel = {
                                                    isDraggingScrollbar = false
                                                    scrollbarPreviewLetter = null
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    // Track
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)),
                                    )
                                    // Draggable Thumb
                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(0, thumbOffsetPx) }
                                            .width(if (isDraggingScrollbar) 8.dp else 6.dp)
                                            .height(thumbHeightDp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDraggingScrollbar) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                            ),
                                    )
                                }
                            }

                            // Floating letter indicator while dragging the scrollbar
                            if (isDraggingScrollbar && scrollbarPreviewLetter != null) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 36.dp)
                                        .size(52.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    tonalElevation = 6.dp,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = scrollbarPreviewLetter.orEmpty(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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

    // App long-press context menu (with native Android App Shortcuts)
    contextMenuApp?.let { app ->
        val existingFolders = config.homeItems.filterIsInstance<HomeItem.FolderItem>()
        val appShortcuts = remember(app.key) { viewModel.appRepository.getAppShortcuts(app) }
        AlertDialog(
            onDismissRequest = { contextMenuApp = null },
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
                                    contextMenuApp = null
                                    onClose()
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
                                viewModel.addAppToHome(app.key)
                                contextMenuApp = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add to Home Screen")
                        }
                        FilledTonalButton(
                            onClick = {
                                viewModel.addAppToDock(app.key)
                                contextMenuApp = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Pin to Dock")
                        }
                        if (existingFolders.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    folderPickerApp = app
                                    contextMenuApp = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Add to Folder")
                            }
                        }
                    } else {
                        Text(
                            text = "Home layout is locked. Unlock in Settings or the Home menu to add apps to Home or Dock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.toggleHiddenApp(app.key)
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Hide from App Drawer")
                    }
                    if (app.key != com.clearhome.launcher.data.AppRepository.HORIZON_SETTINGS_KEY) {
                        val isLocked = app.key in config.lockedAppKeys
                        OutlinedButton(
                            onClick = {
                                contextMenuApp = null
                                if (isLocked) {
                                    viewModel.requestAuth(AuthRequest.UnlockAppFromDrawer(app))
                                } else {
                                    viewModel.toggleLockedApp(app.key)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isLocked) "Unlock App" else "Lock App")
                        }
                        OutlinedButton(
                            onClick = {
                                contextMenuApp = null
                                viewModel.refreshIconPacks()
                                editIconApp = app
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Edit Icon")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.appRepository.openAppInfo(app)
                                contextMenuApp = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("App Info")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.appRepository.requestUninstall(app)
                                contextMenuApp = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Uninstall")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { contextMenuApp = null }) { Text("Close") }
            },
        )
    }

    editIconApp?.let { targetApp ->
        EditAppIconDialog(
            app = targetApp,
            currentOverride = config.customAppIcons[targetApp.key],
            globalPackPackage = config.iconPackPackage,
            installedPacks = installedIconPacks,
            iconPackManager = viewModel.appRepository.iconPackManager,
            onSelectOverride = { override -> viewModel.setCustomAppIcon(targetApp.key, override) },
            onDismiss = { editIconApp = null },
        )
    }

    // Add to existing folder picker
    folderPickerApp?.let { app ->
        val folders = config.homeItems.filterIsInstance<HomeItem.FolderItem>()
        AlertDialog(
            onDismissRequest = { folderPickerApp = null },
            title = { Text("Add ${app.label} to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    folders.forEach { folder ->
                        FilledTonalButton(
                            onClick = {
                                viewModel.addAppToFolder(folder.id, app.key)
                                viewModel.showMessage("Added ${app.label} to ${folder.name}")
                                folderPickerApp = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${folder.name} (${folder.appKeys.size})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { folderPickerApp = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DrawerDragToHomeBox(
    app: AppEntry,
    enabled: Boolean,
    onLongPressMenu: () -> Unit,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragSlopPx = remember(density) { with(density) { 20.dp.toPx() } }
    var tileRootPos by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                tileRootPos = coords.positionInRoot()
            }
            .then(
                if (enabled) {
                    Modifier.pointerInput(app.key, enabled) {
                        var didDrag = false
                        var menuOpened = false
                        var startRoot = Offset.Zero
                        var totalDrag = Offset.Zero
                        var menuTimerJob: kotlinx.coroutines.Job? = null
                        detectDragGesturesAfterLongPress(
                            onDragStart = { localOffset ->
                                didDrag = false
                                menuOpened = false
                                totalDrag = Offset.Zero
                                startRoot = tileRootPos + localOffset
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuTimerJob?.cancel()
                                menuTimerJob = scope.launch {
                                    kotlinx.coroutines.delay(320L)
                                    if (!didDrag) {
                                        menuOpened = true
                                        onLongPressMenu()
                                    }
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (menuOpened) return@detectDragGesturesAfterLongPress
                                totalDrag += dragAmount
                                val currentRoot = startRoot + totalDrag
                                if (!didDrag && totalDrag.getDistance() > dragSlopPx) {
                                    didDrag = true
                                    menuTimerJob?.cancel()
                                    viewModel.startDrawerDrag(app, currentRoot)
                                } else if (didDrag) {
                                    viewModel.updateDrawerDrag(currentRoot)
                                }
                            },
                            onDragEnd = {
                                menuTimerJob?.cancel()
                                if (didDrag) {
                                    viewModel.requestDrawerDrop(startRoot + totalDrag)
                                } else if (!menuOpened) {
                                    onLongPressMenu()
                                }
                                didDrag = false
                                menuOpened = false
                            },
                            onDragCancel = {
                                menuTimerJob?.cancel()
                                if (didDrag) {
                                    viewModel.cancelDrawerDrag()
                                }
                                didDrag = false
                                menuOpened = false
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}
