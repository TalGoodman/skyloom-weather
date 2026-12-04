package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.SavedLocation
import com.example.domain.util.UnitConverter
import com.example.ui.components.AtmosphericBentoGrid
import com.example.ui.components.CurrentConditionsHeroCard
import com.example.ui.components.DashboardSkeletonShimmer
import com.example.ui.components.HourlyForecastStrip
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.OpenMeteoAttribution
import com.example.ui.components.UnifiedTimeHorizonSection
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.DashboardViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenLocations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCitySwitcherMenu by remember { mutableStateOf(false) }
    var locationPermissionDenied by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Automatic refresh on every app open / return to foreground
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.onAppForeground()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            locationPermissionDenied = false
            viewModel.useCurrentGpsLocation()
        } else {
            locationPermissionDenied = true
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.dismissError()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onOpenLocations,
                            modifier = Modifier.testTag("open_locations_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationCity,
                                contentDescription = stringResource(R.string.nav_locations)
                            )
                        }
                    },
                    title = {
                        if (uiState.savedLocations.isEmpty()) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        } else {
                            Box {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showCitySwitcherMenu = true }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("city_switcher_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = uiState.activeLocation?.name ?: stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (uiState.savedLocations.size > 1) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Switch city",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (uiState.savedLocations.size > 1) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            uiState.savedLocations.forEachIndexed { idx, _ ->
                                                val isActive = idx == uiState.activeLocationIndex
                                                Box(
                                                    modifier = Modifier
                                                        .size(
                                                            width = if (isActive) 14.dp else 5.dp,
                                                            height = 5.dp
                                                        )
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isActive) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.outlineVariant
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }

                                DropdownMenu(
                                    expanded = showCitySwitcherMenu,
                                    onDismissRequest = { showCitySwitcherMenu = false }
                                ) {
                                    uiState.savedLocations.forEach { loc ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (loc.isGps) "${loc.name} (GPS)" else loc.name,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            },
                                            onClick = {
                                                showCitySwitcherMenu = false
                                                viewModel.onPageSelected(loc.id)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Manage Locations…",
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AddLocationAlt,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            showCitySwitcherMenu = false
                                            onOpenLocations()
                                        }
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.nav_settings)
                            )
                        }
                    }
                )

                // Subtle non-blocking top linear progress indicator during refresh
                AnimatedVisibility(
                    visible = uiState.isRefreshingAny,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .testTag("top_refresh_progress")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoadingInitial -> {
                    DashboardSkeletonShimmer()
                }
                uiState.savedLocations.isEmpty() -> {
                    FirstLaunchOnboardingView(
                        isResolvingGps = uiState.isResolvingGps,
                        permissionDenied = locationPermissionDenied,
                        onRequestGps = {
                            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        onSearchCities = onOpenLocations
                    )
                }
                else -> {
                    MultiLocationWeatherPager(
                        uiState = uiState,
                        onPageChanged = { locationId -> viewModel.onPageSelected(locationId) },
                        onRefresh = { locationId -> viewModel.refreshLocation(locationId) },
                        onSelectTab = viewModel::selectHorizonTab,
                        onToggleDayExpand = viewModel::toggleDayExpanded
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            preferences = uiState.preferences,
            onDismiss = { showSettingsSheet = false },
            onSelectUnit = viewModel::setUnitSystem,
            onToggleAutoRefresh = viewModel::setAutoRefreshOnOpen,
            onSelectTheme = viewModel::setThemePreference
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiLocationWeatherPager(
    uiState: DashboardUiState,
    onPageChanged: (Long) -> Unit,
    onRefresh: (Long) -> Unit,
    onSelectTab: (com.example.domain.model.WeatherHorizonTab) -> Unit,
    onToggleDayExpand: (String) -> Unit
) {
    val locations = uiState.savedLocations
    val pagerState = rememberPagerState(
        initialPage = uiState.activeLocationIndex.coerceIn(0, (locations.size - 1).coerceAtLeast(0)),
        pageCount = { locations.size }
    )

    // Keep pager synced when activeLocationId changes via LocationsScreen or Dropdown
    LaunchedEffect(uiState.activeLocationIndex, locations.size) {
        val target = uiState.activeLocationIndex.coerceIn(0, (locations.size - 1).coerceAtLeast(0))
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Notify ViewModel when user swipes between pages
    LaunchedEffect(pagerState, locations) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                locations.getOrNull(page)?.let { loc ->
                    onPageChanged(loc.id)
                }
            }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("locations_horizontal_pager")
    ) { page ->
        val location = locations.getOrNull(page) ?: return@HorizontalPager
        val bundle = uiState.weatherByLocationId[location.id]
        val isRefreshingThis = location.id in uiState.refreshingLocationIds

        PullToRefreshBox(
            isRefreshing = isRefreshingThis && bundle != null,
            onRefresh = { onRefresh(location.id) },
            modifier = Modifier.fillMaxSize()
        ) {
            if (bundle == null) {
                if (isRefreshingThis) {
                    DashboardSkeletonShimmer()
                } else {
                    EmptyLocationRetryView(
                        location = location,
                        onRetry = { onRefresh(location.id) }
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (uiState.isOffline) {
                            item(key = "offline_banner") {
                                val updatedStr = remember(bundle.fetchedAtMillis, bundle.timezoneId) {
                                    UnitConverter.formatUpdatedTimestamp(
                                        bundle.fetchedAtMillis,
                                        bundle.timezoneId
                                    )
                                }
                                OfflineStatusBanner(
                                    lastUpdatedText = updatedStr,
                                    onRetry = { onRefresh(location.id) }
                                )
                            }
                        }

                        item(key = "hero_${location.id}") {
                            CurrentConditionsHeroCard(
                                location = location,
                                bundle = bundle,
                                unitSystem = uiState.preferences.unitSystem
                            )
                        }

                        item(key = "hourly_${location.id}") {
                            HourlyForecastStrip(
                                bundle = bundle,
                                unitSystem = uiState.preferences.unitSystem
                            )
                        }

                        item(key = "horizon_${location.id}") {
                            UnifiedTimeHorizonSection(
                                bundle = bundle,
                                unitSystem = uiState.preferences.unitSystem,
                                selectedTab = uiState.selectedHorizonTab,
                                expandedDayIso = uiState.expandedDayIso,
                                onSelectTab = onSelectTab,
                                onToggleDayExpand = onToggleDayExpand
                            )
                        }

                        item(key = "metrics_${location.id}") {
                            AtmosphericBentoGrid(
                                bundle = bundle,
                                unitSystem = uiState.preferences.unitSystem
                            )
                        }

                        // Open-Meteo's CC BY 4.0 terms ask for a link next to the displayed data.
                        item(key = "attribution_${location.id}") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                OpenMeteoAttribution()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FirstLaunchOnboardingView(
    isResolvingGps: Boolean,
    permissionDenied: Boolean,
    onRequestGps: () -> Unit,
    onSearchCities: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("onboarding_container"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_weather_onboarding_1796390834156),
            contentDescription = "Atmospheric sky horizon illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(210.dp)
                .clip(MaterialTheme.shapes.large)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 460.dp)
        )

        Spacer(modifier = Modifier.height(26.dp))

        Button(
            onClick = onRequestGps,
            enabled = !isResolvingGps,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .height(52.dp)
                .testTag("onboarding_gps_button")
        ) {
            if (isResolvingGps) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Locating…")
            } else {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_use_gps))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onSearchCities,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .height(52.dp)
                .testTag("onboarding_search_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_add_city))
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (permissionDenied) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.widthIn(max = 400.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_permission_denied),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Text(
                text = stringResource(R.string.onboarding_gps_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 380.dp)
            )
        }
    }
}

@Composable
private fun EmptyLocationRetryView(
    location: SavedLocation,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = location.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No cached weather data yet. Connect to the internet to fetch the 15-day forecast.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag("empty_retry_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_retry))
        }
    }
}
