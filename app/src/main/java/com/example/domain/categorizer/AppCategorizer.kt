package com.example.domain.categorizer

import android.content.pm.ApplicationInfo
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.DrawerSortOrder

/**
 * Auto-categorization algorithm for Indradhanush App Drawer.
 *
 * Classifies installed user apps into Social, Games, Productivity, and Tools by
 * prioritizing each package's declared AndroidManifest `android:appCategory`
 * (`ApplicationInfo.category`, API 26+) and legacy `FLAG_IS_GAME` flag, with
 * deterministic package/label heuristics when a manifest leaves the category
 * as `CATEGORY_UNDEFINED`.
 */
object AppCategorizer {

    // Mirror Android ApplicationInfo category constants so pure JVM unit tests can run cleanly
    const val CATEGORY_UNDEFINED = ApplicationInfo.CATEGORY_UNDEFINED
    const val CATEGORY_GAME = ApplicationInfo.CATEGORY_GAME
    const val CATEGORY_AUDIO = ApplicationInfo.CATEGORY_AUDIO
    const val CATEGORY_VIDEO = ApplicationInfo.CATEGORY_VIDEO
    const val CATEGORY_IMAGE = ApplicationInfo.CATEGORY_IMAGE
    const val CATEGORY_SOCIAL = ApplicationInfo.CATEGORY_SOCIAL
    const val CATEGORY_NEWS = ApplicationInfo.CATEGORY_NEWS
    const val CATEGORY_MAPS = ApplicationInfo.CATEGORY_MAPS
    const val CATEGORY_PRODUCTIVITY = ApplicationInfo.CATEGORY_PRODUCTIVITY
    const val CATEGORY_ACCESSIBILITY = ApplicationInfo.CATEGORY_ACCESSIBILITY

    private val socialKeywords = listOf(
        "whatsapp", "telegram", "signal", "messenger", "instagram", "facebook",
        "twitter", "reddit", "tiktok", "snapchat", "discord", "threads", "bluesky",
        "wechat", "viber", "line", "chat", "social", "dating", "tinder", "bumble",
        "messaging", "sms", "mms", "dialer", "phone", "contacts", "pinterest"
    )

    private val gameKeywords = listOf(
        "game", "playgames", "chess", "puzzle", "arcade", "roblox", "minecraft",
        "pubg", "clash", "solitaire", "sudoku", "trivia", "racing", "shooter",
        "supercell", "zynga", "gameloft", "ea.", "ubisoft", "niantic", "unity3d"
    )

    private val productivityKeywords = listOf(
        "calendar", "docs", "sheets", "slides", "drive", "notes", "keep", "notion",
        "office", "word", "excel", "powerpoint", "pdf", "todo", "tasks", "mail",
        "gmail", "outlook", "protonmail", "slack", "teams", "zoom", "meet", "webex",
        "linkedin", "trello", "asana", "jira", "github", "gitlab", "browser",
        "chrome", "firefox", "opera", "brave", "edge", "onedrive", "dropbox",
        "evernote", "obsidian", "scanner", "translate", "calculator", "finance", "bank"
    )

    /**
     * Categorizes an installed Android application using its [ApplicationInfo] manifest metadata.
     */
    fun categorize(appInfo: ApplicationInfo?, packageName: String, label: String): AppCategory {
        val manifestCategory = appInfo?.category ?: CATEGORY_UNDEFINED
        @Suppress("DEPRECATION")
        val isLegacyGame = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        return categorizeFromManifest(
            manifestCategory = manifestCategory,
            isLegacyGameFlag = isLegacyGame,
            packageName = packageName,
            label = label
        )
    }

    /**
     * Pure, framework-independent categorization routine for unit testing and direct mapping.
     */
    fun categorizeFromManifest(
        manifestCategory: Int,
        isLegacyGameFlag: Boolean = false,
        packageName: String = "",
        label: String = ""
    ): AppCategory {
        if (isLegacyGameFlag) return AppCategory.GAMES

        return when (manifestCategory) {
            CATEGORY_GAME -> AppCategory.GAMES
            CATEGORY_SOCIAL, CATEGORY_NEWS -> AppCategory.SOCIAL
            CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
            CATEGORY_MAPS, CATEGORY_ACCESSIBILITY -> AppCategory.TOOLS
            CATEGORY_AUDIO, CATEGORY_VIDEO, CATEGORY_IMAGE -> {
                // Media apps that are primarily social platforms (e.g. TikTok/Instagram) belong in Social;
                // utility media tools (camera, gallery, recorder, players) belong in Tools.
                val text = "${packageName.lowercase()} ${label.lowercase()}"
                if (socialKeywords.any { text.contains(it) }) AppCategory.SOCIAL else AppCategory.TOOLS
            }
            else -> inferFromPackageAndLabel(packageName, label)
        }
    }

    private fun inferFromPackageAndLabel(packageName: String, label: String): AppCategory {
        val text = "${packageName.lowercase()} ${label.lowercase()}"
        return when {
            gameKeywords.any { text.contains(it) } -> AppCategory.GAMES
            socialKeywords.any { text.contains(it) } -> AppCategory.SOCIAL
            productivityKeywords.any { text.contains(it) } -> AppCategory.PRODUCTIVITY
            else -> AppCategory.TOOLS
        }
    }

    /**
     * Groups and sorts apps into the canonical 4 App Drawer categories:
     * Social, Games, Productivity, and Tools (omitting empty categories).
     */
    fun groupAndSortByCategory(
        apps: List<AppInfo>,
        sortOrder: DrawerSortOrder
    ): LinkedHashMap<AppCategory, List<AppInfo>> {
        val result = LinkedHashMap<AppCategory, List<AppInfo>>()
        for (category in AppCategory.entries) {
            val matching = apps.filter { it.categoryHint == category }
            if (matching.isNotEmpty()) {
                result[category] = sortApps(matching, sortOrder)
            }
        }
        return result
    }

    fun sortApps(apps: List<AppInfo>, sortOrder: DrawerSortOrder): List<AppInfo> = when (sortOrder) {
        DrawerSortOrder.ALPHABETICAL_ASC -> apps.sortedBy { it.label.lowercase() }
        DrawerSortOrder.ALPHABETICAL_DESC -> apps.sortedByDescending { it.label.lowercase() }
        DrawerSortOrder.MOST_USED -> apps.sortedWith(
            compareByDescending<AppInfo> { it.launchCount }
                .thenByDescending { it.lastLaunchedAt }
                .thenBy { it.label.lowercase() }
        )
        DrawerSortOrder.RECENTLY_INSTALLED -> apps.sortedWith(
            compareByDescending<AppInfo> { it.installTimeMillis }.thenBy { it.label.lowercase() }
        )
    }

    /**
     * Dynamically sorts user applications for the App Drawer's "Most Used" section
     * based on launch frequency (`launchCount`), recency (`lastLaunchedAt`), and label.
     */
    fun mostUsedApps(apps: List<AppInfo>, limit: Int = 5): List<AppInfo> {
        if (apps.isEmpty() || limit <= 0) return emptyList()
        return apps.sortedWith(
            compareByDescending<AppInfo> { it.launchCount }
                .thenByDescending { it.lastLaunchedAt }
                .thenBy { it.label.lowercase() }
        ).take(limit)
    }
}
