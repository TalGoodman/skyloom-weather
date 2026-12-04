package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.WeatherRepository
import com.example.domain.model.SavedLocation
import com.example.domain.model.ThemePreference
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeatherBundle
import com.example.domain.model.WeatherHorizonTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoadingInitial: Boolean = true,
    val savedLocations: List<SavedLocation> = emptyList(),
    val activeLocationId: Long? = null,
    val weatherByLocationId: Map<Long, WeatherBundle> = emptyMap(),
    val preferences: UserPreferences = UserPreferences(),
    val refreshingLocationIds: Set<Long> = emptySet(),
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val selectedHorizonTab: WeatherHorizonTab = WeatherHorizonTab.NEXT_7_DAYS,
    val expandedDayIso: String? = null,
    val isResolvingGps: Boolean = false
) {
    val activeLocationIndex: Int
        get() {
            if (savedLocations.isEmpty()) return 0
            val idx = savedLocations.indexOfFirst { it.id == activeLocationId }
            return if (idx >= 0) idx else 0
        }

    val activeLocation: SavedLocation?
        get() = savedLocations.getOrNull(activeLocationIndex)

    val isRefreshingAny: Boolean
        get() = refreshingLocationIds.isNotEmpty() || isResolvingGps
}

private data class TransientDashboardState(
    val refreshingIds: Set<Long> = emptySet(),
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val selectedTab: WeatherHorizonTab = WeatherHorizonTab.NEXT_7_DAYS,
    val expandedDayIso: String? = null,
    val isResolvingGps: Boolean = false,
    val hasLoadedLocations: Boolean = false
)

class DashboardViewModel(
    private val repository: WeatherRepository
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientDashboardState())
    private var lastLoadedLocationIds: List<Long> = emptyList()

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.savedLocations,
        repository.weatherBundlesByLocationId,
        repository.userPreferences,
        transientState
    ) { locations, weatherMap, prefs, transient ->
        val resolvedActiveId = when {
            locations.isEmpty() -> null
            prefs.activeLocationId != null && locations.any { it.id == prefs.activeLocationId } ->
                prefs.activeLocationId
            else -> locations.first().id
        }
        DashboardUiState(
            isLoadingInitial = !transient.hasLoadedLocations,
            savedLocations = locations,
            activeLocationId = resolvedActiveId,
            weatherByLocationId = weatherMap,
            preferences = prefs,
            refreshingLocationIds = transient.refreshingIds,
            isOffline = transient.isOffline,
            errorMessage = transient.errorMessage,
            selectedHorizonTab = transient.selectedTab,
            expandedDayIso = transient.expandedDayIso,
            isResolvingGps = transient.isResolvingGps
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState()
    )

    init {
        viewModelScope.launch {
            repository.savedLocations.collect { locations ->
                val wasLoaded = transientState.value.hasLoadedLocations
                transientState.update { it.copy(hasLoadedLocations = true) }

                val newIds = locations.map { it.id }
                if (!wasLoaded || newIds != lastLoadedLocationIds) {
                    val addedIds = newIds.filter { it !in lastLoadedLocationIds }
                    lastLoadedLocationIds = newIds
                    addedIds.forEach { id ->
                        if (uiState.value.weatherByLocationId[id] == null) {
                            refreshLocation(id)
                        }
                    }
                }
            }
        }
    }

    /**
     * Triggered from LifecycleEventEffect(Lifecycle.Event.ON_START) so every app launch or
     * return from background refreshes the active location cleanly.
     */
    fun onAppForeground() {
        val state = uiState.value
        if (!state.preferences.autoRefreshOnOpen) return
        val activeId = state.activeLocation?.id ?: return
        refreshLocation(activeId)
    }

    fun onPageSelected(locationId: Long) {
        viewModelScope.launch {
            if (uiState.value.activeLocationId != locationId) {
                repository.setActiveLocationId(locationId)
                transientState.update { it.copy(expandedDayIso = null) }
            }
            val cached = uiState.value.weatherByLocationId[locationId]
            val staleThresholdMs = 10 * 60 * 1000L
            val isStale = cached == null ||
                (System.currentTimeMillis() - cached.fetchedAtMillis) > staleThresholdMs
            if (isStale) {
                refreshLocation(locationId)
            }
        }
    }

    fun refreshLocation(locationId: Long) {
        viewModelScope.launch {
            transientState.update {
                it.copy(
                    refreshingIds = it.refreshingIds + locationId,
                    errorMessage = null
                )
            }
            val result = repository.refreshWeather(locationId)
            transientState.update { current ->
                val remaining = current.refreshingIds - locationId
                result.fold(
                    onSuccess = {
                        current.copy(
                            refreshingIds = remaining,
                            isOffline = false,
                            errorMessage = null
                        )
                    },
                    onFailure = { throwable ->
                        val offline = !repository.isNetworkAvailable()
                        current.copy(
                            refreshingIds = remaining,
                            isOffline = offline,
                            errorMessage = if (offline) null else (throwable.localizedMessage ?: "Failed to update weather")
                        )
                    }
                )
            }
        }
    }

    fun useCurrentGpsLocation() {
        viewModelScope.launch {
            transientState.update { it.copy(isResolvingGps = true, errorMessage = null) }
            val result = repository.addOrUpdateGpsLocation()
            transientState.update { it.copy(isResolvingGps = false) }
            result.onSuccess { locationId ->
                refreshLocation(locationId)
            }.onFailure { err ->
                transientState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Could not obtain GPS location")
                }
            }
        }
    }

    fun selectHorizonTab(tab: WeatherHorizonTab) {
        transientState.update { it.copy(selectedTab = tab, expandedDayIso = null) }
    }

    fun toggleDayExpanded(dateIso: String) {
        transientState.update {
            it.copy(expandedDayIso = if (it.expandedDayIso == dateIso) null else dateIso)
        }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch { repository.setUnitSystem(unitSystem) }
    }

    fun setAutoRefreshOnOpen(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoRefreshOnOpen(enabled) }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch { repository.setThemePreference(preference) }
    }

    fun dismissError() {
        transientState.update { it.copy(errorMessage = null) }
    }

    companion object {
        fun factory(repository: WeatherRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(repository) as T
                }
            }
    }
}
