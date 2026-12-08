package com.example.data.repository

import com.example.data.local.LauncherDao
import com.example.data.local.SearchQueryHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository abstracting Room-backed search query history used to drive
 * Trending Searches and Recent Searches in the App Drawer.
 */
@Singleton
class SearchHistoryRepository @Inject constructor(
    private val dao: LauncherDao
) {
    val searchHistoryFlow: Flow<List<SearchQueryHistoryEntity>> = dao.observeSearchQueryHistory()

    suspend fun recordSearchQuery(
        rawQuery: String,
        matchedComponentKey: String? = null,
        timestampMillis: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val cleaned = rawQuery.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2) return@withContext
        val normalized = cleaned.lowercase()

        val existing = dao.getSearchQueryHistory(normalized)
        val updated = if (existing != null) {
            existing.copy(
                displayQuery = cleaned,
                matchedComponentKey = matchedComponentKey ?: existing.matchedComponentKey,
                searchCount = existing.searchCount + 1,
                lastSearchedAt = timestampMillis
            )
        } else {
            SearchQueryHistoryEntity(
                normalizedQuery = normalized,
                displayQuery = cleaned,
                matchedComponentKey = matchedComponentKey,
                searchCount = 1,
                lastSearchedAt = timestampMillis
            )
        }
        dao.upsertSearchQueryHistory(updated)
    }

    suspend fun removeSearchQuery(rawQuery: String) = withContext(Dispatchers.IO) {
        val normalized = rawQuery.trim().replace(Regex("\\s+"), " ").lowercase()
        if (normalized.isBlank()) return@withContext
        dao.deleteSearchQueryHistory(normalized)
    }

    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        dao.clearSearchQueryHistory()
    }
}
