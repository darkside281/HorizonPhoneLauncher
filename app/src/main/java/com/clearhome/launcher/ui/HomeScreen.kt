package com.clearhome.launcher.ui

import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.graphics.Outline
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.model.WidgetFrameStyle
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import com.clearhome.launcher.model.PageIndicatorStyle
import com.clearhome.launcher.model.SearchBarPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.DockItem
import com.clearhome.launcher.model.GestureAction
import com.clearhome.launcher.model.HomeItem
import com.clearhome.launcher.model.PaddingOption
import com.clearhome.launcher.ui.components.AppIconTile
import com.clearhome.launcher.ui.components.FolderIconTile

@Composable
fun HomeScreen(
    viewModel: LauncherViewModel,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    onSelectWidgetProvider: (AppWidgetProviderInfo, Int, Int) -> Unit,
    onRestoreWidgetItem: (HomeItem.WidgetItem) -> Unit = {},
    onOpenWallpaperPicker: () -> Unit,
    onDeleteWidgetId: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val config by viewModel.config.collectAsState()
    val appsByKey by viewModel.appsByKey.collectAsState()
    val visibleApps by viewModel.visibleApps.collectAsState()
    val workState by viewModel.workProfileState.collectAsState()
    val badgeCounts by viewModel.badgeCounts.collectAsState()
    val openFolderId by viewModel.openFolderId.collectAsState()

    val context = LocalContext.current
    val view = LocalView.current
    val pageCount = config.pageCount.coerceAtLeast(1)
    val useInfinite = config.infiniteScrolling && pageCount > 1
    val homeIconDp = (54f * config.homeIconScalePercent.coerceIn(70, 125) / 100f).dp
    val dockIconDp = (homeIconDp - 4.dp).coerceAtLeast(32.dp)
    val effectiveBadgeStyle = if (config.focusModeEnabled && config.focusModeHideBadges) {
        BadgeStyle.OFF
    } else config.badgeStyle

    var showHomeMenu by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var selectedHomeItemForMenu by remember { mutableStateOf<HomeItem?>(null) }
    var selectedDockItemForMenu by remember { mutableStateOf<DockItem?>(null) }
    var editIconApp by remember { mutableStateOf<AppEntry?>(null) }
    val installedIconPacks by viewModel.installedIconPacks.collectAsState()
    var swipeConfigTarget by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // (isDock, itemId)
    var resizingWidgetId by remember { mutableStateOf<String?>(null) }
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragOffsetPx by remember { mutableStateOf(Offset.Zero) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var dragEdgeDirection by remember { mutableStateOf(0) } // -1 = left edge, 0 = none, +1 = right edge
    var dragTargetCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var dragTargetDockPos by remember { mutableStateOf<Int?>(null) }
    var isOverRemoveZone by remember { mutableStateOf(false) }
    var lastLongPressEndedMs by remember { mutableStateOf(0L) }
    // Dock drag state (reorder dock, move to home, or remove)
    var dockBoundsInRoot by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var removeBarBoundsInRoot by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var draggingDockItem by remember { mutableStateOf<DockItem?>(null) }
    var dockDragRootPos by remember { mutableStateOf(Offset.Zero) }
    var dockDragTargetCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var dockDragTargetPos by remember { mutableStateOf<Int?>(null) }
    var dockDragOverRemove by remember { mutableStateOf(false) }
    // Continuous drag-out-of-folder state (stays in the same window so pointer never drops!)
    var folderDragApp by remember { mutableStateOf<Pair<String, AppEntry>?>(null) } // (folderId, app)
    var folderDragRootPos by remember { mutableStateOf(Offset.Zero) }
    var gridBoundsInRoot by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var folderDragTargetCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var folderDragOverRemove by remember { mutableStateOf(false) }
    // Continuous drag-from-app-drawer state
    val drawerDragState by viewModel.drawerDragState.collectAsState()
    val drawerDropRequest by viewModel.drawerDropRequest.collectAsState()
    val drawerDragTargetDockPos = remember(drawerDragState, dockBoundsInRoot, config.showDock, config.dockColumns) {
        val st = drawerDragState ?: return@remember null
        if (!config.showDock || dockBoundsInRoot.width <= 0f || dockBoundsInRoot.height <= 0f) return@remember null
        if (st.rootPos.y >= dockBoundsInRoot.top - 24f && st.rootPos.y <= dockBoundsInRoot.bottom + 48f) {
            val slotW = dockBoundsInRoot.width / config.dockColumns.coerceAtLeast(1)
            ((st.rootPos.x - dockBoundsInRoot.left) / slotW).toInt().coerceIn(0, config.dockColumns - 1)
        } else null
    }
    val drawerDragTargetCell = remember(drawerDragState, drawerDragTargetDockPos, gridBoundsInRoot, config.homeColumns, config.homeRows) {
        val st = drawerDragState ?: return@remember null
        if (drawerDragTargetDockPos != null) return@remember null
        val bounds = gridBoundsInRoot
        if (bounds.width <= 0f || bounds.height <= 0f) return@remember null
        val cellW = bounds.width / config.homeColumns.coerceAtLeast(1)
        val cellH = bounds.height / config.homeRows.coerceAtLeast(1)
        val c = ((st.rootPos.x - bounds.left) / cellW).toInt().coerceIn(0, config.homeColumns - 1)
        val r = ((st.rootPos.y - bounds.top) / cellH).toInt().coerceIn(0, config.homeRows - 1)
        c to r
    }
    val drawerDragEdgeDirection = remember(drawerDragState, gridBoundsInRoot) {
        val st = drawerDragState ?: return@remember 0
        val bounds = gridBoundsInRoot
        if (bounds.width <= 0f) return@remember 0
        val edgeZone = bounds.width * 0.11f
        when {
            st.rootPos.x < bounds.left + edgeZone -> -1
            st.rootPos.x > bounds.right - edgeZone -> 1
            else -> 0
        }
    }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragMenuScope = rememberCoroutineScope()

    key(useInfinite, pageCount) {
        val virtualPageCount = if (useInfinite) Int.MAX_VALUE else pageCount
        val initialVirtualPage = if (useInfinite) {
            val mid = Int.MAX_VALUE / 2
            mid - (mid % pageCount)
        } else 0

        val pagerState = rememberPagerState(
            initialPage = initialVirtualPage,
            pageCount = { virtualPageCount },
        )

        val currentLogicalPage = Math.floorMod(pagerState.currentPage, pageCount)

        LaunchedEffect(currentLogicalPage) {
            viewModel.setCurrentPage(currentLogicalPage)
        }

        // Pressing the Home button smoothly returns to Page 1 (shortest path when infinite scrolling is on).
        // Keyed on homeReturnNonce so an interrupted scroll animation (e.g. finger touch cancelling
        // PagerState's MutatorMutex) can never permanently kill future Home button presses.
        val homeReturnNonce by viewModel.homeReturnNonce.collectAsState()
        var handledHomeReturnNonce by remember { mutableStateOf(homeReturnNonce) }
        LaunchedEffect(homeReturnNonce, pagerState, useInfinite, pageCount) {
            if (homeReturnNonce == handledHomeReturnNonce) return@LaunchedEffect
            handledHomeReturnNonce = homeReturnNonce
            val curLogical = Math.floorMod(pagerState.currentPage, pageCount)
            if (curLogical != 0) {
                val targetVirtual = if (useInfinite) {
                    val forward = (pageCount - curLogical) % pageCount
                    val backward = curLogical
                    if (forward < backward) pagerState.currentPage + forward else pagerState.currentPage - backward
                } else {
                    0
                }
                pagerState.animateScrollToPage(targetVirtual)
            }
        }

        // Auto-flip pages smoothly when dragging an app, folder, widget, or drawer app near the left/right screen edge
        val activeEdgeDir = if (drawerDragState != null) drawerDragEdgeDirection else dragEdgeDirection
        val isEdgeFlipDragActive = draggingItem != null || drawerDragState != null
        LaunchedEffect(isEdgeFlipDragActive, activeEdgeDir) {
            if (!isEdgeFlipDragActive || activeEdgeDir == 0) return@LaunchedEffect
            while ((draggingItem != null || drawerDragState != null) && activeEdgeDir != 0) {
                delay(450L)
                val targetVirtual = pagerState.currentPage + activeEdgeDir
                val canFlip = useInfinite || (targetVirtual in 0 until pageCount)
                if (canFlip) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pagerState.animateScrollToPage(targetVirtual)
                } else {
                    break
                }
                delay(350L)
            }
        }

        // Commit drop when user releases an app dragged straight from the App Drawer
        LaunchedEffect(drawerDropRequest) {
            val drop = drawerDropRequest ?: return@LaunchedEffect
            viewModel.clearDrawerDropRequest()
            val pos = drop.rootPos
            val droppedOnDock = config.showDock &&
                dockBoundsInRoot.width > 0f &&
                dockBoundsInRoot.height > 0f &&
                pos.y >= dockBoundsInRoot.top - 24f &&
                pos.y <= dockBoundsInRoot.bottom + 48f
            if (droppedOnDock) {
                val slotW = dockBoundsInRoot.width / config.dockColumns.coerceAtLeast(1)
                val slot = ((pos.x - dockBoundsInRoot.left) / slotW).toInt().coerceIn(0, config.dockColumns - 1)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.placeAppInDockAt(drop.app.key, slot)
            } else if (gridBoundsInRoot.width > 0f && gridBoundsInRoot.height > 0f) {
                val cellW = gridBoundsInRoot.width / config.homeColumns.coerceAtLeast(1)
                val cellH = gridBoundsInRoot.height / config.homeRows.coerceAtLeast(1)
                val col = ((pos.x - gridBoundsInRoot.left) / cellW).toInt().coerceIn(0, config.homeColumns - 1)
                val row = ((pos.y - gridBoundsInRoot.top) / cellH).toInt().coerceIn(0, config.homeRows - 1)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.placeAppAtCell(drop.app.key, currentLogicalPage, col, row)
            }
        }

        // Wallpaper scrolling (on or off)
        LaunchedEffect(config.wallpaperScrolling, pageCount, useInfinite) {
            val wallpaperManager = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
                ?: return@LaunchedEffect
            val token = view.windowToken ?: return@LaunchedEffect
            if (!config.wallpaperScrolling || pageCount <= 1) {
                runCatching {
                    wallpaperManager.setWallpaperOffsetSteps(0f, 0f)
                    wallpaperManager.setWallpaperOffsets(token, 0.5f, 0.5f)
                }
            } else {
                runCatching {
                    wallpaperManager.setWallpaperOffsetSteps(1f / (pageCount - 1), 1f)
                }
                snapshotFlow {
                    val logical = Math.floorMod(pagerState.currentPage, pageCount)
                    ((logical + pagerState.currentPageOffsetFraction) / (pageCount - 1).toFloat())
                        .coerceIn(0f, 1f)
                }.collect { xOffset ->
                    runCatching {
                        view.windowToken?.let { tk ->
                            wallpaperManager.setWallpaperOffsets(tk, xOffset, 0.5f)
                        }
                    }
                }
            }
        }

        val rawStatusTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val isAnyDraggingOuter = draggingItem != null || draggingDockItem != null || folderDragApp != null
        val hasTopChrome = isAnyDraggingOuter ||
            config.searchBarPlacement == SearchBarPlacement.TOP ||
            (workState.hasWorkProfile && config.showWorkProfileHomePill) ||
            config.focusModeEnabled
        // Reclaim dead space below tall punch-hole status bars based on Height Padding when no top bar is shown
        val effectiveTopInset = if (!hasTopChrome && rawStatusTopDp > 30.dp) {
            when (config.homeVerticalPadding) {
                PaddingOption.NONE -> 28.dp
                PaddingOption.SMALL -> (rawStatusTopDp - 16.dp).coerceAtLeast(28.dp)
                PaddingOption.MEDIUM, PaddingOption.LARGE -> rawStatusTopDp
            }
        } else {
            rawStatusTopDp
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (config.wallpaperDimPercent.coerceIn(0, 65) / 100f)))
                .pointerInput(config.swipeUpAction, config.swipeDownAction) {
                    var totalDy = 0f
                    var triggered = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            totalDy = 0f
                            triggered = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            totalDy += dragAmount
                            if (!triggered && totalDy < -90f) {
                                triggered = true
                                viewModel.executeGesture(config.swipeUpAction)
                            } else if (!triggered && totalDy > 90f) {
                                triggered = true
                                viewModel.executeGesture(config.swipeDownAction)
                            }
                        },
                    )
                }
                .pointerInput(config.doubleTapAction, resizingWidgetId) {
                    detectTapGestures(
                        onTap = {
                            if (resizingWidgetId != null) resizingWidgetId = null
                        },
                        onDoubleTap = {
                            if (resizingWidgetId == null && draggingItem == null) {
                                viewModel.executeGesture(config.doubleTapAction)
                            }
                        },
                        onLongPress = {
                            val now = SystemClock.uptimeMillis()
                            if (draggingItem == null &&
                                selectedHomeItemForMenu == null &&
                                resizingWidgetId == null &&
                                now - lastLongPressEndedMs > 700L
                            ) {
                                showHomeMenu = true
                            }
                        },
                    )
                }
                .padding(top = effectiveTopInset)
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar: becomes the Delete / Remove drop zone while dragging (never overlaps any grid row or dock!)
                val isAnyDragging = draggingItem != null || draggingDockItem != null || folderDragApp != null
                val isRemoveHighlighted = when {
                    folderDragApp != null -> folderDragOverRemove
                    draggingDockItem != null -> dockDragOverRemove
                    else -> isOverRemoveZone
                }
                val showTopSearch = config.searchBarPlacement == SearchBarPlacement.TOP
                if (isAnyDragging) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(48.dp)
                                .onGloballyPositioned { coords ->
                                    removeBarBoundsInRoot = coords.boundsInRoot()
                                },
                            shape = RoundedCornerShape(24.dp),
                            color = if (isRemoveHighlighted) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                            },
                            tonalElevation = 8.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove",
                                    tint = if (isRemoveHighlighted) {
                                        MaterialTheme.colorScheme.onError
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isRemoveHighlighted) "Release to Delete" else "Drag here to Remove",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isRemoveHighlighted) {
                                        MaterialTheme.colorScheme.onError
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                } else if (showTopSearch || (workState.hasWorkProfile && config.showWorkProfileHomePill) || config.focusModeEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (showTopSearch) {
                            HomeSearchPill(
                                onSearchClick = { viewModel.openDrawer(focusSearch = true) },
                                onSettingsClick = { viewModel.openSettings() },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        if (config.focusModeEnabled) {
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { viewModel.toggleFocusMode(false) },
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.94f),
                                tonalElevation = 4.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DoNotDisturbOn,
                                        contentDescription = "Focus Mode Active",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Focus",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }

                        if (workState.hasWorkProfile && config.showWorkProfileHomePill) {
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { viewModel.toggleWorkProfile() },
                                color = if (workState.isWorkProfilePaused) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                                },
                                tonalElevation = 4.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (workState.isWorkProfilePaused) Icons.Default.WorkOff else Icons.Default.Work,
                                        contentDescription = "Toggle Work Profile",
                                        tint = if (workState.isWorkProfilePaused) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (workState.isWorkProfilePaused) "Work Off" else "Work On",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (workState.isWorkProfilePaused) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-page Home Grid (with customizable padding, infinite scrolling, hold-to-move & 4-side widget resize)
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = pageCount.coerceIn(1, 5),
                    userScrollEnabled = draggingItem == null && draggingDockItem == null && resizingWidgetId == null && folderDragApp == null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { virtualIndex ->
                    val pageIndex = Math.floorMod(virtualIndex, pageCount)
                    val pageItems = config.homeItems.filter { it.page == pageIndex }
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = config.homeHorizontalPadding.dp.dp,
                                end = config.homeHorizontalPadding.dp.dp,
                                top = if (hasTopChrome) 0.dp else config.homeVerticalPadding.dp.dp,
                                bottom = config.homeVerticalPadding.dp.dp,
                            )
                            .onGloballyPositioned { coords ->
                                if (pageIndex == currentLogicalPage) {
                                    gridBoundsInRoot = coords.boundsInRoot()
                                }
                            },
                    ) {
                        val cellWidth = maxWidth / config.homeColumns
                        val cellHeight = maxHeight / config.homeRows
                        val cellWidthPx = with(density) { cellWidth.toPx() }.coerceAtLeast(1f)
                        val cellHeightPx = with(density) { cellHeight.toPx() }.coerceAtLeast(1f)

                        // Visual grid guide while dragging any item or resizing a widget
                        val activeDrag = draggingItem?.takeIf { pageIndex == currentLogicalPage }
                        val activeFolderDrag = folderDragApp?.takeIf { pageIndex == currentLogicalPage }
                        val activeDockDrag = draggingDockItem?.takeIf { pageIndex == currentLogicalPage }
                        val activeDrawerDrag = drawerDragState?.takeIf { pageIndex == currentLogicalPage }
                        val activeResizeWidget = resizingWidgetId?.let { id ->
                            pageItems.filterIsInstance<HomeItem.WidgetItem>().firstOrNull { it.id == id }
                        }
                        if (activeDrag != null || activeFolderDrag != null || activeDockDrag != null || activeDrawerDrag != null || activeResizeWidget != null) {
                            for (r in 0 until config.homeRows) {
                                for (c in 0 until config.homeColumns) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = cellWidth * c, y = cellHeight * r)
                                            .size(width = cellWidth, height = cellHeight)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.28f),
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .background(Color.White.copy(alpha = 0.06f)),
                                    )
                                }
                            }

                            if (activeDrag != null && !isOverRemoveZone && dragTargetDockPos == null) {
                                dragTargetCell?.let { (tCol, tRow) ->
                                    Box(
                                        modifier = Modifier
                                            .offset(x = cellWidth * tCol, y = cellHeight * tRow)
                                            .size(
                                                width = cellWidth * activeDrag.colSpan,
                                                height = cellHeight * activeDrag.rowSpan,
                                            )
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                                    )
                                }
                            } else if (activeFolderDrag != null && !folderDragOverRemove) {
                                folderDragTargetCell?.let { (tCol, tRow) ->
                                    Box(
                                        modifier = Modifier
                                            .offset(x = cellWidth * tCol, y = cellHeight * tRow)
                                            .size(width = cellWidth, height = cellHeight)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                                    )
                                }
                            } else if (activeDrawerDrag != null && drawerDragTargetDockPos == null) {
                                drawerDragTargetCell?.let { (tCol, tRow) ->
                                    Box(
                                        modifier = Modifier
                                            .offset(x = cellWidth * tCol, y = cellHeight * tRow)
                                            .size(width = cellWidth, height = cellHeight)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                                    )
                                }
                            } else if (activeDockDrag != null && !dockDragOverRemove && dockDragTargetPos == null) {
                                dockDragTargetCell?.let { (tCol, tRow) ->
                                    Box(
                                        modifier = Modifier
                                            .offset(x = cellWidth * tCol, y = cellHeight * tRow)
                                            .size(width = cellWidth, height = cellHeight)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                                    )
                                }
                            }
                        }

                        for (item in pageItems) {
                            val isBeingDragged = draggingItem?.id == item.id
                            val xOffset = cellWidth * item.col.coerceIn(0, config.homeColumns - 1)
                            val yOffset = cellHeight * item.row.coerceIn(0, config.homeRows - 1)
                            val itemWidth = cellWidth * item.colSpan.coerceIn(1, config.homeColumns)
                            val itemHeight = cellHeight * item.rowSpan.coerceIn(1, config.homeRows)
                            var itemRootPos by remember(item.id) { mutableStateOf(Offset.Zero) }
                            var liveItemCoords by remember(item.id) { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

                            Box(
                                modifier = Modifier
                                    .zIndex(if (isBeingDragged) 10f else 0f)
                                    .offset(x = xOffset, y = yOffset)
                                    .offset {
                                        if (isBeingDragged) {
                                            IntOffset(dragOffsetPx.x.roundToInt(), dragOffsetPx.y.roundToInt())
                                        } else IntOffset.Zero
                                    }
                                    .size(width = itemWidth, height = itemHeight)
                                    .onGloballyPositioned { coords ->
                                        liveItemCoords = coords
                                        if (!isBeingDragged) {
                                            itemRootPos = coords.positionInRoot()
                                        }
                                    }
                                    .graphicsLayer {
                                        if (isBeingDragged) {
                                            if (item.page != currentLogicalPage) {
                                                alpha = 0f
                                            } else {
                                                val dragScale = if (item is HomeItem.WidgetItem) 0.96f else 1.12f
                                                scaleX = dragScale
                                                scaleY = dragScale
                                                alpha = 0.92f
                                            }
                                        }
                                    }
                                    .pointerInput(item.id, item.col, item.row, config.homeColumns, config.homeRows, config.lockHomeLayout) {
                                        var moved = false
                                        var menuOpened = false
                                        var holdMenuJob: Job? = null
                                        var fingerStartRoot = Offset.Zero
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { localOffset ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                showHomeMenu = false
                                                if (config.lockHomeLayout) {
                                                    // Layout locked: immediately open app shortcuts/options (no dragging or editing!)
                                                    menuOpened = true
                                                    if (item is HomeItem.AppShortcut) {
                                                        selectedHomeItemForMenu = item
                                                    }
                                                    return@detectDragGesturesAfterLongPress
                                                }
                                                moved = false
                                                menuOpened = false
                                                isOverRemoveZone = false
                                                fingerStartRoot = itemRootPos + localOffset
                                                dragFingerRoot = fingerStartRoot
                                                dragEdgeDirection = 0
                                                draggingItem = item
                                                dragOffsetPx = Offset.Zero
                                                dragTargetCell = item.col to item.row
                                                holdMenuJob?.cancel()
                                                holdMenuJob = dragMenuScope.launch {
                                                    delay(550L)
                                                    if (!moved && draggingItem?.id == item.id) {
                                                        menuOpened = true
                                                        lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        draggingItem = null
                                                        dragOffsetPx = Offset.Zero
                                                        dragTargetCell = null
                                                        isOverRemoveZone = false
                                                        showHomeMenu = false
                                                        if (item is HomeItem.WidgetItem) {
                                                            resizingWidgetId = item.id
                                                        } else {
                                                            selectedHomeItemForMenu = item
                                                        }
                                                    }
                                                }
                                            },
                                            onDrag = { change, dragAmount ->
                                                if (menuOpened) return@detectDragGesturesAfterLongPress
                                                change.consume()
                                                dragOffsetPx += dragAmount
                                                if (dragOffsetPx.getDistance() > 20f) {
                                                    moved = true
                                                    holdMenuJob?.cancel()
                                                }
                                                val fingerRoot = liveItemCoords?.takeIf { it.isAttached }?.localToRoot(change.position)
                                                    ?: (fingerStartRoot + dragOffsetPx)
                                                dragFingerRoot = fingerRoot
                                                val rBounds = removeBarBoundsInRoot
                                                val removeThresholdY = if (rBounds.bottom > 0f) {
                                                    rBounds.bottom + 36f
                                                } else {
                                                    gridBoundsInRoot.top + 20f
                                                }
                                                val nowOverRemove = moved && fingerRoot.y <= removeThresholdY
                                                if (nowOverRemove && !isOverRemoveZone) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                isOverRemoveZone = nowOverRemove

                                                // Dock drop zone (for apps & folders)
                                                val dBounds = dockBoundsInRoot
                                                if (moved && !nowOverRemove && config.showDock && item !is HomeItem.WidgetItem &&
                                                    dBounds.width > 0f && fingerRoot.y >= dBounds.top - 24f
                                                ) {
                                                    val dockPos = (((fingerRoot.x - dBounds.left) / dBounds.width) * config.dockColumns)
                                                        .toInt()
                                                        .coerceIn(0, (config.dockColumns - 1).coerceAtLeast(0))
                                                    dragTargetDockPos = dockPos
                                                } else {
                                                    dragTargetDockPos = null
                                                }

                                                // Screen-edge page flip detection (left/right edge)
                                                val gBounds = gridBoundsInRoot
                                                val edgeZonePx = with(density) { 40.dp.toPx() }
                                                if (moved && !nowOverRemove && dragTargetDockPos == null && gBounds.width > 0f) {
                                                    val canGoLeft = useInfinite || pagerState.currentPage > 0
                                                    val canGoRight = useInfinite || pagerState.currentPage < pageCount - 1
                                                    dragEdgeDirection = when {
                                                        canGoLeft && fingerRoot.x <= gBounds.left + edgeZonePx -> -1
                                                        canGoRight && fingerRoot.x >= gBounds.right - edgeZonePx -> 1
                                                        else -> 0
                                                    }
                                                } else {
                                                    dragEdgeDirection = 0
                                                }

                                                // Compute target cell relative to active grid bounds (works across any page!)
                                                val (tCol, tRow) = if (gBounds.width > 0f && gBounds.height > 0f) {
                                                    val relX = (fingerRoot.x - gBounds.left).coerceIn(0f, gBounds.width)
                                                    val relY = (fingerRoot.y - gBounds.top).coerceIn(0f, gBounds.height)
                                                    val halfSpanX = (item.colSpan * cellWidthPx) / 2f
                                                    val halfSpanY = (item.rowSpan * cellHeightPx) / 2f
                                                    val c = ((relX - halfSpanX) / cellWidthPx).roundToInt()
                                                        .coerceIn(0, (config.homeColumns - item.colSpan).coerceAtLeast(0))
                                                    val r = ((relY - halfSpanY) / cellHeightPx).roundToInt()
                                                        .coerceIn(0, (config.homeRows - item.rowSpan).coerceAtLeast(0))
                                                    c to r
                                                } else {
                                                    val c = (item.col + (dragOffsetPx.x / cellWidthPx).roundToInt())
                                                        .coerceIn(0, (config.homeColumns - item.colSpan).coerceAtLeast(0))
                                                    val r = (item.row + (dragOffsetPx.y / cellHeightPx).roundToInt())
                                                        .coerceIn(0, (config.homeRows - item.rowSpan).coerceAtLeast(0))
                                                    c to r
                                                }
                                                dragTargetCell = tCol to tRow
                                            },
                                            onDragEnd = {
                                                holdMenuJob?.cancel()
                                                lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                dragEdgeDirection = 0
                                                if (menuOpened) return@detectDragGesturesAfterLongPress
                                                val target = dragTargetCell
                                                val dockPos = dragTargetDockPos
                                                val removeNow = isOverRemoveZone
                                                val destPage = Math.floorMod(pagerState.currentPage, pageCount)
                                                draggingItem = null
                                                dragOffsetPx = Offset.Zero
                                                dragTargetCell = null
                                                dragTargetDockPos = null
                                                isOverRemoveZone = false
                                                if (removeNow) {
                                                    val wId = viewModel.removeHomeItem(item.id)
                                                    if (wId != null) onDeleteWidgetId(wId)
                                                    viewModel.showMessage("Removed from Home")
                                                } else if (moved && dockPos != null) {
                                                    viewModel.moveHomeItemToDock(item.id, dockPos)
                                                } else if (moved && target != null) {
                                                    viewModel.moveHomeItemToCell(
                                                        itemId = item.id,
                                                        targetCol = target.first,
                                                        targetRow = target.second,
                                                        targetPage = destPage,
                                                    )
                                                } else if (!moved) {
                                                    selectedHomeItemForMenu = item
                                                }
                                            },
                                            onDragCancel = {
                                                holdMenuJob?.cancel()
                                                lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                dragEdgeDirection = 0
                                                draggingItem = null
                                                dragOffsetPx = Offset.Zero
                                                dragTargetCell = null
                                                dragTargetDockPos = null
                                                isOverRemoveZone = false
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                when (item) {
                                    is HomeItem.AppShortcut -> {
                                        val app = appsByKey[item.appKey]
                                        if (app != null) {
                                            val focusBlocked = config.focusModeEnabled && app.key in config.focusBlockedAppKeys
                                            AppIconTile(
                                                entry = app,
                                                labelOverride = item.customLabel,
                                                iconSize = homeIconDp,
                                                iconShape = config.iconShape,
                                                showLabel = config.showHomeLabels,
                                                onWallpaper = true,
                                                isDimmed = focusBlocked || (app.isWorkProfile && workState.isWorkProfilePaused),
                                                badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                                badgeStyle = effectiveBadgeStyle,
                                                onClick = {
                                                    val now = SystemClock.uptimeMillis()
                                                    if (draggingItem == null && selectedHomeItemForMenu == null && now - lastLongPressEndedMs > 500L) {
                                                        if (focusBlocked) {
                                                            viewModel.showMessage("${app.label} is paused by Focus Mode")
                                                        } else {
                                                            viewModel.launchApp(app)
                                                        }
                                                    }
                                                },
                                                onLongClick = null,
                                                onSwipeUp = if (item.swipeUpAction != GestureAction.None) {
                                                    { viewModel.executeGesture(item.swipeUpAction) }
                                                } else null,
                                            )
                                        }
                                    }

                                    is HomeItem.FolderItem -> {
                                        val folderApps = item.appKeys.mapNotNull { appsByKey[it] }
                                        FolderIconTile(
                                            name = item.name,
                                            previewApps = folderApps,
                                            folderKey = item.id,
                                            iconSize = homeIconDp,
                                            iconShape = config.iconShape,
                                            folderBackgroundColor = config.folderBgTint.colorHex?.let { Color(it).copy(alpha = 0.86f) },
                                            showLabel = config.showHomeLabels,
                                            onWallpaper = true,
                                            badgeCount = viewModel.badgeCountForFolder(item.appKeys),
                                            badgeStyle = effectiveBadgeStyle,
                                            onClick = {
                                                val now = SystemClock.uptimeMillis()
                                                if (draggingItem == null && selectedHomeItemForMenu == null && now - lastLongPressEndedMs > 500L) {
                                                    viewModel.openFolder(item.id)
                                                }
                                            },
                                            onLongClick = null,
                                            onSwipeUp = if (item.swipeUpAction != GestureAction.None) {
                                                { viewModel.executeGesture(item.swipeUpAction) }
                                            } else null,
                                        )
                                    }

                                    is HomeItem.WidgetItem -> {
                                        val isResizingThis = resizingWidgetId == item.id
                                        HomeWidgetContainer(
                                            widgetItem = item,
                                            widgetWidthDp = (itemWidth - 8.dp).value.roundToInt().coerceAtLeast(60),
                                            widgetHeightDp = (itemHeight - 8.dp).value.roundToInt().coerceAtLeast(60),
                                            cornerRadiusDp = config.widgetCornerStyle.radiusDp,
                                            appWidgetHost = appWidgetHost,
                                            appWidgetManager = appWidgetManager,
                                            isResizing = isResizingThis,
                                            cellWidthPx = cellWidthPx,
                                            cellHeightPx = cellHeightPx,
                                            maxColumns = config.homeColumns,
                                            maxRows = config.homeRows,
                                            onStartResize = {
                                                showHomeMenu = false
                                                selectedHomeItemForMenu = null
                                                resizingWidgetId = item.id
                                            },
                                            onRestoreWidget = {
                                                onRestoreWidgetItem(item)
                                            },
                                            onResizeDelta = { newCol, newRow, newColSpan, newRowSpan ->
                                                viewModel.updateWidgetBounds(
                                                    item.id, newCol, newRow, newColSpan, newRowSpan
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Floating toolbar while resizing a widget (Frame Design, Done, Remove)
                        if (activeResizeWidget != null) {
                            val placeAtBottom = activeResizeWidget.row == 0
                            Surface(
                                modifier = Modifier
                                    .align(if (placeAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                                    .padding(
                                        top = if (placeAtBottom) 0.dp else 18.dp,
                                        bottom = if (placeAtBottom) 10.dp else 0.dp,
                                    )
                                    .zIndex(25f),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                                tonalElevation = 8.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    TextButton(
                                        onClick = {
                                            val styles = WidgetFrameStyle.entries
                                            val next = styles[(styles.indexOf(activeResizeWidget.frameStyle) + 1) % styles.size]
                                            viewModel.setWidgetFrameStyle(activeResizeWidget.id, next)
                                        },
                                    ) {
                                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(activeResizeWidget.frameStyle.displayName, style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(
                                        onClick = { viewModel.toggleWidgetTopAlign(activeResizeWidget.id) },
                                    ) {
                                        Icon(
                                            Icons.Default.VerticalAlignTop,
                                            contentDescription = "Top-align widget",
                                            tint = if (activeResizeWidget.topAlign) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Top",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (activeResizeWidget.topAlign) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            val wId = viewModel.removeHomeItem(activeResizeWidget.id)
                                            if (wId != null) onDeleteWidgetId(wId)
                                            resizingWidgetId = null
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Remove widget",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { resizingWidgetId = null },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Done", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        // Grid stays 100% clear; the Delete / Remove bar appears in the Dock zone below the grid.
                    }
                }

                // Configurable Page Indicator
                if (pageCount > 1 && config.pageIndicatorStyle != PageIndicatorStyle.NONE) {
                    PageIndicatorBar(
                        pageCount = pageCount,
                        currentPage = currentLogicalPage,
                        style = config.pageIndicatorStyle,
                    )
                }

                // Search bar ABOVE DOCK
                if (config.searchBarPlacement == SearchBarPlacement.ABOVE_DOCK) {
                    HomeSearchPill(
                        onSearchClick = { viewModel.openDrawer(focusSearch = true) },
                        onSettingsClick = { viewModel.openSettings() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }

                // Persistent Bottom Dock (supports dragging apps in, reordering, dragging out to Home, or to top Remove bar)
                if (config.showDock) {
                    val activeHighlightDockPos = dragTargetDockPos ?: dockDragTargetPos
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .onGloballyPositioned { coords -> dockBoundsInRoot = coords.boundsInRoot() },
                        shape = RoundedCornerShape(28.dp),
                        color = run {
                            val dockTintHex = config.dockBgTint.colorHex
                            when {
                                config.transparentDock && !isAnyDragging -> Color.Transparent
                                config.transparentDock && isAnyDragging -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.35f)
                                dockTintHex != null -> Color(dockTintHex).copy(alpha = 0.86f)
                                else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
                            }
                        },
                        tonalElevation = if (config.transparentDock && !isAnyDragging) 0.dp else 6.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val dockByPos = config.dockItems.associateBy { it.position }
                            for (pos in 0 until config.dockColumns) {
                                val item = dockByPos[pos]
                                val isSlotHighlighted = activeHighlightDockPos == pos
                                val isThisDockDragged = item != null && draggingDockItem?.id == item.id
                                var slotRootPos by remember(pos) { mutableStateOf(Offset.Zero) }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .then(
                                            if (isSlotHighlighted) {
                                                Modifier
                                                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                                            } else if (isAnyDragging) {
                                                Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                            } else Modifier
                                        )
                                        .onGloballyPositioned { coords -> slotRootPos = coords.positionInRoot() }
                                        .then(
                                            if (item != null) {
                                                Modifier.pointerInput(item.id, item.position, config.dockColumns, config.lockHomeLayout) {
                                                    var moved = false
                                                    var menuOpened = false
                                                    var holdJob: Job? = null
                                                    var currentRoot = Offset.Zero
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { localOffset ->
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                            if (config.lockHomeLayout) {
                                                                menuOpened = true
                                                                if (item is DockItem.DockApp) {
                                                                    selectedDockItemForMenu = item
                                                                }
                                                                return@detectDragGesturesAfterLongPress
                                                            }
                                                            moved = false
                                                            menuOpened = false
                                                            currentRoot = slotRootPos + localOffset
                                                            draggingDockItem = item
                                                            dockDragRootPos = currentRoot
                                                            dockDragTargetPos = item.position
                                                            dockDragTargetCell = null
                                                            dockDragOverRemove = false
                                                            holdJob?.cancel()
                                                            holdJob = dragMenuScope.launch {
                                                                delay(550L)
                                                                if (!moved && draggingDockItem?.id == item.id) {
                                                                    menuOpened = true
                                                                    lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    draggingDockItem = null
                                                                    dockDragTargetPos = null
                                                                    dockDragTargetCell = null
                                                                    dockDragOverRemove = false
                                                                    selectedDockItemForMenu = item
                                                                }
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            if (menuOpened) return@detectDragGesturesAfterLongPress
                                                            change.consume()
                                                            currentRoot += dragAmount
                                                            dockDragRootPos = currentRoot
                                                            if ((currentRoot - (slotRootPos + Offset(40f, 40f))).getDistance() > 26f ||
                                                                kotlin.math.abs(dragAmount.x) > 3f || kotlin.math.abs(dragAmount.y) > 3f
                                                            ) {
                                                                moved = true
                                                                holdJob?.cancel()
                                                            }
                                                            val gBounds = gridBoundsInRoot
                                                            val dBounds = dockBoundsInRoot
                                                            val rBounds = removeBarBoundsInRoot
                                                            val removeThresholdY = if (rBounds.bottom > 0f) rBounds.bottom + 36f else gBounds.top + 20f
                                                            val overRemove = currentRoot.y <= removeThresholdY
                                                            if (overRemove && !dockDragOverRemove) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            }
                                                            dockDragOverRemove = overRemove

                                                            if (overRemove) {
                                                                dockDragTargetPos = null
                                                                dockDragTargetCell = null
                                                            } else if (dBounds.width > 0f && currentRoot.y >= dBounds.top - 24f) {
                                                                val p = (((currentRoot.x - dBounds.left) / dBounds.width) * config.dockColumns)
                                                                    .toInt()
                                                                    .coerceIn(0, (config.dockColumns - 1).coerceAtLeast(0))
                                                                dockDragTargetPos = p
                                                                dockDragTargetCell = null
                                                            } else if (gBounds.width > 0f && gBounds.height > 0f) {
                                                                val cW = gBounds.width / config.homeColumns
                                                                val cH = gBounds.height / config.homeRows
                                                                val tCol = ((currentRoot.x - gBounds.left) / cW).toInt()
                                                                    .coerceIn(0, (config.homeColumns - 1).coerceAtLeast(0))
                                                                val tRow = ((currentRoot.y - gBounds.top) / cH).toInt()
                                                                    .coerceIn(0, (config.homeRows - 1).coerceAtLeast(0))
                                                                dockDragTargetCell = tCol to tRow
                                                                dockDragTargetPos = null
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            holdJob?.cancel()
                                                            lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                            if (menuOpened) return@detectDragGesturesAfterLongPress
                                                            val removeNow = dockDragOverRemove
                                                            val tDock = dockDragTargetPos
                                                            val tCell = dockDragTargetCell
                                                            draggingDockItem = null
                                                            dockDragTargetPos = null
                                                            dockDragTargetCell = null
                                                            dockDragOverRemove = false
                                                            if (removeNow) {
                                                                viewModel.removeDockItem(item.id)
                                                                viewModel.showMessage("Removed from Dock")
                                                            } else if (moved && tDock != null) {
                                                                viewModel.moveDockItemToPosition(item.id, tDock)
                                                            } else if (moved && tCell != null) {
                                                                viewModel.moveDockItemToHome(
                                                                    item.id,
                                                                    viewModel.currentPage.value,
                                                                    tCell.first,
                                                                    tCell.second,
                                                                )
                                                            } else if (!moved) {
                                                                selectedDockItemForMenu = item
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            holdJob?.cancel()
                                                            lastLongPressEndedMs = SystemClock.uptimeMillis()
                                                            draggingDockItem = null
                                                            dockDragTargetPos = null
                                                            dockDragTargetCell = null
                                                            dockDragOverRemove = false
                                                        },
                                                    )
                                                }
                                            } else Modifier
                                        )
                                        .graphicsLayer { alpha = if (isThisDockDragged) 0.25f else 1f },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when (item) {
                                        is DockItem.DockApp -> {
                                            val app = appsByKey[item.appKey]
                                            if (app != null) {
                                                val focusBlocked = config.focusModeEnabled && app.key in config.focusBlockedAppKeys
                                                AppIconTile(
                                                    entry = app,
                                                    labelOverride = item.customLabel,
                                                    iconSize = dockIconDp,
                                                    iconShape = config.iconShape,
                                                    showLabel = config.showDockLabels,
                                                    onWallpaper = config.transparentDock,
                                                    isDimmed = focusBlocked || (app.isWorkProfile && workState.isWorkProfilePaused),
                                                    badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                                    badgeStyle = effectiveBadgeStyle,
                                                    onClick = {
                                                        val now = SystemClock.uptimeMillis()
                                                        if (draggingDockItem == null && selectedDockItemForMenu == null && now - lastLongPressEndedMs > 500L) {
                                                            if (focusBlocked) viewModel.showMessage("${app.label} is paused by Focus Mode")
                                                            else viewModel.launchApp(app)
                                                        }
                                                    },
                                                    onLongClick = null,
                                                    onSwipeUp = if (item.swipeUpAction != GestureAction.None) {
                                                        { viewModel.executeGesture(item.swipeUpAction) }
                                                    } else null,
                                                )
                                            }
                                        }

                                        is DockItem.DockFolder -> {
                                            val folderApps = item.appKeys.mapNotNull { appsByKey[it] }
                                            FolderIconTile(
                                                name = item.name,
                                                previewApps = folderApps,
                                                folderKey = item.id,
                                                iconSize = dockIconDp,
                                                iconShape = config.iconShape,
                                                folderBackgroundColor = config.folderBgTint.colorHex?.let { Color(it).copy(alpha = 0.86f) },
                                                showLabel = config.showDockLabels,
                                                onWallpaper = config.transparentDock,
                                                badgeCount = viewModel.badgeCountForFolder(item.appKeys),
                                                badgeStyle = effectiveBadgeStyle,
                                                onClick = {
                                                    val now = SystemClock.uptimeMillis()
                                                    if (draggingDockItem == null && selectedDockItemForMenu == null && now - lastLongPressEndedMs > 500L) {
                                                        viewModel.openFolder(item.id)
                                                    }
                                                },
                                                onLongClick = null,
                                                onSwipeUp = if (item.swipeUpAction != GestureAction.None) {
                                                    { viewModel.executeGesture(item.swipeUpAction) }
                                                } else null,
                                            )
                                        }

                                        null -> {
                                            if (pos == config.dockColumns - 1 && config.dockItems.size < config.dockColumns) {
                                                IconButton(onClick = { viewModel.openDrawer() }) {
                                                    Icon(
                                                        imageVector = Icons.Default.Apps,
                                                        contentDescription = "All Apps",
                                                        tint = if (config.transparentDock) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.size(48.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Search bar BELOW DOCK
                if (config.searchBarPlacement == SearchBarPlacement.BELOW_DOCK) {
                    HomeSearchPill(
                        onSearchClick = { viewModel.openDrawer(focusSearch = true) },
                        onSettingsClick = { viewModel.openSettings() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            // Glowing edge indicator when holding a dragged item at the left/right screen edge to flip pages
            if (draggingItem != null && dragEdgeDirection != 0) {
                Box(
                    modifier = Modifier
                        .align(if (dragEdgeDirection < 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 4.dp)
                        .width(10.dp)
                        .height(140.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)),
                )
            }

            // Floating cross-page preview once the dragged item moves onto a different page
            val crossPageItem = draggingItem?.takeIf { it.page != currentLogicalPage }
            if (crossPageItem != null) {
                val previewWidthDp = if (crossPageItem is HomeItem.WidgetItem) 140.dp else (homeIconDp + 28.dp)
                val previewHeightDp = if (crossPageItem is HomeItem.WidgetItem) 72.dp else (homeIconDp + 32.dp)
                val halfW = with(density) { (previewWidthDp / 2).toPx() }
                val halfH = with(density) { (previewHeightDp / 2).toPx() }
                val statusBarTopPx = WindowInsets.statusBars.getTop(density)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (dragFingerRoot.x - halfW).roundToInt(),
                                (dragFingerRoot.y - statusBarTopPx - halfH).roundToInt(),
                            )
                        }
                        .size(width = previewWidthDp, height = previewHeightDp)
                        .zIndex(20f),
                    contentAlignment = Alignment.Center,
                ) {
                    when (crossPageItem) {
                        is HomeItem.AppShortcut -> {
                            val app = appsByKey[crossPageItem.appKey]
                            if (app != null) {
                                AppIconTile(
                                    entry = app,
                                    labelOverride = crossPageItem.customLabel,
                                    iconSize = homeIconDp,
                                    iconShape = config.iconShape,
                                    showLabel = config.showHomeLabels,
                                    onWallpaper = true,
                                    onClick = {},
                                    onLongClick = null,
                                )
                            }
                        }
                        is HomeItem.FolderItem -> {
                            val folderApps = crossPageItem.appKeys.mapNotNull { appsByKey[it] }
                            FolderIconTile(
                                name = crossPageItem.name,
                                previewApps = folderApps,
                                iconSize = homeIconDp,
                                iconShape = config.iconShape,
                                showLabel = config.showHomeLabels,
                                onWallpaper = true,
                                onClick = {},
                                onLongClick = null,
                            )
                        }
                        is HomeItem.WidgetItem -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
                                tonalElevation = 8.dp,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Widgets,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Widget ${crossPageItem.colSpan}×${crossPageItem.rowSpan}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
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

    // Long-press empty home menu
    if (showHomeMenu) {
        AlertDialog(
            onDismissRequest = { showHomeMenu = false },
            title = { Text("Home Screen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!config.lockHomeLayout) {
                        FilledTonalButton(
                            onClick = {
                                showHomeMenu = false
                                showWidgetPicker = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Widgets, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add Widget")
                        }
                        FilledTonalButton(
                            onClick = {
                                showHomeMenu = false
                                showCreateFolderDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create Folder")
                        }
                    } else {
                        Text(
                            text = "Home layout is locked. Unlock below or in Settings → Workspace & Dock to edit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = {
                                viewModel.updateConfig { it.copy(lockHomeLayout = false) }
                                showHomeMenu = false
                                viewModel.showMessage("Home layout unlocked")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Unlock Home Layout")
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            showHomeMenu = false
                            onOpenWallpaperPicker()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Wallpaper, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Wallpaper & Style")
                    }
                    if (workState.hasWorkProfile) {
                        FilledTonalButton(
                            onClick = {
                                showHomeMenu = false
                                viewModel.toggleWorkProfile()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                if (workState.isWorkProfilePaused) Icons.Default.Work else Icons.Default.WorkOff,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (workState.isWorkProfilePaused) "Turn On Work Profile" else "Pause Work Profile")
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            showHomeMenu = false
                            viewModel.toggleFocusMode()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.DoNotDisturbOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (config.focusModeEnabled) "Turn Off Focus Mode" else "Turn On Focus Mode")
                    }
                    if (config.kidsModeFeatureEnabled && config.kidsAllowedAppKeys.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                showHomeMenu = false
                                viewModel.enterKidsMode()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.ChildCare, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Enter Kids Mode")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showHomeMenu = false
                            viewModel.openSettings()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Horizon Settings")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHomeMenu = false }) { Text("Close") }
            },
        )
    }

    // Visual Horizon Widget Picker
    if (showWidgetPicker) {
        WidgetPickerDialog(
            appWidgetManager = appWidgetManager,
            maxColumns = config.homeColumns,
            maxRows = config.homeRows,
            refreshKey = visibleApps.size,
            onSelectWidget = { providerInfo, cols, rows ->
                showWidgetPicker = false
                onSelectWidgetProvider(providerInfo, cols, rows)
            },
            onDismiss = { showWidgetPicker = false },
        )
    }

    // Create Folder dialog
    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("Apps") }
        var selectedKeys by remember { mutableStateOf(setOf<String>()) }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text("Folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Tap apps to include (${selectedKeys.size} selected):",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.height(220.dp),
                    ) {
                        items(visibleApps, key = { it.key }) { app ->
                            val isSelected = app.key in selectedKeys
                            Box(
                                modifier = Modifier
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    ),
                            ) {
                                AppIconTile(
                                    entry = app,
                                    iconSize = 40.dp,
                                    showLabel = true,
                                    onWallpaper = false,
                                    onClick = {
                                        selectedKeys = if (isSelected) selectedKeys - app.key else selectedKeys + app.key
                                    },
                                    onLongClick = {},
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createFolderOnHome(folderName, selectedKeys.toList())
                        showCreateFolderDialog = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Open Folder Popup Dialog
    val activeFolder = openFolderId?.let { id ->
        config.homeItems.filterIsInstance<HomeItem.FolderItem>().firstOrNull { it.id == id }
            ?: config.dockItems.filterIsInstance<DockItem.DockFolder>().firstOrNull { it.id == id }
    }
    if (activeFolder != null) {
        val folderId = when (activeFolder) {
            is HomeItem.FolderItem -> activeFolder.id
            is DockItem.DockFolder -> activeFolder.id
            else -> ""
        }
        val folderName = when (activeFolder) {
            is HomeItem.FolderItem -> activeFolder.name
            is DockItem.DockFolder -> activeFolder.name
            else -> "Folder"
        }
        val folderKeys = when (activeFolder) {
            is HomeItem.FolderItem -> activeFolder.appKeys
            is DockItem.DockFolder -> activeFolder.appKeys
            else -> emptyList()
        }
        FolderOverlay(
            folderId = folderId,
            folderName = folderName,
            folderApps = folderKeys.mapNotNull { appsByKey[it] },
            allApps = visibleApps,
            viewModel = viewModel,
            isDraggingOut = folderDragApp != null,
            onDragOutStart = { app, rootPos ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                folderDragApp = folderId to app
                folderDragRootPos = rootPos
                folderDragOverRemove = false
            },
            onDragOutMove = { rootPos ->
                folderDragRootPos = rootPos
                val bounds = gridBoundsInRoot
                if (bounds.width > 0f && bounds.height > 0f) {
                    val cellW = bounds.width / config.homeColumns
                    val cellH = bounds.height / config.homeRows
                    val relX = rootPos.x - bounds.left
                    val relY = rootPos.y - bounds.top
                    val rBounds = removeBarBoundsInRoot
                    val removeThresholdY = if (rBounds.bottom > 0f) rBounds.bottom + 36f else bounds.top + 20f
                    val nowOverRemove = rootPos.y <= removeThresholdY
                    if (nowOverRemove && !folderDragOverRemove) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    folderDragOverRemove = nowOverRemove
                    val tCol = (relX / cellW).toInt().coerceIn(0, (config.homeColumns - 1).coerceAtLeast(0))
                    val tRow = (relY / cellH).toInt().coerceIn(0, (config.homeRows - 1).coerceAtLeast(0))
                    folderDragTargetCell = tCol to tRow
                }
            },
            onDragOutEnd = {
                val drag = folderDragApp
                val target = folderDragTargetCell
                val removeNow = folderDragOverRemove
                folderDragApp = null
                folderDragTargetCell = null
                folderDragOverRemove = false
                if (drag != null) {
                    val (srcFolderId, app) = drag
                    if (removeNow) {
                        viewModel.removeAppFromFolder(srcFolderId, app.key)
                        viewModel.showMessage("Removed ${app.label} from folder")
                    } else if (target != null) {
                        viewModel.moveAppOutOfFolderToCell(
                            folderId = srcFolderId,
                            appKey = app.key,
                            targetPage = viewModel.currentPage.value,
                            targetCol = target.first,
                            targetRow = target.second,
                        )
                    } else {
                        viewModel.moveAppOutOfFolderToHome(srcFolderId, app.key)
                    }
                    viewModel.openFolder(null)
                }
            },
            onDragOutCancel = {
                folderDragApp = null
                folderDragTargetCell = null
                folderDragOverRemove = false
            },
            onDismiss = { viewModel.openFolder(null) },
        )
    }

    // Floating dragged icon while dragging a Dock item
    draggingDockItem?.let { dItem ->
        val dragBoxWidth = (dockIconDp + 28.dp)
        val halfWidthPx = with(density) { (dragBoxWidth / 2).toPx() }
        val halfIconPx = with(density) { (dockIconDp / 2).toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
        ) {
            Box(
                modifier = Modifier
                    .width(dragBoxWidth)
                    .offset {
                        IntOffset(
                            (dockDragRootPos.x - halfWidthPx).roundToInt(),
                            (dockDragRootPos.y - halfIconPx).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        alpha = 0.94f
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (dItem) {
                    is DockItem.DockApp -> appsByKey[dItem.appKey]?.let { app ->
                        AppIconTile(
                            entry = app,
                            iconSize = dockIconDp,
                            showLabel = config.showDockLabels,
                            onWallpaper = true,
                            onClick = {},
                            onLongClick = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    is DockItem.DockFolder -> FolderIconTile(
                        name = dItem.name,
                        previewApps = dItem.appKeys.mapNotNull { appsByKey[it] },
                        iconSize = dockIconDp,
                        showLabel = config.showDockLabels,
                        onWallpaper = true,
                        onClick = {},
                        onLongClick = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    // Floating dragged icon while continuously dragging an app out of a folder
    folderDragApp?.let { (_, app) ->
        val dragBoxWidth = (homeIconDp + 28.dp)
        val halfWidthPx = with(density) { (dragBoxWidth / 2).toPx() }
        val halfIconPx = with(density) { (homeIconDp / 2).toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
        ) {
            Box(
                modifier = Modifier
                    .width(dragBoxWidth)
                    .offset {
                        IntOffset(
                            (folderDragRootPos.x - halfWidthPx).roundToInt(),
                            (folderDragRootPos.y - halfIconPx).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        alpha = 0.94f
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIconTile(
                    entry = app,
                    iconSize = homeIconDp,
                    showLabel = config.showHomeLabels,
                    onWallpaper = true,
                    onClick = {},
                    onLongClick = null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Floating dragged icon while continuously dragging an app from the App Drawer onto Home
    drawerDragState?.let { st ->
        val dragBoxWidth = (homeIconDp + 28.dp)
        val halfWidthPx = with(density) { (dragBoxWidth / 2).toPx() }
        val halfIconPx = with(density) { (homeIconDp / 2).toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
        ) {
            Box(
                modifier = Modifier
                    .width(dragBoxWidth)
                    .offset {
                        IntOffset(
                            (st.rootPos.x - halfWidthPx).roundToInt(),
                            (st.rootPos.y - halfIconPx).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        alpha = 0.94f
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIconTile(
                    entry = st.app,
                    iconSize = homeIconDp,
                    iconShape = config.iconShape,
                    showLabel = config.showHomeLabels,
                    onWallpaper = true,
                    onClick = {},
                    onLongClick = null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Home item context menu
    selectedHomeItemForMenu?.let { item ->
        HomeItemMenuDialog(
            item = item,
            pageCount = config.pageCount,
            homeColumns = config.homeColumns,
            homeRows = config.homeRows,
            appsByKey = appsByKey,
            appRepository = viewModel.appRepository,
            isLayoutLocked = config.lockHomeLayout,
            onDismiss = { selectedHomeItemForMenu = null },
            onMovePage = { target ->
                viewModel.moveHomeItemToPage(item.id, target)
                selectedHomeItemForMenu = null
            },
            onConfigureSwipeUp = {
                selectedHomeItemForMenu = null
                swipeConfigTarget = false to item.id
            },
            onResizeWidget = { c, r ->
                viewModel.resizeWidget(item.id, c, r)
                selectedHomeItemForMenu = null
            },
            onInteractiveResize = {
                showHomeMenu = false
                selectedHomeItemForMenu = null
                resizingWidgetId = item.id
            },
            onCycleWidgetStyle = { style ->
                viewModel.setWidgetFrameStyle(item.id, style)
            },
            onAppInfo = { app ->
                viewModel.appRepository.openAppInfo(app)
                selectedHomeItemForMenu = null
            },
            onEditIcon = { app ->
                selectedHomeItemForMenu = null
                viewModel.refreshIconPacks()
                editIconApp = app
            },
            onRemove = {
                val widgetId = viewModel.removeHomeItem(item.id)
                if (widgetId != null) onDeleteWidgetId(widgetId)
                selectedHomeItemForMenu = null
            },
        )
    }

    // Dock item context menu (shows native App Shortcuts when layout is locked or unlocked)
    selectedDockItemForMenu?.let { item ->
        val dockApp = (item as? DockItem.DockApp)?.let { appsByKey[it.appKey] }
        val dockShortcuts = remember(dockApp?.key) {
            dockApp?.let { viewModel.appRepository.getAppShortcuts(it) }.orEmpty()
        }
        AlertDialog(
            onDismissRequest = { selectedDockItemForMenu = null },
            title = {
                val title = when (item) {
                    is DockItem.DockApp -> dockApp?.label ?: "Dock App"
                    is DockItem.DockFolder -> item.name
                }
                Text(title)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dockShortcuts.isNotEmpty()) {
                        Text(
                            text = "App Shortcuts",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        dockShortcuts.forEach { sc ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.appRepository.launchShortcut(sc)
                                    selectedDockItemForMenu = null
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
                                selectedDockItemForMenu = null
                                swipeConfigTarget = true to item.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Set Icon Swipe-Up Action") }
                    }
                    if (dockApp != null) {
                        if (!config.lockHomeLayout && dockApp.key != com.clearhome.launcher.data.AppRepository.HORIZON_SETTINGS_KEY) {
                            OutlinedButton(
                                onClick = {
                                    selectedDockItemForMenu = null
                                    viewModel.refreshIconPacks()
                                    editIconApp = dockApp
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Edit Icon") }
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.appRepository.openAppInfo(dockApp)
                                selectedDockItemForMenu = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("App Info") }
                    }
                    if (!config.lockHomeLayout) {
                        OutlinedButton(
                            onClick = {
                                viewModel.removeDockItem(item.id)
                                selectedDockItemForMenu = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Remove from Dock")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDockItemForMenu = null }) { Text("Close") }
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

    // Icon Swipe-Up Action picker (including Launch Any App)
    swipeConfigTarget?.let { (isDock, itemId) ->
        var pickingApp by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { swipeConfigTarget = null },
            title = { Text(if (pickingApp) "Choose App to Launch" else "Icon Swipe-Up Action") },
            text = {
                if (pickingApp) {
                    androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(visibleApps.size) { idx ->
                            val app = visibleApps[idx]
                            TextButton(
                                onClick = {
                                    val action = GestureAction.LaunchApp(app.key, app.label)
                                    if (isDock) viewModel.setDockItemSwipeUpAction(itemId, action)
                                    else viewModel.setHomeItemSwipeUpAction(itemId, action)
                                    swipeConfigTarget = null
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
                                    if (isDock) viewModel.setDockItemSwipeUpAction(itemId, action)
                                    else viewModel.setHomeItemSwipeUpAction(itemId, action)
                                    swipeConfigTarget = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(action.displayName)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swipeConfigTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HomeSearchPill(
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onSearchClick),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search apps",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Search apps...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Horizon Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PageIndicatorBar(
    pageCount: Int,
    currentPage: Int,
    style: PageIndicatorStyle,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (style) {
            PageIndicatorStyle.NONE -> Unit
            PageIndicatorStyle.DOTS -> {
                repeat(pageCount) { idx ->
                    val active = idx == currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.5f)
                            )
                    )
                }
            }
            PageIndicatorStyle.DASHES -> {
                repeat(pageCount) { idx ->
                    val active = idx == currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(if (active) 22.dp else 10.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.45f)
                            )
                    )
                }
            }
            PageIndicatorStyle.LINE -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.3f)),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        repeat(pageCount) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (idx == currentPage) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }
            PageIndicatorStyle.NUMBERS -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                ) {
                    Text(
                        text = "${currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeWidgetContainer(
    widgetItem: HomeItem.WidgetItem,
    widgetWidthDp: Int,
    widgetHeightDp: Int,
    cornerRadiusDp: Int,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    isResizing: Boolean,
    cellWidthPx: Float,
    cellHeightPx: Float,
    maxColumns: Int,
    maxRows: Int,
    onStartResize: () -> Unit,
    onRestoreWidget: () -> Unit = {},
    onResizeDelta: (newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val info = remember(widgetItem.appWidgetId) {
        appWidgetManager.getAppWidgetInfo(widgetItem.appWidgetId)
    }
    var lastReportedSize by remember(widgetItem.appWidgetId) { mutableStateOf(0 to 0) }
    val cornerShape = RoundedCornerShape(cornerRadiusDp.dp)
    val frameColor = when (widgetItem.frameStyle) {
        WidgetFrameStyle.TRANSPARENT -> Color.Transparent
        WidgetFrameStyle.FROSTED -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.58f)
        WidgetFrameStyle.CARD -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
    }

    fun applyCornerClip(hostView: View, radiusDp: Int) {
        // Remove Android's default outer widget padding so the rounded clip hugs the actual widget card!
        hostView.setPadding(0, 0, 0, 0)
        val radiusPx = radiusDp * context.resources.displayMetrics.density
        if (radiusPx > 0f) {
            hostView.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    val child = (view as? ViewGroup)?.takeIf { it.childCount > 0 }?.getChildAt(0)
                    if (child != null && child.width > 0 && child.height > 0) {
                        outline.setRoundRect(
                            child.left + child.paddingLeft,
                            child.top + child.paddingTop,
                            child.right - child.paddingRight,
                            child.bottom - child.paddingBottom,
                            radiusPx,
                        )
                    } else {
                        outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                    }
                }
            }
            hostView.clipToOutline = true
        } else {
            hostView.outlineProvider = ViewOutlineProvider.BACKGROUND
            hostView.clipToOutline = false
        }
        hostView.invalidateOutline()
    }

    fun reportWidgetSize(hostView: android.appwidget.AppWidgetHostView, wDp: Int, hDp: Int) {
        runCatching {
            val opts = Bundle().apply {
                putInt(
                    AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
                    AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                )
                // Provide Samsung/OEM span hints so multi-layout widgets (like Weather 2x1, 2x2, 4x1, 4x2) switch layouts cleanly
                putInt("semAppWidgetColumnSpan", widgetItem.colSpan)
                putInt("semAppWidgetRowSpan", widgetItem.rowSpan)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(opts, listOf(SizeF(wDp.toFloat(), hDp.toFloat())))
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(opts, wDp, hDp, wDp, hDp)
            }
        }
    }

    Box(
        modifier = modifier
            .clip(cornerShape)
            .background(frameColor)
            .then(
                if (isResizing) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, cornerShape)
                } else Modifier
            ),
        contentAlignment = if (widgetItem.topAlign) Alignment.TopCenter else Alignment.Center,
    ) {
        if (info != null) {
            key(widgetItem.appWidgetId, widgetItem.topAlign) {
                val targetHeightParam = if (widgetItem.topAlign) {
                    ViewGroup.LayoutParams.WRAP_CONTENT
                } else {
                    ViewGroup.LayoutParams.MATCH_PARENT
                }
                AndroidView(
                    factory = { ctx ->
                        val hostView = appWidgetHost.createView(ctx, widgetItem.appWidgetId, info)
                        hostView.setAppWidget(widgetItem.appWidgetId, info)
                        hostView.layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            targetHeightParam,
                        )
                        applyCornerClip(hostView, cornerRadiusDp)
                        reportWidgetSize(hostView, widgetWidthDp, widgetHeightDp)
                        lastReportedSize = widgetWidthDp to widgetHeightDp
                        hostView
                    },
                    update = { hostView ->
                        if (hostView.layoutParams?.height != targetHeightParam) {
                            hostView.layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                targetHeightParam,
                            )
                            hostView.requestLayout()
                        }
                        if (widgetItem.topAlign && hostView.childCount > 0) {
                            val child = hostView.getChildAt(0)
                            val lp = child.layoutParams as? android.widget.FrameLayout.LayoutParams
                            if (lp != null && lp.gravity != (android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL)) {
                                lp.gravity = android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL
                                child.layoutParams = lp
                            }
                        }
                        applyCornerClip(hostView, cornerRadiusDp)
                        if (isResizing) {
                            val now = android.os.SystemClock.uptimeMillis()
                            val cancelEvent = android.view.MotionEvent.obtain(
                                now, now, android.view.MotionEvent.ACTION_CANCEL, 0f, 0f, 0,
                            )
                            hostView.dispatchTouchEvent(cancelEvent)
                            cancelEvent.recycle()
                        }
                        val currentSize = widgetWidthDp to widgetHeightDp
                        if (lastReportedSize != currentSize) {
                            lastReportedSize = currentSize
                            reportWidgetSize(hostView, widgetWidthDp, widgetHeightDp)
                        }
                    },
                    modifier = if (widgetItem.topAlign) {
                        Modifier.fillMaxWidth().wrapContentHeight()
                    } else {
                        Modifier.fillMaxSize()
                    },
                )
            }
        } else {
            val canRestore = widgetItem.providerComponent.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f))
                    .clickable { if (canRestore) onRestoreWidget() else onStartResize() }
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = if (canRestore) "Tap to Restore Widget" else "Widget unavailable",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (canRestore) "Re-binds in this exact spot" else "Tap to remove",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (isResizing) {
            // Absorb all touches on the widget body while resizing so dragging handles never launches the widget's app
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(widgetItem.id, isResizing) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
            )
            // 4 Interactive Side Resize Handles (Left, Right, Top, Bottom)
            // RIGHT handle
            ResizeHandleDot(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .pointerInput(widgetItem.id, widgetItem.col, widgetItem.row, widgetItem.colSpan, widgetItem.rowSpan, cellWidthPx) {
                        var accumX = 0f
                        detectDragGestures(
                            onDragStart = { accumX = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumX += dragAmount.x
                                val deltaCols = (accumX / cellWidthPx).roundToInt()
                                if (deltaCols != 0) {
                                    accumX -= deltaCols * cellWidthPx
                                    val nextSpan = (widgetItem.colSpan + deltaCols).coerceIn(1, maxColumns - widgetItem.col)
                                    if (nextSpan != widgetItem.colSpan) {
                                        onResizeDelta(widgetItem.col, widgetItem.row, nextSpan, widgetItem.rowSpan)
                                    }
                                }
                            },
                        )
                    },
            )
            // LEFT handle
            ResizeHandleDot(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .pointerInput(widgetItem.id, widgetItem.col, widgetItem.row, widgetItem.colSpan, widgetItem.rowSpan, cellWidthPx) {
                        var accumX = 0f
                        detectDragGestures(
                            onDragStart = { accumX = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumX += dragAmount.x
                                val deltaCols = (accumX / cellWidthPx).roundToInt()
                                if (deltaCols != 0) {
                                    accumX -= deltaCols * cellWidthPx
                                    val rightEdge = widgetItem.col + widgetItem.colSpan
                                    val nextCol = (widgetItem.col + deltaCols).coerceIn(0, rightEdge - 1)
                                    val nextSpan = rightEdge - nextCol
                                    if (nextCol != widgetItem.col) {
                                        onResizeDelta(nextCol, widgetItem.row, nextSpan, widgetItem.rowSpan)
                                    }
                                }
                            },
                        )
                    },
            )
            // BOTTOM handle
            ResizeHandleDot(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .pointerInput(widgetItem.id, widgetItem.col, widgetItem.row, widgetItem.colSpan, widgetItem.rowSpan, cellHeightPx) {
                        var accumY = 0f
                        detectDragGestures(
                            onDragStart = { accumY = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumY += dragAmount.y
                                val deltaRows = (accumY / cellHeightPx).roundToInt()
                                if (deltaRows != 0) {
                                    accumY -= deltaRows * cellHeightPx
                                    val nextSpan = (widgetItem.rowSpan + deltaRows).coerceIn(1, maxRows - widgetItem.row)
                                    if (nextSpan != widgetItem.rowSpan) {
                                        onResizeDelta(widgetItem.col, widgetItem.row, widgetItem.colSpan, nextSpan)
                                    }
                                }
                            },
                        )
                    },
            )
            // TOP handle
            ResizeHandleDot(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .pointerInput(widgetItem.id, widgetItem.col, widgetItem.row, widgetItem.colSpan, widgetItem.rowSpan, cellHeightPx) {
                        var accumY = 0f
                        detectDragGestures(
                            onDragStart = { accumY = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumY += dragAmount.y
                                val deltaRows = (accumY / cellHeightPx).roundToInt()
                                if (deltaRows != 0) {
                                    accumY -= deltaRows * cellHeightPx
                                    val bottomEdge = widgetItem.row + widgetItem.rowSpan
                                    val nextRow = (widgetItem.row + deltaRows).coerceIn(0, bottomEdge - 1)
                                    val nextSpan = bottomEdge - nextRow
                                    if (nextRow != widgetItem.row) {
                                        onResizeDelta(widgetItem.col, nextRow, widgetItem.colSpan, nextSpan)
                                    }
                                }
                            },
                        )
                    },
            )
        }
    }
}

@Composable
private fun ResizeHandleDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .padding(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .border(2.dp, Color.White, CircleShape),
    )
}

@Composable
private fun FolderOverlay(
    folderId: String,
    folderName: String,
    folderApps: List<AppEntry>,
    allApps: List<AppEntry>,
    viewModel: LauncherViewModel,
    isDraggingOut: Boolean,
    onDragOutStart: (AppEntry, Offset) -> Unit,
    onDragOutMove: (Offset) -> Unit,
    onDragOutEnd: () -> Unit,
    onDragOutCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    var editingName by remember { mutableStateOf(false) }
    var draftName by remember(folderName) { mutableStateOf(folderName) }
    var addingApps by remember { mutableStateOf(false) }
    val config by viewModel.config.collectAsState()
    val badgeCounts by viewModel.badgeCounts.collectAsState()
    val workState by viewModel.workProfileState.collectAsState()

    // Full-screen in-window overlay so dragging an app out of the folder never loses its touch stream
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
            .graphicsLayer { alpha = if (isDraggingOut) 0f else 1f }
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(enabled = !isDraggingOut, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false, onClick = {}),
            shape = RoundedCornerShape(28.dp),
            color = config.folderBgTint.colorHex?.let { Color(it).copy(alpha = 0.95f) }
                ?: MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (editingName) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        label = { Text("Folder name") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = folderName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row {
                            IconButton(onClick = { addingApps = !addingApps }) {
                                Icon(Icons.Default.Add, contentDescription = "Add app to folder")
                            }
                            IconButton(onClick = { editingName = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename folder")
                            }
                        }
                    }
                }

                if (addingApps) {
                    val existingKeys = folderApps.map { it.key }.toSet()
                    val candidates = allApps.filterNot { it.key in existingKeys }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.height(260.dp),
                    ) {
                        items(candidates, key = { it.key }) { app ->
                            AppIconTile(
                                entry = app,
                                iconSize = 42.dp,
                                showLabel = true,
                                onWallpaper = false,
                                onClick = { viewModel.addAppToFolder(folderId, app.key) },
                                onLongClick = null,
                            )
                        }
                    }
                } else if (folderApps.isEmpty()) {
                    Text(
                        text = "Folder is empty. Tap + above to add apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "Hold and drag any app out to place it on Home",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(250.dp),
                    ) {
                        items(folderApps, key = { it.key }) { app ->
                            var tileRootPos by remember(app.key) { mutableStateOf(Offset.Zero) }
                            var currentPointerRoot by remember(app.key) { mutableStateOf(Offset.Zero) }
                            Box(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        tileRootPos = coords.positionInRoot()
                                    }
                                    .pointerInput(app.key, folderId, config.lockHomeLayout) {
                                        if (config.lockHomeLayout) return@pointerInput
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { localOffset ->
                                                val startRoot = tileRootPos + localOffset
                                                currentPointerRoot = startRoot
                                                onDragOutStart(app, startRoot)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                currentPointerRoot += dragAmount
                                                onDragOutMove(currentPointerRoot)
                                            },
                                            onDragEnd = { onDragOutEnd() },
                                            onDragCancel = { onDragOutCancel() },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIconTile(
                                    entry = app,
                                    iconSize = 48.dp,
                                    showLabel = true,
                                    onWallpaper = false,
                                    isDimmed = app.isWorkProfile && workState.isWorkProfilePaused,
                                    badgeCount = badgeCounts[app.badgeKey] ?: 0,
                                    badgeStyle = config.badgeStyle,
                                    onClick = {
                                        if (!isDraggingOut) {
                                            onDismiss()
                                            viewModel.launchApp(app)
                                        }
                                    },
                                    onLongClick = null,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (editingName) {
                        TextButton(
                            onClick = {
                                viewModel.renameFolder(folderId, draftName)
                                editingName = false
                            },
                        ) { Text("Save") }
                    } else {
                        TextButton(onClick = onDismiss) { Text("Done") }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeItemMenuDialog(
    item: HomeItem,
    pageCount: Int,
    homeColumns: Int,
    homeRows: Int,
    appsByKey: Map<String, AppEntry>,
    appRepository: com.clearhome.launcher.data.AppRepository,
    isLayoutLocked: Boolean,
    onDismiss: () -> Unit,
    onMovePage: (Int) -> Unit,
    onConfigureSwipeUp: () -> Unit,
    onResizeWidget: (Int, Int) -> Unit,
    onInteractiveResize: () -> Unit,
    onCycleWidgetStyle: (WidgetFrameStyle) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onEditIcon: (AppEntry) -> Unit,
    onRemove: () -> Unit,
) {
    val shortcutApp = (item as? HomeItem.AppShortcut)?.let { appsByKey[it.appKey] }
    val appShortcuts = remember(shortcutApp?.key) {
        shortcutApp?.let { appRepository.getAppShortcuts(it) }.orEmpty()
    }
    val title = when (item) {
        is HomeItem.AppShortcut -> appsByKey[item.appKey]?.label ?: "Shortcut"
        is HomeItem.FolderItem -> item.name
        is HomeItem.WidgetItem -> "Widget (${item.colSpan}×${item.rowSpan})"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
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
                                appRepository.launchShortcut(sc)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: "Shortcut")
                        }
                    }
                } else if (isLayoutLocked) {
                    Text(
                        text = "No extra shortcuts provided by this app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!isLayoutLocked) {
                    if (item is HomeItem.WidgetItem) {
                        FilledTonalButton(
                            onClick = onInteractiveResize,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.OpenWith, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Drag Sides to Resize")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WidgetFrameStyle.entries.forEach { style ->
                                val selected = item.frameStyle == style
                                if (selected) {
                                    FilledTonalButton(
                                        onClick = {},
                                        modifier = Modifier.weight(1f),
                                    ) { Text(style.displayName, maxLines = 1) }
                                } else {
                                    OutlinedButton(
                                        onClick = { onCycleWidgetStyle(style) },
                                        modifier = Modifier.weight(1f),
                                    ) { Text(style.displayName, maxLines = 1) }
                                }
                            }
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onConfigureSwipeUp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Set Icon Swipe-Up Action") }
                    }

                    if (pageCount > 1) {
                        val nextPage = (item.page + 1) % pageCount
                        OutlinedButton(
                            onClick = { onMovePage(nextPage) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Move to Page ${nextPage + 1}") }
                    }
                }

                if (item is HomeItem.AppShortcut) {
                    appsByKey[item.appKey]?.let { app ->
                        if (!isLayoutLocked && app.key != com.clearhome.launcher.data.AppRepository.HORIZON_SETTINGS_KEY) {
                            OutlinedButton(
                                onClick = { onEditIcon(app) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Edit Icon") }
                        }
                        OutlinedButton(
                            onClick = { onAppInfo(app) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("App Info") }
                    }
                }

                if (!isLayoutLocked) {
                    OutlinedButton(
                        onClick = onRemove,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Remove from Home")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
