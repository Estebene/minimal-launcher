package com.este.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.este.launcher.data.AppEntry
import com.este.launcher.data.AppRepository
import com.este.launcher.data.HomeAlignment
import com.este.launcher.data.LauncherPreferences
import com.este.launcher.data.LauncherSettings
import com.este.launcher.data.LauncherThemeMode
import com.este.launcher.data.SearchFilter
import com.este.launcher.data.TextSizePreset
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LauncherDestination {
    HOME,
    DRAWER,
    SETTINGS,
}

data class LauncherUiState(
    val destination: LauncherDestination = LauncherDestination.HOME,
    val settings: LauncherSettings = LauncherSettings(),
    val favoriteApps: List<AppEntry> = emptyList(),
    val drawerApps: List<AppEntry> = emptyList(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val renamedApps: List<AppEntry> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val preferences = LauncherPreferences(application)

    private val rawInstalledApps = MutableStateFlow<List<AppEntry>>(emptyList())
    private val hasLoadedOnce = MutableStateFlow(false)
    private val destination = MutableStateFlow(LauncherDestination.HOME)
    private val searchQuery = MutableStateFlow("")

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<LauncherUiState> = combine(
        rawInstalledApps,
        preferences.settingsFlow,
        destination,
        searchQuery,
        hasLoadedOnce,
    ) { installed, settings, currentDestination, query, loaded ->
        val favoriteSet = settings.favoriteAppIds.toHashSet()
        val enriched = installed.map { app ->
            app.copy(
                customLabel = settings.renamedApps[app.id],
                isHidden = app.id in settings.hiddenAppIds,
                isFavorite = app.id in favoriteSet,
            )
        }

        val byId = enriched.associateBy { it.id }
        val favorites = settings.favoriteAppIds
            .mapNotNull { id -> byId[id] }
            .filterNot { it.isHidden }

        val drawer = SearchFilter.filterApps(
            apps = enriched,
            query = query,
            includeHidden = false,
        )

        val hidden = enriched
            .filter { it.isHidden }
            .sortedBy { it.displayLabel.lowercase() }

        val renamed = enriched
            .filter { !it.customLabel.isNullOrBlank() }
            .sortedBy { it.displayLabel.lowercase() }

        LauncherUiState(
            destination = currentDestination,
            settings = settings,
            favoriteApps = favorites,
            drawerApps = drawer,
            hiddenApps = hidden,
            renamedApps = renamed,
            searchQuery = query,
            isLoading = !loaded,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(),
    )

    init {
        viewModelScope.launch {
            repository.observeInstalledApps().collect { apps ->
                rawInstalledApps.value = apps
                hasLoadedOnce.value = true
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            rawInstalledApps.value = repository.loadInstalledApps()
            hasLoadedOnce.value = true
        }
    }

    fun openHome() {
        searchQuery.value = ""
        destination.value = LauncherDestination.HOME
    }

    fun openDrawer() {
        searchQuery.value = ""
        destination.value = LauncherDestination.DRAWER
    }

    fun openSettings() {
        searchQuery.value = ""
        destination.value = LauncherDestination.SETTINGS
    }

    fun onSearchQueryChanged(newQuery: String) {
        val previousQuery = searchQuery.value
        searchQuery.value = newQuery

        val currentState = uiState.value
        val settings = currentState.settings
        val allVisible = rawInstalledApps.value.map { app ->
            app.copy(
                customLabel = settings.renamedApps[app.id],
                isHidden = app.id in settings.hiddenAppIds,
            )
        }
        val filtered = SearchFilter.filterApps(
            apps = allVisible,
            query = newQuery,
            includeHidden = false,
        )
        val autoTarget = SearchFilter.shouldAutoLaunch(
            filteredApps = filtered,
            currentQuery = newQuery,
            previousQuery = previousQuery,
            enabled = settings.autoLaunchSingleMatch,
        )
        if (autoTarget != null) {
            launchApp(autoTarget)
        }
    }

    fun launchTopSearchMatch() {
        val top = uiState.value.drawerApps.firstOrNull() ?: return
        launchApp(top)
    }

    fun launchApp(app: AppEntry) {
        val launched = repository.launchApp(app)
        if (launched) {
            searchQuery.value = ""
            destination.value = LauncherDestination.HOME
        } else {
            _messages.tryEmit("Couldn't open ${app.displayLabel}")
            refreshApps()
        }
    }

    fun openAppInfo(app: AppEntry) {
        if (!repository.openAppInfo(app)) {
            _messages.tryEmit("Couldn't open app info")
        }
    }

    fun requestUninstall(app: AppEntry) {
        if (!repository.requestUninstall(app)) {
            _messages.tryEmit("Couldn't uninstall ${app.displayLabel}")
        }
    }

    fun openClockApp() {
        repository.openClockApp()
    }

    fun openCalendarApp() {
        repository.openCalendarApp()
    }

    fun openDefaultHomeSettings() {
        if (!repository.openDefaultHomeSettings()) {
            _messages.tryEmit("Open Android Settings → Apps → Default apps → Home app")
        }
    }

    fun toggleFavorite(app: AppEntry) {
        val currentFavorites = uiState.value.settings.favoriteAppIds
        if (!app.isFavorite && currentFavorites.size >= LauncherPreferences.MAX_FAVORITES) {
            _messages.tryEmit("Maximum ${LauncherPreferences.MAX_FAVORITES} home apps reached")
            return
        }
        viewModelScope.launch {
            preferences.toggleFavorite(app.id)
        }
    }

    fun moveFavoriteUp(app: AppEntry) {
        viewModelScope.launch { preferences.moveFavoriteUp(app.id) }
    }

    fun moveFavoriteDown(app: AppEntry) {
        viewModelScope.launch { preferences.moveFavoriteDown(app.id) }
    }

    fun setAppHidden(app: AppEntry, hidden: Boolean) {
        viewModelScope.launch {
            preferences.setAppHidden(app.id, hidden)
            if (hidden) {
                _messages.tryEmit("${app.displayLabel} hidden (restore in Settings)")
            }
        }
    }

    fun renameApp(app: AppEntry, newName: String?) {
        viewModelScope.launch {
            preferences.renameApp(app.id, newName)
        }
    }

    fun setHomeAlignment(alignment: HomeAlignment) {
        viewModelScope.launch { preferences.setHomeAlignment(alignment) }
    }

    fun setThemeMode(mode: LauncherThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setTextSize(size: TextSizePreset) {
        viewModelScope.launch { preferences.setTextSize(size) }
    }

    fun setShowClockAndDate(show: Boolean) {
        viewModelScope.launch { preferences.setShowClockAndDate(show) }
    }

    fun setUse24HourClock(use24Hour: Boolean) {
        viewModelScope.launch { preferences.setUse24HourClock(use24Hour) }
    }

    fun setAutoOpenKeyboard(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoOpenKeyboard(enabled) }
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoLaunchSingleMatch(enabled) }
    }
}
