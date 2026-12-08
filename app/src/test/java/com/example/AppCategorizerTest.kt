package com.example

import com.example.domain.categorizer.AppCategorizer
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.DrawerSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategorizerTest {

    @Test
    fun `manifest categories map directly to Social, Games, Productivity, and Tools`() {
        assertEquals(
            AppCategory.SOCIAL,
            AppCategorizer.categorizeFromManifest(AppCategorizer.CATEGORY_SOCIAL)
        )
        assertEquals(
            AppCategory.GAMES,
            AppCategorizer.categorizeFromManifest(AppCategorizer.CATEGORY_GAME)
        )
        assertEquals(
            AppCategory.PRODUCTIVITY,
            AppCategorizer.categorizeFromManifest(AppCategorizer.CATEGORY_PRODUCTIVITY)
        )
        assertEquals(
            AppCategory.TOOLS,
            AppCategorizer.categorizeFromManifest(AppCategorizer.CATEGORY_MAPS)
        )
        assertEquals(
            AppCategory.TOOLS,
            AppCategorizer.categorizeFromManifest(AppCategorizer.CATEGORY_ACCESSIBILITY)
        )
    }

    @Test
    fun `legacy FLAG_IS_GAME classifies as Games even if manifest category is undefined`() {
        assertEquals(
            AppCategory.GAMES,
            AppCategorizer.categorizeFromManifest(
                manifestCategory = AppCategorizer.CATEGORY_UNDEFINED,
                isLegacyGameFlag = true,
                packageName = "com.example.retro",
                label = "Retro Runner"
            )
        )
    }

    @Test
    fun `undefined manifest category falls back accurately to package and label heuristics`() {
        assertEquals(
            AppCategory.SOCIAL,
            AppCategorizer.categorizeFromManifest(
                manifestCategory = AppCategorizer.CATEGORY_UNDEFINED,
                packageName = "com.whatsapp",
                label = "WhatsApp"
            )
        )
        assertEquals(
            AppCategory.PRODUCTIVITY,
            AppCategorizer.categorizeFromManifest(
                manifestCategory = AppCategorizer.CATEGORY_UNDEFINED,
                packageName = "com.google.android.apps.docs",
                label = "Google Drive"
            )
        )
        assertEquals(
            AppCategory.TOOLS,
            AppCategorizer.categorizeFromManifest(
                manifestCategory = AppCategorizer.CATEGORY_UNDEFINED,
                packageName = "com.android.settings",
                label = "Settings"
            )
        )
    }

    @Test
    fun `groupAndSortByCategory orders categories canonically and sorts apps within each`() {
        val apps = listOf(
            AppInfo("com.tool.z", "A", "Zip Utility", categoryHint = AppCategory.TOOLS),
            AppInfo("com.social.b", "A", "Bluesky", categoryHint = AppCategory.SOCIAL),
            AppInfo("com.social.a", "A", "AlphaChat", categoryHint = AppCategory.SOCIAL),
            AppInfo("com.game.c", "A", "Chess", categoryHint = AppCategory.GAMES),
            AppInfo("com.prod.n", "A", "Notes", categoryHint = AppCategory.PRODUCTIVITY)
        )

        val grouped = AppCategorizer.groupAndSortByCategory(apps, DrawerSortOrder.ALPHABETICAL_ASC)

        assertEquals(
            listOf(AppCategory.SOCIAL, AppCategory.GAMES, AppCategory.PRODUCTIVITY, AppCategory.TOOLS),
            grouped.keys.toList()
        )
        assertEquals(
            listOf("AlphaChat", "Bluesky"),
            grouped[AppCategory.SOCIAL]?.map { it.label }
        )
    }

    @Test
    fun `mostUsedApps dynamically sorts by launch frequency then recency`() {
        val apps = listOf(
            AppInfo("com.a", "A", "Notes", launchCount = 2, lastLaunchedAt = 100L),
            AppInfo("com.b", "A", "Browser", launchCount = 9, lastLaunchedAt = 500L),
            AppInfo("com.c", "A", "Chat", launchCount = 9, lastLaunchedAt = 900L),
            AppInfo("com.d", "A", "Clock", launchCount = 0, lastLaunchedAt = 0L),
            AppInfo("com.e", "A", "Camera", launchCount = 5, lastLaunchedAt = 700L)
        )

        val topThree = AppCategorizer.mostUsedApps(apps, limit = 3)

        assertEquals(
            listOf("Chat", "Browser", "Camera"),
            topThree.map { it.label }
        )
    }
}
