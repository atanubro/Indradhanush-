package com.example.domain.model

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val installTimeMillis: Long = 0L,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val categoryHint: AppCategory = AppCategory.TOOLS
) {
    val componentKey: String get() = "$packageName/$activityName"
    val componentName: ComponentName get() = ComponentName(packageName, activityName)
    val initialLetter: Char
        get() = label.trim().firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
}

enum class AppCategory(val label: String) {
    SOCIAL("Social"),
    GAMES("Games"),
    PRODUCTIVITY("Productivity"),
    TOOLS("Tools")
}

enum class HomeItemType {
    APP,
    FOLDER,
    WIDGET
}

data class HomeItemModel(
    val id: Long = 0L,
    val page: Int = 0,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val type: HomeItemType = HomeItemType.APP,
    val packageName: String? = null,
    val activityName: String? = null,
    val label: String = "",
    val folderId: Long? = null,
    val appWidgetId: Int? = null,
    val widgetProviderComponent: String? = null,
    val isInDock: Boolean = false,
    val dockOrder: Int = 0
) {
    val componentKey: String?
        get() = if (packageName != null && activityName != null) "$packageName/$activityName" else null
}

data class FolderModel(
    val id: Long,
    val title: String,
    val apps: List<AppInfo>
)

data class WidgetProviderModel(
    val providerInfo: AppWidgetProviderInfo,
    val appName: String,
    val label: String,
    val description: String,
    val defaultSpanX: Int,
    val defaultSpanY: Int,
    val category: WidgetCategory,
    val packageName: String,
    val componentKey: String
)

enum class WidgetCategory(val label: String) {
    ALL("All"),
    CLOCK_CALENDAR("Clock & Calendar"),
    WEATHER_INFO("Weather & Battery"),
    MEDIA_NOTES("Media & Notes"),
    TOOLS("Apps & Tools")
}

data class ContactSearchResult(
    val id: String,
    val name: String,
    val phoneNumber: String
)

data class SettingShortcutItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val intentAction: String,
    val keywords: List<String>
)

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String
)
