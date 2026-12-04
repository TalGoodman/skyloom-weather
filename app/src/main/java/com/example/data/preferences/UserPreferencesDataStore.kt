package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "skyloom_user_preferences"
)

class UserPreferencesManager(context: Context) {

    private val dataStore = context.applicationContext.userPreferencesDataStore

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val unitName = prefs[KEY_UNIT_SYSTEM]
        val unit = runCatching { UnitSystem.valueOf(unitName ?: "") }
            .getOrDefault(UnitSystem.METRIC)

        val themeName = prefs[KEY_THEME_PREFERENCE]
        val theme = runCatching { ThemePreference.valueOf(themeName ?: "") }
            .getOrDefault(ThemePreference.SYSTEM)

        UserPreferences(
            unitSystem = unit,
            activeLocationId = prefs[KEY_ACTIVE_LOCATION_ID],
            autoRefreshOnOpen = prefs[KEY_AUTO_REFRESH_ON_OPEN] ?: true,
            themePreference = theme
        )
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { it[KEY_UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun setActiveLocationId(locationId: Long?) {
        dataStore.edit { prefs ->
            if (locationId == null) {
                prefs.remove(KEY_ACTIVE_LOCATION_ID)
            } else {
                prefs[KEY_ACTIVE_LOCATION_ID] = locationId
            }
        }
    }

    suspend fun setAutoRefreshOnOpen(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_REFRESH_ON_OPEN] = enabled }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        dataStore.edit { it[KEY_THEME_PREFERENCE] = preference.name }
    }

    companion object {
        private val KEY_UNIT_SYSTEM = stringPreferencesKey("unit_system")
        private val KEY_ACTIVE_LOCATION_ID = longPreferencesKey("active_location_id")
        private val KEY_AUTO_REFRESH_ON_OPEN = booleanPreferencesKey("auto_refresh_on_open")
        private val KEY_THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    }
}
