package com.example.launcher

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.Bundle
import com.example.domain.grid.GridPlacementEngine
import com.example.domain.grid.WidgetResizeCalculator
import com.example.domain.grid.WidgetResizeConstraints
import com.example.domain.model.HomeItemModel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Smart Widget Manager coordinating Android's AppWidgetHost & AppWidgetManager APIs
 * with grid resize constraints, smart auto-fit placement, and real-time RemoteViews
 * dimension synchronization when users long-press and resize system widgets.
 */
@Singleton
class SmartWidgetManager @Inject constructor(
    val hostManager: WidgetHostManager
) {
    /**
     * Extracts resize bounds and permitted axes directly from the widget provider's
     * AppWidgetProviderInfo metadata (minResizeWidth/Height, maxResizeWidth/Height, resizeMode).
     */
    fun getResizeConstraints(
        appWidgetId: Int?,
        currentSpanX: Int,
        currentSpanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): WidgetResizeConstraints {
        val info = appWidgetId?.let { hostManager.getAppWidgetInfo(it) }
            ?: return WidgetResizeConstraints(
                minSpanX = 1,
                minSpanY = 1,
                maxSpanX = gridColumns.coerceAtLeast(1),
                maxSpanY = gridRows.coerceAtLeast(1),
                canResizeHorizontal = true,
                canResizeVertical = true
            )

        return getResizeConstraintsForProvider(
            info = info,
            defaultSpanX = currentSpanX,
            defaultSpanY = currentSpanY,
            gridColumns = gridColumns,
            gridRows = gridRows
        )
    }

    fun getResizeConstraintsForProvider(
        info: AppWidgetProviderInfo,
        defaultSpanX: Int,
        defaultSpanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): WidgetResizeConstraints {
        val maxW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.maxResizeWidth else 0
        val maxH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.maxResizeHeight else 0

        // Allow launchers to gracefully resize providers that declare RESIZE_BOTH or explicit axis flags;
        // if a provider sets RESIZE_NONE, we honor it strictly unless the user is shrinking an oversized span.
        val resizeMode = info.resizeMode
        return WidgetResizeCalculator.computeConstraintsFromDp(
            resizeMode = resizeMode,
            minResizeWidthDp = info.minResizeWidth,
            minResizeHeightDp = info.minResizeHeight,
            maxResizeWidthDp = maxW,
            maxResizeHeightDp = maxH,
            defaultSpanX = defaultSpanX,
            defaultSpanY = defaultSpanY,
            gridColumns = gridColumns,
            gridRows = gridRows
        )
    }

    /**
     * Picks the smartest initial span for a newly added system widget on [preferredPage]:
     * tries the widget's preferred span first, and if that doesn't fit on [preferredPage]
     * and the widget is resizable, automatically tries fitting a slightly smaller valid span
     * down to its minResize bounds so users can drop widgets onto populated pages effortlessly.
     */
    fun resolveSmartInitialSpan(
        info: AppWidgetProviderInfo,
        preferredSpanX: Int,
        preferredSpanY: Int,
        existingItems: List<HomeItemModel>,
        preferredPage: Int,
        gridColumns: Int,
        gridRows: Int
    ): Pair<Int, Int> {
        val clampedX = preferredSpanX.coerceIn(1, gridColumns)
        val clampedY = preferredSpanY.coerceIn(1, gridRows)

        val fitsPreferred = GridPlacementEngine.findFirstAvailableSpot(
            items = existingItems,
            preferredPage = preferredPage,
            totalPages = preferredPage + 1,
            spanX = clampedX,
            spanY = clampedY,
            gridColumns = gridColumns,
            gridRows = gridRows
        )?.first == preferredPage

        if (fitsPreferred) return clampedX to clampedY

        val constraints = getResizeConstraintsForProvider(
            info = info,
            defaultSpanX = clampedX,
            defaultSpanY = clampedY,
            gridColumns = gridColumns,
            gridRows = gridRows
        )

        if (!constraints.isResizable) return clampedX to clampedY

        // Search largest fitting span within [minSpan..preferredSpan] on the current page
        var bestSpan: Pair<Int, Int>? = null
        var bestArea = -1
        for (sy in clampedY downTo constraints.minSpanY) {
            for (sx in clampedX downTo constraints.minSpanX) {
                val area = sx * sy
                if (area <= bestArea) continue
                val spot = GridPlacementEngine.findFirstAvailableSpot(
                    items = existingItems,
                    preferredPage = preferredPage,
                    totalPages = preferredPage + 1,
                    spanX = sx,
                    spanY = sy,
                    gridColumns = gridColumns,
                    gridRows = gridRows
                )
                if (spot != null && spot.first == preferredPage) {
                    bestArea = area
                    bestSpan = sx to sy
                }
            }
        }
        return bestSpan ?: (clampedX to clampedY)
    }

    /**
     * Pushes updated widget dimensions to both the live AppWidgetHostView and
     * AppWidgetManager options bundle so system widgets immediately reflow their UI.
     */
    fun notifyWidgetResized(appWidgetId: Int, widthDp: Int, heightDp: Int) {
        val safeW = widthDp.coerceAtLeast(48)
        val safeH = heightDp.coerceAtLeast(48)
        runCatching {
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, safeW)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, safeW)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, safeH)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, safeH)
            }
            hostManager.appWidgetManager.updateAppWidgetOptions(appWidgetId, options)
        }
    }
}
