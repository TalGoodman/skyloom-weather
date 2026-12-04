package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.repository.WeatherRepository
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LocationsScreen
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.LocationsViewModel
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object LocationsRoute

@Composable
fun SkyloomNavHost(
    repository: WeatherRepository
) {
    val navController = rememberNavController()
    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(repository)
    )

    NavHost(
        navController = navController,
        startDestination = DashboardRoute
    ) {
        composable<DashboardRoute> {
            DashboardScreen(
                viewModel = dashboardViewModel,
                onOpenLocations = {
                    navController.navigate(LocationsRoute) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<LocationsRoute> {
            val locationsViewModel: LocationsViewModel = viewModel(
                factory = LocationsViewModel.factory(repository)
            )
            LocationsScreen(
                viewModel = locationsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
