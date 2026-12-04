package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.SavedLocation

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val adminRegion: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double?,
    val timezoneId: String,
    val sortOrder: Int,
    val isPrimary: Boolean,
    val isGps: Boolean
) {
    fun toDomain(): SavedLocation = SavedLocation(
        id = id,
        name = name,
        adminRegion = adminRegion,
        country = country,
        latitude = latitude,
        longitude = longitude,
        elevationMeters = elevationMeters,
        timezoneId = timezoneId,
        sortOrder = sortOrder,
        isPrimary = isPrimary,
        isGps = isGps
    )

    companion object {
        fun fromDomain(location: SavedLocation): SavedLocationEntity = SavedLocationEntity(
            id = location.id,
            name = location.name,
            adminRegion = location.adminRegion,
            country = location.country,
            latitude = location.latitude,
            longitude = location.longitude,
            elevationMeters = location.elevationMeters,
            timezoneId = location.timezoneId,
            sortOrder = location.sortOrder,
            isPrimary = location.isPrimary,
            isGps = location.isGps
        )
    }
}

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val locationId: Long,
    val forecastJson: String,
    val airQualityJson: String?,
    val fetchedAtMillis: Long,
    val timezoneId: String
)
