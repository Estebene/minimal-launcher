package com.este.launcher

import com.este.launcher.data.AppEntry
import com.este.launcher.data.LauncherPreferences
import com.este.launcher.data.SearchFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchFilterTest {

    private fun app(
        pkg: String,
        label: String,
        custom: String? = null,
        hidden: Boolean = false,
        serial: Long = 0L,
    ) = AppEntry(
        id = AppEntry.buildId(pkg, "$pkg.MainActivity", serial),
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        userSerialNumber = serial,
        isWorkProfile = serial != 0L,
        originalLabel = label,
        customLabel = custom,
        isHidden = hidden,
    )

    @Test
    fun filterApps_excludesHiddenAndSortsByDisplayLabel() {
        val apps = listOf(
            app("com.z", "Zebra"),
            app("com.a", "Alpha", hidden = true),
            app("com.m", "Maps", custom = "Atlas"),
            app("com.c", "Calendar"),
        )

        val result = SearchFilter.filterApps(apps, query = "")
        assertEquals(listOf("Atlas", "Calendar", "Zebra"), result.map { it.displayLabel })
    }

    @Test
    fun filterApps_ranksPrefixBeforeSubstringAndMatchesOriginalName() {
        val apps = listOf(
            app("com.sub", "My Camera Pro"),
            app("com.pre", "Camera"),
            app("com.renamed", "Camera Roll", custom = "Photos"),
        )

        val result = SearchFilter.filterApps(apps, query = "cam")
        assertEquals(listOf("Camera", "Photos", "My Camera Pro"), result.map { it.displayLabel })
    }

    @Test
    fun shouldAutoLaunch_onlyTriggersOnForwardTypingWithSingleMatch() {
        val single = listOf(app("com.signal", "Signal"))
        val multiple = listOf(app("com.s1", "Settings"), app("com.s2", "Signal"))

        // Typing forward with 1 match -> auto-launch
        assertEquals(
            "Signal",
            SearchFilter.shouldAutoLaunch(single, "sig", "si", enabled = true)?.displayLabel,
        )

        // Backspacing -> never auto-launch
        assertNull(SearchFilter.shouldAutoLaunch(single, "si", "sig", enabled = true))

        // Disabled -> never auto-launch
        assertNull(SearchFilter.shouldAutoLaunch(single, "sig", "si", enabled = false))

        // Blank query -> never auto-launch
        assertNull(SearchFilter.shouldAutoLaunch(single, "   ", "", enabled = true))

        // Multiple matches -> never auto-launch
        assertNull(SearchFilter.shouldAutoLaunch(multiple, "s", "", enabled = true))
    }

    @Test
    fun buildId_distinguishesPersonalAndWorkProfiles() {
        val personal = AppEntry.buildId("com.slack", "com.slack.Main", 0L)
        val work = AppEntry.buildId("com.slack", "com.slack.Main", 10L)
        assertNotEquals(personal, work)
    }

    @Test
    fun preferencesEncoding_roundTripsFavoritesAndRenames() {
        val favs = listOf("a/A#0", "b/B#0", "a/A#0", "c/C#10")
        assertEquals(
            listOf("a/A#0", "b/B#0", "c/C#10"),
            LauncherPreferences.decodeOrderedList(LauncherPreferences.encodeOrderedList(favs)),
        )

        val renames = mapOf(
            "a/A#0" to "Phone",
            "b/B#10" to "Work\tMail\nApp",
        )
        assertEquals(
            mapOf("a/A#0" to "Phone", "b/B#10" to "Work Mail App"),
            LauncherPreferences.decodeRenameMap(LauncherPreferences.encodeRenameMap(renames)),
        )
    }
}
