package com.este.launcher.data

/**
 * Pure Kotlin search, ranking, and auto-launch logic for the app drawer.
 */
object SearchFilter {

    /**
     * Filters and ranks [apps] by [query].
     *
     * - Hidden apps are excluded unless [includeHidden] is true.
     * - Matches against both custom display labels and original app labels.
     * - Prefix matches rank ahead of mid-word substring matches, then alphabetical.
     */
    fun filterApps(
        apps: List<AppEntry>,
        query: String,
        includeHidden: Boolean = false,
    ): List<AppEntry> {
        val visible = if (includeHidden) apps else apps.filterNot { it.isHidden }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return visible.sortedBy { it.displayLabel.lowercase() }
        }

        val needle = trimmed.lowercase()
        val prefixMatches = ArrayList<AppEntry>()
        val substringMatches = ArrayList<AppEntry>()

        for (app in visible) {
            val displayLower = app.displayLabel.lowercase()
            val originalLower = app.originalLabel.lowercase()
            when {
                displayLower.startsWith(needle) || originalLower.startsWith(needle) -> {
                    prefixMatches.add(app)
                }
                displayLower.contains(needle) || originalLower.contains(needle) -> {
                    substringMatches.add(app)
                }
            }
        }

        prefixMatches.sortBy { it.displayLabel.lowercase() }
        substringMatches.sortBy { it.displayLabel.lowercase() }
        return prefixMatches + substringMatches
    }

    /**
     * Returns the unique matching [AppEntry] to auto-launch, or null if auto-launch
     * should not fire.
     *
     * Auto-launch only triggers when:
     * 1. [enabled] is true
     * 2. The query is non-blank
     * 3. The user typed forward ([currentQuery].length > [previousQuery].length) — never while backspacing
     * 4. Exactly one app matches in [filteredApps]
     */
    fun shouldAutoLaunch(
        filteredApps: List<AppEntry>,
        currentQuery: String,
        previousQuery: String,
        enabled: Boolean,
    ): AppEntry? {
        if (!enabled) return null
        val trimmed = currentQuery.trim()
        if (trimmed.isEmpty()) return null
        if (currentQuery.length <= previousQuery.length) return null
        return filteredApps.singleOrNull()
    }
}
