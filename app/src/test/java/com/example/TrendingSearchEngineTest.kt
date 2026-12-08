package com.example

import com.example.data.local.SearchQueryHistoryEntity
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.search.TrendingSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendingSearchEngineTest {

    private val now = 1_750_000_000_000L
    private val oneHourAgo = now - 60L * 60L * 1000L
    private val fortyDaysAgo = now - 40L * 24L * 60L * 60L * 1000L

    private val sampleApps = listOf(
        AppInfo("com.chrome", "com.chrome.Main", "Chrome", launchCount = 2, lastLaunchedAt = oneHourAgo, categoryHint = AppCategory.PRODUCTIVITY),
        AppInfo("com.spotify", "com.spotify.Main", "Spotify", launchCount = 8, lastLaunchedAt = oneHourAgo, categoryHint = AppCategory.TOOLS),
        AppInfo("com.whatsapp", "com.whatsapp.Main", "WhatsApp", launchCount = 1, lastLaunchedAt = oneHourAgo, categoryHint = AppCategory.SOCIAL),
        AppInfo("com.secret", "com.secret.Vault", "Secret Vault", isHidden = true, launchCount = 25, lastLaunchedAt = oneHourAgo, categoryHint = AppCategory.TOOLS)
    )

    @Test
    fun prioritizesAppsBackedByFrequentRoomSearchHistoryAndExcludesHiddenApps() {
        val history = listOf(
            SearchQueryHistoryEntity(
                normalizedQuery = "whatsapp",
                displayQuery = "WhatsApp",
                matchedComponentKey = "com.whatsapp/com.whatsapp.Main",
                searchCount = 5,
                lastSearchedAt = oneHourAgo
            ),
            SearchQueryHistoryEntity(
                normalizedQuery = "chrome",
                displayQuery = "Chrome",
                matchedComponentKey = "com.chrome/com.chrome.Main",
                searchCount = 2,
                lastSearchedAt = oneHourAgo
            )
        )

        val trending = TrendingSearchEngine.computeTrendingApps(
            searchHistory = history,
            installedApps = sampleApps,
            nowMillis = now,
            limit = 5
        )

        assertFalse("Hidden apps must never appear in trending searches", trending.any { it.app.isHidden })
        assertEquals("com.whatsapp", trending[0].app.packageName)
        assertEquals("5 searches", trending[0].reasonBadge)
        assertEquals(5, trending[0].searchHits)
        // Chrome (searched 2x + launched 2x) should rank ahead of unsearched apps or close to Spotify
        assertTrue(trending.any { it.app.packageName == "com.spotify" && it.reasonBadge == "8× used" })
    }

    @Test
    fun fallsBackToLaunchPopularityWhenRoomSearchHistoryIsEmpty() {
        val trending = TrendingSearchEngine.computeTrendingApps(
            searchHistory = emptyList(),
            installedApps = sampleApps,
            nowMillis = now,
            limit = 3
        )

        assertEquals(3, trending.size)
        assertEquals("com.spotify", trending[0].app.packageName)
        assertEquals("8× used", trending[0].reasonBadge)
        assertEquals("com.chrome", trending[1].app.packageName)
    }

    @Test
    fun activeQueryFiltersSuggestionsAndRecentSearchesOutrankStaleOnes() {
        val history = listOf(
            SearchQueryHistoryEntity(
                normalizedQuery = "chrome",
                displayQuery = "Chrome",
                matchedComponentKey = "com.chrome/com.chrome.Main",
                searchCount = 2,
                lastSearchedAt = fortyDaysAgo
            ),
            SearchQueryHistoryEntity(
                normalizedQuery = "whatsapp",
                displayQuery = "WhatsApp",
                matchedComponentKey = "com.whatsapp/com.whatsapp.Main",
                searchCount = 2,
                lastSearchedAt = oneHourAgo
            )
        )

        val allTrending = TrendingSearchEngine.computeTrendingApps(
            searchHistory = history,
            installedApps = sampleApps.map { it.copy(launchCount = 0) },
            nowMillis = now,
            limit = 3
        )
        assertEquals("com.whatsapp", allTrending[0].app.packageName)

        val filtered = TrendingSearchEngine.computeTrendingApps(
            searchHistory = history,
            installedApps = sampleApps,
            activeQuery = "chr",
            nowMillis = now,
            limit = 5
        )
        assertEquals(1, filtered.size)
        assertEquals("com.chrome", filtered[0].app.packageName)
    }

    @Test
    fun extractTopTrendingQueries_ranksByFrequencyAndRecencyAndFiltersByPrefix() {
        val history = listOf(
            SearchQueryHistoryEntity("chrome", "Chrome", "com.chrome/com.chrome.Main", searchCount = 4, lastSearchedAt = fortyDaysAgo),
            SearchQueryHistoryEntity("whatsapp", "WhatsApp", "com.whatsapp/com.whatsapp.Main", searchCount = 4, lastSearchedAt = oneHourAgo),
            SearchQueryHistoryEntity("spotify", "Spotify", "com.spotify/com.spotify.Main", searchCount = 1, lastSearchedAt = oneHourAgo)
        )

        val topAll = TrendingSearchEngine.extractTopTrendingQueries(
            searchHistory = history,
            nowMillis = now,
            limit = 5
        )
        assertEquals(3, topAll.size)
        assertEquals("WhatsApp", topAll[0].displayQuery)
        assertEquals("Chrome", topAll[1].displayQuery)

        val filtered = TrendingSearchEngine.extractTopTrendingQueries(
            searchHistory = history,
            activeQuery = "spo",
            nowMillis = now,
            limit = 5
        )
        assertEquals(1, filtered.size)
        assertEquals("Spotify", filtered[0].displayQuery)
    }
}
