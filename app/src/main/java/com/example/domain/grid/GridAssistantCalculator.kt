package com.example.domain.grid

import com.example.domain.model.HomeItemModel
import kotlin.math.abs
import kotlin.math.roundToInt

enum class GuideLineKind(val priority: Int) {
    ACTIVE_EDGE(1),
    SIBLING_ALIGN(2),
    WORKSPACE_CENTER(3)
}

data class AlignmentGuideLine(
    val gridPosition: Float,
    val kind: GuideLineKind,
    val isCenterAxis: Boolean = false
)

data class GridAssistantState(
    val targetBounds: WidgetGridBounds,
    val verticalLines: List<AlignmentGuideLine>,
    val horizontalLines: List<AlignmentGuideLine>,
    val alignedSiblingCount: Int,
    val isCenteredHorizontally: Boolean,
    val isCenteredVertically: Boolean,
    val hasCollision: Boolean,
    val hudLabel: String
)

/**
 * Pure Kotlin alignment calculator for the Home Screen 'Grid Assistant' visualizer.
 *
 * Computes temporary vertical and horizontal alignment guide lines, workspace center axes,
 * sibling snap alignments, and a concise coordinate/alignment HUD label whenever an icon,
 * folder, or widget is being dragged or resized across the home grid.
 */
object GridAssistantCalculator {

    private const val EPSILON = 0.01f

    fun computeGuides(
        activeItemId: Long,
        targetBounds: WidgetGridBounds,
        pageItems: List<HomeItemModel>,
        gridColumns: Int,
        gridRows: Int,
        allowMergeOverlap: Boolean = false
    ): GridAssistantState {
        val cols = gridColumns.coerceAtLeast(1)
        val rows = gridRows.coerceAtLeast(1)

        val spanX = targetBounds.spanX.coerceIn(1, cols)
        val spanY = targetBounds.spanY.coerceIn(1, rows)
        val cellX = targetBounds.cellX.coerceIn(0, (cols - spanX).coerceAtLeast(0))
        val cellY = targetBounds.cellY.coerceIn(0, (rows - spanY).coerceAtLeast(0))
        val clampedBounds = WidgetGridBounds(
            cellX = cellX,
            cellY = cellY,
            spanX = spanX,
            spanY = spanY
        )

        val targetLeft = cellX.toFloat()
        val targetRight = (cellX + spanX).toFloat()
        val targetCenterX = cellX + spanX / 2f
        val targetTop = cellY.toFloat()
        val targetBottom = (cellY + spanY).toFloat()
        val targetCenterY = cellY + spanY / 2f

        val workspaceCenterX = cols / 2f
        val workspaceCenterY = rows / 2f
        val isCenteredHorizontally = abs(targetCenterX - workspaceCenterX) < EPSILON
        val isCenteredVertically = abs(targetCenterY - workspaceCenterY) < EPSILON

        val verticalMap = linkedMapOf<Int, AlignmentGuideLine>()
        val horizontalMap = linkedMapOf<Int, AlignmentGuideLine>()

        fun putLine(
            map: MutableMap<Int, AlignmentGuideLine>,
            position: Float,
            kind: GuideLineKind,
            isCenterAxis: Boolean = false
        ) {
            val key = (position * 100f).roundToInt()
            val existing = map[key]
            if (existing == null || kind.priority > existing.kind.priority) {
                map[key] = AlignmentGuideLine(
                    gridPosition = position,
                    kind = kind,
                    isCenterAxis = isCenterAxis || (existing?.isCenterAxis == true)
                )
            }
        }

        // Active item perimeter guides
        putLine(verticalMap, targetLeft, GuideLineKind.ACTIVE_EDGE)
        putLine(verticalMap, targetRight, GuideLineKind.ACTIVE_EDGE)
        putLine(horizontalMap, targetTop, GuideLineKind.ACTIVE_EDGE)
        putLine(horizontalMap, targetBottom, GuideLineKind.ACTIVE_EDGE)

        // Workspace center axes when the dragged/resized item is centered along X or Y
        if (isCenteredHorizontally) {
            putLine(verticalMap, workspaceCenterX, GuideLineKind.WORKSPACE_CENTER, isCenterAxis = true)
        }
        if (isCenteredVertically) {
            putLine(horizontalMap, workspaceCenterY, GuideLineKind.WORKSPACE_CENTER, isCenterAxis = true)
        }

        val siblings = pageItems.filter { it.id != activeItemId && !it.isInDock }
        val alignedSiblingIds = linkedSetOf<Long>()
        var hasCollision = false

        val targetXs = listOf(targetLeft, targetRight, targetCenterX)
        val targetYs = listOf(targetTop, targetBottom, targetCenterY)

        for (sibling in siblings) {
            val sSpanX = sibling.spanX.coerceIn(1, cols)
            val sSpanY = sibling.spanY.coerceIn(1, rows)
            val sLeft = sibling.cellX.coerceIn(0, (cols - sSpanX).coerceAtLeast(0)).toFloat()
            val sRight = sLeft + sSpanX
            val sCenterX = sLeft + sSpanX / 2f
            val sTop = sibling.cellY.coerceIn(0, (rows - sSpanY).coerceAtLeast(0)).toFloat()
            val sBottom = sTop + sSpanY
            val sCenterY = sTop + sSpanY / 2f

            // Overlap check
            val overlapsX = targetLeft < sRight && targetRight > sLeft
            val overlapsY = targetTop < sBottom && targetBottom > sTop
            if (overlapsX && overlapsY && !allowMergeOverlap) {
                hasCollision = true
            }

            val siblingXs = listOf(sLeft, sRight, sCenterX)
            for (tx in targetXs) {
                if (siblingXs.any { abs(it - tx) < EPSILON }) {
                    val isCenter = abs(tx - targetCenterX) < EPSILON
                    putLine(verticalMap, tx, GuideLineKind.SIBLING_ALIGN, isCenterAxis = isCenter)
                    alignedSiblingIds.add(sibling.id)
                }
            }

            val siblingYs = listOf(sTop, sBottom, sCenterY)
            for (ty in targetYs) {
                if (siblingYs.any { abs(it - ty) < EPSILON }) {
                    val isCenter = abs(ty - targetCenterY) < EPSILON
                    putLine(horizontalMap, ty, GuideLineKind.SIBLING_ALIGN, isCenterAxis = isCenter)
                    alignedSiblingIds.add(sibling.id)
                }
            }
        }

        val verticalLines = verticalMap.values.sortedBy { it.gridPosition }
        val horizontalLines = horizontalMap.values.sortedBy { it.gridPosition }
        val alignedCount = alignedSiblingIds.size

        val sizeTag = "${spanX}×${spanY}"
        val coordTag = "Col ${cellX + 1}, Row ${cellY + 1}"
        val hudLabel = when {
            hasCollision -> "Space occupied • $sizeTag"
            isCenteredHorizontally && isCenteredVertically -> "Centered • $sizeTag"
            isCenteredHorizontally -> "Centered X • $coordTag"
            isCenteredVertically -> "Centered Y • $coordTag"
            alignedCount == 1 -> "Aligned with 1 item • $coordTag"
            alignedCount > 1 -> "Aligned with $alignedCount items • $coordTag"
            spanX > 1 || spanY > 1 -> "$coordTag • $sizeTag"
            else -> coordTag
        }

        return GridAssistantState(
            targetBounds = clampedBounds,
            verticalLines = verticalLines,
            horizontalLines = horizontalLines,
            alignedSiblingCount = alignedCount,
            isCenteredHorizontally = isCenteredHorizontally,
            isCenteredVertically = isCenteredVertically,
            hasCollision = hasCollision,
            hudLabel = hudLabel
        )
    }
}
