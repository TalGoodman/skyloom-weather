package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.SavedLocationDao
import com.example.data.local.SavedLocationEntity
import com.example.data.local.WeatherCacheDao
import com.example.data.local.WeatherCacheEntity
import com.example.data.location.DeviceLocationProvider
import com.example.data.mapper.OpenMeteoDomainMapper
import com.example.data.preferences.UserPreferencesManager
import com.example.data.remote.AirQualityResponseDto
import com.example.data.remote.ForecastResponseDto
import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.domain.model.GeocodingResult
import com.example.domain.model.LocationSummary
import com.example.domain.model.SavedLocation
import com.example.domain.model.ThemePreference
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeatherBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class WeatherRepository(
    private val context: Context,
    private val forecastApi: OpenMeteoForecastApi,
    private val airQualityApi: OpenMeteoAirQualityApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val locationDao: SavedLocationDao,
    private val cacheDao: WeatherCacheDao,
    private val preferencesManager: UserPreferencesManager,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val json: Json
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightMutex = Mutex()
    private val inFlightRefreshes = mutableMapOf<Long, Deferred<Result<WeatherBundle>>>()

    val userPreferences: Flow<UserPreferences> = preferencesManager.preferencesFlow

    val savedLocations: Flow<List<SavedLocation>> =
        locationDao.observeAllOrdered().map { entities -> entities.map { it.toDomain() } }

    val weatherBundlesByLocationId: Flow<Map<Long, WeatherBundle>> =
        cacheDao.observeAll().map { entities ->
            entities.mapNotNull { entity ->
                parseCacheEntity(entity)?.let { bundle -> entity.locationId to bundle }
            }.toMap()
        }

    val locationSummaries: Flow<List<LocationSummary>> = combine(
        savedLocations,
        weatherBundlesByLocationId
    ) { locations, bundles ->
        locations.map { loc ->
            val bundle = bundles[loc.id]
            val today = bundle?.todayDaily
            LocationSummary(
                location = loc,
                currentTempC = bundle?.current?.temperatureC,
                weatherCode = bundle?.current?.weatherCode,
                isDay = bundle?.current?.isDay ?: true,
                todayHighC = today?.tempMaxC,
                todayLowC = today?.tempMinC,
                timezoneId = bundle?.timezoneId ?: loc.timezoneId,
                lastUpdatedMillis = bundle?.fetchedAtMillis
            )
        }
    }

    fun observeWeather(locationId: Long): Flow<WeatherBundle?> =
        cacheDao.observeByLocationId(locationId).map { entity ->
            entity?.let { parseCacheEntity(it) }
        }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun hasLocationPermission(): Boolean = deviceLocationProvider.hasCoarseLocationPermission()

    /**
     * Deduplicates concurrent refreshes for the same locationId so foreground ON_START
     * and pull-to-refresh never spawn overlapping API calls.
     */
    suspend fun refreshWeather(locationId: Long): Result<WeatherBundle> {
        val deferred = inFlightMutex.withLock {
            val existing = inFlightRefreshes[locationId]
            if (existing != null && existing.isActive) {
                existing
            } else {
                val created = repoScope.async {
                    executeWeatherFetch(locationId)
                }
                inFlightRefreshes[locationId] = created
                created.invokeOnCompletion {
                    repoScope.async {
                        inFlightMutex.withLock {
                            if (inFlightRefreshes[locationId] === created) {
                                inFlightRefreshes.remove(locationId)
                            }
                        }
                    }
                }
                created
            }
        }
        return deferred.await()
    }

    private suspend fun executeWeatherFetch(locationId: Long): Result<WeatherBundle> =
        withContext(Dispatchers.IO) {
            runCatching {
                val location = locationDao.getById(locationId)
                    ?: error("Saved location $locationId not found")

                val targetCoords = if (location.isGps && deviceLocationProvider.hasCoarseLocationPermission()) {
                    val freshGps = deviceLocationProvider.getCurrentDeviceLocation()
                    if (freshGps != null) {
                        locationDao.update(
                            location.copy(
                                name = freshGps.cityName,
                                adminRegion = freshGps.adminRegion,
                                country = freshGps.country,
                                latitude = freshGps.latitude,
                                longitude = freshGps.longitude
                            )
                        )
                        freshGps.latitude to freshGps.longitude
                    } else {
                        location.latitude to location.longitude
                    }
                } else {
                    location.latitude to location.longitude
                }

                val (forecastDto, aqiDto) = coroutineScope {
                    val forecastDeferred = async {
                        forecastApi.getUnifiedForecast(
                            latitude = targetCoords.first,
                            longitude = targetCoords.second
                        )
                    }
                    val aqiDeferred = async {
                        runCatching {
                            airQualityApi.getAirQuality(
                                latitude = targetCoords.first,
                                longitude = targetCoords.second
                            )
                        }.getOrNull()
                    }
                    forecastDeferred.await() to aqiDeferred.await()
                }

                val nowMillis = System.currentTimeMillis()
                val forecastJson = json.encodeToString(forecastDto)
                val aqiJson = aqiDto?.let { json.encodeToString(it) }
                val timezoneId = forecastDto.timezone.ifBlank { location.timezoneId }

                cacheDao.upsert(
                    WeatherCacheEntity(
                        locationId = locationId,
                        forecastJson = forecastJson,
                        airQualityJson = aqiJson,
                        fetchedAtMillis = nowMillis,
                        timezoneId = timezoneId
                    )
                )

                if (timezoneId != location.timezoneId) {
                    locationDao.updateTimezone(locationId, timezoneId)
                }

                OpenMeteoDomainMapper.mapToWeatherBundle(
                    locationId = locationId,
                    fetchedAtMillis = nowMillis,
                    forecast = forecastDto,
                    airQuality = aqiDto
                )
            }
        }

    suspend fun searchCities(query: String): Result<List<GeocodingResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.length < 2) return@runCatching emptyList()
                val response = geocodingApi.searchLocations(query = trimmed)
                response.results.orEmpty().map { OpenMeteoDomainMapper.mapGeocodingResult(it) }
            }
        }

    suspend fun addLocationFromSearch(result: GeocodingResult): Long = withContext(Dispatchers.IO) {
        val existing = locationDao.getAllOrdered()
        val duplicate = existing.firstOrNull {
            !it.isGps &&
                kotlin.math.abs(it.latitude - result.latitude) < 0.05 &&
                kotlin.math.abs(it.longitude - result.longitude) < 0.05
        }
        if (duplicate != null) {
            preferencesManager.setActiveLocationId(duplicate.id)
            return@withContext duplicate.id
        }

        val nextSortOrder = locationDao.getMaxSortOrder() + 1
        val isFirst = existing.isEmpty()
        val entity = SavedLocationEntity(
            name = result.name,
            adminRegion = result.adminRegion,
            country = result.country,
            latitude = result.latitude,
            longitude = result.longitude,
            elevationMeters = result.elevationMeters,
            timezoneId = result.timezoneId ?: "UTC",
            sortOrder = nextSortOrder,
            isPrimary = isFirst,
            isGps = false
        )
        val newId = locationDao.insert(entity)
        preferencesManager.setActiveLocationId(newId)
        newId
    }

    suspend fun addOrUpdateGpsLocation(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val resolved = deviceLocationProvider.getCurrentDeviceLocation()
                ?: error("Unable to determine device location. Check location services and try again.")

            val existingGps = locationDao.getGpsLocation()
            val allLocations = locationDao.getAllOrdered()
            val id = if (existingGps != null) {
                locationDao.update(
                    existingGps.copy(
                        name = resolved.cityName,
                        adminRegion = resolved.adminRegion,
                        country = resolved.country,
                        latitude = resolved.latitude,
                        longitude = resolved.longitude
                    )
                )
                existingGps.id
            } else {
                val entity = SavedLocationEntity(
                    name = resolved.cityName,
                    adminRegion = resolved.adminRegion,
                    country = resolved.country,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                    elevationMeters = null,
                    timezoneId = java.time.ZoneId.systemDefault().id,
                    sortOrder = 0,
                    isPrimary = allLocations.isEmpty(),
                    isGps = true
                )
                locationDao.insert(entity)
            }
            preferencesManager.setActiveLocationId(id)
            id
        }
    }

    suspend fun deleteLocation(locationId: Long): Pair<SavedLocation?, WeatherCacheEntity?> =
        withContext(Dispatchers.IO) {
            val entity = locationDao.getById(locationId)
            val cache = cacheDao.getByLocationId(locationId)
            if (entity != null) {
                locationDao.deleteById(locationId)
                cacheDao.deleteByLocationId(locationId)
                val remaining = locationDao.getAllOrdered()
                if (entity.isPrimary && remaining.isNotEmpty()) {
                    locationDao.setPrimaryLocation(remaining.first().id)
                }
                if (remaining.isEmpty()) {
                    preferencesManager.setActiveLocationId(null)
                }
            }
            entity?.toDomain() to cache
        }

    suspend fun restoreLocation(location: SavedLocation, cache: WeatherCacheEntity?) =
        withContext(Dispatchers.IO) {
            val restoredId = locationDao.insert(SavedLocationEntity.fromDomain(location))
            if (cache != null) {
                cacheDao.upsert(cache.copy(locationId = restoredId))
            }
            if (location.isPrimary) {
                locationDao.setPrimaryLocation(restoredId)
            }
        }

    suspend fun setPrimaryLocation(locationId: Long) = withContext(Dispatchers.IO) {
        locationDao.setPrimaryLocation(locationId)
        preferencesManager.setActiveLocationId(locationId)
    }

    suspend fun moveLocation(locationId: Long, moveUp: Boolean) = withContext(Dispatchers.IO) {
        val current = locationDao.getAllOrdered().toMutableList()
        val idx = current.indexOfFirst { it.id == locationId }
        if (idx == -1) return@withContext
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in current.indices) return@withContext

        val moved = current.removeAt(idx)
        current.add(targetIdx, moved)

        val reindexed = current.mapIndexed { index, item ->
            item.copy(sortOrder = index)
        }
        locationDao.updateAll(reindexed)
    }

    suspend fun setActiveLocationId(locationId: Long?) {
        preferencesManager.setActiveLocationId(locationId)
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        preferencesManager.setUnitSystem(unitSystem)
    }

    suspend fun setAutoRefreshOnOpen(enabled: Boolean) {
        preferencesManager.setAutoRefreshOnOpen(enabled)
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        preferencesManager.setThemePreference(preference)
    }

    private fun parseCacheEntity(entity: WeatherCacheEntity): WeatherBundle? = runCatching {
        val forecast = json.decodeFromString<ForecastResponseDto>(entity.forecastJson)
        val aqi = entity.airQualityJson?.let {
            runCatching { json.decodeFromString<AirQualityResponseDto>(it) }.getOrNull()
        }
        OpenMeteoDomainMapper.mapToWeatherBundle(
            locationId = entity.locationId,
            fetchedAtMillis = entity.fetchedAtMillis,
            forecast = forecast,
            airQuality = aqi
        )
    }.getOrNull()
}
