package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppDestination
import com.example.ui.SismoViewModel
import com.example.ui.screens.AlertaEmergenciaOverlay
import com.example.ui.screens.AlertasScreen
import com.example.ui.screens.CityPickerSheet
import com.example.ui.screens.EventDetailSheet
import com.example.ui.screens.GuiaScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SismosFeedScreen
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SismoVETheme
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealSafe
import com.example.ui.theme.TealSafeContainer

class MainActivity : ComponentActivity() {
    private val viewModel: SismoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SismoVETheme {
                SismoVEApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavTabItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavTabItem(
        destination = AppDestination.RADAR,
        labelRes = R.string.nav_radar,
        selectedIcon = Icons.Filled.Radar,
        unselectedIcon = Icons.Outlined.Radar,
        testTag = "nav_tab_radar"
    ),
    NavTabItem(
        destination = AppDestination.SISMOS,
        labelRes = R.string.nav_sismos,
        selectedIcon = Icons.Filled.List,
        unselectedIcon = Icons.Outlined.List,
        testTag = "nav_tab_sismos"
    ),
    NavTabItem(
        destination = AppDestination.ALERTAS,
        labelRes = R.string.nav_alertas,
        selectedIcon = Icons.Filled.NotificationsActive,
        unselectedIcon = Icons.Outlined.NotificationsActive,
        testTag = "nav_tab_alertas"
    ),
    NavTabItem(
        destination = AppDestination.GUIA,
        labelRes = R.string.nav_guia,
        selectedIcon = Icons.Filled.HealthAndSafety,
        unselectedIcon = Icons.Outlined.HealthAndSafety,
        testTag = "nav_tab_guia"
    )
)

@Composable
private fun SismoVEApp(viewModel: SismoViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by remember { mutableStateOf(AppDestination.RADAR) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Lifecycle binding for battery-friendly hardware sensor start/stop
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onForeground()
                Lifecycle.Event.ON_PAUSE -> viewModel.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back from secondary tabs returns to Radar home
    if (currentDestination != AppDestination.RADAR &&
        uiState.detailEarthquake == null &&
        !uiState.showCityPicker &&
        uiState.activeAlert == null
    ) {
        BackHandler { currentDestination = AppDestination.RADAR }
    }

    // Runtime permission launchers (Play-compliant)
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshNotificationPermissionStatus()
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.applyGpsLocation()
        }
    }

    // Request POST_NOTIFICATIONS cleanly once on Android 13+
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !uiState.hasNotificationPermission &&
            !uiState.settings.hasRequestedNotifications
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Show user feedback banners cleanly
    LaunchedEffect(uiState.bannerMessageEs) {
        val msg = uiState.bannerMessageEs ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = SlateSurface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = SlateBorder,
                        shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp)
                    )
                ) {
                    navItems.forEach { item ->
                        val selected = currentDestination == item.destination
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentDestination = item.destination },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(item.labelRes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TealSafe,
                                selectedTextColor = TealSafe,
                                indicatorColor = TealSafeContainer,
                                unselectedIconColor = InkSecondary,
                                unselectedTextColor = InkSecondary
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "main_tab_transition",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { destination ->
                when (destination) {
                    AppDestination.RADAR -> RadarScreen(
                        uiState = uiState,
                        onRefresh = { viewModel.syncNow() },
                        onOpenCityPicker = { viewModel.openCityPicker() },
                        onToggleFaultLines = { viewModel.setShowFaultLines(it) },
                        onToggleLocalSensor = { viewModel.setLocalSensorEnabled(it) },
                        onSelectMapEvent = { eq -> viewModel.selectMapEvent(eq.id) },
                        onOpenEventDetail = { eq -> viewModel.openEventDetail(eq) },
                        onOpenAllEvents = { currentDestination = AppDestination.SISMOS },
                        onQuickDrill = { viewModel.runDrillAlert() }
                    )

                    AppDestination.SISMOS -> SismosFeedScreen(
                        uiState = uiState,
                        onSetFilter = { viewModel.setFeedFilter(it) },
                        onSetSort = { viewModel.setFeedSort(it) },
                        onSetTimeRange = { viewModel.setTimeRange(it) },
                        onRefresh = { viewModel.syncNow() },
                        onOpenEventDetail = { eq -> viewModel.openEventDetail(eq) }
                    )

                    AppDestination.ALERTAS -> AlertasScreen(
                        uiState = uiState,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onToggleAlerts = { viewModel.setAlertsEnabled(it) },
                        onToggleBackgroundMonitor = { viewModel.setBackgroundMonitorEnabled(it) },
                        onChangeMinMagnitude = { viewModel.setMinMagnitude(it) },
                        onChangeRadiusKm = { viewModel.setAlertRadiusKm(it) },
                        onToggleSound = { viewModel.setSoundEnabled(it) },
                        onToggleVibration = { viewModel.setVibrationEnabled(it) },
                        onToggleLocalSensor = { viewModel.setLocalSensorEnabled(it) },
                        onChangeSensorSensitivity = { viewModel.setSensorSensitivity(it) },
                        onOpenCityPicker = { viewModel.openCityPicker() },
                        onRunDrill = { mag -> viewModel.runDrillAlert(mag) }
                    )

                    AppDestination.GUIA -> GuiaScreen(
                        checkedKitItems = uiState.settings.checkedKitItems,
                        onToggleKitItem = { viewModel.toggleKitItem(it) }
                    )
                }
            }
        }

        // Detail Bottom Sheet
        uiState.detailEarthquake?.let { eq ->
            EventDetailSheet(
                earthquake = eq,
                userCity = uiState.settings.selectedCity,
                onDismiss = { viewModel.closeEventDetail() }
            )
        }

        // City / GPS Picker Bottom Sheet
        if (uiState.showCityPicker) {
            CityPickerSheet(
                selectedCity = uiState.settings.selectedCity,
                onSelectCity = { viewModel.selectCity(it) },
                onUseGps = {
                    locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                onDismiss = { viewModel.closeCityPicker() }
            )
        }

        // Full-Screen Emergency Early-Warning Alert Overlay
        AnimatedVisibility(
            visible = uiState.activeAlert != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.activeAlert?.let { alertEq ->
                AlertaEmergenciaOverlay(
                    earthquake = alertEq,
                    userCity = uiState.settings.selectedCity,
                    isMuted = uiState.isAlertMuted,
                    onMute = { viewModel.muteActiveAlert() },
                    onDismiss = { viewModel.dismissActiveAlert() }
                )
            }
        }
    }
}
