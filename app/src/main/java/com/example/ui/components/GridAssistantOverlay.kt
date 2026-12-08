package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.grid.GridAssistantState
import com.example.domain.grid.GuideLineKind

/**
 * Temporary architectural 'Grid Assistant' visualizer rendered above the home workspace
 * while dragging an icon, folder, or widget (or resizing a widget).
 *
 * Uses [Canvas] DrawScope sizing exclusively so alignment lines remain pixel-accurate
 * across foldables, tablets, orientation changes, and custom grid densities.
 */
@Composable
fun GridAssistantOverlay(
    state: GridAssistantState?,
    gridColumns: Int,
    gridRows: Int,
    onDarkWallpaper: Boolean,
    modifier: Modifier = Modifier
) {
    var lastVisibleState by remember { mutableStateOf<GridAssistantState?>(null) }
    LaunchedEffect(state) {
        if (state != null) {
            lastVisibleState = state
        }
    }

    val overlayAlpha by animateFloatAsState(
        targetValue = if (state != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (state != null) 140 else 200),
        label = "grid_assistant_alpha"
    )

    val displayState = state ?: lastVisibleState
    if (overlayAlpha <= 0.01f || displayState == null) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val edgeBaseColor = if (onDarkWallpaper) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    val cols = gridColumns.coerceAtLeast(1)
    val rows = gridRows.coerceAtLeast(1)
    val isHighlighted = displayState.isCenteredHorizontally ||
        displayState.isCenteredVertically ||
        displayState.alignedSiblingCount > 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .testTag("grid_assistant_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / cols.toFloat()
            val cellH = size.height / rows.toFloat()
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
            val fineDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)

            // 1. Subtle architectural perimeter ticks for every grid line
            val tickLen = 8.dp.toPx()
            val tickColor = edgeBaseColor.copy(alpha = if (onDarkWallpaper) 0.24f else 0.28f)
            for (c in 1 until cols) {
                val x = c * cellW
                drawLine(tickColor, Offset(x, 0f), Offset(x, tickLen), strokeWidth = 1.dp.toPx())
                drawLine(tickColor, Offset(x, size.height - tickLen), Offset(x, size.height), strokeWidth = 1.dp.toPx())
            }
            for (r in 1 until rows) {
                val y = r * cellH
                drawLine(tickColor, Offset(0f, y), Offset(tickLen, y), strokeWidth = 1.dp.toPx())
                drawLine(tickColor, Offset(size.width - tickLen, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }

            // 2. Vertical alignment guide lines
            displayState.verticalLines.forEach { guide ->
                val x = (guide.gridPosition * cellW).coerceIn(1f, size.width - 1f)
                when (guide.kind) {
                    GuideLineKind.WORKSPACE_CENTER -> {
                        // Soft outer glow + crisp axis line
                        drawLine(
                            color = primaryColor.copy(alpha = 0.26f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 5.dp.toPx()
                        )
                        drawLine(
                            color = primaryColor.copy(alpha = 0.95f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    GuideLineKind.SIBLING_ALIGN -> {
                        drawLine(
                            color = tertiaryColor.copy(alpha = 0.22f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 4.dp.toPx()
                        )
                        drawLine(
                            color = tertiaryColor.copy(alpha = 0.92f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = if (guide.isCenterAxis) fineDashEffect else null,
                            cap = StrokeCap.Round
                        )
                    }
                    GuideLineKind.ACTIVE_EDGE -> {
                        drawLine(
                            color = edgeBaseColor.copy(alpha = if (onDarkWallpaper) 0.42f else 0.46f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                }
            }

            // 3. Horizontal alignment guide lines
            displayState.horizontalLines.forEach { guide ->
                val y = (guide.gridPosition * cellH).coerceIn(1f, size.height - 1f)
                when (guide.kind) {
                    GuideLineKind.WORKSPACE_CENTER -> {
                        drawLine(
                            color = primaryColor.copy(alpha = 0.26f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 5.dp.toPx()
                        )
                        drawLine(
                            color = primaryColor.copy(alpha = 0.95f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    GuideLineKind.SIBLING_ALIGN -> {
                        drawLine(
                            color = tertiaryColor.copy(alpha = 0.22f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 4.dp.toPx()
                        )
                        drawLine(
                            color = tertiaryColor.copy(alpha = 0.92f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = if (guide.isCenterAxis) fineDashEffect else null,
                            cap = StrokeCap.Round
                        )
                    }
                    GuideLineKind.ACTIVE_EDGE -> {
                        drawLine(
                            color = edgeBaseColor.copy(alpha = if (onDarkWallpaper) 0.42f else 0.46f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                }
            }

            // 4. Target bounding frame + precision corner brackets
            val bounds = displayState.targetBounds
            val inset = 3.dp.toPx()
            val rectLeft = bounds.cellX * cellW + inset
            val rectTop = bounds.cellY * cellH + inset
            val rectW = (bounds.spanX * cellW - inset * 2f).coerceAtLeast(8f)
            val rectH = (bounds.spanY * cellH - inset * 2f).coerceAtLeast(8f)
            val frameColor = when {
                displayState.hasCollision -> errorColor
                displayState.isCenteredHorizontally || displayState.isCenteredVertically -> primaryColor
                displayState.alignedSiblingCount > 0 -> tertiaryColor
                else -> primaryColor.copy(alpha = 0.85f)
            }

            drawRoundRect(
                color = frameColor.copy(alpha = 0.12f),
                topLeft = Offset(rectLeft, rectTop),
                size = Size(rectW, rectH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawRoundRect(
                color = frameColor.copy(alpha = 0.88f),
                topLeft = Offset(rectLeft, rectTop),
                size = Size(rectW, rectH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.75.dp.toPx())
            )

            // 5. Luminous intersection dots where highlighted vertical & horizontal lines cross
            val strongV = displayState.verticalLines.filter { it.kind != GuideLineKind.ACTIVE_EDGE }
            val strongH = displayState.horizontalLines.filter { it.kind != GuideLineKind.ACTIVE_EDGE }
            for (v in strongV) {
                val ix = (v.gridPosition * cellW).coerceIn(4f, size.width - 4f)
                for (h in strongH) {
                    val iy = (h.gridPosition * cellH).coerceIn(4f, size.height - 4f)
                    val nodeColor = if (v.kind == GuideLineKind.WORKSPACE_CENTER || h.kind == GuideLineKind.WORKSPACE_CENTER) {
                        primaryColor
                    } else {
                        tertiaryColor
                    }
                    drawCircle(
                        color = nodeColor.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = Offset(ix, iy)
                    )
                    drawCircle(
                        color = nodeColor,
                        radius = 3.2.dp.toPx(),
                        center = Offset(ix, iy)
                    )
                }
            }
        }

        // Floating temporary HUD pill — flips to bottom if the active item is in the top row
        val hudAlignment = if (displayState.targetBounds.cellY == 0) {
            Alignment.BottomCenter
        } else {
            Alignment.TopCenter
        }
        val hudContainerColor = when {
            displayState.hasCollision -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f)
            isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
            onDarkWallpaper -> Color(0xFF0F172A).copy(alpha = 0.88f)
            else -> Color.White.copy(alpha = 0.92f)
        }
        val hudContentColor = when {
            displayState.hasCollision -> MaterialTheme.colorScheme.onErrorContainer
            isHighlighted -> MaterialTheme.colorScheme.onPrimaryContainer
            onDarkWallpaper -> Color(0xFFF8FAFC)
            else -> Color(0xFF0F172A)
        }

        Surface(
            modifier = Modifier
                .align(hudAlignment)
                .padding(vertical = 8.dp, horizontal = 12.dp)
                .testTag("grid_assistant_hud"),
            shape = RoundedCornerShape(99.dp),
            color = hudContainerColor,
            contentColor = hudContentColor,
            shadowElevation = 6.dp,
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    displayState.hasCollision -> errorColor.copy(alpha = 0.55f)
                    isHighlighted -> primaryColor.copy(alpha = 0.55f)
                    else -> edgeBaseColor.copy(alpha = 0.22f)
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (displayState.hasCollision) Icons.Rounded.WarningAmber else Icons.Rounded.GridOn,
                    contentDescription = "Grid assistant alignment indicator",
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = displayState.hudLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
