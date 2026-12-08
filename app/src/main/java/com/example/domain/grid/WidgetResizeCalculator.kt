package com.example.domain.grid

import kotlin.math.ceil
import kotlin.math.floor

enum class ResizeEdge {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM
}

data class WidgetResizeConstraints(
    val minSpanX: Int,
    val minSpanY: Int,
    val maxSpanX: Int,
    val maxSpanY: Int,
    val canResizeHorizontal: Boolean,
    val canResizeVertical: Boolean
) {
    val isResizable: Boolean get() = canResizeHorizontal || canResizeVertical
}

data class WidgetGridBounds(
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int
)

/**
 * Pure calculator for Android AppWidget resize constraints and interactive
 * edge-drag resizing on the launcher's configurable home grid.
 */
object WidgetResizeCalculator {

    const val RESIZE_NONE = 0
    const val RESIZE_HORIZONTAL = 1
    const val RESIZE_VERTICAL = 2
    const val RESIZE_BOTH = RESIZE_HORIZONTAL or RESIZE_VERTICAL

    /**
     * Converts Android AppWidgetProviderInfo dp sizing hints and resizeMode flags
     * into grid-cell span constraints for the current home screen dimensions.
     */
    fun computeConstraintsFromDp(
        resizeMode: Int,
        minResizeWidthDp: Int,
        minResizeHeightDp: Int,
        maxResizeWidthDp: Int,
        maxResizeHeightDp: Int,
        defaultSpanX: Int,
        defaultSpanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): WidgetResizeConstraints {
        val cols = gridColumns.coerceAtLeast(1)
        val rows = gridRows.coerceAtLeast(1)
        val safeDefaultX = defaultSpanX.coerceIn(1, cols)
        val safeDefaultY = defaultSpanY.coerceIn(1, rows)

        val canH = (resizeMode and RESIZE_HORIZONTAL) != 0
        val canV = (resizeMode and RESIZE_VERTICAL) != 0

        val minX = if (canH) {
            if (minResizeWidthDp > 0) dpToMinSpan(minResizeWidthDp).coerceIn(1, safeDefaultX)
            else 1
        } else {
            safeDefaultX
        }

        val minY = if (canV) {
            if (minResizeHeightDp > 0) dpToMinSpan(minResizeHeightDp).coerceIn(1, safeDefaultY)
            else 1
        } else {
            safeDefaultY
        }

        val maxX = if (canH) {
            if (maxResizeWidthDp > 0) dpToMaxSpan(maxResizeWidthDp).coerceIn(minX, cols)
            else cols
        } else {
            safeDefaultX
        }

        val maxY = if (canV) {
            if (maxResizeHeightDp > 0) dpToMaxSpan(maxResizeHeightDp).coerceIn(minY, rows)
            else rows
        } else {
            safeDefaultY
        }

        return WidgetResizeConstraints(
            minSpanX = minX.coerceIn(1, cols),
            minSpanY = minY.coerceIn(1, rows),
            maxSpanX = maxX.coerceIn(minX.coerceIn(1, cols), cols),
            maxSpanY = maxY.coerceIn(minY.coerceIn(1, rows), rows),
            canResizeHorizontal = canH,
            canResizeVertical = canV
        )
    }

    /**
     * Computes new grid bounds when dragging one of the four edges of a widget frame
     * by [deltaCells] (positive = right/down, negative = left/up), anchoring the opposite
     * edge and enforcing [constraints] and grid limits.
     */
    fun computeEdgeResize(
        current: WidgetGridBounds,
        edge: ResizeEdge,
        deltaCells: Int,
        constraints: WidgetResizeConstraints,
        gridColumns: Int,
        gridRows: Int
    ): WidgetGridBounds {
        val cols = gridColumns.coerceAtLeast(1)
        val rows = gridRows.coerceAtLeast(1)
        if (deltaCells == 0) return current

        return when (edge) {
            ResizeEdge.RIGHT -> {
                if (!constraints.canResizeHorizontal) return current
                val maxAllowed = minOf(constraints.maxSpanX, cols - current.cellX)
                val newSpanX = (current.spanX + deltaCells).coerceIn(
                    constraints.minSpanX.coerceAtMost(maxAllowed),
                    maxAllowed.coerceAtLeast(1)
                )
                current.copy(spanX = newSpanX)
            }

            ResizeEdge.LEFT -> {
                if (!constraints.canResizeHorizontal) return current
                val anchorRight = (current.cellX + current.spanX).coerceIn(1, cols)
                val desiredSpanX = current.spanX - deltaCells
                val maxAllowed = minOf(constraints.maxSpanX, anchorRight)
                val clampedSpanX = desiredSpanX.coerceIn(
                    constraints.minSpanX.coerceAtMost(maxAllowed),
                    maxAllowed.coerceAtLeast(1)
                )
                val newCellX = (anchorRight - clampedSpanX).coerceIn(0, cols - clampedSpanX)
                current.copy(cellX = newCellX, spanX = clampedSpanX)
            }

            ResizeEdge.BOTTOM -> {
                if (!constraints.canResizeVertical) return current
                val maxAllowed = minOf(constraints.maxSpanY, rows - current.cellY)
                val newSpanY = (current.spanY + deltaCells).coerceIn(
                    constraints.minSpanY.coerceAtMost(maxAllowed),
                    maxAllowed.coerceAtLeast(1)
                )
                current.copy(spanY = newSpanY)
            }

            ResizeEdge.TOP -> {
                if (!constraints.canResizeVertical) return current
                val anchorBottom = (current.cellY + current.spanY).coerceIn(1, rows)
                val desiredSpanY = current.spanY - deltaCells
                val maxAllowed = minOf(constraints.maxSpanY, anchorBottom)
                val clampedSpanY = desiredSpanY.coerceIn(
                    constraints.minSpanY.coerceAtMost(maxAllowed),
                    maxAllowed.coerceAtLeast(1)
                )
                val newCellY = (anchorBottom - clampedSpanY).coerceIn(0, rows - clampedSpanY)
                current.copy(cellY = newCellY, spanY = clampedSpanY)
            }
        }
    }

    /**
     * Standard Android AppWidget cell formula: sizeDp ≈ 70 * cells - 30.
     */
    fun dpToMinSpan(dp: Int): Int {
        if (dp <= 0) return 1
        return ceil((dp + 30.0) / 70.0).toInt().coerceAtLeast(1)
    }

    fun dpToMaxSpan(dp: Int): Int {
        if (dp <= 0) return 1
        return floor((dp + 30.0) / 70.0).toInt().coerceAtLeast(1)
    }
}
