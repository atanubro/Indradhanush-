package com.example

import com.example.domain.grid.ResizeEdge
import com.example.domain.grid.WidgetGridBounds
import com.example.domain.grid.WidgetResizeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetResizeCalculatorTest {

    @Test
    fun computeConstraintsRespectsResizeModeFlagsAndMinMaxDp() {
        val constraints = WidgetResizeCalculator.computeConstraintsFromDp(
            resizeMode = WidgetResizeCalculator.RESIZE_BOTH,
            minResizeWidthDp = 110,  // ceil((110+30)/70) = 2
            minResizeHeightDp = 40,  // ceil((40+30)/70) = 1
            maxResizeWidthDp = 250,  // floor((250+30)/70) = 4
            maxResizeHeightDp = 180, // floor((180+30)/70) = 3
            defaultSpanX = 3,
            defaultSpanY = 2,
            gridColumns = 5,
            gridRows = 6
        )

        assertTrue(constraints.canResizeHorizontal)
        assertTrue(constraints.canResizeVertical)
        assertEquals(2, constraints.minSpanX)
        assertEquals(1, constraints.minSpanY)
        assertEquals(4, constraints.maxSpanX)
        assertEquals(3, constraints.maxSpanY)
    }

    @Test
    fun computeConstraintsLocksAxesWhenResizeModeIsHorizontalOnly() {
        val constraints = WidgetResizeCalculator.computeConstraintsFromDp(
            resizeMode = WidgetResizeCalculator.RESIZE_HORIZONTAL,
            minResizeWidthDp = 40,
            minResizeHeightDp = 40,
            maxResizeWidthDp = 0,
            maxResizeHeightDp = 0,
            defaultSpanX = 2,
            defaultSpanY = 2,
            gridColumns = 4,
            gridRows = 5
        )

        assertTrue(constraints.canResizeHorizontal)
        assertFalse(constraints.canResizeVertical)
        assertEquals(1, constraints.minSpanX)
        assertEquals(4, constraints.maxSpanX)
        assertEquals(2, constraints.minSpanY)
        assertEquals(2, constraints.maxSpanY)
    }

    @Test
    fun draggingRightAndBottomEdgesExpandsWithinGridAndConstraints() {
        val constraints = WidgetResizeCalculator.computeConstraintsFromDp(
            resizeMode = WidgetResizeCalculator.RESIZE_BOTH,
            minResizeWidthDp = 40,
            minResizeHeightDp = 40,
            maxResizeWidthDp = 0,
            maxResizeHeightDp = 0,
            defaultSpanX = 2,
            defaultSpanY = 1,
            gridColumns = 4,
            gridRows = 5
        )
        val initial = WidgetGridBounds(cellX = 1, cellY = 1, spanX = 2, spanY = 1)

        val expandedRight = WidgetResizeCalculator.computeEdgeResize(
            current = initial,
            edge = ResizeEdge.RIGHT,
            deltaCells = 2, // max available from cellX=1 in 4 cols is spanX=3
            constraints = constraints,
            gridColumns = 4,
            gridRows = 5
        )
        assertEquals(WidgetGridBounds(cellX = 1, cellY = 1, spanX = 3, spanY = 1), expandedRight)

        val expandedBottom = WidgetResizeCalculator.computeEdgeResize(
            current = expandedRight,
            edge = ResizeEdge.BOTTOM,
            deltaCells = 2,
            constraints = constraints,
            gridColumns = 4,
            gridRows = 5
        )
        assertEquals(WidgetGridBounds(cellX = 1, cellY = 1, spanX = 3, spanY = 3), expandedBottom)
    }

    @Test
    fun draggingLeftAndTopEdgesAnchorsOppositeEdgeCleanly() {
        val constraints = WidgetResizeCalculator.computeConstraintsFromDp(
            resizeMode = WidgetResizeCalculator.RESIZE_BOTH,
            minResizeWidthDp = 40,
            minResizeHeightDp = 40,
            maxResizeWidthDp = 0,
            maxResizeHeightDp = 0,
            defaultSpanX = 2,
            defaultSpanY = 2,
            gridColumns = 5,
            gridRows = 6
        )
        val initial = WidgetGridBounds(cellX = 2, cellY = 2, spanX = 2, spanY = 2)

        // Drag LEFT edge 1 cell left (-1): right edge stays at 4, cellX becomes 1, spanX becomes 3
        val expandedLeft = WidgetResizeCalculator.computeEdgeResize(
            current = initial,
            edge = ResizeEdge.LEFT,
            deltaCells = -1,
            constraints = constraints,
            gridColumns = 5,
            gridRows = 6
        )
        assertEquals(WidgetGridBounds(cellX = 1, cellY = 2, spanX = 3, spanY = 2), expandedLeft)

        // Drag TOP edge 1 cell down (+1): bottom edge stays at 4, cellY becomes 3, spanY becomes 1
        val shrunkTop = WidgetResizeCalculator.computeEdgeResize(
            current = expandedLeft,
            edge = ResizeEdge.TOP,
            deltaCells = 1,
            constraints = constraints,
            gridColumns = 5,
            gridRows = 6
        )
        assertEquals(WidgetGridBounds(cellX = 1, cellY = 3, spanX = 3, spanY = 1), shrunkTop)
    }
}
