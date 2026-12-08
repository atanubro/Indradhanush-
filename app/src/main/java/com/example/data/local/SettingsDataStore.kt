package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentPalette
import com.example.domain.model.BuiltInWallpaper
import com.example.domain.model.DrawerSortOrder
import com.example.domain.model.FolderSortRule
import com.example.domain.model.FolderStyle
import com.example.domain.model.GestureAction
import com.example.domain.model.IconShape
import com.example.domain.model.LauncherSettings
import com.example.domain.model.PageTransition
import com.example.domain.model.SearchBarPosition
import com.example.domain.model.SearchBarStyle
import com.example.domain.model.SearchProvider
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperSourceType
import com.example.domain.search.RecentSearchEntry
import com.example.domain.search.RecentSearchManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.launcherSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "novasphere_launcher_settings"
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val HOME_PAGE_COUNT = intPreferencesKey("home_page_count")
        val DEFAULT_HOME_PAGE = intPreferencesKey("default_home_page")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val HOME_HORIZONTAL_MARGIN_DP = intPreferencesKey("home_horizontal_margin_dp")
        val SHOW_CLOCK_HEADER = booleanPreferencesKey("show_clock_header")
        val SHOW_AT_A_GLANCE_WIDGETS = booleanPreferencesKey("show_at_a_glance_widgets")
        val WEATHER_USE_FAHRENHEIT = booleanPreferencesKey("weather_use_fahrenheit")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val SHOW_PAGE_INDICATORS = booleanPreferencesKey("show_page_indicators")
        val PAGE_TRANSITION = stringPreferencesKey("page_transition")
        val GLASSMORPHISM_ENABLED = booleanPreferencesKey("glassmorphism_enabled")
        val GRID_ASSISTANT_ENABLED = booleanPreferencesKey("grid_assistant_enabled")

        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val DOCK_ICON_COUNT = intPreferencesKey("dock_icon_count")
        val DOCK_ICON_SIZE_DP = intPreferencesKey("dock_icon_size_dp")
        val DOCK_BACKGROUND_ALPHA = floatPreferencesKey("dock_background_alpha")
        val DOCK_CORNER_RADIUS_DP = intPreferencesKey("dock_corner_radius_dp")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ACTIVE_ICON_PACK = stringPreferencesKey("active_icon_pack")
        val HOME_ICON_SIZE_DP = intPreferencesKey("home_icon_size_dp")
        val SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
        val ICON_LABEL_SIZE_SP = intPreferencesKey("icon_label_size_sp")

        val WIDGET_CORNER_RADIUS_DP = intPreferencesKey("widget_corner_radius_dp")
        val WIDGET_PADDING_DP = intPreferencesKey("widget_padding_dp")

        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val DRAWER_SORT_ORDER = stringPreferencesKey("drawer_sort_order")
        val SMART_DRAWER_CATEGORIES = booleanPreferencesKey("smart_drawer_categories")
        val SHOW_FREQUENT_APPS = booleanPreferencesKey("show_frequent_apps")
        val SHOW_RECENT_APPS = booleanPreferencesKey("show_recent_apps")
        val SHOW_TRENDING_SEARCHES = booleanPreferencesKey("show_trending_searches")
        val SHOW_ALPHABET_RAIL = booleanPreferencesKey("show_alphabet_rail")
        val SHOW_DRAWER_LABELS = booleanPreferencesKey("show_drawer_labels")

        val PRIVACY_PIN_HASH = stringPreferencesKey("privacy_pin_hash")
        val PRIVACY_BIOMETRIC_ENABLED = booleanPreferencesKey("privacy_biometric_enabled")

        val FOLDER_STYLE = stringPreferencesKey("folder_style")
        val FOLDER_SORT_RULE = stringPreferencesKey("folder_sort_rule")
        val FOLDER_BACKGROUND_ALPHA = floatPreferencesKey("folder_background_alpha")
        val DYNAMIC_FOLDER_TINT = booleanPreferencesKey("dynamic_folder_tint")
        val CLOSE_FOLDER_ON_LAUNCH = booleanPreferencesKey("close_folder_on_launch")

        val SEARCH_BAR_POSITION = stringPreferencesKey("search_bar_position")
        val SEARCH_BAR_STYLE = stringPreferencesKey("search_bar_style")
        val SEARCH_PROVIDER = stringPreferencesKey("search_provider")
        val SEARCH_CONTACTS_ENABLED = booleanPreferencesKey("search_contacts_enabled")
        val SEARCH_SETTINGS_ENABLED = booleanPreferencesKey("search_settings_enabled")

        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val PINCH_ACTION = stringPreferencesKey("pinch_action")

        val WALLPAPER_SOURCE_TYPE = stringPreferencesKey("wallpaper_source_type")
        val BUILT_IN_WALLPAPER_ID = stringPreferencesKey("built_in_wallpaper_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val WALLPAPER_BLUR_RADIUS_DP = intPreferencesKey("wallpaper_blur_radius_dp")
        val WALLPAPER_PARALLAX_ENABLED = booleanPreferencesKey("wallpaper_parallax_enabled")
        val AUTO_WALLPAPER_BRIGHTNESS_FILTER = booleanPreferencesKey("auto_wallpaper_brightness_filter")

        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")

        val RECENT_DRAWER_SEARCHES = stringPreferencesKey("recent_drawer_searches")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherSettingsDataStore.data.map { prefs ->
        LauncherSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            homePageCount = (prefs[Keys.HOME_PAGE_COUNT] ?: 2).coerceIn(1, 7),
            defaultHomePage = prefs[Keys.DEFAULT_HOME_PAGE] ?: 0,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
            gridRows = (prefs[Keys.GRID_ROWS] ?: 5).coerceIn(4, 7),
            homeHorizontalMarginDp = (prefs[Keys.HOME_HORIZONTAL_MARGIN_DP] ?: 14).coerceIn(4, 28),
            showClockHeader = prefs[Keys.SHOW_CLOCK_HEADER] ?: true,
            showAtAGlanceWidgets = prefs[Keys.SHOW_AT_A_GLANCE_WIDGETS] ?: true,
            weatherUseFahrenheit = prefs[Keys.WEATHER_USE_FAHRENHEIT] ?: false,
            use24HourClock = prefs[Keys.USE_24_HOUR_CLOCK] ?: false,
            showPageIndicators = prefs[Keys.SHOW_PAGE_INDICATORS] ?: true,
            pageTransition = safeEnum(prefs[Keys.PAGE_TRANSITION], PageTransition.SLIDE),
            glassmorphismEnabled = prefs[Keys.GLASSMORPHISM_ENABLED] ?: true,
            gridAssistantEnabled = prefs[Keys.GRID_ASSISTANT_ENABLED] ?: true,

            showDock = prefs[Keys.SHOW_DOCK] ?: true,
            dockIconCount = (prefs[Keys.DOCK_ICON_COUNT] ?: 4).coerceIn(3, 6),
            dockIconSizeDp = (prefs[Keys.DOCK_ICON_SIZE_DP] ?: 52).coerceIn(40, 64),
            dockBackgroundAlpha = (prefs[Keys.DOCK_BACKGROUND_ALPHA] ?: 0.52f).coerceIn(0f, 1f),
            dockCornerRadiusDp = (prefs[Keys.DOCK_CORNER_RADIUS_DP] ?: 28).coerceIn(8, 40),

            themeMode = safeEnum(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            accentPalette = safeEnum(prefs[Keys.ACCENT_PALETTE], AccentPalette.INDIGO),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            iconShape = safeEnum(prefs[Keys.ICON_SHAPE], IconShape.SYSTEM_DEFAULT),
            activeIconPackPackage = prefs[Keys.ACTIVE_ICON_PACK] ?: "",
            homeIconSizeDp = (prefs[Keys.HOME_ICON_SIZE_DP] ?: 54).coerceIn(40, 68),
            showHomeLabels = prefs[Keys.SHOW_HOME_LABELS] ?: true,
            iconLabelSizeSp = (prefs[Keys.ICON_LABEL_SIZE_SP] ?: 11).coerceIn(9, 15),

            widgetCornerRadiusDp = (prefs[Keys.WIDGET_CORNER_RADIUS_DP] ?: 22).coerceIn(0, 32),
            widgetPaddingDp = (prefs[Keys.WIDGET_PADDING_DP] ?: 6).coerceIn(0, 14),

            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(3, 6),
            drawerSortOrder = safeEnum(prefs[Keys.DRAWER_SORT_ORDER], DrawerSortOrder.ALPHABETICAL_ASC),
            smartDrawerCategoriesEnabled = prefs[Keys.SMART_DRAWER_CATEGORIES] ?: true,
            showFrequentAppsInDrawer = prefs[Keys.SHOW_FREQUENT_APPS] ?: true,
            showRecentAppsInDrawer = prefs[Keys.SHOW_RECENT_APPS] ?: true,
            showTrendingSearchesInDrawer = prefs[Keys.SHOW_TRENDING_SEARCHES] ?: true,
            showAlphabetRail = prefs[Keys.SHOW_ALPHABET_RAIL] ?: true,
            showDrawerLabels = prefs[Keys.SHOW_DRAWER_LABELS] ?: true,

            privacyPinHash = prefs[Keys.PRIVACY_PIN_HASH] ?: "",
            privacyBiometricEnabled = prefs[Keys.PRIVACY_BIOMETRIC_ENABLED] ?: true,

            folderStyle = safeEnum(prefs[Keys.FOLDER_STYLE], FolderStyle.FROSTED_GLASS),
            folderSortRule = safeEnum(prefs[Keys.FOLDER_SORT_RULE], FolderSortRule.USAGE_FREQUENCY),
            folderBackgroundAlpha = (prefs[Keys.FOLDER_BACKGROUND_ALPHA] ?: 0.72f).coerceIn(0.15f, 1f),
            dynamicFolderTintEnabled = prefs[Keys.DYNAMIC_FOLDER_TINT] ?: true,
            closeFolderOnAppLaunch = prefs[Keys.CLOSE_FOLDER_ON_LAUNCH] ?: true,

            searchBarPosition = safeEnum(prefs[Keys.SEARCH_BAR_POSITION], SearchBarPosition.BOTTOM),
            searchBarStyle = safeEnum(prefs[Keys.SEARCH_BAR_STYLE], SearchBarStyle.PILL_FROSTED),
            searchProvider = safeEnum(prefs[Keys.SEARCH_PROVIDER], SearchProvider.GOOGLE),
            searchContactsEnabled = prefs[Keys.SEARCH_CONTACTS_ENABLED] ?: false,
            searchSettingsEnabled = prefs[Keys.SEARCH_SETTINGS_ENABLED] ?: true,

            swipeUpAction = safeEnum(prefs[Keys.SWIPE_UP_ACTION], GestureAction.OPEN_APP_DRAWER),
            swipeDownAction = safeEnum(prefs[Keys.SWIPE_DOWN_ACTION], GestureAction.EXPAND_NOTIFICATIONS),
            doubleTapAction = safeEnum(prefs[Keys.DOUBLE_TAP_ACTION], GestureAction.LOCK_SCREEN),
            pinchAction = safeEnum(prefs[Keys.PINCH_ACTION], GestureAction.OPEN_SETTINGS),

            wallpaperSourceType = safeEnum(prefs[Keys.WALLPAPER_SOURCE_TYPE], WallpaperSourceType.BUILT_IN),
            builtInWallpaperId = prefs[Keys.BUILT_IN_WALLPAPER_ID] ?: BuiltInWallpaper.OBSIDIAN.id,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: "",
            wallpaperDimAlpha = (prefs[Keys.WALLPAPER_DIM_ALPHA] ?: 0.14f).coerceIn(0f, 0.75f),
            wallpaperBlurRadiusDp = (prefs[Keys.WALLPAPER_BLUR_RADIUS_DP] ?: 0).coerceIn(0, 24),
            wallpaperParallaxEnabled = prefs[Keys.WALLPAPER_PARALLAX_ENABLED] ?: true,
            autoWallpaperBrightnessFilter = prefs[Keys.AUTO_WALLPAPER_BRIGHTNESS_FILTER] ?: true,

            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L
        )
    }

    suspend fun getSettingsOnce(): LauncherSettings = settingsFlow.first()

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val current = getSettingsOnce()
        save(transform(current))
    }

    suspend fun save(settings: LauncherSettings) {
        context.launcherSettingsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = settings.onboardingCompleted
            prefs[Keys.HOME_PAGE_COUNT] = settings.homePageCount.coerceIn(1, 7)
            prefs[Keys.DEFAULT_HOME_PAGE] = settings.defaultHomePage.coerceIn(0, (settings.homePageCount - 1).coerceAtLeast(0))
            prefs[Keys.GRID_COLUMNS] = settings.gridColumns.coerceIn(3, 6)
            prefs[Keys.GRID_ROWS] = settings.gridRows.coerceIn(4, 7)
            prefs[Keys.HOME_HORIZONTAL_MARGIN_DP] = settings.homeHorizontalMarginDp.coerceIn(4, 28)
            prefs[Keys.SHOW_CLOCK_HEADER] = settings.showClockHeader
            prefs[Keys.SHOW_AT_A_GLANCE_WIDGETS] = settings.showAtAGlanceWidgets
            prefs[Keys.WEATHER_USE_FAHRENHEIT] = settings.weatherUseFahrenheit
            prefs[Keys.USE_24_HOUR_CLOCK] = settings.use24HourClock
            prefs[Keys.SHOW_PAGE_INDICATORS] = settings.showPageIndicators
            prefs[Keys.PAGE_TRANSITION] = settings.pageTransition.name
            prefs[Keys.GLASSMORPHISM_ENABLED] = settings.glassmorphismEnabled
            prefs[Keys.GRID_ASSISTANT_ENABLED] = settings.gridAssistantEnabled

            prefs[Keys.SHOW_DOCK] = settings.showDock
            prefs[Keys.DOCK_ICON_COUNT] = settings.dockIconCount.coerceIn(3, 6)
            prefs[Keys.DOCK_ICON_SIZE_DP] = settings.dockIconSizeDp.coerceIn(40, 64)
            prefs[Keys.DOCK_BACKGROUND_ALPHA] = settings.dockBackgroundAlpha.coerceIn(0f, 1f)
            prefs[Keys.DOCK_CORNER_RADIUS_DP] = settings.dockCornerRadiusDp.coerceIn(8, 40)

            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.ACCENT_PALETTE] = settings.accentPalette.name
            prefs[Keys.USE_DYNAMIC_COLOR] = settings.useDynamicColor
            prefs[Keys.ICON_SHAPE] = settings.iconShape.name
            prefs[Keys.ACTIVE_ICON_PACK] = settings.activeIconPackPackage
            prefs[Keys.HOME_ICON_SIZE_DP] = settings.homeIconSizeDp.coerceIn(40, 68)
            prefs[Keys.SHOW_HOME_LABELS] = settings.showHomeLabels
            prefs[Keys.ICON_LABEL_SIZE_SP] = settings.iconLabelSizeSp.coerceIn(9, 15)

            prefs[Keys.WIDGET_CORNER_RADIUS_DP] = settings.widgetCornerRadiusDp.coerceIn(0, 32)
            prefs[Keys.WIDGET_PADDING_DP] = settings.widgetPaddingDp.coerceIn(0, 14)

            prefs[Keys.DRAWER_COLUMNS] = settings.drawerColumns.coerceIn(3, 6)
            prefs[Keys.DRAWER_SORT_ORDER] = settings.drawerSortOrder.name
            prefs[Keys.SMART_DRAWER_CATEGORIES] = settings.smartDrawerCategoriesEnabled
            prefs[Keys.SHOW_FREQUENT_APPS] = settings.showFrequentAppsInDrawer
            prefs[Keys.SHOW_RECENT_APPS] = settings.showRecentAppsInDrawer
            prefs[Keys.SHOW_TRENDING_SEARCHES] = settings.showTrendingSearchesInDrawer
            prefs[Keys.SHOW_ALPHABET_RAIL] = settings.showAlphabetRail
            prefs[Keys.SHOW_DRAWER_LABELS] = settings.showDrawerLabels

            prefs[Keys.PRIVACY_PIN_HASH] = settings.privacyPinHash
            prefs[Keys.PRIVACY_BIOMETRIC_ENABLED] = settings.privacyBiometricEnabled

            prefs[Keys.FOLDER_STYLE] = settings.folderStyle.name
            prefs[Keys.FOLDER_SORT_RULE] = settings.folderSortRule.name
            prefs[Keys.FOLDER_BACKGROUND_ALPHA] = settings.folderBackgroundAlpha.coerceIn(0.15f, 1f)
            prefs[Keys.DYNAMIC_FOLDER_TINT] = settings.dynamicFolderTintEnabled
            prefs[Keys.CLOSE_FOLDER_ON_LAUNCH] = settings.closeFolderOnAppLaunch

            prefs[Keys.SEARCH_BAR_POSITION] = settings.searchBarPosition.name
            prefs[Keys.SEARCH_BAR_STYLE] = settings.searchBarStyle.name
            prefs[Keys.SEARCH_PROVIDER] = settings.searchProvider.name
            prefs[Keys.SEARCH_CONTACTS_ENABLED] = settings.searchContactsEnabled
            prefs[Keys.SEARCH_SETTINGS_ENABLED] = settings.searchSettingsEnabled

            prefs[Keys.SWIPE_UP_ACTION] = settings.swipeUpAction.name
            prefs[Keys.SWIPE_DOWN_ACTION] = settings.swipeDownAction.name
            prefs[Keys.DOUBLE_TAP_ACTION] = settings.doubleTapAction.name
            prefs[Keys.PINCH_ACTION] = settings.pinchAction.name

            prefs[Keys.WALLPAPER_SOURCE_TYPE] = settings.wallpaperSourceType.name
            prefs[Keys.BUILT_IN_WALLPAPER_ID] = settings.builtInWallpaperId
            prefs[Keys.CUSTOM_WALLPAPER_PATH] = settings.customWallpaperPath
            prefs[Keys.WALLPAPER_DIM_ALPHA] = settings.wallpaperDimAlpha.coerceIn(0f, 0.75f)
            prefs[Keys.WALLPAPER_BLUR_RADIUS_DP] = settings.wallpaperBlurRadiusDp.coerceIn(0, 24)
            prefs[Keys.WALLPAPER_PARALLAX_ENABLED] = settings.wallpaperParallaxEnabled
            prefs[Keys.AUTO_WALLPAPER_BRIGHTNESS_FILTER] = settings.autoWallpaperBrightnessFilter

            prefs[Keys.AUTO_BACKUP_ENABLED] = settings.autoBackupEnabled
            prefs[Keys.LAST_BACKUP_TIMESTAMP] = settings.lastBackupTimestamp
        }
    }

    val recentDrawerSearchesFlow: Flow<List<RecentSearchEntry>> =
        context.launcherSettingsDataStore.data.map { prefs ->
            RecentSearchManager.deserialize(prefs[Keys.RECENT_DRAWER_SEARCHES])
        }

    suspend fun recordDrawerSearch(query: String) {
        context.launcherSettingsDataStore.edit { prefs ->
            val current = RecentSearchManager.deserialize(prefs[Keys.RECENT_DRAWER_SEARCHES])
            val updated = RecentSearchManager.recordSearch(current, query)
            prefs[Keys.RECENT_DRAWER_SEARCHES] = RecentSearchManager.serialize(updated)
        }
    }

    suspend fun removeDrawerSearch(query: String) {
        context.launcherSettingsDataStore.edit { prefs ->
            val current = RecentSearchManager.deserialize(prefs[Keys.RECENT_DRAWER_SEARCHES])
            val updated = RecentSearchManager.removeSearch(current, query)
            prefs[Keys.RECENT_DRAWER_SEARCHES] = RecentSearchManager.serialize(updated)
        }
    }

    suspend fun clearDrawerSearches() {
        context.launcherSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_DRAWER_SEARCHES)
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
