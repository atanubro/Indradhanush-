package com.example

import com.example.domain.grid.GridAssistantCalculator
import com.example.domain.grid.GuideLineKind
import com.example.domain.grid.WidgetGridBounds
import com.example.domain.model.HomeItemModel
import com.example.domain.model.HomeItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GridAssistantCalculatorTest {

    private fun appItem(
        id: Long,
        cellX: Int,
        cellY: Int,
        spanX: Int = 1,
        spanY: Int = 1,
        isInDock: Boolean = false
    ): HomeItemModel = HomeItemModel(
        id = id,
        page = 0,
        cellX = cellX,
        cellY = cellY,
        spanX = spanX,
        spanY = spanY,
        type = if (spanX > 1 || spanY > 1) HomeItemType.WIDGET else HomeItemType.APP,
        label = "Item $id",
        isInDock = isInDock
    )

    @Test
    fun detectsWorkspaceCenterAxesForCenteredWidget() {
        // 4x5 grid: a 2x1 widget at (1, 2) spans X=[1..3] (center 2.0 == 4/2) and Y=[2..3] (center 2.5 == 5/2)
        val activeWidget = appItem(id = 10L, cellX = 0, cellY = 0, spanX = 2, spanY = 1)
        val state = GridAssistantCalculator.computeGuides(
            activeItemId = activeWidget.id,
            targetBounds = WidgetGridBounds(cellX = 1, cellY = 2, spanX = 2, spanY = 1),
            pageItems = listOf(activeWidget),
            gridColumns = 4,
            gridRows = 5
        )

        assertTrue(state.isCenteredHorizontally)
        assertTrue(state.isCenteredVertically)
        assertTrue(state.verticalLines.any { it.kind == GuideLineKind.WORKSPACE_CENTER && it.gridPosition == 2.0f })
        assertTrue(state.horizontalLines.any { it.kind == GuideLineKind.WORKSPACE_CENTER && it.gridPosition == 2.5f })
        assertEquals("Centered • 2×1", state.hudLabel)
        assertFalse(state.hasCollision)
    }

    @Test
    fun detectsSiblingAlignmentsAndIgnoresDockAndSelfItems() {
        val dragging = appItem(id = 1L, cellX = 0, cellY = 0)
        val alignedColumnSibling = appItem(id = 2L, cellX = 1, cellY = 3)
        val alignedRowSibling = appItem(id = 3L, cellX = 3, cellY = 1)
        val dockItem = appItem(id = 4L, cellX = 1, cellY = 0, isInDock = true)

        val state = GridAssistantCalculator.computeGuides(
            activeItemId = dragging.id,
            targetBounds = WidgetGridBounds(cellX = 1, cellY = 1, spanX = 1, spanY = 1),
            pageItems = listOf(dragging, alignedColumnSibling, alignedRowSibling, dockItem),
            gridColumns = 4,
            gridRows = 5
        )

        assertEquals(2, state.alignedSiblingCount)
        assertTrue(state.verticalLines.any { it.kind == GuideLineKind.SIBLING_ALIGN && it.gridPosition == 1f })
        assertTrue(state.horizontalLines.any { it.kind == GuideLineKind.SIBLING_ALIGN && it.gridPosition == 1f })
        assertTrue(state.hudLabel.startsWith("Aligned with 2 items"))
    }

    @Test
    fun flagsCollisionForWidgetOverlapWhenMergeNotAllowed() {
        val widget = appItem(id = 20L, cellX = 0, cellY = 0, spanX = 2, spanY = 2)
        val siblingApp = appItem(id = 21L, cellX = 2, cellY = 2)

        val state = GridAssistantCalculator.computeGuides(
            activeItemId = widget.id,
            targetBounds = WidgetGridBounds(cellX = 1, cellY = 1, spanX = 2, spanY = 2),
            pageItems = listOf(widget, siblingApp),
            gridColumns = 4,
            gridRows = 5,
            allowMergeOverlap = false
        )

        assertTrue(state.hasCollision)
        assertEquals("Space occupied • 2×2", state.hudLabel)
    }
}
