package com.example.domain.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AccentPalette(val label: String) {
    COBALT("Cobalt Sphere"),
    EMERALD("Emerald Pulse"),
    AMBER("Amber Horizon"),
    CORAL("Coral Signal"),
    INDIGO("Indigo Orbit"),
    SLATE("Nordic Slate")
}

enum class IconShape(val label: String) {
    SYSTEM_DEFAULT("System Default"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded Square")
}

enum class SearchBarPosition(val label: String) {
    TOP("Top"),
    BOTTOM("Above Dock"),
    HIDDEN("Hidden")
}

enum class SearchBarStyle(val label: String) {
    PILL_FROSTED("Frosted Pill"),
    ROUNDED_OUTLINE("Minimal Outline"),
    SOLID_CARD("Tinted Surface")
}

enum class SearchProvider(val label: String, val searchUrlTemplate: String) {
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    BING("Bing", "https://www.bing.com/search?q=%s"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s"),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=%s")
}

enum class PageTransition(val label: String) {
    SLIDE("Smooth Slide"),
    DEPTH("Depth Scale"),
    FADE("Crossfade"),
    ZOOM("Zoom Out"),
    CUBE("Soft Tilt")
}

enum class FolderStyle(val label: String) {
    FROSTED_GLASS("Frosted Glass"),
    CIRCLE_BADGE("Circular"),
    MINIMAL_OUTLINE("Minimal Outline"),
    TINTED_SOLID("Accent Tinted")
}

enum class FolderSortRule(val label: String, val subtitle: String) {
    USAGE_FREQUENCY("Most Used", "Automatically brings frequently launched apps to the front"),
    INSTALL_DATE("Install Date", "Automatically orders newest installed apps first"),
    ALPHABETICAL("A to Z", "Keeps folder apps sorted alphabetically by name"),
    MANUAL("Manual", "Preserves the exact order apps were added to the folder")
}

enum class DrawerSortOrder(val label: String) {
    ALPHABETICAL_ASC("A to Z"),
    ALPHABETICAL_DESC("Z to A"),
    MOST_USED("Most Used"),
    RECENTLY_INSTALLED("Recently Installed")
}

enum class GestureAction(val label: String) {
    NONE("Disabled"),
    OPEN_APP_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open Universal Search"),
    EXPAND_NOTIFICATIONS("Expand Notifications"),
    LOCK_SCREEN("Lock Screen"),
    OPEN_CUSTOMIZATION("Home Customization"),
    OPEN_SETTINGS("Launcher Settings")
}

enum class WallpaperSourceType(val label: String) {
    BUILT_IN("Built-in Collection"),
    CUSTOM_IMAGE("Custom Photo"),
    SYSTEM_LIVE("System / Live Wallpaper")
}

enum class BuiltInWallpaper(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDark: Boolean
) {
    OBSIDIAN("obsidian", "Obsidian Silk", "Deep charcoal glass ribbons", true),
    HORIZON("horizon", "Alpine Twilight", "Indigo to coral dusk ridge", true),
    SANDSTONE("sandstone", "Warm Sandstone", "Soft morning desert dunes", false),
    NORDIC_SLATE("nordic_slate", "Nordic Slate", "Architectural atmospheric mesh", true),
    EMERALD_MIST("emerald_mist", "Emerald Mist", "Serene pine and cyan aura", true)
}

data class LauncherSettings(
    // Onboarding
    val onboardingCompleted: Boolean = false,

    // Home Screen
    val homePageCount: Int = 2,
    val defaultHomePage: Int = 0,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val homeHorizontalMarginDp: Int = 14,
    val showClockHeader: Boolean = true,
    val showAtAGlanceWidgets: Boolean = true,
    val weatherUseFahrenheit: Boolean = false,
    val use24HourClock: Boolean = false,
    val showPageIndicators: Boolean = true,
    val pageTransition: PageTransition = PageTransition.SLIDE,
    val glassmorphismEnabled: Boolean = true,
    val gridAssistantEnabled: Boolean = true,

    // Dock
    val showDock: Boolean = true,
    val dockIconCount: Int = 4,
    val dockIconSizeDp: Int = 52,
    val dockBackgroundAlpha: Float = 0.52f,
    val dockCornerRadiusDp: Int = 28,

    // Icons & Themes
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.INDIGO,
    val useDynamicColor: Boolean = true,
    val iconShape: IconShape = IconShape.SYSTEM_DEFAULT,
    val activeIconPackPackage: String = "",
    val homeIconSizeDp: Int = 54,
    val showHomeLabels: Boolean = true,
    val iconLabelSizeSp: Int = 11,

    // Widgets
    val widgetCornerRadiusDp: Int = 22,
    val widgetPaddingDp: Int = 6,

    // App Drawer
    val drawerColumns: Int = 4,
    val drawerSortOrder: DrawerSortOrder = DrawerSortOrder.ALPHABETICAL_ASC,
    val smartDrawerCategoriesEnabled: Boolean = true,
    val showFrequentAppsInDrawer: Boolean = true,
    val showRecentAppsInDrawer: Boolean = true,
    val showTrendingSearchesInDrawer: Boolean = true,
    val showAlphabetRail: Boolean = true,
    val showDrawerLabels: Boolean = true,

    // Privacy Shield (App Lock)
    val privacyPinHash: String = "",
    val privacyBiometricEnabled: Boolean = true,

    // Folders
    val folderStyle: FolderStyle = FolderStyle.FROSTED_GLASS,
    val folderSortRule: FolderSortRule = FolderSortRule.USAGE_FREQUENCY,
    val folderBackgroundAlpha: Float = 0.72f,
    val dynamicFolderTintEnabled: Boolean = true,
    val closeFolderOnAppLaunch: Boolean = true,

    // Search
    val searchBarPosition: SearchBarPosition = SearchBarPosition.BOTTOM,
    val searchBarStyle: SearchBarStyle = SearchBarStyle.PILL_FROSTED,
    val searchProvider: SearchProvider = SearchProvider.GOOGLE,
    val searchContactsEnabled: Boolean = false,
    val searchSettingsEnabled: Boolean = true,

    // Gestures
    val swipeUpAction: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
    val pinchAction: GestureAction = GestureAction.OPEN_SETTINGS,

    // Wallpaper
    val wallpaperSourceType: WallpaperSourceType = WallpaperSourceType.BUILT_IN,
    val builtInWallpaperId: String = BuiltInWallpaper.OBSIDIAN.id,
    val customWallpaperPath: String = "",
    val wallpaperDimAlpha: Float = 0.14f,
    val wallpaperBlurRadiusDp: Int = 0,
    val wallpaperParallaxEnabled: Boolean = true,
    val autoWallpaperBrightnessFilter: Boolean = true,

    // Backup
    val autoBackupEnabled: Boolean = true,
    val lastBackupTimestamp: Long = 0L
) {
    val hasPrivacyPin: Boolean get() = privacyPinHash.isNotBlank()
    val activeBuiltInWallpaper: BuiltInWallpaper
        get() = BuiltInWallpaper.entries.firstOrNull { it.id == builtInWallpaperId }
            ?: BuiltInWallpaper.OBSIDIAN
}
