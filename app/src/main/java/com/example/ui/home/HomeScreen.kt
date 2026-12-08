package com.example.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.grid.DockMetricsCalculator
import com.example.domain.grid.GridAssistantCalculator
import com.example.domain.grid.GridAssistantState
import com.example.domain.grid.GridPlacementEngine
import com.example.domain.grid.WidgetGridBounds
import com.example.domain.model.AppInfo
import com.example.domain.model.FolderModel
import com.example.domain.model.GestureAction
import com.example.domain.model.HomeItemModel
import com.example.domain.model.HomeItemType
import com.example.domain.model.LauncherSettings
import com.example.domain.model.PageTransition
import com.example.domain.model.SearchBarPosition
import com.example.domain.model.SearchBarStyle
import com.example.domain.model.WeatherUiState
import com.example.launcher.AppIconCache
import com.example.launcher.LauncherHaptics
import com.example.launcher.SmartWidgetManager
import com.example.launcher.SystemActionHelper
import com.example.launcher.WidgetHostManager
import com.example.ui.components.AppGridItemContent
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.FolderTileContent
import com.example.ui.components.GridAssistantOverlay
import com.example.ui.components.HostedWidgetTile
import com.example.ui.components.MaterialYouWeatherWidget
import com.example.ui.components.WallpaperLayer
import com.example.ui.components.isWallpaperDark
import com.example.ui.components.launcherHomeGestures
import com.example.ui.components.launcherWorkspaceTapGestures
import com.example.ui.theme.LocalUseDarkTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    homeItems: List<HomeItemModel>,
    folders: Map<Long, FolderModel>,
    installedApps: List<AppInfo>,
    currentPage: Int,
    isEditMode: Boolean,
    selectedEditItemId: Long?,
    isAppDrawerOpen: Boolean = false,
    weatherState: WeatherUiState = WeatherUiState.Loading,
    iconCache: AppIconCache,
    widgetHostManager: WidgetHostManager,
    smartWidgetManager: SmartWidgetManager,
    onPageChanged: (Int) -> Unit,
    onGesture: (GestureAction) -> Unit,
    onRequestWeatherLocationPermission: () -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onToggleWeatherUnit: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddPage: () -> Unit,
    onCreateQuickFolder: () -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onSelectEditItem: (Long?) -> Unit,
    onLaunchHomeApp: (HomeItemModel) -> Unit,
    onOpenFolder: (Long, Rect?) -> Unit,
    onLongPressHomeApp: (AppInfo, HomeItemModel) -> Unit,
    onMoveOrMergeItem: (itemId: Long, targetPage: Int, targetCellX: Int, targetCellY: Int) -> Unit,
    onPinDraggedItemToDock: (itemId: Long, targetSlotIndex: Int) -> Unit,
    onReorderDockItem: (itemId: Long, targetSlotIndex: Int) -> Unit,
    onUnpinDockItemToHome: (itemId: Long) -> Unit,
    onResizeWidget: (HomeItemModel, Int, Int) -> Unit,
    onResizeWidgetToBounds: (HomeItemModel, WidgetGridBounds) -> Unit,
    onMoveItemToPage: (Long, Int) -> Unit,
    onReconfigureWidget: (HomeItemModel) -> Unit,
    onRemoveHomeItem: (HomeItemModel) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val systemDark = LocalUseDarkTheme.current
    val onDarkWallpaper = isWallpaperDark(settings, systemDark)
    val pageCount = settings.homePageCount.coerceIn(1, 7)

    val pagerState = rememberPagerState(
        initialPage = currentPage.coerceIn(0, pageCount - 1),
        pageCount = { pageCount }
    )

    LaunchedEffect(currentPage, pageCount) {
        val target = currentPage.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != currentPage) {
            onPageChanged(pagerState.currentPage)
        }
    }

    val pageFraction = if (pageCount <= 1) 0.5f else {
        (pagerState.currentPage + pagerState.currentPageOffsetFraction) / (pageCount - 1).toFloat()
    }

    val dockItems = remember(homeItems, settings.dockIconCount) {
        homeItems.filter { it.isInDock }
            .sortedBy { it.dockOrder }
            .take(settings.dockIconCount)
    }

    val appLookup = remember(installedApps) {
        installedApps.associateBy { it.componentKey }
    }

    // Shared drag-to-dock state between HomeWorkspaceGrid and HomeDockContainer
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var dockBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var draggedHomeApp by remember { mutableStateOf<HomeItemModel?>(null) }
    var dragPointerInRoot by remember { mutableStateOf<Offset?>(null) }
    var lastHoveredDockSlot by remember { mutableIntStateOf(-1) }

    val isHoveringDock = remember(draggedHomeApp, dragPointerInRoot, dockBoundsInRoot, settings.showDock) {
        val ptr = dragPointerInRoot
        val bounds = dockBoundsInRoot
        settings.showDock && draggedHomeApp != null && ptr != null && bounds != null &&
            bounds.inflate(28f).contains(ptr)
    }

    val hoveredDockSlot: Int? = remember(isHoveringDock, dragPointerInRoot, dockBoundsInRoot, dockItems.size, settings.dockIconCount) {
        if (!isHoveringDock) null else {
            val ptr = dragPointerInRoot ?: return@remember null
            val bounds = dockBoundsInRoot ?: return@remember null
            val normalizedX = ((ptr.x - bounds.left) / bounds.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            DockMetricsCalculator.computeDropSlotIndex(
                normalizedX = normalizedX,
                currentItemCount = dockItems.size,
                maxDockCount = settings.dockIconCount
            )
        }
    }

    LaunchedEffect(hoveredDockSlot, isHoveringDock) {
        val slot = hoveredDockSlot ?: -1
        if (isHoveringDock && slot != lastHoveredDockSlot) {
            LauncherHaptics.performSelectionTick(view)
        }
        lastHoveredDockSlot = slot
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOriginInWindow = coords.positionInRoot()
            }
            .launcherHomeGestures(
                enabled = !isEditMode && draggedHomeApp == null,
                onSwipeUp = { onGesture(settings.swipeUpAction) },
                onSwipeDown = { onGesture(settings.swipeDownAction) },
                onPinch = {
                    if (settings.pinchAction != GestureAction.NONE) {
                        onGesture(settings.pinchAction)
                    }
                }
            )
    ) {
        // 1. Edge-to-edge Wallpaper Layer (with brightness filter when App Drawer is open)
        WallpaperLayer(
            settings = settings,
            pageFraction = pageFraction,
            isAppDrawerOpen = isAppDrawerOpen
        )

        // 2. Main Home Content Column (respects StatusBar & NavigationBar insets cleanly)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = settings.homeHorizontalMarginDp.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Edit Mode Action Bar
            AnimatedVisibility(
                visible = isEditMode,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it }
            ) {
                EditModeTopBar(
                    onAddWidget = onOpenWidgetPicker,
                    onCreateFolder = onCreateQuickFolder,
                    onAddPage = onAddPage,
                    onCustomize = onOpenCustomization,
                    onDone = { onToggleEditMode(false) }
                )
            }

            // Optional Top Search Bar
            if (settings.searchBarPosition == SearchBarPosition.TOP && !isEditMode) {
                Spacer(modifier = Modifier.height(10.dp))
                HomeSearchBar(
                    style = settings.searchBarStyle,
                    providerName = settings.searchProvider.label,
                    glassmorphismEnabled = settings.glassmorphismEnabled,
                    onDarkWallpaper = onDarkWallpaper,
                    onClick = onOpenSearch,
                    onOpenSettings = onOpenSettings
                )
            }

            // Multi-Page Workspace Pager
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = selectedEditItemId == null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val pageItems = remember(homeItems, pageIndex) {
                    homeItems.filter { !it.isInDock && it.page == pageIndex }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pageTransitionEffect(pagerState, pageIndex, settings.pageTransition)
                        .launcherWorkspaceTapGestures(
                            onTap = {
                                if (selectedEditItemId != null) {
                                    onSelectEditItem(null)
                                } else if (isEditMode) {
                                    onToggleEditMode(false)
                                }
                            },
                            onDoubleTap = {
                                if (!isEditMode && settings.doubleTapAction != GestureAction.NONE) {
                                    onGesture(settings.doubleTapAction)
                                }
                            },
                            onLongPress = {
                                if (!isEditMode) {
                                    onOpenCustomization()
                                }
                            }
                        )
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Clean minimalist Clock, Date, Material You Weather & Live Battery Header on Page 0
                        if (pageIndex == 0 && settings.showClockHeader) {
                            MinimalClockHeader(
                                use24Hour = settings.use24HourClock,
                                showAtAGlanceWidgets = settings.showAtAGlanceWidgets,
                                glassmorphismEnabled = settings.glassmorphismEnabled,
                                onDarkWallpaper = onDarkWallpaper,
                                weatherState = weatherState,
                                onTapTime = { SystemActionHelper.openClockApp(context) },
                                onTapDate = { SystemActionHelper.openCalendarApp(context) },
                                onTapWeather = { SystemActionHelper.openWeatherApp(context, settings.searchProvider) },
                                onRequestWeatherLocationPermission = onRequestWeatherLocationPermission,
                                onRefreshWeather = onRefreshWeather,
                                onToggleWeatherUnit = onToggleWeatherUnit
                            )
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Flexible Configurable Multi-Widget & App Grid
                        HomeWorkspaceGrid(
                            pageIndex = pageIndex,
                            pageCount = pageCount,
                            settings = settings,
                            pageItems = pageItems,
                            folders = folders,
                            appLookup = appLookup,
                            isEditMode = isEditMode,
                            selectedEditItemId = selectedEditItemId,
                            isDraggingOverDock = isHoveringDock,
                            onDarkWallpaper = onDarkWallpaper,
                            iconCache = iconCache,
                            widgetHostManager = widgetHostManager,
                            smartWidgetManager = smartWidgetManager,
                            onSelectEditItem = onSelectEditItem,
                            onLaunchHomeApp = onLaunchHomeApp,
                            onOpenFolder = onOpenFolder,
                            onLongPressHomeApp = onLongPressHomeApp,
                            onMoveOrMergeItem = onMoveOrMergeItem,
                            onExternalAppDragUpdate = { item, rootPointer ->
                                draggedHomeApp = item
                                dragPointerInRoot = rootPointer
                            },
                            onExternalAppDragDrop = { item ->
                                val dropSlot = hoveredDockSlot
                                val droppedInDock = isHoveringDock
                                draggedHomeApp = null
                                dragPointerInRoot = null
                                if (droppedInDock) {
                                    LauncherHaptics.performGestureComplete(view)
                                    onPinDraggedItemToDock(item.id, dropSlot ?: dockItems.size)
                                    true
                                } else {
                                    false
                                }
                            },
                            onResizeWidget = onResizeWidget,
                            onResizeWidgetToBounds = onResizeWidgetToBounds,
                            onMoveItemToPage = onMoveItemToPage,
                            onReconfigureWidget = onReconfigureWidget,
                            onRemoveHomeItem = onRemoveHomeItem,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }

            // Page Indicator Dots + Subtle Drawer Cue
            if (settings.showPageIndicators) {
                HomePageIndicatorRow(
                    pageCount = pageCount,
                    currentPage = pagerState.currentPage,
                    onDarkWallpaper = onDarkWallpaper,
                    onOpenDrawer = onOpenDrawer
                )
            }

            // Optional Bottom Search Bar (above Dock)
            if (settings.searchBarPosition == SearchBarPosition.BOTTOM && !isEditMode) {
                HomeSearchBar(
                    style = settings.searchBarStyle,
                    providerName = settings.searchProvider.label,
                    glassmorphismEnabled = settings.glassmorphismEnabled,
                    onDarkWallpaper = onDarkWallpaper,
                    onClick = onOpenSearch,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            // Dynamic Drag-and-Drop Bottom Dock Container
            if (settings.showDock) {
                HomeDockContainer(
                    dockItems = dockItems,
                    settings = settings,
                    appLookup = appLookup,
                    iconCache = iconCache,
                    onDarkWallpaper = onDarkWallpaper,
                    isExternalAppDragging = draggedHomeApp != null,
                    isDragHoveringDock = isHoveringDock,
                    highlightedSlotIndex = hoveredDockSlot,
                    onDockBoundsChanged = { dockBoundsInRoot = it },
                    onLaunchHomeApp = onLaunchHomeApp,
                    onLongPressHomeApp = onLongPressHomeApp,
                    onReorderDockItem = onReorderDockItem,
                    onUnpinDockItemToHome = onUnpinDockItemToHome,
                    onOpenDrawer = onOpenDrawer,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // 3. Unclipped Floating Drag Ghost so apps glide cleanly from Workspace into Bottom Dock
        val activeGhost = draggedHomeApp
        val ghostPointer = dragPointerInRoot
        if (activeGhost != null && ghostPointer != null) {
            val ghostSizePx = with(density) { (settings.homeIconSizeDp + 10).dp.toPx() }
            val localX = ghostPointer.x - rootOriginInWindow.x - ghostSizePx / 2f
            val localY = ghostPointer.y - rootOriginInWindow.y - ghostSizePx / 2f
            val matchedGhostApp = activeGhost.componentKey?.let { appLookup[it] }

            Box(
                modifier = Modifier
                    .zIndex(50f)
                    .offset { IntOffset(localX.roundToInt(), localY.roundToInt()) }
                    .graphicsLayer {
                        scaleX = if (isHoveringDock) 1.14f else 1.08f
                        scaleY = if (isHoveringDock) 1.14f else 1.08f
                        alpha = 0.94f
                    }
                    .testTag("home_drag_floating_ghost")
            ) {
                AppIconArtwork(
                    iconCache = iconCache,
                    packageName = activeGhost.packageName,
                    activityName = activeGhost.activityName,
                    label = matchedGhostApp?.label ?: activeGhost.label,
                    size = settings.homeIconSizeDp.dp,
                    iconShape = settings.iconShape,
                    isLocked = matchedGhostApp?.isLocked == true
                )
            }
        }
    }
}

@Composable
private fun HomeWorkspaceGrid(
    pageIndex: Int,
    pageCount: Int,
    settings: LauncherSettings,
    pageItems: List<HomeItemModel>,
    folders: Map<Long, FolderModel>,
    appLookup: Map<String, AppInfo>,
    isEditMode: Boolean,
    selectedEditItemId: Long?,
    isDraggingOverDock: Boolean,
    onDarkWallpaper: Boolean,
    iconCache: AppIconCache,
    widgetHostManager: WidgetHostManager,
    smartWidgetManager: SmartWidgetManager,
    onSelectEditItem: (Long?) -> Unit,
    onLaunchHomeApp: (HomeItemModel) -> Unit,
    onOpenFolder: (Long, Rect?) -> Unit,
    onLongPressHomeApp: (AppInfo, HomeItemModel) -> Unit,
    onMoveOrMergeItem: (Long, Int, Int, Int) -> Unit,
    onExternalAppDragUpdate: (HomeItemModel?, Offset?) -> Unit,
    onExternalAppDragDrop: (HomeItemModel) -> Boolean,
    onResizeWidget: (HomeItemModel, Int, Int) -> Unit,
    onResizeWidgetToBounds: (HomeItemModel, WidgetGridBounds) -> Unit,
    onMoveItemToPage: (Long, Int) -> Unit,
    onReconfigureWidget: (HomeItemModel) -> Unit,
    onRemoveHomeItem: (HomeItemModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val cols = settings.gridColumns.coerceIn(3, 6)
    val rows = settings.gridRows.coerceIn(4, 7)
    val density = LocalDensity.current
    val view = LocalView.current

    var draggingItemId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var previewCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var activeWidgetAssistant by remember(pageIndex) {
        mutableStateOf<Pair<Long, WidgetGridBounds>?>(null)
    }

    val gridAssistantState: GridAssistantState? = remember(
        settings.gridAssistantEnabled,
        activeWidgetAssistant,
        draggingItemId,
        previewCell,
        isDraggingOverDock,
        pageItems,
        cols,
        rows
    ) {
        if (!settings.gridAssistantEnabled) {
            null
        } else {
            val widgetPair = activeWidgetAssistant
            val activeDragId = draggingItemId
            val activeCell = previewCell
            when {
                widgetPair != null -> GridAssistantCalculator.computeGuides(
                    activeItemId = widgetPair.first,
                    targetBounds = widgetPair.second,
                    pageItems = pageItems,
                    gridColumns = cols,
                    gridRows = rows,
                    allowMergeOverlap = false
                )
                activeDragId != null && activeCell != null && !isDraggingOverDock -> {
                    val draggedItem = pageItems.firstOrNull { it.id == activeDragId }
                    if (draggedItem != null) {
                        GridAssistantCalculator.computeGuides(
                            activeItemId = draggedItem.id,
                            targetBounds = WidgetGridBounds(
                                cellX = activeCell.first,
                                cellY = activeCell.second,
                                spanX = draggedItem.spanX,
                                spanY = draggedItem.spanY
                            ),
                            pageItems = pageItems,
                            gridColumns = cols,
                            gridRows = rows,
                            allowMergeOverlap = draggedItem.type == HomeItemType.APP
                        )
                    } else null
                }
                else -> null
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val cellWidthDp = maxWidth / cols
        val cellHeightDp = maxHeight / rows
        val cellWidthPx = with(density) { cellWidthDp.toPx() }.coerceAtLeast(1f)
        val cellHeightPx = with(density) { cellHeightDp.toPx() }.coerceAtLeast(1f)

        // Subtle architectural grid guides during Edit Mode or Dragging
        if (isEditMode || (draggingItemId != null && !isDraggingOverDock) || activeWidgetAssistant != null) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isHoverCell = !isDraggingOverDock && previewCell == (c to r)
                    val hoverOccupant = if (isHoverCell) {
                        GridPlacementEngine.findItemAtCell(pageItems, pageIndex, c, r)
                    } else null
                    val draggingItem = pageItems.firstOrNull { it.id == draggingItemId }
                    val isMergePreview = isHoverCell &&
                        draggingItem?.type == HomeItemType.APP &&
                        hoverOccupant != null &&
                        hoverOccupant.id != draggingItem.id &&
                        (hoverOccupant.type == HomeItemType.APP || hoverOccupant.type == HomeItemType.FOLDER)

                    Box(
                        modifier = Modifier
                            .offset(x = cellWidthDp * c, y = cellHeightDp * r)
                            .size(width = cellWidthDp, height = cellHeightDp)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    isMergePreview -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)
                                    isHoverCell -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                    else -> Color.White.copy(alpha = if (onDarkWallpaper) 0.04f else 0.14f)
                                }
                            )
                            .border(
                                width = if (isHoverCell) 1.5.dp else 0.5.dp,
                                color = when {
                                    isMergePreview -> MaterialTheme.colorScheme.tertiary
                                    isHoverCell -> MaterialTheme.colorScheme.primary
                                    else -> Color.White.copy(alpha = if (onDarkWallpaper) 0.12f else 0.22f)
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = selectedEditItemId != null && draggingItemId == null) {
                                selectedEditItemId?.let { id ->
                                    onMoveOrMergeItem(id, pageIndex, c, r)
                                }
                            }
                    )
                }
            }
        }

        // Empty subtle hint on secondary pages with no items yet
        if (pageItems.isEmpty() && !isEditMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = (if (onDarkWallpaper) Color(0xFF0F172A) else Color.White).copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = "Long-press anywhere to add widgets or apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (onDarkWallpaper) Color.White.copy(alpha = 0.8f) else Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Render Placed Grid Items (Apps, Folders, and Real Native Widgets)
        pageItems.forEach { item ->
            val clampedX = item.cellX.coerceIn(0, (cols - 1).coerceAtLeast(0))
            val clampedY = item.cellY.coerceIn(0, (rows - 1).coerceAtLeast(0))
            val clampedSpanX = item.spanX.coerceIn(1, cols - clampedX)
            val clampedSpanY = item.spanY.coerceIn(1, rows - clampedY)

            val itemWidthDp = cellWidthDp * clampedSpanX
            val itemHeightDp = cellHeightDp * clampedSpanY
            val isDragging = draggingItemId == item.id
            val isWidgetManipulating = activeWidgetAssistant?.first == item.id
            val isSelected = selectedEditItemId == item.id

            val baseModifier = Modifier
                .offset(x = cellWidthDp * clampedX, y = cellHeightDp * clampedY)
                .then(
                    if (isDragging) {
                        Modifier
                            .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                            .zIndex(20f)
                            .graphicsLayer {
                                scaleX = 1.07f
                                scaleY = 1.07f
                                alpha = 0.92f
                            }
                    } else if (isWidgetManipulating) {
                        Modifier.zIndex(22f)
                    } else if (isSelected) {
                        Modifier.zIndex(10f)
                    } else {
                        Modifier
                    }
                )
                .size(width = itemWidthDp, height = itemHeightDp)

            when (item.type) {
                HomeItemType.WIDGET -> {
                    HostedWidgetTile(
                        item = item,
                        widgetHostManager = widgetHostManager,
                        smartWidgetManager = smartWidgetManager,
                        widthDp = itemWidthDp,
                        heightDp = itemHeightDp,
                        cellWidthPx = cellWidthPx,
                        cellHeightPx = cellHeightPx,
                        cornerRadiusDp = settings.widgetCornerRadiusDp,
                        paddingDp = settings.widgetPaddingDp,
                        isEditMode = isEditMode,
                        isSelected = isSelected,
                        gridColumns = cols,
                        gridRows = rows,
                        pageCount = pageCount,
                        onLongPressWidget = { onSelectEditItem(item.id) },
                        onFinishResize = { onSelectEditItem(null) },
                        onResize = { dx, dy -> onResizeWidget(item, dx, dy) },
                        onResizeToBounds = { bounds -> onResizeWidgetToBounds(item, bounds) },
                        onMoveNextPage = {
                            val nextPage = (pageIndex + 1) % pageCount
                            onMoveItemToPage(item.id, nextPage)
                        },
                        onMoveToCell = { targetX, targetY ->
                            onMoveOrMergeItem(item.id, pageIndex, targetX, targetY)
                        },
                        onLiveBoundsChanged = { bounds ->
                            activeWidgetAssistant = if (bounds != null) {
                                item.id to bounds
                            } else if (activeWidgetAssistant?.first == item.id) {
                                null
                            } else {
                                activeWidgetAssistant
                            }
                        },
                        onReconfigure = { onReconfigureWidget(item) },
                        onRemove = { onRemoveHomeItem(item) },
                        modifier = baseModifier
                    )
                }

                HomeItemType.FOLDER -> {
                    val folderModel = item.folderId?.let { folders[it] }
                    var folderBoundsInRoot by remember(item.id) { mutableStateOf<Rect?>(null) }
                    Box(
                        modifier = baseModifier
                            .onGloballyPositioned { coords ->
                                folderBoundsInRoot = coords.boundsInRoot()
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .pointerInput(item.id, cols, rows, pageIndex) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        LauncherHaptics.performIconLongPress(view)
                                        draggingItemId = item.id
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                        previewCell = clampedX to clampedY
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetX += dragAmount.x
                                        dragOffsetY += dragAmount.y
                                        val targetC = (clampedX + (dragOffsetX / cellWidthPx).roundToInt()).coerceIn(0, cols - 1)
                                        val targetR = (clampedY + (dragOffsetY / cellHeightPx).roundToInt()).coerceIn(0, rows - 1)
                                        val nextCell = targetC to targetR
                                        if (previewCell != nextCell) {
                                            LauncherHaptics.performSelectionTick(view)
                                            previewCell = nextCell
                                        }
                                    },
                                    onDragEnd = {
                                        val target = previewCell
                                        draggingItemId = null
                                        previewCell = null
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                        if (target != null && target != (clampedX to clampedY)) {
                                            LauncherHaptics.performGestureComplete(view)
                                            onMoveOrMergeItem(item.id, pageIndex, target.first, target.second)
                                        } else {
                                            onSelectEditItem(item.id)
                                        }
                                    },
                                    onDragCancel = {
                                        draggingItemId = null
                                        previewCell = null
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    }
                                )
                            }
                            .clickable {
                                LauncherHaptics.performIconTap(view)
                                if (isEditMode) {
                                    onSelectEditItem(item.id)
                                } else {
                                    item.folderId?.let { fId ->
                                        onOpenFolder(fId, folderBoundsInRoot)
                                    }
                                }
                            }
                            .testTag("home_folder_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        FolderTileContent(
                            iconCache = iconCache,
                            folder = folderModel,
                            fallbackTitle = item.label.ifBlank { "Folder" },
                            iconSizeDp = settings.homeIconSizeDp,
                            folderStyle = settings.folderStyle,
                            folderAlpha = settings.folderBackgroundAlpha,
                            showLabel = settings.showHomeLabels,
                            labelSizeSp = settings.iconLabelSizeSp,
                            onDarkWallpaper = onDarkWallpaper,
                            dynamicColorTintEnabled = settings.dynamicFolderTintEnabled,
                            folderSortRule = settings.folderSortRule
                        )
                        if (isEditMode) {
                            SmallRemoveBadge(
                                onClick = { onRemoveHomeItem(item) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                }

                HomeItemType.APP -> {
                    val matchedApp = item.componentKey?.let { appLookup[it] }
                    var itemOriginInRoot by remember(item.id) { mutableStateOf(Offset.Zero) }
                    var dragStartPointerInRoot by remember(item.id) { mutableStateOf(Offset.Zero) }
                    val isThisAppDragging = draggingItemId == item.id

                    Box(
                        modifier = Modifier
                            .offset(x = cellWidthDp * clampedX, y = cellHeightDp * clampedY)
                            .size(width = itemWidthDp, height = itemHeightDp)
                            .graphicsLayer {
                                // Original slot dims softly while the unclipped floating ghost tracks the finger
                                alpha = if (isThisAppDragging) 0.24f else 1f
                            }
                            .onGloballyPositioned { coords ->
                                itemOriginInRoot = coords.positionInRoot()
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .pointerInput(item.id, cols, rows, pageIndex, isEditMode) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startOffset ->
                                        LauncherHaptics.performIconLongPress(view)
                                        draggingItemId = item.id
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                        previewCell = clampedX to clampedY
                                        dragStartPointerInRoot = itemOriginInRoot + startOffset
                                        onExternalAppDragUpdate(item, dragStartPointerInRoot)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetX += dragAmount.x
                                        dragOffsetY += dragAmount.y
                                        val livePointerInRoot = Offset(
                                            dragStartPointerInRoot.x + dragOffsetX,
                                            dragStartPointerInRoot.y + dragOffsetY
                                        )
                                        onExternalAppDragUpdate(item, livePointerInRoot)
                                        val targetC = (clampedX + (dragOffsetX / cellWidthPx).roundToInt()).coerceIn(0, cols - 1)
                                        val targetR = (clampedY + (dragOffsetY / cellHeightPx).roundToInt()).coerceIn(0, rows - 1)
                                        val nextCell = targetC to targetR
                                        if (!isDraggingOverDock && previewCell != nextCell) {
                                            LauncherHaptics.performSelectionTick(view)
                                            previewCell = nextCell
                                        }
                                    },
                                    onDragEnd = {
                                        val movedDistance = abs(dragOffsetX) + abs(dragOffsetY)
                                        val target = previewCell
                                        draggingItemId = null
                                        previewCell = null
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                        val pinnedToDock = onExternalAppDragDrop(item)
                                        if (!pinnedToDock) {
                                            if (movedDistance < 18f) {
                                                // Stationary long-press opens App Action Sheet
                                                if (matchedApp != null) {
                                                    onLongPressHomeApp(matchedApp, item)
                                                } else {
                                                    onSelectEditItem(item.id)
                                                }
                                            } else if (target != null && target != (clampedX to clampedY)) {
                                                LauncherHaptics.performGestureComplete(view)
                                                onMoveOrMergeItem(item.id, pageIndex, target.first, target.second)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        draggingItemId = null
                                        previewCell = null
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                        onExternalAppDragUpdate(null, null)
                                    }
                                )
                            }
                            .clickable {
                                LauncherHaptics.performIconTap(view)
                                if (isEditMode) {
                                    onSelectEditItem(item.id)
                                } else {
                                    onLaunchHomeApp(item)
                                }
                            }
                            .testTag("home_app_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        AppGridItemContent(
                            iconCache = iconCache,
                            packageName = item.packageName,
                            activityName = item.activityName,
                            label = matchedApp?.label ?: item.label,
                            iconSizeDp = settings.homeIconSizeDp,
                            iconShape = settings.iconShape,
                            showLabel = settings.showHomeLabels,
                            labelSizeSp = settings.iconLabelSizeSp,
                            onDarkWallpaper = onDarkWallpaper,
                            isLocked = matchedApp?.isLocked == true
                        )
                        if (isEditMode) {
                            SmallRemoveBadge(
                                onClick = { onRemoveHomeItem(item) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                }
            }
        }

        // Temporary 'Grid Assistant' alignment visualizer during icon/folder/widget drags and widget resizing
        GridAssistantOverlay(
            state = gridAssistantState,
            gridColumns = cols,
            gridRows = rows,
            onDarkWallpaper = onDarkWallpaper,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(15f)
        )
    }
}

@Composable
private fun SmallRemoveBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.error,
        contentColor = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .padding(4.dp)
            .size(22.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove item",
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun MinimalClockHeader(
    use24Hour: Boolean,
    showAtAGlanceWidgets: Boolean,
    glassmorphismEnabled: Boolean,
    onDarkWallpaper: Boolean,
    weatherState: WeatherUiState,
    onTapTime: () -> Unit,
    onTapDate: () -> Unit,
    onTapWeather: () -> Unit,
    onRequestWeatherLocationPermission: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleWeatherUnit: () -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisToNextMinute = 60_000L - (nowMillis % 60_000L)
            delay(millisToNextMinute.coerceAtLeast(1_000L))
        }
    }

    // Live Android Battery telemetry via ACTION_BATTERY_CHANGED
    DisposableEffect(context, showAtAGlanceWidgets) {
        if (!showAtAGlanceWidgets) {
            onDispose {}
        } else {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    intent ?: return
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    if (level >= 0) {
                        batteryPct = ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
                    }
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                }
            }
            val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            receiver.onReceive(context, sticky)
            onDispose {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }

    val timePattern = if (use24Hour) "HH:mm" else "h:mm"
    val timeText = remember(nowMillis, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val amPmText = remember(nowMillis, use24Hour) {
        if (use24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    val primaryColor = if (onDarkWallpaper) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val secondaryColor = if (onDarkWallpaper) Color(0xFFDCE6F5) else Color(0xFF334155)
    val shadowColor = if (onDarkWallpaper) Color(0x99000000) else Color(0x88FFFFFF)

    val pillBg = if (glassmorphismEnabled) {
        if (onDarkWallpaper) Color(0xFF0F172A).copy(alpha = 0.54f) else Color.White.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f)
    }
    val pillBorder = if (glassmorphismEnabled) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(Color(0x553B82F6), Color(0x558B5CF6), Color(0x44EC4899), Color(0x44FB923C))
            )
        )
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 10.dp, start = 6.dp, end = 6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onTapTime)
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("home_clock_time")
        ) {
            Text(
                text = timeText,
                style = TextStyle(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 54.sp,
                    lineHeight = 56.sp,
                    letterSpacing = (-2).sp,
                    color = primaryColor,
                    shadow = Shadow(color = shadowColor, offset = Offset(0f, 2f), blurRadius = 8f)
                )
            )
            if (amPmText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = amPmText,
                    style = TextStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = secondaryColor,
                        shadow = Shadow(color = shadowColor, offset = Offset(0f, 1f), blurRadius = 4f)
                    ),
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dateText,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    letterSpacing = 0.2.sp,
                    color = secondaryColor,
                    shadow = Shadow(color = shadowColor, offset = Offset(0f, 1.5f), blurRadius = 5f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onTapDate)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("home_clock_date")
            )

            if (showAtAGlanceWidgets && batteryPct >= 0) {
                Surface(
                    onClick = { SystemActionHelper.openSystemSettings(context, android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS) },
                    shape = RoundedCornerShape(999.dp),
                    color = pillBg,
                    border = pillBorder,
                    modifier = Modifier.testTag("home_battery_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Battery level",
                            tint = when {
                                isCharging -> Color(0xFF34D399)
                                batteryPct <= 20 -> Color(0xFFF87171)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isCharging) "$batteryPct% • Charging" else "$batteryPct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = primaryColor
                        )
                    }
                }
            }
        }

        if (showAtAGlanceWidgets) {
            Spacer(modifier = Modifier.height(10.dp))
            MaterialYouWeatherWidget(
                weatherState = weatherState,
                glassmorphismEnabled = glassmorphismEnabled,
                onDarkWallpaper = onDarkWallpaper,
                onRequestLocationPermission = onRequestWeatherLocationPermission,
                onRefreshWeather = onRefreshWeather,
                onToggleUnit = onToggleWeatherUnit,
                onOpenWeatherDetails = onTapWeather
            )
        }
    }
}

@Composable
private fun HomeSearchBar(
    style: SearchBarStyle,
    providerName: String,
    glassmorphismEnabled: Boolean,
    onDarkWallpaper: Boolean,
    onClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = when (style) {
        SearchBarStyle.PILL_FROSTED -> RoundedCornerShape(999.dp)
        SearchBarStyle.ROUNDED_OUTLINE -> RoundedCornerShape(18.dp)
        SearchBarStyle.SOLID_CARD -> RoundedCornerShape(22.dp)
    }
    val containerColor = if (!glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
    } else when (style) {
        SearchBarStyle.PILL_FROSTED ->
            if (onDarkWallpaper) Color(0xFF0F172A).copy(alpha = 0.60f)
            else Color.White.copy(alpha = 0.78f)
        SearchBarStyle.ROUNDED_OUTLINE ->
            if (onDarkWallpaper) Color.Black.copy(alpha = 0.22f)
            else Color.White.copy(alpha = 0.35f)
        SearchBarStyle.SOLID_CARD ->
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    }
    val contentColor = when {
        !glassmorphismEnabled || style == SearchBarStyle.SOLID_CARD -> MaterialTheme.colorScheme.onSurface
        else -> if (onDarkWallpaper) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    }
    val borderStroke = if (glassmorphismEnabled && style == SearchBarStyle.PILL_FROSTED) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(Color(0x553B82F6), Color(0x558B5CF6), Color(0x44EC4899), Color(0x44FB923C))
            )
        )
    } else {
        BorderStroke(1.dp, if (onDarkWallpaper) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.1f))
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .height(50.dp)
            .testTag("home_search_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Search apps, settings, or $providerName…",
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.74f),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("home_quick_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Launcher settings",
                    tint = contentColor.copy(alpha = 0.78f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun HomePageIndicatorRow(
    pageCount: Int,
    currentPage: Int,
    onDarkWallpaper: Boolean,
    onOpenDrawer: () -> Unit
) {
    val view = LocalView.current
    val activeColor = if (onDarkWallpaper) Color.White else Color(0xFF0F172A)
    val inactiveColor = activeColor.copy(alpha = 0.34f)

    Row(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable {
                LauncherHaptics.performGestureTrigger(view)
                onOpenDrawer()
            }
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("home_drawer_handle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = "Open App Drawer",
            tint = activeColor.copy(alpha = 0.75f),
            modifier = Modifier.size(16.dp)
        )
        repeat(pageCount) { idx ->
            val width by animateDpAsState(
                targetValue = if (idx == currentPage) 18.dp else 6.dp,
                animationSpec = spring(stiffness = 500f),
                label = "page_dot_width"
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(if (idx == currentPage) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
private fun EditModeTopBar(
    onAddWidget: () -> Unit,
    onCreateFolder: () -> Unit,
    onAddPage: () -> Unit,
    onCustomize: () -> Unit,
    onDone: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
            .testTag("home_edit_mode_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onAddWidget, modifier = Modifier.testTag("edit_add_widget_btn")) {
                    Icon(Icons.Rounded.Widgets, contentDescription = "Add Widget")
                }
                IconButton(onClick = onCreateFolder, modifier = Modifier.testTag("edit_create_folder_btn")) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create Folder")
                }
                IconButton(onClick = onAddPage, modifier = Modifier.testTag("edit_add_page_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Home Page")
                }
                IconButton(onClick = onCustomize, modifier = Modifier.testTag("edit_customize_btn")) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Customize Home")
                }
            }
            Surface(
                onClick = onDone,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("edit_done_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Done", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun Modifier.pageTransitionEffect(
    pagerState: PagerState,
    page: Int,
    transition: PageTransition
): Modifier = graphicsLayer {
    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
    val absOffset = abs(pageOffset)
    when (transition) {
        PageTransition.SLIDE -> Unit
        PageTransition.FADE -> {
            alpha = 1f - absOffset * 0.65f
        }
        PageTransition.DEPTH -> {
            val scale = 1f - absOffset * 0.14f
            scaleX = scale
            scaleY = scale
            alpha = 1f - absOffset * 0.45f
        }
        PageTransition.ZOOM -> {
            val scale = 1f - absOffset * 0.2f
            scaleX = scale
            scaleY = scale
            alpha = 1f - absOffset * 0.5f
        }
        PageTransition.CUBE -> {
            rotationY = pageOffset * -18f
            cameraDistance = 14f * density
            alpha = 1f - absOffset * 0.3f
        }
    }
}
