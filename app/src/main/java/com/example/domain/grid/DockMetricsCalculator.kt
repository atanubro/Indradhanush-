package com.example.domain.grid

import kotlin.math.roundToInt

data class DockMetrics(
    val containerHeightDp: Int,
    val effectiveIconSizeDp: Int,
    val verticalPaddingDp: Int,
    val horizontalPaddingDp: Int
)

/**
 * Pure calculator that dynamically adjusts the bottom dock container height,
 * effective icon size, and internal padding based on the user's home screen
 * icon grid size settings (columns, rows, home icon size, and dock icon size).
 */
object DockMetricsCalculator {

    fun calculate(
        gridColumns: Int,
        gridRows: Int,
        homeIconSizeDp: Int,
        dockIconSizeDp: Int,
        dockIconCount: Int
    ): DockMetrics {
        val clampedCols = gridColumns.coerceIn(3, 6)
        val clampedRows = gridRows.coerceIn(4, 7)
        val clampedHomeIcon = homeIconSizeDp.coerceIn(40, 68)
        val clampedDockIcon = dockIconSizeDp.coerceIn(40, 64)
        val clampedSlots = dockIconCount.coerceIn(3, 6)

        // Denser grids reduce vertical dock footprint slightly to preserve workspace room;
        // sparser grids allow a more generous dock container height.
        val colDensityScale = when (clampedCols) {
            3 -> 1.07f
            4 -> 1.00f
            5 -> 0.93f
            else -> 0.87f
        }
        val rowDensityScale = when (clampedRows) {
            4 -> 1.06f
            5 -> 1.00f
            6 -> 0.94f
            else -> 0.89f
        }
        val slotDensityScale = when {
            clampedSlots >= 6 -> 0.90f
            clampedSlots == 5 -> 0.95f
            else -> 1.00f
        }

        val gridScale = ((colDensityScale + rowDensityScale) * 0.5f * slotDensityScale)
            .coerceIn(0.80f, 1.08f)

        // Blend dockIconSizeDp (75%) and homeIconSizeDp (25%) so adjusting either icon size
        // or grid dimensions smoothly adapts the dock's height and icon rhythm.
        val blendedBaseIcon = clampedDockIcon * 0.75f + clampedHomeIcon * 0.25f
        val effectiveIconSizeDp = (blendedBaseIcon * gridScale).roundToInt().coerceIn(38, 64)

        val verticalPaddingDp = (12f * gridScale).roundToInt().coerceIn(8, 16)
        val horizontalPaddingDp = (14f * colDensityScale).roundToInt().coerceIn(10, 18)

        // 8dp accounts for icon tile touch padding (4dp top + 4dp bottom)
        val containerHeightDp = (effectiveIconSizeDp + verticalPaddingDp * 2 + 8).coerceIn(64, 102)

        return DockMetrics(
            containerHeightDp = containerHeightDp,
            effectiveIconSizeDp = effectiveIconSizeDp,
            verticalPaddingDp = verticalPaddingDp,
            horizontalPaddingDp = horizontalPaddingDp
        )
    }

    /**
     * Maps a normalized horizontal drop fraction [0f..1f] inside the dock container
     * into a target slot index for pinning or reordering.
     */
    fun computeDropSlotIndex(
        normalizedX: Float,
        currentItemCount: Int,
        maxDockCount: Int
    ): Int {
        val clampedSlots = maxDockCount.coerceIn(1, 6)
        val slotSpan = (currentItemCount + 1).coerceIn(1, clampedSlots)
        val x = normalizedX.coerceIn(0f, 0.9999f)
        return (x * slotSpan).toInt().coerceIn(0, clampedSlots - 1)
    }
}
