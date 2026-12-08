package com.example.domain.search

import com.example.data.local.SearchQueryHistoryEntity
import com.example.domain.model.AppInfo
import kotlin.math.max

/**
 * Ranked app suggestion surfaced in the App Drawer's "Trending Searches" bar.
 */
data class TrendingAppSuggestion(
    val app: AppInfo,
    val matchedQuery: String?,
    val searchHits: Int,
    val launchCount: Int,
    val score: Double,
    val reasonBadge: String
)

data class TrendingQueryChip(
    val displayQuery: String,
    val normalizedQuery: String,
    val searchCount: Int,
    val matchedComponentKey: String?,
    val score: Double
)

/**
 * Pure ranking engine that blends Room-persisted search query history with
 * app launch frequency and recency to suggest trending / popular apps when
 * the App Drawer search bar is active.
 */
object TrendingSearchEngine {

    private const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun computeTrendingApps(
        searchHistory: List<SearchQueryHistoryEntity>,
        installedApps: List<AppInfo>,
        activeQuery: String = "",
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 6
    ): List<TrendingAppSuggestion> {
        val visibleApps = installedApps.filter { !it.isHidden }
        if (visibleApps.isEmpty() || limit <= 0) return emptyList()

        val queryFilter = activeQuery.trim().lowercase()
        val candidateApps = if (queryFilter.isEmpty()) {
            visibleApps
        } else {
            visibleApps.filter { app ->
                app.label.lowercase().contains(queryFilter) ||
                    app.packageName.lowercase().contains(queryFilter) ||
                    app.categoryHint.label.lowercase().contains(queryFilter)
            }
        }
        if (candidateApps.isEmpty()) return emptyList()

        val ranked = candidateApps.map { app ->
            val labelLower = app.label.lowercase()
            val pkgLower = app.packageName.lowercase()

            var accumulatedSearchScore = 0.0
            var totalSearchHits = 0
            var bestQuery: String? = null
            var bestQueryWeight = -1.0

            for (entry in searchHistory) {
                val q = entry.normalizedQuery.trim().lowercase()
                if (q.isEmpty()) continue

                val matchStrength = when {
                    entry.matchedComponentKey != null && entry.matchedComponentKey == app.componentKey -> 3.0
                    labelLower == q -> 2.8
                    labelLower.startsWith(q) -> 2.0
                    labelLower.contains(q) || pkgLower.contains(q) -> 1.2
                    else -> 0.0
                }
                if (matchStrength > 0.0) {
                    val recencyMultiplier = recencyDecay(entry.lastSearchedAt, nowMillis)
                    val weighted = matchStrength * (entry.searchCount.coerceAtLeast(1) * 4.5) * recencyMultiplier
                    accumulatedSearchScore += weighted
                    totalSearchHits += entry.searchCount.coerceAtLeast(1)
                    if (weighted > bestQueryWeight) {
                        bestQueryWeight = weighted
                        bestQuery = entry.displayQuery
                    }
                }
            }

            val launchRecency = if (app.lastLaunchedAt > 0L) {
                recencyDecay(app.lastLaunchedAt, nowMillis)
            } else {
                0.65
            }
            val usageScore = app.launchCount.coerceAtLeast(0) * 2.2 * launchRecency

            // Prefix boost when the user is actively typing in the drawer search bar
            val prefixBoost = when {
                queryFilter.isEmpty() -> 0.0
                labelLower == queryFilter -> 12.0
                labelLower.startsWith(queryFilter) -> 6.0
                else -> 1.5
            }

            val totalScore = accumulatedSearchScore + usageScore + prefixBoost
            val reasonBadge = when {
                totalSearchHits >= 2 -> "$totalSearchHits searches"
                totalSearchHits == 1 -> "Searched"
                app.launchCount >= 2 -> "${app.launchCount}× used"
                app.launchCount == 1 -> "Recent"
                else -> "Popular"
            }

            TrendingAppSuggestion(
                app = app,
                matchedQuery = bestQuery,
                searchHits = totalSearchHits,
                launchCount = app.launchCount,
                score = totalScore,
                reasonBadge = reasonBadge
            )
        }

        return ranked
            .sortedWith(
                compareByDescending<TrendingAppSuggestion> { it.score }
                    .thenByDescending { it.searchHits }
                    .thenByDescending { it.launchCount }
                    .thenBy { it.app.label.lowercase() }
            )
            .take(limit)
    }

    /**
     * Ranks the top Room-stored search queries by frequency × recency decay for
     * one-tap trending query chips inside the App Drawer search bar.
     */
    fun extractTopTrendingQueries(
        searchHistory: List<SearchQueryHistoryEntity>,
        activeQuery: String = "",
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 5
    ): List<TrendingQueryChip> {
        if (searchHistory.isEmpty() || limit <= 0) return emptyList()
        val filter = activeQuery.trim().lowercase()

        return searchHistory
            .asSequence()
            .filter { entry ->
                val q = entry.normalizedQuery.trim().lowercase()
                q.length >= 2 && (filter.isEmpty() || q.contains(filter))
            }
            .map { entry ->
                val decay = recencyDecay(entry.lastSearchedAt, nowMillis)
                val prefixBoost = if (filter.isNotEmpty() && entry.normalizedQuery.startsWith(filter)) 2.5 else 0.0
                val score = entry.searchCount.coerceAtLeast(1) * 3.0 * decay + prefixBoost
                TrendingQueryChip(
                    displayQuery = entry.displayQuery,
                    normalizedQuery = entry.normalizedQuery,
                    searchCount = entry.searchCount.coerceAtLeast(1),
                    matchedComponentKey = entry.matchedComponentKey,
                    score = score
                )
            }
            .sortedWith(
                compareByDescending<TrendingQueryChip> { it.score }
                    .thenByDescending { it.searchCount }
                    .thenBy { it.displayQuery.lowercase() }
            )
            .take(limit)
            .toList()
    }

    private fun recencyDecay(timestampMillis: Long, nowMillis: Long): Double {
        if (timestampMillis <= 0L) return 0.75
        val ageMillis = max(0L, nowMillis - timestampMillis)
        val ageDays = ageMillis.toDouble() / ONE_DAY_MILLIS.toDouble()
        return when {
            ageDays <= 1.0 -> 1.35
            ageDays <= 7.0 -> 1.15
            ageDays <= 30.0 -> 0.95
            else -> 0.75
        }
    }
}
