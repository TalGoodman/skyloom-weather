package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.WeatherCacheEntity
import com.example.data.repository.WeatherRepository
import com.example.domain.model.GeocodingResult
import com.example.domain.model.LocationSummary
import com.example.domain.model.SavedLocation
import com.example.domain.model.UnitSystem
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LocationsUiState(
    val summaries: List<LocationSummary> = emptyList(),
    val activeLocationId: Long? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val searchQuery: String = "",
    val searchResults: List<GeocodingResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val isResolvingGps: Boolean = false,
    val statusMessage: String? = null,
    val recentlyDeletedName: String? = null
) {
    val hasGpsLocation: Boolean
        get() = summaries.any { it.location.isGps }
}

private data class SearchAndActionState(
    val query: String = "",
    val results: List<GeocodingResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val isResolvingGps: Boolean = false,
    val statusMessage: String? = null,
    val recentlyDeletedName: String? = null
)

@OptIn(FlowPreview::class)
class LocationsViewModel(
    private val repository: WeatherRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val localState = MutableStateFlow(SearchAndActionState())
    private var lastDeletedBackup: Pair<SavedLocation, WeatherCacheEntity?>? = null

    val uiState: StateFlow<LocationsUiState> = combine(
        repository.locationSummaries,
        repository.userPreferences,
        localState
    ) { summaries, prefs, local ->
        LocationsUiState(
            summaries = summaries,
            activeLocationId = prefs.activeLocationId ?: summaries.firstOrNull()?.location?.id,
            unitSystem = prefs.unitSystem,
            searchQuery = local.query,
            searchResults = local.results,
            isSearching = local.isSearching,
            searchError = local.searchError,
            isResolvingGps = local.isResolvingGps,
            statusMessage = local.statusMessage,
            recentlyDeletedName = local.recentlyDeletedName
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LocationsUiState()
    )

    init {
        viewModelScope.launch {
            queryFlow
                .debounce(350L)
                .distinctUntilChanged()
                .collect { query ->
                    val trimmed = query.trim()
                    if (trimmed.length < 2) {
                        localState.update {
                            it.copy(results = emptyList(), isSearching = false, searchError = null)
                        }
                        return@collect
                    }
                    localState.update { it.copy(isSearching = true, searchError = null) }
                    val result = repository.searchCities(trimmed)
                    result.fold(
                        onSuccess = { list ->
                            localState.update {
                                it.copy(
                                    results = list,
                                    isSearching = false,
                                    searchError = if (list.isEmpty()) "No matching cities found" else null
                                )
                            }
                        },
                        onFailure = { err ->
                            localState.update {
                                it.copy(
                                    results = emptyList(),
                                    isSearching = false,
                                    searchError = err.localizedMessage ?: "Search unavailable offline"
                                )
                            }
                        }
                    )
                }
        }
    }

    fun onQueryChanged(newQuery: String) {
        localState.update { it.copy(query = newQuery) }
        queryFlow.value = newQuery
    }

    fun clearSearch() {
        localState.update {
            it.copy(query = "", results = emptyList(), isSearching = false, searchError = null)
        }
        queryFlow.value = ""
    }

    fun addCity(result: GeocodingResult, onAdded: () -> Unit) {
        viewModelScope.launch {
            val id = repository.addLocationFromSearch(result)
            clearSearch()
            // Kick off immediate fetch so Dashboard shows fresh data cleanly
            launch { repository.refreshWeather(id) }
            onAdded()
        }
    }

    fun addOrRefreshGps(onSuccess: () -> Unit) {
        viewModelScope.launch {
            localState.update { it.copy(isResolvingGps = true, statusMessage = null) }
            val result = repository.addOrUpdateGpsLocation()
            localState.update { it.copy(isResolvingGps = false) }
            result.fold(
                onSuccess = { id ->
                    launch { repository.refreshWeather(id) }
                    onSuccess()
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(statusMessage = err.localizedMessage ?: "Unable to read GPS location")
                    }
                }
            )
        }
    }

    fun selectLocation(locationId: Long, onSelected: () -> Unit) {
        viewModelScope.launch {
            repository.setActiveLocationId(locationId)
            onSelected()
        }
    }

    fun deleteLocation(locationId: Long) {
        viewModelScope.launch {
            val (deletedLoc, deletedCache) = repository.deleteLocation(locationId)
            if (deletedLoc != null) {
                lastDeletedBackup = deletedLoc to deletedCache
                localState.update { it.copy(recentlyDeletedName = deletedLoc.name) }
            }
        }
    }

    fun undoDelete() {
        val backup = lastDeletedBackup ?: return
        lastDeletedBackup = null
        viewModelScope.launch {
            repository.restoreLocation(backup.first, backup.second)
            localState.update { it.copy(recentlyDeletedName = null) }
        }
    }

    fun clearRecentlyDeleted() {
        localState.update { it.copy(recentlyDeletedName = null) }
    }

    fun setPrimaryLocation(locationId: Long) {
        viewModelScope.launch {
            repository.setPrimaryLocation(locationId)
        }
    }

    fun moveLocation(locationId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveLocation(locationId, moveUp)
        }
    }

    fun dismissStatusMessage() {
        localState.update { it.copy(statusMessage = null) }
    }

    companion object {
        fun factory(repository: WeatherRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LocationsViewModel(repository) as T
                }
            }
    }
}
