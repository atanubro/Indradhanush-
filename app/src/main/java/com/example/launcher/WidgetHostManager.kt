package com.example.launcher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.example.domain.model.WidgetCategory
import com.example.domain.model.WidgetProviderModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

/**
 * Custom AppWidgetHostView that forwards normal clicks, scrolling, and PendingIntents
 * to the hosted widget while cleanly surfacing long-press events to the launcher edit mode.
 */
class NovaAppWidgetHostView(context: Context) : AppWidgetHostView(context) {

    var onWidgetLongPress: (() -> Unit)? = null

    private var hasPerformedLongPress = false
    private var downX = 0f
    private var downY = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()

    private val longPressRunnable = Runnable {
        if (!hasPerformedLongPress) {
            hasPerformedLongPress = true
            onWidgetLongPress?.invoke()
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                hasPerformedLongPress = false
                downX = ev.x
                downY = ev.y
                postDelayed(longPressRunnable, longPressTimeout)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = kotlin.math.abs(ev.x - downX)
                val dy = kotlin.math.abs(ev.y - downY)
                if (dx > touchSlop || dy > touchSlop) {
                    removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (hasPerformedLongPress) {
                    hasPerformedLongPress = false
                    return true
                }
            }
        }
        return false
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        removeCallbacks(longPressRunnable)
        hasPerformedLongPress = false
    }
}

class NovaAppWidgetHost(
    context: Context,
    hostId: Int
) : AppWidgetHost(context, hostId) {
    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return NovaAppWidgetHostView(context)
    }
}

@Singleton
class WidgetHostManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val APPWIDGET_HOST_ID = 0x4E5350 // "NSP"
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: NovaAppWidgetHost = NovaAppWidgetHost(context, APPWIDGET_HOST_ID)

    private val hostViewCache = ConcurrentHashMap<Int, NovaAppWidgetHostView>()
    private var isListening = false

    fun startListening() {
        if (isListening) return
        runCatching {
            appWidgetHost.startListening()
            isListening = true
        }
    }

    fun stopListening() {
        if (!isListening) return
        runCatching {
            appWidgetHost.stopListening()
            isListening = false
        }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        hostViewCache.remove(appWidgetId)
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun bindWidgetIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun getOrCreateHostView(
        activityContext: Context,
        appWidgetId: Int
    ): NovaAppWidgetHostView? {
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        val cached = hostViewCache[appWidgetId]
        if (cached != null && cached.appWidgetInfo?.provider == info.provider) {
            return cached
        }
        return runCatching {
            val view = appWidgetHost.createView(activityContext, appWidgetId, info) as NovaAppWidgetHostView
            view.setAppWidget(appWidgetId, info)
            hostViewCache[appWidgetId] = view
            view
        }.getOrNull()
    }

    fun invalidateHostView(appWidgetId: Int) {
        hostViewCache.remove(appWidgetId)
    }

    fun updateWidgetSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        val safeW = widthDp.coerceAtLeast(48)
        val safeH = heightDp.coerceAtLeast(48)
        runCatching {
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, safeW)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, safeW)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, safeH)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, safeH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(options, listOf(SizeF(safeW.toFloat(), safeH.toFloat())))
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(options, safeW, safeH, safeW, safeH)
            }
        }
    }

    fun supportsReconfigure(info: AppWidgetProviderInfo?): Boolean {
        if (info?.configure == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
        } else {
            true
        }
    }

    fun requiresInitialConfiguration(info: AppWidgetProviderInfo?): Boolean {
        if (info?.configure == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val optional = (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
            !optional
        } else {
            true
        }
    }

    fun getInstalledWidgetProviders(gridColumns: Int, gridRows: Int): List<WidgetProviderModel> {
        val pm = context.packageManager
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
        return providers.mapNotNull { info ->
            runCatching {
                val pkg = info.provider.packageName
                val appLabel = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(pkg)

                val widgetLabel = info.loadLabel(pm).orEmpty().ifBlank { appLabel }
                val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    info.loadDescription(context)?.toString().orEmpty()
                } else {
                    ""
                }

                val (spanX, spanY) = calculateDefaultSpans(info, gridColumns, gridRows)
                WidgetProviderModel(
                    providerInfo = info,
                    appName = appLabel,
                    label = widgetLabel,
                    description = description,
                    defaultSpanX = spanX,
                    defaultSpanY = spanY,
                    category = categorizeWidget(pkg, "$appLabel $widgetLabel $description"),
                    packageName = pkg,
                    componentKey = info.provider.flattenToShortString()
                )
            }.getOrNull()
        }.sortedWith(compareBy<WidgetProviderModel> { it.appName.lowercase() }.thenBy { it.label.lowercase() })
    }

    fun getOrphanedWidgetIds(trackedWidgetIds: Set<Int>): List<Int> {
        val hostIds = runCatching { appWidgetHost.appWidgetIds.toList() }.getOrDefault(emptyList())
        return hostIds.filterNot { it in trackedWidgetIds }
    }

    fun pruneOrphanedWidgets(trackedWidgetIds: Set<Int>): Int {
        val orphans = getOrphanedWidgetIds(trackedWidgetIds)
        orphans.forEach { deleteWidgetId(it) }
        return orphans.size
    }

    private fun calculateDefaultSpans(
        info: AppWidgetProviderInfo,
        gridColumns: Int,
        gridRows: Int
    ): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (info.targetCellWidth > 0 && info.targetCellHeight > 0) {
                return Pair(
                    info.targetCellWidth.coerceIn(1, gridColumns),
                    info.targetCellHeight.coerceIn(1, gridRows)
                )
            }
        }
        val spanX = ceil((info.minWidth + 30.0) / 70.0).toInt().coerceIn(1, gridColumns)
        val spanY = ceil((info.minHeight + 30.0) / 70.0).toInt().coerceIn(1, gridRows)
        return Pair(spanX, spanY)
    }

    private fun categorizeWidget(pkg: String, text: String): WidgetCategory {
        val lower = "${pkg.lowercase()} ${text.lowercase()}"
        return when {
            lower.contains("clock") || lower.contains("deskclock") || lower.contains("calendar") || lower.contains("alarm") || lower.contains("timer") ->
                WidgetCategory.CLOCK_CALENDAR
            lower.contains("weather") || lower.contains("battery") || lower.contains("forecast") || lower.contains("power") ->
                WidgetCategory.WEATHER_INFO
            lower.contains("music") || lower.contains("spotify") || lower.contains("media") || lower.contains("note") || lower.contains("keep") || lower.contains("audio") || lower.contains("podcast") ->
                WidgetCategory.MEDIA_NOTES
            else -> WidgetCategory.TOOLS
        }
    }
}
