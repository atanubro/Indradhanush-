package com.example.domain.folder

import com.example.domain.model.AppInfo
import com.example.domain.model.FolderSortRule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Automated folder organization engine that dynamically orders apps inside folders
 * by usage frequency, installation recency, alphabetical label, or preserved manual order.
 */
object FolderAutoSorter {

    private const val MILLIS_PER_DAY = 86_400_000L

    /**
     * Returns [apps] ordered according to the active [rule].
     *
     * - [FolderSortRule.USAGE_FREQUENCY]: Highest launch count first, breaking ties by most recent
     *   launch timestamp, then case-insensitive label.
     * - [FolderSortRule.INSTALL_DATE]: Most recently installed apps first, breaking ties by usage
     *   frequency, then case-insensitive label.
     * - [FolderSortRule.ALPHABETICAL]: Case-insensitive A–Z ordering by app label.
     * - [FolderSortRule.MANUAL]: Preserves the user's stored folder insertion order.
     */
    fun sortApps(
        apps: List<AppInfo>,
        rule: FolderSortRule
    ): List<AppInfo> {
        if (apps.size <= 1 || rule == FolderSortRule.MANUAL) return apps
        return when (rule) {
            FolderSortRule.USAGE_FREQUENCY -> apps.sortedWith(
                compareByDescending<AppInfo> { it.launchCount }
                    .thenByDescending { it.lastLaunchedAt }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
            FolderSortRule.INSTALL_DATE -> apps.sortedWith(
                compareByDescending<AppInfo> { it.installTimeMillis }
                    .thenByDescending { it.launchCount }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
            FolderSortRule.ALPHABETICAL -> apps.sortedWith(
                compareBy<AppInfo> { it.label.lowercase(Locale.ROOT) }
                    .thenBy { it.packageName }
            )
            FolderSortRule.MANUAL -> apps
        }
    }

    /**
     * Produces a concise metadata micro-badge for a folder icon when an automated sort rule is
     * active (e.g., `"12×"` for launch frequency or `"Today"` / `"3d"` / `"Nov 4"` for install date).
     * Returns `null` when no meaningful telemetry badge applies.
     */
    fun formatSortBadge(
        app: AppInfo,
        rule: FolderSortRule,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        return when (rule) {
            FolderSortRule.USAGE_FREQUENCY -> {
                if (app.launchCount > 0) "${app.launchCount}×" else null
            }
            FolderSortRule.INSTALL_DATE -> {
                val installed = app.installTimeMillis
                if (installed <= 0L) return null
                val ageMillis = (nowMillis - installed).coerceAtLeast(0L)
                val ageDays = ageMillis / MILLIS_PER_DAY
                when {
                    ageDays == 0L -> "New"
                    ageDays < 7L -> "${ageDays}d"
                    ageDays < 30L -> "${ageDays / 7L}w"
                    else -> {
                        val formatter = SimpleDateFormat("MMM d", Locale.US)
                        formatter.format(Date(installed))
                    }
                }
            }
            FolderSortRule.ALPHABETICAL,
            FolderSortRule.MANUAL -> null
        }
    }
}
