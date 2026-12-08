package com.example

import com.example.domain.grid.GridPlacementEngine
import com.example.domain.model.HomeItemModel
import com.example.domain.model.HomeItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridPlacementEngineTest {

    @Test
    fun canPlaceItem_detectsMultiWidgetCollision() {
        val widgetA = HomeItemModel(
            id = 1L,
            page = 0,
            cellX = 0,
            cellY = 0,
            spanX = 4,
            spanY = 2,
            type = HomeItemType.WIDGET
        )
        // Overlapping inside widgetA bounds must fail
        assertFalse(
            GridPlacementEngine.canPlaceItem(
                items = listOf(widgetA),
                page = 0,
                cellX = 2,
                cellY = 1,
                spanX = 2,
                spanY = 2,
                gridColumns = 4,
                gridRows = 5
            )
        )
        // Placing a second widget directly below widgetA must succeed
        assertTrue(
            GridPlacementEngine.canPlaceItem(
                items = listOf(widgetA),
                page = 0,
                cellX = 0,
                cellY = 2,
                spanX = 4,
                spanY = 2,
                gridColumns = 4,
                gridRows = 5
            )
        )
    }

    @Test
    fun findFirstAvailableSpot_spillsOverToNextPageWhenFull() {
        val fullPageWidget = HomeItemModel(
            id = 1L,
            page = 0,
            cellX = 0,
            cellY = 0,
            spanX = 4,
            spanY = 5,
            type = HomeItemType.WIDGET
        )
        val spot = GridPlacementEngine.findFirstAvailableSpot(
            items = listOf(fullPageWidget),
            preferredPage = 0,
            totalPages = 2,
            spanX = 2,
            spanY = 2,
            gridColumns = 4,
            gridRows = 5
        )
        assertNotNull(spot)
        assertEquals(Triple(1, 0, 0), spot)
    }

    @Test
    fun findBestPlacementForResize_shiftsLeftWhenExpandingAtRightEdge() {
        val rightEdgeWidget = HomeItemModel(
            id = 2L,
            page = 0,
            cellX = 3,
            cellY = 1,
            spanX = 1,
            spanY = 1,
            type = HomeItemType.WIDGET
        )
        val placement = GridPlacementEngine.findBestPlacementForResize(
            items = listOf(rightEdgeWidget),
            item = rightEdgeWidget,
            targetSpanX = 2,
            targetSpanY = 2,
            gridColumns = 4,
            gridRows = 5
        )
        assertEquals(2 to 1, placement)
    }

    @Test
    fun findBestPlacementForResize_returnsNullWhenBlockedEverywhere() {
        val widgetA = HomeItemModel(id = 1L, page = 0, cellX = 0, cellY = 0, spanX = 4, spanY = 4, type = HomeItemType.WIDGET)
        val widgetB = HomeItemModel(id = 2L, page = 0, cellX = 0, cellY = 4, spanX = 1, spanY = 1, type = HomeItemType.WIDGET)
        val placement = GridPlacementEngine.findBestPlacementForResize(
            items = listOf(widgetA, widgetB),
            item = widgetB,
            targetSpanX = 2,
            targetSpanY = 2,
            gridColumns = 4,
            gridRows = 5
        )
        assertNull(placement)
    }
}
