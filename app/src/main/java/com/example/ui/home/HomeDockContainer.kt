package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.domain.grid.DockMetricsCalculator
import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItemModel
import com.example.domain.model.LauncherSettings
import com.example.launcher.AppIconCache
import com.example.launcher.LauncherHaptics
import com.example.ui.components.AppIconArtwork
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dynamic bottom dock container that:
 * 1. Dynamically adjusts its height, icon sizing, and internal padding based on the user's
 *    icon grid size settings (`gridColumns`, `gridRows`, `homeIconSizeDp`, `dockIconSizeDp`).
 * 2. Acts as an active drag-and-drop pinning target when dragging apps from the Home Screen
 *    (with live slot highlighting, pinning into open slots, or swapping when full).
 * 3. Supports long-press drag reordering within the dock and drag-up unpinning back to Home.
 */
@Composable
fun HomeDockContainer(
    dockItems: List<HomeItemModel>,
    settings: LauncherSettings,
    appLookup: Map<String, AppInfo>,
    iconCache: AppIconCache,
    onDarkWallpaper: Boolean,
    isExternalAppDragging: Boolean,
    isDragHoveringDock: Boolean,
    highlightedSlotIndex: Int?,
    onDockBoundsChanged: (Rect) -> Unit,
    onLaunchHomeApp: (HomeItemModel) -> Unit,
    onLongPressHomeApp: (AppInfo, HomeItemModel) -> Unit,
    onReorderDockItem: (itemId: Long, targetSlotIndex: Int) -> Unit,
    onUnpinDockItemToHome: (itemId: Long) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    // Dynamically calculate dock container height and icon sizing from icon grid size settings
    val dockMetrics = remember(
        settings.gridColumns,
        settings.gridRows,
        settings.homeIconSizeDp,
        settings.dockIconSizeDp,
        settings.dockIconCount
    ) {
        DockMetricsCalculator.calculate(
            gridColumns = settings.gridColumns,
            gridRows = settings.gridRows,
            homeIconSizeDp = settings.homeIconSizeDp,
            dockIconSizeDp = settings.dockIconSizeDp,
            dockIconCount = settings.dockIconCount
        )
    }

    val animatedContainerHeight by animateDpAsState(
        targetValue = (dockMetrics.containerHeightDp + if (isDragHoveringDock) 8 else 0).dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "dock_dynamic_height"
    )
    val animatedIconSize by animateDpAsState(
        targetValue = dockMetrics.effectiveIconSizeDp.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "dock_dynamic_icon_size"
    )
    val dockScale by animateFloatAsState(
        targetValue = if (isDragHoveringDock) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 450f),
        label = "dock_hover_scale"
    )

    val baseDockSurface = if (!settings.glassmorphismEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = settings.dockBackgroundAlpha.coerceAtLeast(0.85f)
        )
    } else if (onDarkWallpaper) {
        Color(0xFF0F172A).copy(alpha = settings.dockBackgroundAlpha)
    } else {
        Color.White.copy(alpha = settings.dockBackgroundAlpha)
    }

    val dockSurface by animateColorAsState(
        targetValue = when {
            isDragHoveringDock -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
            isExternalAppDragging -> baseDockSurface.copy(alpha = (baseDockSurface.alpha + 0.16f).coerceAtMost(0.92f))
            else -> baseDockSurface
        },
        label = "dock_surface_color"
    )

    val dockBorder = when {
        isDragHoveringDock -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        isExternalAppDragging -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.58f))
        settings.dockBackgroundAlpha > 0.04f -> {
            if (settings.glassmorphismEnabled) {
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(Color(0x4D3B82F6), Color(0x4D8B5CF6), Color(0x40EC4899), Color(0x40FB923C))
                    )
                )
            } else {
                val borderColor = if (onDarkWallpaper) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                BorderStroke(1.dp, borderColor)
            }
        }
        else -> null
    }

    var dockWidthPx by remember { mutableFloatStateOf(1f) }
    var draggingDockItemId by remember { mutableStateOf<Long?>(null) }
    var dockDragOffsetX by remember { mutableFloatStateOf(0f) }
    var dockDragOffsetY by remember { mutableFloatStateOf(0f) }
    var dockHoverReorderSlot by remember { mutableIntStateOf(-1) }

    val hasOpenPinSlot = dockItems.size < settings.dockIconCount
    val showPinHintBanner = isDragHoveringDock

    Column(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = showPinHintBanner,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .testTag("dock_drop_pin_hint")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (hasOpenPinSlot) "Release to pin to Dock" else "Release to swap into Dock",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(settings.dockCornerRadiusDp.dp),
            color = dockSurface,
            border = dockBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedContainerHeight)
                .graphicsLayer {
                    scaleX = dockScale
                    scaleY = dockScale
                }
                .onGloballyPositioned { coords ->
                    dockWidthPx = coords.size.width.toFloat().coerceAtLeast(1f)
                    onDockBoundsChanged(coords.boundsInRoot())
                }
                .testTag("home_dock_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = dockMetrics.horizontalPaddingDp.dp,
                        vertical = dockMetrics.verticalPaddingDp.dp
                    ),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dockItems.isEmpty() && !isExternalAppDragging) {
                    Text(
                        text = "Drag apps here to pin or tap for App Drawer",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (onDarkWallpaper) Color.White.copy(alpha = 0.78f) else Color(0xFF0F172A),
                        modifier = Modifier
                            .clickable {
                                LauncherHaptics.performGestureTrigger(view)
                                onOpenDrawer()
                            }
                            .padding(vertical = 8.dp)
                    )
                } else {
                    dockItems.forEachIndexed { index, item ->
                        val app = item.componentKey?.let { appLookup[it] }
                        val isSelfDragging = draggingDockItemId == item.id
                        val isTargetHighlight = (isDragHoveringDock && highlightedSlotIndex == index) ||
                            (draggingDockItemId != null && !isSelfDragging && dockHoverReorderSlot == index)

                        Box(
                            modifier = Modifier
                                .zIndex(if (isSelfDragging) 12f else 0f)
                                .offset {
                                    if (isSelfDragging) {
                                        IntOffset(dockDragOffsetX.roundToInt(), dockDragOffsetY.roundToInt())
                                    } else {
                                        IntOffset.Zero
                                    }
                                }
                                .graphicsLayer {
                                    if (isSelfDragging) {
                                        scaleX = 1.12f
                                        scaleY = 1.12f
                                        alpha = 0.92f
                                    } else if (isTargetHighlight) {
                                        scaleX = 1.08f
                                        scaleY = 1.08f
                                    }
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (isTargetHighlight) {
                                        Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                            .border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                    } else {
                                        Modifier
                                    }
                                )
                                .pointerInput(item.id, index, dockItems.size, dockWidthPx) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            LauncherHaptics.performIconLongPress(view)
                                            draggingDockItemId = item.id
                                            dockDragOffsetX = 0f
                                            dockDragOffsetY = 0f
                                            dockHoverReorderSlot = index
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dockDragOffsetX += dragAmount.x
                                            dockDragOffsetY += dragAmount.y
                                            val slotWidth = (dockWidthPx / dockItems.size.coerceAtLeast(1)).coerceAtLeast(1f)
                                            val nextSlot = (index + (dockDragOffsetX / slotWidth).roundToInt())
                                                .coerceIn(0, (dockItems.size - 1).coerceAtLeast(0))
                                            if (dockHoverReorderSlot != nextSlot) {
                                                LauncherHaptics.performSelectionTick(view)
                                                dockHoverReorderSlot = nextSlot
                                            }
                                        },
                                        onDragEnd = {
                                            val movedX = abs(dockDragOffsetX)
                                            val movedY = dockDragOffsetY
                                            val targetSlot = dockHoverReorderSlot
                                            draggingDockItemId = null
                                            dockDragOffsetX = 0f
                                            dockDragOffsetY = 0f
                                            dockHoverReorderSlot = -1

                                            when {
                                                movedX < 18f && abs(movedY) < 18f -> {
                                                    if (app != null) {
                                                        onLongPressHomeApp(app, item)
                                                    }
                                                }
                                                movedY < -76f -> {
                                                    LauncherHaptics.performGestureComplete(view)
                                                    onUnpinDockItemToHome(item.id)
                                                }
                                                targetSlot in dockItems.indices && targetSlot != index -> {
                                                    LauncherHaptics.performGestureComplete(view)
                                                    onReorderDockItem(item.id, targetSlot)
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            draggingDockItemId = null
                                            dockDragOffsetX = 0f
                                            dockDragOffsetY = 0f
                                            dockHoverReorderSlot = -1
                                        }
                                    )
                                }
                                .clickable {
                                    LauncherHaptics.performIconTap(view)
                                    onLaunchHomeApp(item)
                                }
                                .padding(4.dp)
                                .testTag("dock_app_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIconArtwork(
                                iconCache = iconCache,
                                packageName = item.packageName,
                                activityName = item.activityName,
                                label = app?.label ?: item.label,
                                size = animatedIconSize,
                                iconShape = settings.iconShape,
                                isLocked = app?.isLocked == true
                            )
                        }
                    }

                    // Visual drop-zone slot when dragging a home screen app into a dock with open capacity
                    if (isExternalAppDragging && hasOpenPinSlot) {
                        val isSlotHighlighted = isDragHoveringDock &&
                            (highlightedSlotIndex == null || highlightedSlotIndex >= dockItems.size)
                        Box(
                            modifier = Modifier
                                .size(animatedIconSize)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSlotHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = if (isSlotHighlighted) 2.dp else 1.dp,
                                    color = if (isSlotHighlighted) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("dock_pin_drop_slot"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Drop app to pin",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
