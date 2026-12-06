package com.este.launcher.data

import androidx.compose.runtime.Immutable

/**
 * Immutable model representing a launchable app entry.
 *
 * Uses [id] ("packageName/activityName#userSerialNumber") so multi-activity packages
 * and work-profile clones always have distinct, stable keys in Compose lists.
 */
@Immutable
data class AppEntry(
    val id: String,
    val packageName: String,
    val activityName: String,
    val userSerialNumber: Long,
    val isWorkProfile: Boolean,
    val originalLabel: String,
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val isFavorite: Boolean = false,
) {
    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: originalLabel

    companion object {
        fun buildId(
            packageName: String,
            activityName: String,
            userSerialNumber: Long,
        ): String = "$packageName/$activityName#$userSerialNumber"
    }
}
