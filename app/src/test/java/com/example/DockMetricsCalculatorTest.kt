package com.example

import com.example.domain.grid.DockMetricsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockMetricsCalculatorTest {

    @Test
    fun denserGridProducesMoreCompactDockHeightThanRoomierGrid() {
        val roomyMetrics = DockMetricsCalculator.calculate(
            gridColumns = 3,
            gridRows = 4,
            homeIconSizeDp = 56,
            dockIconSizeDp = 54,
            dockIconCount = 4
        )
        val denseMetrics = DockMetricsCalculator.calculate(
            gridColumns = 6,
            gridRows = 7,
            homeIconSizeDp = 56,
            dockIconSizeDp = 54,
            dockIconCount = 4
        )

        assertTrue(
            "Expected roomy grid dock height (${roomyMetrics.containerHeightDp}) > dense grid (${denseMetrics.containerHeightDp})",
            roomyMetrics.containerHeightDp > denseMetrics.containerHeightDp
        )
        assertTrue(
            "Expected roomy grid effective icon size (${roomyMetrics.effectiveIconSizeDp}) > dense grid (${denseMetrics.effectiveIconSizeDp})",
            roomyMetrics.effectiveIconSizeDp > denseMetrics.effectiveIconSizeDp
        )
        assertTrue(roomyMetrics.verticalPaddingDp >= denseMetrics.verticalPaddingDp)
    }

    @Test
    fun dockHeightAdaptsToHomeAndDockIconSizeSettings() {
        val smallIcons = DockMetricsCalculator.calculate(
            gridColumns = 4,
            gridRows = 5,
            homeIconSizeDp = 42,
            dockIconSizeDp = 42,
            dockIconCount = 4
        )
        val largeIcons = DockMetricsCalculator.calculate(
            gridColumns = 4,
            gridRows = 5,
            homeIconSizeDp = 64,
            dockIconSizeDp = 60,
            dockIconCount = 4
        )

        assertTrue(largeIcons.containerHeightDp > smallIcons.containerHeightDp)
        assertTrue(largeIcons.effectiveIconSizeDp > smallIcons.effectiveIconSizeDp)
        assertTrue(smallIcons.containerHeightDp in 64..102)
        assertTrue(largeIcons.containerHeightDp in 64..102)
    }

    @Test
    fun largerDockSlotCapacitySlightlyTightensEffectiveIconSize() {
        val fourSlots = DockMetricsCalculator.calculate(
            gridColumns = 4,
            gridRows = 5,
            homeIconSizeDp = 56,
            dockIconSizeDp = 54,
            dockIconCount = 4
        )
        val sixSlots = DockMetricsCalculator.calculate(
            gridColumns = 4,
            gridRows = 5,
            homeIconSizeDp = 56,
            dockIconSizeDp = 54,
            dockIconCount = 6
        )

        assertTrue(fourSlots.effectiveIconSizeDp > sixSlots.effectiveIconSizeDp)
        assertTrue(fourSlots.containerHeightDp >= sixSlots.containerHeightDp)
    }

    @Test
    fun computeDropSlotIndexMapsPartiallyFilledDockAcrossOpenSlot() {
        // 3 items in a 5-slot dock -> slotSpan = 4 (indices 0, 1, 2, 3)
        assertEquals(0, DockMetricsCalculator.computeDropSlotIndex(0.05f, currentItemCount = 3, maxDockCount = 5))
        assertEquals(1, DockMetricsCalculator.computeDropSlotIndex(0.35f, currentItemCount = 3, maxDockCount = 5))
        assertEquals(2, DockMetricsCalculator.computeDropSlotIndex(0.60f, currentItemCount = 3, maxDockCount = 5))
        assertEquals(3, DockMetricsCalculator.computeDropSlotIndex(0.95f, currentItemCount = 3, maxDockCount = 5))
    }

    @Test
    fun computeDropSlotIndexClampsWithinFullDockCapacity() {
        // 4 items in a 4-slot dock -> slotSpan = 4 (indices 0..3)
        assertEquals(0, DockMetricsCalculator.computeDropSlotIndex(-0.5f, currentItemCount = 4, maxDockCount = 4))
        assertEquals(1, DockMetricsCalculator.computeDropSlotIndex(0.30f, currentItemCount = 4, maxDockCount = 4))
        assertEquals(3, DockMetricsCalculator.computeDropSlotIndex(1.5f, currentItemCount = 4, maxDockCount = 4))
    }
}
