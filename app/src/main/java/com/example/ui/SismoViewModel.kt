package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alert.CoarseLocationHelper
import com.example.alert.LocationFetchResult
import com.example.alert.SeismicAlertManager
import com.example.data.local.SismoDatabase
import com.example.data.model.Earthquake
import com.example.data.model.GeoMath
import com.example.data.model.VenezuelanCity
import com.example.data.prefs.AlertPreferences
import com.example.data.prefs.UserAlertSettings
import com.example.data.remote.EmscApiService
import com.example.data.remote.UsgsApiService
import com.example.data.repository.SismoRepository
import com.example.data.repository.SyncResult
import com.example.sensor.SeismicSensorEngine
import com.example.sensor.SensorTelemetry
import com.example.service.SismoMonitorService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination {
    RADAR, SISMOS, ALERTAS, GUIA
}

enum class FeedFilter(val labelEs: String) {
    ALL("Todos"),
    LIGHT("Suave (<3.5)"),
    MAG_3("Medio (3.5+)"),
    MAG_4("Fuerte (5.0+)"),
    NEAR("Cerca (<250 km)")
}

enum class FeedSort(val labelEs: String) {
    RECENT("Recientes"),
    HIGHEST("Mayor mag.")
}

enum class TimeRange(val labelEs: String, val millis: Long) {
    DAY("Hoy / 24 h", 86_400_000L),
    WEEK("7 días", 7L * 86_400_000L),
    MONTH("30 días", 30L * 86_400_000L)
}

enum class SyncStatus {
    INITIALIZING, SYNCING, LIVE, OFFLINE
}

data class SismoUiState(
    val earthquakes: List<Earthquake> = emptyList(),
    val settings: UserAlertSettings = UserAlertSettings(),
    val syncStatus: SyncStatus = SyncStatus.INITIALIZING,
    val activeSources: String = "USGS + EMSC",
    val lastSyncMillis: Long? = null,
    val syncErrorEs: String? = null,
    val nextSyncSeconds: Int = 15,
    val feedFilter: FeedFilter = FeedFilter.ALL,
    val feedSort: FeedSort = FeedSort.RECENT,
    val timeRange: TimeRange = TimeRange.MONTH,
    val selectedEventId: String? = null,
    val detailEarthquake: Earthquake? = null,
    val activeAlert: Earthquake? = null,
    val isAlertMuted: Boolean = false,
    val sensorTelemetry: SensorTelemetry = SensorTelemetry(),
    val hasNotificationPermission: Boolean = true,
    val bannerMessageEs: String? = null,
    val showCityPicker: Boolean = false
)

class SismoViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = AlertPreferences(application)
    private val alertManager = SeismicAlertManager(application)
    private val sensorEngine = SeismicSensorEngine(application)
    private val repository = SismoRepository(
        usgsApi = UsgsApiService.create(),
        emscApi = EmscApiService.create(),
        dao = SismoDatabase.getInstance(application).earthquakeDao()
    )

    private val _syncStatus = MutableStateFlow(SyncStatus.INITIALIZING)
    private val _activeSources = MutableStateFlow("USGS + EMSC")
    private val _lastSyncMillis = MutableStateFlow<Long?>(null)
    private val _syncErrorEs = MutableStateFlow<String?>(null)
    private val _nextSyncSeconds = MutableStateFlow(SYNC_INTERVAL_SECONDS)
    private val _feedFilter = MutableStateFlow(FeedFilter.ALL)
    private val _feedSort = MutableStateFlow(FeedSort.RECENT)
    private val _timeRange = MutableStateFlow(TimeRange.MONTH)
    private val _selectedEventId = MutableStateFlow<String?>(null)
    private val _detailEarthquake = MutableStateFlow<Earthquake?>(null)
    private val _activeAlert = MutableStateFlow<Earthquake?>(null)
    private val _isAlertMuted = MutableStateFlow(false)
    private val _hasNotifPerm = MutableStateFlow(alertManager.hasNotificationPermission())
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _showCityPicker = MutableStateFlow(false)

    private var pollingJob: Job? = null

    private data class SyncMeta(
        val status: SyncStatus,
        val sources: String,
        val lastSync: Long?,
        val error: String?,
        val nextSec: Int
    )

    private data class FeedPrefs(
        val filter: FeedFilter,
        val sort: FeedSort,
        val range: TimeRange,
        val selectedId: String?,
        val detail: Earthquake?
    )

    private data class OverlayState(
        val activeAlert: Earthquake?,
        val isMuted: Boolean,
        val hasNotifPerm: Boolean,
        val banner: String?,
        val showCityPicker: Boolean
    )

    private val syncMetaFlow = combine(
        _syncStatus, _activeSources, _lastSyncMillis, _syncErrorEs, _nextSyncSeconds
    ) { s, src, l, e, n -> SyncMeta(s, src, l, e, n) }

    private val feedPrefsFlow = combine(
        _feedFilter, _feedSort, _timeRange, _selectedEventId, _detailEarthquake
    ) { f, so, r, sel, det -> FeedPrefs(f, so, r, sel, det) }

    private val overlayFlow = combine(
        _activeAlert, _isAlertMuted, _hasNotifPerm, _bannerMessage, _showCityPicker
    ) { al, m, p, b, c -> OverlayState(al, m, p, b, c) }

    val uiState: StateFlow<SismoUiState> = combine(
        combine(repository.earthquakes, preferences.settings, sensorEngine.telemetry) { q, st, t ->
            Triple(q, st, t)
        },
        combine(syncMetaFlow, feedPrefsFlow, overlayFlow) { sm, fp, ov ->
            Triple(sm, fp, ov)
        }
    ) { data, ui ->
        val (quakes, settings, telemetry) = data
        val (syncMeta, feedPrefs, overlay) = ui
        SismoUiState(
            earthquakes = quakes,
            settings = settings,
            syncStatus = syncMeta.status,
            activeSources = syncMeta.sources,
            lastSyncMillis = syncMeta.lastSync,
            syncErrorEs = syncMeta.error,
            nextSyncSeconds = syncMeta.nextSec,
            feedFilter = feedPrefs.filter,
            feedSort = feedPrefs.sort,
            timeRange = feedPrefs.range,
            selectedEventId = feedPrefs.selectedId ?: quakes.firstOrNull()?.id,
            detailEarthquake = feedPrefs.detail,
            activeAlert = overlay.activeAlert,
            isAlertMuted = overlay.isMuted,
            sensorTelemetry = telemetry,
            hasNotificationPermission = overlay.hasNotifPerm,
            bannerMessageEs = overlay.banner,
            showCityPicker = overlay.showCityPicker
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SismoUiState(
            settings = preferences.settings.value,
            hasNotificationPermission = alertManager.hasNotificationPermission()
        )
    )

    init {
        sensorEngine.setSensitivityThreshold(preferences.settings.value.sensorSensitivity)
        sensorEngine.setOnTremorDetected { peak ->
            if (preferences.settings.value.vibrationEnabled) {
                alertManager.vibrateLightTick()
            }
            _bannerMessage.value = "El sensor local detectó vibración sostenida (${String.format("%.2f", peak)} m/s²). Verifica si sientes movimiento."
        }
        if (preferences.settings.value.localSensorEnabled) {
            sensorEngine.start()
        }
        if (preferences.settings.value.alertsEnabled && preferences.settings.value.backgroundMonitorEnabled) {
            SismoMonitorService.start(application)
        }
        startPollingLoop()
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            syncNow(silent = false)
            while (true) {
                for (sec in SYNC_INTERVAL_SECONDS downTo 1) {
                    _nextSyncSeconds.value = sec
                    delay(1000L)
                }
                syncNow(silent = true)
            }
        }
    }

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent || _syncStatus.value == SyncStatus.INITIALIZING) {
                _syncStatus.value = SyncStatus.SYNCING
            }
            val result = repository.syncVenezuelaEarthquakes(preferences.settings.value)
            when (result) {
                is SyncResult.Success -> {
                    _syncStatus.value = SyncStatus.LIVE
                    _activeSources.value = result.activeSources
                    _lastSyncMillis.value = result.syncedAtMillis
                    _syncErrorEs.value = null
                    _nextSyncSeconds.value = SYNC_INTERVAL_SECONDS
                    result.newlyAlerted?.let { eq ->
                        triggerAlert(eq)
                    }
                }
                is SyncResult.Error -> {
                    _syncStatus.value = SyncStatus.OFFLINE
                    _syncErrorEs.value = result.messageEs
                    _nextSyncSeconds.value = SYNC_INTERVAL_SECONDS
                }
            }
        }
    }

    private fun triggerAlert(earthquake: Earthquake) {
        val settings = preferences.settings.value
        _activeAlert.value = earthquake
        _isAlertMuted.value = false
        alertManager.postEarthquakeNotification(earthquake, settings.selectedCity)
        alertManager.triggerAlarmFeedback(
            playSound = settings.soundEnabled,
            vibrate = settings.vibrationEnabled,
            magnitude = earthquake.magnitude
        )
    }

    fun runDrillAlert(magnitude: Double = 5.4) {
        val settings = preferences.settings.value
        val drillEvent = GeoMath.createDrillEarthquake(settings.selectedCity, magnitude)
        triggerAlert(drillEvent)
    }

    fun muteActiveAlert() {
        _isAlertMuted.value = true
        alertManager.stopAlarmFeedback()
    }

    fun dismissActiveAlert() {
        alertManager.stopAlarmFeedback()
        _activeAlert.value = null
        _isAlertMuted.value = false
    }

    fun onForeground() {
        _hasNotifPerm.value = alertManager.hasNotificationPermission()
        if (preferences.settings.value.localSensorEnabled) {
            sensorEngine.start()
        }
    }

    fun onBackground() {
        sensorEngine.stop()
    }

    fun refreshNotificationPermissionStatus() {
        _hasNotifPerm.value = alertManager.hasNotificationPermission()
        preferences.markNotificationsRequested()
    }

    fun setFeedFilter(filter: FeedFilter) {
        _feedFilter.value = filter
    }

    fun setFeedSort(sort: FeedSort) {
        _feedSort.value = sort
    }

    fun setTimeRange(range: TimeRange) {
        _timeRange.value = range
    }

    fun selectMapEvent(id: String) {
        _selectedEventId.value = id
    }

    fun openEventDetail(earthquake: Earthquake) {
        _selectedEventId.value = earthquake.id
        _detailEarthquake.value = earthquake
    }

    fun closeEventDetail() {
        _detailEarthquake.value = null
    }

    fun openCityPicker() {
        _showCityPicker.value = true
    }

    fun closeCityPicker() {
        _showCityPicker.value = false
    }

    fun selectCity(city: VenezuelanCity) {
        preferences.selectCity(city)
        _showCityPicker.value = false
        _bannerMessage.value = "Ubicación de alerta fijada en ${city.name}, ${city.state}."
    }

    fun applyGpsLocation() {
        when (val res = CoarseLocationHelper.readLastKnownCoarseLocation(getApplication())) {
            is LocationFetchResult.InsideVenezuela -> {
                preferences.setGpsLocation(res.lat, res.lon)
                _showCityPicker.value = false
                _bannerMessage.value = "Ubicación GPS actualizada dentro de Venezuela."
            }
            is LocationFetchResult.OutsideVenezuela -> {
                _bannerMessage.value = "Tu GPS está fuera de Venezuela. Elige una ciudad venezolana para recibir alertas locales."
            }
            is LocationFetchResult.PermissionDenied -> {
                _bannerMessage.value = "Permiso de ubicación aproximada no concedido."
            }
            is LocationFetchResult.Unavailable -> {
                _bannerMessage.value = "No se pudo obtener ubicación ahora. Selecciona tu ciudad en Venezuela."
            }
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        preferences.setAlertsEnabled(enabled)
        if (enabled && preferences.settings.value.backgroundMonitorEnabled) {
            SismoMonitorService.start(getApplication())
        } else {
            SismoMonitorService.stop(getApplication())
        }
    }

    fun setBackgroundMonitorEnabled(enabled: Boolean) {
        preferences.setBackgroundMonitorEnabled(enabled)
        if (enabled && preferences.settings.value.alertsEnabled) {
            SismoMonitorService.start(getApplication())
            _bannerMessage.value = "Vigilancia 24/7 activada incluso con la app cerrada."
        } else {
            SismoMonitorService.stop(getApplication())
            _bannerMessage.value = "Vigilancia en segundo plano pausada."
        }
    }

    fun setMinMagnitude(mag: Double) {
        preferences.setMinMagnitude(mag)
    }

    fun setAlertRadiusKm(km: Int) {
        preferences.setAlertRadiusKm(km)
    }

    fun setSoundEnabled(enabled: Boolean) {
        preferences.setSoundEnabled(enabled)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        preferences.setVibrationEnabled(enabled)
    }

    fun setLocalSensorEnabled(enabled: Boolean) {
        preferences.setLocalSensorEnabled(enabled)
        if (enabled) sensorEngine.start() else sensorEngine.stop()
    }

    fun setSensorSensitivity(threshold: Float) {
        preferences.setSensorSensitivity(threshold)
        sensorEngine.setSensitivityThreshold(threshold)
    }

    fun setShowFaultLines(show: Boolean) {
        preferences.setShowFaultLines(show)
    }

    fun toggleKitItem(itemId: String) {
        preferences.toggleKitItem(itemId)
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        sensorEngine.stop()
        alertManager.stopAlarmFeedback()
        pollingJob?.cancel()
    }

    companion object {
        private const val SYNC_INTERVAL_SECONDS = 15
    }
}
