package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.UserPreferences
import com.example.ui.navigation.SkyloomNavHost
import com.example.ui.theme.SkyloomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as SkyloomApplication).container

        setContent {
            val preferences by appContainer.preferencesManager.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            SkyloomTheme(themePreference = preferences.themePreference) {
                SkyloomNavHost(repository = appContainer.weatherRepository)
            }
        }
    }
}
