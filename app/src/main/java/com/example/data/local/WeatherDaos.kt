package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLocationDao {

    @Query("SELECT * FROM saved_locations ORDER BY isPrimary DESC, sortOrder ASC, id ASC")
    fun observeAllOrdered(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations ORDER BY isPrimary DESC, sortOrder ASC, id ASC")
    suspend fun getAllOrdered(): List<SavedLocationEntity>

    @Query("SELECT * FROM saved_locations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavedLocationEntity?

    @Query("SELECT * FROM saved_locations WHERE isGps = 1 LIMIT 1")
    suspend fun getGpsLocation(): SavedLocationEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM saved_locations")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedLocationEntity): Long

    @Update
    suspend fun update(entity: SavedLocationEntity)

    @Update
    suspend fun updateAll(entities: List<SavedLocationEntity>)

    @Query("DELETE FROM saved_locations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE saved_locations SET isPrimary = 0")
    suspend fun clearAllPrimary()

    @Query("UPDATE saved_locations SET isPrimary = 1 WHERE id = :id")
    suspend fun markPrimary(id: Long)

    @Transaction
    suspend fun setPrimaryLocation(id: Long) {
        clearAllPrimary()
        markPrimary(id)
    }

    @Query("UPDATE saved_locations SET timezoneId = :timezoneId WHERE id = :id")
    suspend fun updateTimezone(id: Long, timezoneId: String)
}

@Dao
interface WeatherCacheDao {

    @Query("SELECT * FROM weather_cache WHERE locationId = :locationId LIMIT 1")
    fun observeByLocationId(locationId: Long): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache")
    fun observeAll(): Flow<List<WeatherCacheEntity>>

    @Query("SELECT * FROM weather_cache WHERE locationId = :locationId LIMIT 1")
    suspend fun getByLocationId(locationId: Long): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeatherCacheEntity)

    @Query("DELETE FROM weather_cache WHERE locationId = :locationId")
    suspend fun deleteByLocationId(locationId: Long)
}
