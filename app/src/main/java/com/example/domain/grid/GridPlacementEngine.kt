package com.example.domain.grid

import com.example.domain.model.HomeItemModel

/**
 * Pure collision-detection and placement engine for NovaSphere's multi-page
 * configurable home-screen grid (supporting 1x1 apps/folders and multi-cell widgets).
 */
object GridPlacementEngine {

    fun occupiesCell(item: HomeItemModel, x: Int, y: Int): Boolean {
        return x >= item.cellX &&
            x < item.cellX + item.spanX &&
            y >= item.cellY &&
            y < item.cellY + item.spanY
    }

    fun findItemAtCell(items: List<HomeItemModel>, page: Int, cellX: Int, cellY: Int): HomeItemModel? {
        return items.firstOrNull { !it.isInDock && it.page == page && occupiesCell(it, cellX, cellY) }
    }

    fun canPlaceItem(
        items: List<HomeItemModel>,
        page: Int,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
        gridColumns: Int,
        gridRows: Int,
        ignoreItemId: Long = -1L
    ): Boolean {
        if (cellX < 0 || cellY < 0) return false
        if (spanX < 1 || spanY < 1) return false
        if (cellX + spanX > gridColumns || cellY + spanY > gridRows) return false

        val pageItems = items.filter { !it.isInDock && it.page == page && it.id != ignoreItemId }
        for (existing in pageItems) {
            val overlapsX = cellX < existing.cellX + existing.spanX && cellX + spanX > existing.cellX
            val overlapsY = cellY < existing.cellY + existing.spanY && cellY + spanY > existing.cellY
            if (overlapsX && overlapsY) return false
        }
        return true
    }

    /**
     * Finds the first available (page, cellX, cellY) slot starting from preferredPage,
     * scanning row-by-row, and checking remaining pages if preferredPage is full.
     */
    fun findFirstAvailableSpot(
        items: List<HomeItemModel>,
        preferredPage: Int,
        totalPages: Int,
        spanX: Int,
        spanY: Int,
        gridColumns: Int,
        gridRows: Int,
        ignoreItemId: Long = -1L
    ): Triple<Int, Int, Int>? {
        val safeTotal = totalPages.coerceAtLeast(1)
        val clampedSpanX = spanX.coerceIn(1, gridColumns)
        val clampedSpanY = spanY.coerceIn(1, gridRows)

        val pageOrder = buildList {
            val start = preferredPage.coerceIn(0, safeTotal - 1)
            add(start)
            for (p in 0 until safeTotal) {
                if (p != start) add(p)
            }
        }

        for (page in pageOrder) {
            for (y in 0..(gridRows - clampedSpanY)) {
                for (x in 0..(gridColumns - clampedSpanX)) {
                    if (canPlaceItem(items, page, x, y, clampedSpanX, clampedSpanY, gridColumns, gridRows, ignoreItemId)) {
                        return Triple(page, x, y)
                    }
                }
            }
        }
        return null
    }

    /**
     * Attempts to resize a widget cleanly at its current position, shifting left/up if needed
     * when expanding near the grid edge while guaranteeing zero overlap.
     */
    fun findBestPlacementForResize(
        items: List<HomeItemModel>,
        item: HomeItemModel,
        targetSpanX: Int,
        targetSpanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): Pair<Int, Int>? {
        val newSpanX = targetSpanX.coerceIn(1, gridColumns)
        val newSpanY = targetSpanY.coerceIn(1, gridRows)
        val idealX = item.cellX.coerceIn(0, gridColumns - newSpanX)
        val idealY = item.cellY.coerceIn(0, gridRows - newSpanY)

        if (canPlaceItem(items, item.page, idealX, idealY, newSpanX, newSpanY, gridColumns, gridRows, item.id)) {
            return idealX to idealY
        }

        // Try nearby cells on the same page
        for (y in 0..(gridRows - newSpanY)) {
            for (x in 0..(gridColumns - newSpanX)) {
                if (canPlaceItem(items, item.page, x, y, newSpanX, newSpanY, gridColumns, gridRows, item.id)) {
                    return x to y
                }
            }
        }
        return null
    }
}
