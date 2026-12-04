package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedLocationEntity::class, WeatherCacheEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SkyloomDatabase : RoomDatabase() {
    abstract fun savedLocationDao(): SavedLocationDao
    abstract fun weatherCacheDao(): WeatherCacheDao

    companion object {
        fun build(context: Context): SkyloomDatabase = Room.databaseBuilder(
            context.applicationContext,
            SkyloomDatabase::class.java,
            "skyloom_weather.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }
}
