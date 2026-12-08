package com.example

import com.example.domain.folder.FolderAutoSorter
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.FolderSortRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderAutoSorterTest {

    private fun sampleApp(
        pkg: String,
        label: String,
        launchCount: Int = 0,
        lastLaunchedAt: Long = 0L,
        installTimeMillis: Long = 0L
    ): AppInfo = AppInfo(
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        label = label,
        categoryHint = AppCategory.TOOLS,
        installTimeMillis = installTimeMillis,
        launchCount = launchCount,
        lastLaunchedAt = lastLaunchedAt
    )

    @Test
    fun sortByUsageFrequencyOrdersByLaunchCountThenRecencyThenLabel() {
        val alpha = sampleApp("com.a", "Alpha", launchCount = 5, lastLaunchedAt = 1_000L)
        val beta = sampleApp("com.b", "Beta", launchCount = 12, lastLaunchedAt = 500L)
        val gamma = sampleApp("com.g", "Gamma", launchCount = 5, lastLaunchedAt = 2_000L)
        val delta = sampleApp("com.d", "Delta", launchCount = 0, lastLaunchedAt = 0L)

        val sorted = FolderAutoSorter.sortApps(
            apps = listOf(delta, alpha, gamma, beta),
            rule = FolderSortRule.USAGE_FREQUENCY
        )

        assertEquals(listOf("Beta", "Gamma", "Alpha", "Delta"), sorted.map { it.label })
    }

    @Test
    fun sortByInstallDateOrdersNewestInstalledFirst() {
        val oldApp = sampleApp("com.old", "Archive", installTimeMillis = 1_000_000L, launchCount = 20)
        val midApp = sampleApp("com.mid", "Calendar", installTimeMillis = 5_000_000L, launchCount = 2)
        val newApp = sampleApp("com.new", "Zeta", installTimeMillis = 9_000_000L, launchCount = 0)

        val sorted = FolderAutoSorter.sortApps(
            apps = listOf(oldApp, midApp, newApp),
            rule = FolderSortRule.INSTALL_DATE
        )

        assertEquals(listOf("Zeta", "Calendar", "Archive"), sorted.map { it.label })
    }

    @Test
    fun sortAlphabeticalAndManualBehaveDeterministically() {
        val zApp = sampleApp("com.z", "Zen")
        val aApp = sampleApp("com.a", "atlas")
        val mApp = sampleApp("com.m", "Mail")
        val original = listOf(zApp, aApp, mApp)

        val alphabetical = FolderAutoSorter.sortApps(original, FolderSortRule.ALPHABETICAL)
        assertEquals(listOf("atlas", "Mail", "Zen"), alphabetical.map { it.label })

        val manual = FolderAutoSorter.sortApps(original, FolderSortRule.MANUAL)
        assertEquals(listOf("Zen", "atlas", "Mail"), manual.map { it.label })
    }

    @Test
    fun formatSortBadgeReturnsUsageCountAndInstallAge() {
        val now = 1_735_000_000_000L
        val freqApp = sampleApp("com.f", "Focus", launchCount = 8, installTimeMillis = now - 2 * 86_400_000L)
        val newApp = sampleApp("com.n", "Fresh", launchCount = 0, installTimeMillis = now - 3_600_000L)

        assertEquals("8×", FolderAutoSorter.formatSortBadge(freqApp, FolderSortRule.USAGE_FREQUENCY, now))
        assertNull(FolderAutoSorter.formatSortBadge(newApp, FolderSortRule.USAGE_FREQUENCY, now))
        assertEquals("2d", FolderAutoSorter.formatSortBadge(freqApp, FolderSortRule.INSTALL_DATE, now))
        assertEquals("New", FolderAutoSorter.formatSortBadge(newApp, FolderSortRule.INSTALL_DATE, now))
        assertNull(FolderAutoSorter.formatSortBadge(freqApp, FolderSortRule.ALPHABETICAL, now))
        assertNull(FolderAutoSorter.formatSortBadge(freqApp, FolderSortRule.MANUAL, now))
    }
}
