package com.example.ui.components

import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.grid.ResizeEdge
import com.example.domain.grid.WidgetGridBounds
import com.example.domain.grid.WidgetResizeCalculator
import com.example.domain.model.HomeItemModel
import com.example.launcher.LauncherHaptics
import com.example.launcher.SmartWidgetManager
import com.example.launcher.WidgetHostManager
import kotlin.math.roundToInt

@Composable
fun HostedWidgetTile(
    item: HomeItemModel,
    widgetHostManager: WidgetHostManager,
    smartWidgetManager: SmartWidgetManager,
    widthDp: Dp,
    heightDp: Dp,
    cellWidthPx: Float,
    cellHeightPx: Float,
    cornerRadiusDp: Int,
    paddingDp: Int,
    isEditMode: Boolean,
    isSelected: Boolean,
    gridColumns: Int,
    gridRows: Int,
    pageCount: Int,
    onLongPressWidget: () -> Unit,
    onFinishResize: () -> Unit,
    onResize: (deltaX: Int, deltaY: Int) -> Unit,
    onResizeToBounds: (WidgetGridBounds) -> Unit,
    onMoveNextPage: () -> Unit,
    onMoveToCell: (targetCellX: Int, targetCellY: Int) -> Unit = { _, _ -> },
    onLiveBoundsChanged: (WidgetGridBounds?) -> Unit = {},
    onReconfigure: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val appWidgetId = item.appWidgetId
    val providerInfo = remember(appWidgetId) {
        appWidgetId?.let { widgetHostManager.getAppWidgetInfo(it) }
    }
    val canReconfigure = remember(providerInfo) {
        widgetHostManager.supportsReconfigure(providerInfo)
    }
    val resizeConstraints = remember(appWidgetId, item.spanX, item.spanY, gridColumns, gridRows) {
        smartWidgetManager.getResizeConstraints(
            appWidgetId = appWidgetId,
            currentSpanX = item.spanX,
            currentSpanY = item.spanY,
            gridColumns = gridColumns,
            gridRows = gridRows
        )
    }

    var activeDragEdge by remember(item.id) { mutableStateOf<ResizeEdge?>(null) }
    var previewBounds by remember(item.id) { mutableStateOf<WidgetGridBounds?>(null) }
    var isDraggingMove by remember(item.id) { mutableStateOf(false) }
    var moveDragOffsetX by remember(item.id) { mutableFloatStateOf(0f) }
    var moveDragOffsetY by remember(item.id) { mutableFloatStateOf(0f) }

    DisposableEffect(item.id, isSelected, isEditMode) {
        onDispose {
            onLiveBoundsChanged(null)
        }
    }

    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val contentWidthDp = (widthDp - (paddingDp * 2).dp).value.toInt().coerceAtLeast(48)
    val contentHeightDp = (heightDp - (paddingDp * 2).dp).value.toInt().coerceAtLeast(48)

    Box(
        modifier = modifier
            .graphicsLayer {
                if (isDraggingMove) {
                    translationX = moveDragOffsetX
                    translationY = moveDragOffsetY
                    scaleX = 1.03f
                    scaleY = 1.03f
                    alpha = 0.92f
                }
            }
            .padding(paddingDp.dp)
            .fillMaxSize()
            .testTag("hosted_widget_${item.id}")
    ) {
        if (appWidgetId != null && providerInfo != null) {
            val hostView = remember(appWidgetId, providerInfo.provider) {
                widgetHostManager.getOrCreateHostView(context, appWidgetId)
            }

            if (hostView != null) {
                LaunchedEffect(hostView, contentWidthDp, contentHeightDp) {
                    widgetHostManager.updateWidgetSize(hostView, contentWidthDp, contentHeightDp)
                    smartWidgetManager.notifyWidgetResized(appWidgetId, contentWidthDp, contentHeightDp)
                }

                AndroidView(
                    factory = {
                        (hostView.parent as? ViewGroup)?.removeView(hostView)
                        hostView.onWidgetLongPress = {
                            LauncherHaptics.performIconLongPress(view)
                            onLongPressWidget()
                        }
                        hostView
                    },
                    update = { viewRef ->
                        viewRef.onWidgetLongPress = {
                            LauncherHaptics.performIconLongPress(view)
                            onLongPressWidget()
                        }
                        widgetHostManager.updateWidgetSize(viewRef, contentWidthDp, contentHeightDp)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
            } else {
                WidgetUnavailableCard(
                    label = item.label.ifBlank { "Widget" },
                    shape = shape,
                    onRemove = onRemove
                )
            }
        } else {
            WidgetUnavailableCard(
                label = item.label.ifBlank { "Unavailable Widget" },
                shape = shape,
                onRemove = onRemove
            )
        }

        // Interactive Smart Widget resize frame when selected or in Edit Mode
        if (isSelected || isEditMode) {
            val currentWidgetBounds = WidgetGridBounds(
                cellX = item.cellX,
                cellY = item.cellY,
                spanX = item.spanX,
                spanY = item.spanY
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .border(
                        width = if (isSelected || isDraggingMove) 2.5.dp else 1.2.dp,
                        color = if (isSelected || isDraggingMove) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.52f),
                        shape = shape
                    )
                    .then(
                        if (isEditMode && !isSelected) {
                            Modifier.pointerInput(item.id, currentWidgetBounds, cellWidthPx, cellHeightPx, gridColumns, gridRows) {
                                var lastTarget = currentWidgetBounds
                                detectDragGestures(
                                    onDragStart = {
                                        isDraggingMove = true
                                        moveDragOffsetX = 0f
                                        moveDragOffsetY = 0f
                                        lastTarget = currentWidgetBounds
                                        previewBounds = currentWidgetBounds
                                        LauncherHaptics.performSelectionTick(view)
                                        onLiveBoundsChanged(currentWidgetBounds)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        moveDragOffsetX += dragAmount.x
                                        moveDragOffsetY += dragAmount.y
                                        val stepX = cellWidthPx.coerceAtLeast(32f)
                                        val stepY = cellHeightPx.coerceAtLeast(32f)
                                        val maxCellX = (gridColumns - currentWidgetBounds.spanX).coerceAtLeast(0)
                                        val maxCellY = (gridRows - currentWidgetBounds.spanY).coerceAtLeast(0)
                                        val nextX = (currentWidgetBounds.cellX + (moveDragOffsetX / stepX).roundToInt()).coerceIn(0, maxCellX)
                                        val nextY = (currentWidgetBounds.cellY + (moveDragOffsetY / stepY).roundToInt()).coerceIn(0, maxCellY)
                                        val candidate = currentWidgetBounds.copy(cellX = nextX, cellY = nextY)
                                        if (candidate != lastTarget) {
                                            lastTarget = candidate
                                            previewBounds = candidate
                                            LauncherHaptics.performSelectionTick(view)
                                            onLiveBoundsChanged(candidate)
                                        }
                                    },
                                    onDragEnd = {
                                        val finalTarget = lastTarget
                                        isDraggingMove = false
                                        moveDragOffsetX = 0f
                                        moveDragOffsetY = 0f
                                        previewBounds = null
                                        onLiveBoundsChanged(null)
                                        if (finalTarget != currentWidgetBounds) {
                                            LauncherHaptics.performGestureComplete(view)
                                            onMoveToCell(finalTarget.cellX, finalTarget.cellY)
                                        }
                                    },
                                    onDragCancel = {
                                        isDraggingMove = false
                                        moveDragOffsetX = 0f
                                        moveDragOffsetY = 0f
                                        previewBounds = null
                                        onLiveBoundsChanged(null)
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        if (isSelected) {
            val currentBounds = WidgetGridBounds(
                cellX = item.cellX,
                cellY = item.cellY,
                spanX = item.spanX,
                spanY = item.spanY
            )

            // Interactive edge drag-to-resize handles (respecting real AppWidgetProviderInfo resizeMode)
            if (resizeConstraints.canResizeHorizontal) {
                EdgeResizeHandle(
                    edge = ResizeEdge.LEFT,
                    isVerticalPill = true,
                    isActive = activeDragEdge == ResizeEdge.LEFT,
                    cellStepPx = cellWidthPx,
                    currentBounds = currentBounds,
                    constraints = resizeConstraints,
                    gridColumns = gridColumns,
                    gridRows = gridRows,
                    onDragStateChanged = { edge, preview ->
                        activeDragEdge = edge
                        previewBounds = preview
                        onLiveBoundsChanged(preview)
                    },
                    onCommitBounds = { bounds ->
                        LauncherHaptics.performGestureComplete(view)
                        onResizeToBounds(bounds)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("widget_drag_handle_left_${item.id}")
                )
                EdgeResizeHandle(
                    edge = ResizeEdge.RIGHT,
                    isVerticalPill = true,
                    isActive = activeDragEdge == ResizeEdge.RIGHT,
                    cellStepPx = cellWidthPx,
                    currentBounds = currentBounds,
                    constraints = resizeConstraints,
                    gridColumns = gridColumns,
                    gridRows = gridRows,
                    onDragStateChanged = { edge, preview ->
                        activeDragEdge = edge
                        previewBounds = preview
                        onLiveBoundsChanged(preview)
                    },
                    onCommitBounds = { bounds ->
                        LauncherHaptics.performGestureComplete(view)
                        onResizeToBounds(bounds)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("widget_drag_handle_right_${item.id}")
                )
            }

            if (resizeConstraints.canResizeVertical) {
                EdgeResizeHandle(
                    edge = ResizeEdge.TOP,
                    isVerticalPill = false,
                    isActive = activeDragEdge == ResizeEdge.TOP,
                    cellStepPx = cellHeightPx,
                    currentBounds = currentBounds,
                    constraints = resizeConstraints,
                    gridColumns = gridColumns,
                    gridRows = gridRows,
                    onDragStateChanged = { edge, preview ->
                        activeDragEdge = edge
                        previewBounds = preview
                        onLiveBoundsChanged(preview)
                    },
                    onCommitBounds = { bounds ->
                        LauncherHaptics.performGestureComplete(view)
                        onResizeToBounds(bounds)
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .testTag("widget_drag_handle_top_${item.id}")
                )
                EdgeResizeHandle(
                    edge = ResizeEdge.BOTTOM,
                    isVerticalPill = false,
                    isActive = activeDragEdge == ResizeEdge.BOTTOM,
                    cellStepPx = cellHeightPx,
                    currentBounds = currentBounds,
                    constraints = resizeConstraints,
                    gridColumns = gridColumns,
                    gridRows = gridRows,
                    onDragStateChanged = { edge, preview ->
                        activeDragEdge = edge
                        previewBounds = preview
                        onLiveBoundsChanged(preview)
                    },
                    onCommitBounds = { bounds ->
                        LauncherHaptics.performGestureComplete(view)
                        onResizeToBounds(bounds)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("widget_drag_handle_bottom_${item.id}")
                )
            }

            // Dedicated Move Drag Handle when selected (activates Grid Assistant alignment lines)
            if (activeDragEdge == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(48.dp)
                        .semantics { contentDescription = "Drag to move widget across grid" }
                        .pointerInput(item.id, currentBounds, cellWidthPx, cellHeightPx, gridColumns, gridRows) {
                            var lastTarget = currentBounds
                            detectDragGestures(
                                onDragStart = {
                                    isDraggingMove = true
                                    moveDragOffsetX = 0f
                                    moveDragOffsetY = 0f
                                    lastTarget = currentBounds
                                    previewBounds = currentBounds
                                    LauncherHaptics.performSelectionTick(view)
                                    onLiveBoundsChanged(currentBounds)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    moveDragOffsetX += dragAmount.x
                                    moveDragOffsetY += dragAmount.y
                                    val stepX = cellWidthPx.coerceAtLeast(32f)
                                    val stepY = cellHeightPx.coerceAtLeast(32f)
                                    val maxCellX = (gridColumns - currentBounds.spanX).coerceAtLeast(0)
                                    val maxCellY = (gridRows - currentBounds.spanY).coerceAtLeast(0)
                                    val nextX = (currentBounds.cellX + (moveDragOffsetX / stepX).roundToInt()).coerceIn(0, maxCellX)
                                    val nextY = (currentBounds.cellY + (moveDragOffsetY / stepY).roundToInt()).coerceIn(0, maxCellY)
                                    val candidate = currentBounds.copy(cellX = nextX, cellY = nextY)
                                    if (candidate != lastTarget) {
                                        lastTarget = candidate
                                        previewBounds = candidate
                                        LauncherHaptics.performSelectionTick(view)
                                        onLiveBoundsChanged(candidate)
                                    }
                                },
                                onDragEnd = {
                                    val finalTarget = lastTarget
                                    isDraggingMove = false
                                    moveDragOffsetX = 0f
                                    moveDragOffsetY = 0f
                                    previewBounds = null
                                    onLiveBoundsChanged(null)
                                    if (finalTarget != currentBounds) {
                                        LauncherHaptics.performGestureComplete(view)
                                        onMoveToCell(finalTarget.cellX, finalTarget.cellY)
                                    }
                                },
                                onDragCancel = {
                                    isDraggingMove = false
                                    moveDragOffsetX = 0f
                                    moveDragOffsetY = 0f
                                    previewBounds = null
                                    onLiveBoundsChanged(null)
                                }
                            )
                        }
                        .testTag("widget_drag_move_handle_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDraggingMove) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Live dimension indicator pill while dragging an edge handle
            AnimatedVisibility(
                visible = previewBounds != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                val displayBounds = previewBounds ?: currentBounds
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("widget_live_resize_badge_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${displayBounds.spanX} × ${displayBounds.spanY} cells",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Smart Widget floating control bar (hidden while actively dragging an edge handle or moving)
            if (activeDragEdge == null && !isDraggingMove) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .testTag("widget_smart_controls_${item.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.label.ifBlank { "Widget" }} (${item.spanX}×${item.spanY})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (canReconfigure) {
                                    CompactWidgetIconAction(
                                        icon = Icons.Rounded.Tune,
                                        contentDescription = "Configure widget",
                                        tag = "widget_reconfigure_${item.id}",
                                        onClick = onReconfigure
                                    )
                                }
                                if (pageCount > 1) {
                                    CompactWidgetIconAction(
                                        icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                                        contentDescription = "Move widget to next page",
                                        tag = "widget_move_page_${item.id}",
                                        onClick = onMoveNextPage
                                    )
                                }
                                CompactWidgetIconAction(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove widget",
                                    tag = "widget_remove_${item.id}",
                                    isDestructive = true,
                                    onClick = onRemove
                                )
                                CompactWidgetIconAction(
                                    icon = Icons.Rounded.Check,
                                    contentDescription = "Done resizing widget",
                                    tag = "widget_done_${item.id}",
                                    isPrimary = true,
                                    onClick = onFinishResize
                                )
                            }
                        }

                        if (resizeConstraints.isResizable) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (resizeConstraints.canResizeHorizontal) {
                                    ResizeStepper(
                                        label = "W",
                                        value = item.spanX,
                                        canDecrease = item.spanX > resizeConstraints.minSpanX,
                                        canIncrease = item.spanX < resizeConstraints.maxSpanX,
                                        onDecrease = {
                                            LauncherHaptics.performSelectionTick(view)
                                            onResize(-1, 0)
                                        },
                                        onIncrease = {
                                            LauncherHaptics.performSelectionTick(view)
                                            onResize(1, 0)
                                        },
                                        tagPrefix = "widget_w_${item.id}"
                                    )
                                }
                                if (resizeConstraints.canResizeVertical) {
                                    ResizeStepper(
                                        label = "H",
                                        value = item.spanY,
                                        canDecrease = item.spanY > resizeConstraints.minSpanY,
                                        canIncrease = item.spanY < resizeConstraints.maxSpanY,
                                        onDecrease = {
                                            LauncherHaptics.performSelectionTick(view)
                                            onResize(0, -1)
                                        },
                                        onIncrease = {
                                            LauncherHaptics.performSelectionTick(view)
                                            onResize(0, 1)
                                        },
                                        tagPrefix = "widget_h_${item.id}"
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Fixed size widget (${item.spanX}×${item.spanY})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EdgeResizeHandle(
    edge: ResizeEdge,
    isVerticalPill: Boolean,
    isActive: Boolean,
    cellStepPx: Float,
    currentBounds: WidgetGridBounds,
    constraints: com.example.domain.grid.WidgetResizeConstraints,
    gridColumns: Int,
    gridRows: Int,
    onDragStateChanged: (ResizeEdge?, WidgetGridBounds?) -> Unit,
    onCommitBounds: (WidgetGridBounds) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var accumulatedPx by remember(edge, currentBounds) { mutableFloatStateOf(0f) }
    var lastSnappedBounds by remember(edge, currentBounds) { mutableStateOf(currentBounds) }

    val edgeDesc = when (edge) {
        ResizeEdge.LEFT -> "Drag left edge to resize widget width"
        ResizeEdge.RIGHT -> "Drag right edge to resize widget width"
        ResizeEdge.TOP -> "Drag top edge to resize widget height"
        ResizeEdge.BOTTOM -> "Drag bottom edge to resize widget height"
    }

    // 48.dp minimum accessible touch target wrapping a crisp pill handle
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = edgeDesc }
            .pointerInput(edge, currentBounds, cellStepPx, constraints, gridColumns, gridRows) {
                detectDragGestures(
                    onDragStart = {
                        accumulatedPx = 0f
                        lastSnappedBounds = currentBounds
                        LauncherHaptics.performSelectionTick(view)
                        onDragStateChanged(edge, currentBounds)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedPx += if (isVerticalPill) dragAmount.x else dragAmount.y
                        val stepPx = cellStepPx.coerceAtLeast(32f)
                        val deltaCells = (accumulatedPx / stepPx).roundToInt()
                        val candidate = WidgetResizeCalculator.computeEdgeResize(
                            current = currentBounds,
                            edge = edge,
                            deltaCells = deltaCells,
                            constraints = constraints,
                            gridColumns = gridColumns,
                            gridRows = gridRows
                        )
                        if (candidate != lastSnappedBounds) {
                            lastSnappedBounds = candidate
                            LauncherHaptics.performSelectionTick(view)
                            onDragStateChanged(edge, candidate)
                        }
                    },
                    onDragEnd = {
                        val finalBounds = lastSnappedBounds
                        accumulatedPx = 0f
                        onDragStateChanged(null, null)
                        if (finalBounds != currentBounds) {
                            onCommitBounds(finalBounds)
                        }
                    },
                    onDragCancel = {
                        accumulatedPx = 0f
                        onDragStateChanged(null, null)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (isVerticalPill) Modifier.width(if (isActive) 10.dp else 8.dp).height(if (isActive) 34.dp else 26.dp)
                    else Modifier.width(if (isActive) 34.dp else 26.dp).height(if (isActive) 10.dp else 8.dp)
                )
                .shadow(elevation = 4.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(if (isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                .border(1.5.dp, Color.White, CircleShape)
        )
    }
}

@Composable
private fun ResizeStepper(
    label: String,
    value: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    tagPrefix: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "$label:$value",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 2.dp)
        )
        FilledTonalIconButton(
            onClick = onDecrease,
            enabled = canDecrease,
            modifier = Modifier
                .size(30.dp)
                .testTag("${tagPrefix}_dec")
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(15.dp))
        }
        FilledTonalIconButton(
            onClick = onIncrease,
            enabled = canIncrease,
            modifier = Modifier
                .size(30.dp)
                .testTag("${tagPrefix}_inc")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label", modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun CompactWidgetIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tag: String,
    isDestructive: Boolean = false,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = when {
            isDestructive -> IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                contentColor = MaterialTheme.colorScheme.error
            )
            isPrimary -> IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
            else -> IconButtonDefaults.filledTonalIconButtonColors()
        },
        modifier = Modifier
            .size(30.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun WidgetUnavailableCard(
    label: String,
    shape: RoundedCornerShape,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Provider unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onRemove) {
                Text("Remove", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
