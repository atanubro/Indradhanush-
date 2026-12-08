package com.example.domain.search

import com.example.domain.model.AppInfo

data class RecentSearchEntry(
    val query: String,
    val searchCount: Int = 1,
    val lastSearchedAt: Long = 0L
)

/**
 * Pure domain manager for App Drawer "Recent Searches" suggestions.
 * Tracks searched app names by frequency and recency, ranks suggestions dynamically
 * when the search bar is active, and encodes history into a compact, dependency-free
 * string format for DataStore persistence.
 */
object RecentSearchManager {

    private const val MAX_HISTORY_ENTRIES = 24
    private const val FIELD_SEPARATOR = "\t"
    private const val RECORD_SEPARATOR = "\n"

    /**
     * Records a searched app name or query, incrementing its frequency counter if it
     * already exists (case-insensitive) and sorting by frequency then recency.
     */
    fun recordSearch(
        current: List<RecentSearchEntry>,
        rawQuery: String,
        timestampMillis: Long = System.currentTimeMillis(),
        maxEntries: Int = MAX_HISTORY_ENTRIES
    ): List<RecentSearchEntry> {
        val cleaned = rawQuery.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2) return current

        val normalizedKey = cleaned.lowercase()
        val updated = current.toMutableList()
        val existingIndex = updated.indexOfFirst { it.query.lowercase() == normalizedKey }

        if (existingIndex >= 0) {
            val existing = updated[existingIndex]
            updated[existingIndex] = existing.copy(
                query = cleaned,
                searchCount = existing.searchCount + 1,
                lastSearchedAt = timestampMillis
            )
        } else {
            updated.add(
                RecentSearchEntry(
                    query = cleaned,
                    searchCount = 1,
                    lastSearchedAt = timestampMillis
                )
            )
        }

        return updated
            .sortedWith(
                compareByDescending<RecentSearchEntry> { it.searchCount }
                    .thenByDescending { it.lastSearchedAt }
                    .thenBy { it.query.lowercase() }
            )
            .take(maxEntries.coerceAtLeast(1))
    }

    /**
     * Removes a single search entry (case-insensitive match).
     */
    fun removeSearch(
        current: List<RecentSearchEntry>,
        query: String
    ): List<RecentSearchEntry> {
        val key = query.trim().lowercase()
        return current.filterNot { it.query.lowercase() == key }
    }

    /**
     * Returns up to [limit] suggested recent searches for the active search bar.
     * - When [activeQuery] is blank, suggests the most frequently searched app names.
     * - When [activeQuery] is non-blank, suggests matching entries (prefix matches first,
     *   then highest search frequency, then most recently searched).
     */
    fun suggestRecentSearches(
        history: List<RecentSearchEntry>,
        activeQuery: String,
        limit: Int = 6
    ): List<RecentSearchEntry> {
        if (history.isEmpty()) return emptyList()
        val q = activeQuery.trim().lowercase()

        val candidates = if (q.isEmpty()) {
            history
        } else {
            history.filter { entry ->
                val lower = entry.query.lowercase()
                lower.contains(q) && lower != q
            }
        }

        return candidates
            .sortedWith(
                compareByDescending<RecentSearchEntry> {
                    q.isNotEmpty() && it.query.lowercase().startsWith(q)
                }
                    .thenByDescending { it.searchCount }
                    .thenByDescending { it.lastSearchedAt }
                    .thenBy { it.query.lowercase() }
            )
            .take(limit.coerceAtLeast(1))
    }

    /**
     * Resolves an installed [AppInfo] matching a recent search suggestion (exact label first,
     * then prefix match) so suggestion pills can render the app's adaptive-masked mini icon.
     */
    fun findMatchingApp(
        entry: RecentSearchEntry,
        apps: List<AppInfo>
    ): AppInfo? {
        val q = entry.query.trim().lowercase()
        if (q.isEmpty()) return null
        return apps.firstOrNull { it.label.lowercase() == q }
            ?: apps.firstOrNull { it.label.lowercase().startsWith(q) }
    }

    /**
     * Encodes history entries into a safe newline-delimited string for Preferences DataStore.
     */
    fun serialize(entries: List<RecentSearchEntry>): String =
        entries.joinToString(RECORD_SEPARATOR) { entry ->
            val safeQuery = escapeField(entry.query)
            "$safeQuery$FIELD_SEPARATOR${entry.searchCount}$FIELD_SEPARATOR${entry.lastSearchedAt}"
        }

    /**
     * Decodes persisted history entries safely, ignoring malformed rows.
     */
    fun deserialize(raw: String?): List<RecentSearchEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val parts = line.split(FIELD_SEPARATOR)
                if (parts.size < 3) return@mapNotNull null
                val query = unescapeField(parts[0]).trim()
                val count = parts[1].toIntOrNull()?.coerceAtLeast(1) ?: return@mapNotNull null
                val timestamp = parts[2].toLongOrNull() ?: 0L
                if (query.isBlank()) null else RecentSearchEntry(query, count, timestamp)
            }
            .sortedWith(
                compareByDescending<RecentSearchEntry> { it.searchCount }
                    .thenByDescending { it.lastSearchedAt }
                    .thenBy { it.query.lowercase() }
            )
            .take(MAX_HISTORY_ENTRIES)
            .toList()
    }

    private fun escapeField(value: String): String =
        value
            .replace("%", "%25")
            .replace("\t", "%09")
            .replace("\n", "%0A")
            .replace("\r", "%0D")

    private fun unescapeField(value: String): String =
        value
            .replace("%0D", "\r")
            .replace("%0A", "\n")
            .replace("%09", "\t")
            .replace("%25", "%")
}
