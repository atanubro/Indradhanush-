package com.example

import com.example.domain.model.IconShape
import com.example.domain.search.RecentSearchEntry
import com.example.domain.search.RecentSearchManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentSearchManagerTest {

    @Test
    fun `recordSearch increments frequency and sorts by frequency then recency`() {
        var history = emptyList<RecentSearchEntry>()
        history = RecentSearchManager.recordSearch(history, "Camera", timestampMillis = 100L)
        history = RecentSearchManager.recordSearch(history, "Spotify", timestampMillis = 200L)
        history = RecentSearchManager.recordSearch(history, "camera", timestampMillis = 300L)
        history = RecentSearchManager.recordSearch(history, "Maps", timestampMillis = 400L)

        assertEquals(listOf("camera", "Maps", "Spotify"), history.map { it.query })
        assertEquals(2, history.first().searchCount)
        assertEquals(300L, history.first().lastSearchedAt)
    }

    @Test
    fun `suggestRecentSearches ranks frequently searched apps when blank and prioritizes prefix when typing`() {
        val history = listOf(
            RecentSearchEntry("Camera", searchCount = 4, lastSearchedAt = 500L),
            RecentSearchEntry("Calculator", searchCount = 2, lastSearchedAt = 600L),
            RecentSearchEntry("Podcasts", searchCount = 5, lastSearchedAt = 400L),
            RecentSearchEntry("Calendar", searchCount = 3, lastSearchedAt = 700L)
        )

        val blankSuggestions = RecentSearchManager.suggestRecentSearches(history, activeQuery = "")
        assertEquals(
            listOf("Podcasts", "Camera", "Calendar", "Calculator"),
            blankSuggestions.map { it.query }
        )

        val typedSuggestions = RecentSearchManager.suggestRecentSearches(history, activeQuery = "ca")
        assertEquals(
            listOf("Camera", "Calendar", "Calculator", "Podcasts"),
            typedSuggestions.map { it.query }
        )
    }

    @Test
    fun `serialize and deserialize round trips entries cleanly`() {
        val original = listOf(
            RecentSearchEntry("100% Battery", searchCount = 3, lastSearchedAt = 900L),
            RecentSearchEntry("WhatsApp", searchCount = 1, lastSearchedAt = 800L)
        )
        val encoded = RecentSearchManager.serialize(original)
        val decoded = RecentSearchManager.deserialize(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `removeSearch deletes matching entry case-insensitively`() {
        val history = listOf(
            RecentSearchEntry("Camera", searchCount = 2, lastSearchedAt = 100L),
            RecentSearchEntry("Maps", searchCount = 1, lastSearchedAt = 200L)
        )
        val updated = RecentSearchManager.removeSearch(history, "camera")
        assertEquals(listOf("Maps"), updated.map { it.query })
    }

    @Test
    fun `iconShape enum provides system default squircle circle and rounded square options`() {
        val names = IconShape.entries.map { it.name }
        assertEquals(
            listOf("SYSTEM_DEFAULT", "SQUIRCLE", "CIRCLE", "ROUNDED_SQUARE"),
            names
        )
        assertTrue(IconShape.SYSTEM_DEFAULT.label == "System Default")
    }
}
