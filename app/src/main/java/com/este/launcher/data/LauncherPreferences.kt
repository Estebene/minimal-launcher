package com.este.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "minimal_launcher_prefs"
)

enum class HomeAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

enum class LauncherThemeMode(val label: String) {
    PURE_BLACK("Pure Black"),
    DARK("Dark"),
    LIGHT("Light"),
    WALLPAPER("Wallpaper"),
}

enum class TextSizePreset(val label: String, val scale: Float) {
    SMALL("Small", 0.88f),
    MEDIUM("Medium", 1.0f),
    LARGE("Large", 1.15f),
}

data class LauncherSettings(
    val favoriteAppIds: List<String> = emptyList(),
    val hiddenAppIds: Set<String> = emptySet(),
    val renamedApps: Map<String, String> = emptyMap(),
    val homeAlignment: HomeAlignment = HomeAlignment.LEFT,
    val themeMode: LauncherThemeMode = LauncherThemeMode.PURE_BLACK,
    val textSize: TextSizePreset = TextSizePreset.MEDIUM,
    val showClockAndDate: Boolean = true,
    val use24HourClock: Boolean = false,
    val autoOpenKeyboard: Boolean = true,
    val autoLaunchSingleMatch: Boolean = true,
)

class LauncherPreferences(context: Context) {

    private val dataStore = context.applicationContext.launcherDataStore

    val settingsFlow: Flow<LauncherSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            LauncherSettings(
                favoriteAppIds = decodeOrderedList(prefs[KEY_FAVORITES]),
                hiddenAppIds = prefs[KEY_HIDDEN] ?: emptySet(),
                renamedApps = decodeRenameMap(prefs[KEY_RENAMES]),
                homeAlignment = prefs[KEY_ALIGNMENT]
                    ?.let { runCatching { HomeAlignment.valueOf(it) }.getOrNull() }
                    ?: HomeAlignment.LEFT,
                themeMode = prefs[KEY_THEME_MODE]
                    ?.let { runCatching { LauncherThemeMode.valueOf(it) }.getOrNull() }
                    ?: LauncherThemeMode.PURE_BLACK,
                textSize = prefs[KEY_TEXT_SIZE]
                    ?.let { runCatching { TextSizePreset.valueOf(it) }.getOrNull() }
                    ?: TextSizePreset.MEDIUM,
                showClockAndDate = prefs[KEY_SHOW_CLOCK] ?: true,
                use24HourClock = prefs[KEY_USE_24H] ?: false,
                autoOpenKeyboard = prefs[KEY_AUTO_KEYBOARD] ?: true,
                autoLaunchSingleMatch = prefs[KEY_AUTO_LAUNCH] ?: true,
            )
        }

    suspend fun toggleFavorite(appId: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedList(prefs[KEY_FAVORITES]).toMutableList()
            if (appId in current) {
                current.remove(appId)
            } else if (current.size < MAX_FAVORITES) {
                current.add(appId)
            }
            prefs[KEY_FAVORITES] = encodeOrderedList(current)
        }
    }

    suspend fun removeFavorite(appId: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedList(prefs[KEY_FAVORITES]).toMutableList()
            if (current.remove(appId)) {
                prefs[KEY_FAVORITES] = encodeOrderedList(current)
            }
        }
    }

    suspend fun moveFavoriteUp(appId: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedList(prefs[KEY_FAVORITES]).toMutableList()
            val idx = current.indexOf(appId)
            if (idx > 0) {
                val item = current.removeAt(idx)
                current.add(idx - 1, item)
                prefs[KEY_FAVORITES] = encodeOrderedList(current)
            }
        }
    }

    suspend fun moveFavoriteDown(appId: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedList(prefs[KEY_FAVORITES]).toMutableList()
            val idx = current.indexOf(appId)
            if (idx in 0 until current.lastIndex) {
                val item = current.removeAt(idx)
                current.add(idx + 1, item)
                prefs[KEY_FAVORITES] = encodeOrderedList(current)
            }
        }
    }

    suspend fun setAppHidden(appId: String, hidden: Boolean) {
        dataStore.edit { prefs ->
            val currentHidden = (prefs[KEY_HIDDEN] ?: emptySet()).toMutableSet()
            if (hidden) {
                currentHidden.add(appId)
                // Also remove from home favorites when hiding an app
                val favorites = decodeOrderedList(prefs[KEY_FAVORITES]).filterNot { it == appId }
                prefs[KEY_FAVORITES] = encodeOrderedList(favorites)
            } else {
                currentHidden.remove(appId)
            }
            prefs[KEY_HIDDEN] = currentHidden
        }
    }

    suspend fun renameApp(appId: String, newName: String?) {
        val sanitized = newName
            ?.replace('\n', ' ')
            ?.replace('\t', ' ')
            ?.trim()
            ?.take(64)

        dataStore.edit { prefs ->
            val current = decodeRenameMap(prefs[KEY_RENAMES]).toMutableMap()
            if (sanitized.isNullOrEmpty()) {
                current.remove(appId)
            } else {
                current[appId] = sanitized
            }
            prefs[KEY_RENAMES] = encodeRenameMap(current)
        }
    }

    suspend fun setHomeAlignment(alignment: HomeAlignment) {
        dataStore.edit { it[KEY_ALIGNMENT] = alignment.name }
    }

    suspend fun setThemeMode(mode: LauncherThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setTextSize(size: TextSizePreset) {
        dataStore.edit { it[KEY_TEXT_SIZE] = size.name }
    }

    suspend fun setShowClockAndDate(show: Boolean) {
        dataStore.edit { it[KEY_SHOW_CLOCK] = show }
    }

    suspend fun setUse24HourClock(use24Hour: Boolean) {
        dataStore.edit { it[KEY_USE_24H] = use24Hour }
    }

    suspend fun setAutoOpenKeyboard(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_KEYBOARD] = enabled }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_LAUNCH] = enabled }
    }

    companion object {
        const val MAX_FAVORITES = 8

        private val KEY_FAVORITES = stringPreferencesKey("favorite_app_ids")
        private val KEY_HIDDEN = stringSetPreferencesKey("hidden_app_ids")
        private val KEY_RENAMES = stringPreferencesKey("renamed_apps")
        private val KEY_ALIGNMENT = stringPreferencesKey("home_alignment")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_TEXT_SIZE = stringPreferencesKey("text_size")
        private val KEY_SHOW_CLOCK = booleanPreferencesKey("show_clock_and_date")
        private val KEY_USE_24H = booleanPreferencesKey("use_24h_clock")
        private val KEY_AUTO_KEYBOARD = booleanPreferencesKey("auto_open_keyboard")
        private val KEY_AUTO_LAUNCH = booleanPreferencesKey("auto_launch_single_match")

        internal fun encodeOrderedList(items: List<String>): String =
            items.distinct().joinToString(separator = "\n")

        internal fun decodeOrderedList(raw: String?): List<String> =
            raw?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?: emptyList()

        internal fun encodeRenameMap(map: Map<String, String>): String =
            map.entries.joinToString(separator = "\n") { (id, name) ->
                val safeId = id.replace('\n', ' ').replace('\t', ' ')
                val safeName = name.replace('\n', ' ').replace('\t', ' ').trim()
                "$safeId\t$safeName"
            }

        internal fun decodeRenameMap(raw: String?): Map<String, String> {
            if (raw.isNullOrBlank()) return emptyMap()
            val result = LinkedHashMap<String, String>()
            for (line in raw.split("\n")) {
                val tab = line.indexOf('\t')
                if (tab <= 0) continue
                val id = line.substring(0, tab).trim()
                val name = line.substring(tab + 1).trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    result[id] = name
                }
            }
            return result
        }
    }
}
