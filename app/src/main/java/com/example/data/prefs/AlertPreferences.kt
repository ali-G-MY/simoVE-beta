package com.example.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.VenezuelaGeoData
import com.example.data.model.VenezuelanCity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserAlertSettings(
    val alertsEnabled: Boolean = true,
    val minMagnitude: Double = 2.0,
    val alertRadiusKm: Int = 1200,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val localSensorEnabled: Boolean = true,
    val sensorSensitivity: Float = 0.65f, // 0.35 (alta) .. 1.5 (baja) m/s² threshold
    val showFaultLines: Boolean = true,
    val backgroundMonitorEnabled: Boolean = true,
    val selectedCity: VenezuelanCity = VenezuelaGeoData.defaultCity,
    val checkedKitItems: Set<String> = emptySet(),
    val hasRequestedNotifications: Boolean = false
)

class AlertPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("sismove_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserAlertSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserAlertSettings {
        val cityId = prefs.getString(KEY_CITY_ID, VenezuelaGeoData.defaultCity.id)
        val useGps = prefs.getBoolean(KEY_USE_GPS, false)
        val city = if (useGps) {
            val lat = prefs.getFloat(KEY_GPS_LAT, VenezuelaGeoData.defaultCity.lat.toFloat()).toDouble()
            val lon = prefs.getFloat(KEY_GPS_LON, VenezuelaGeoData.defaultCity.lon.toFloat()).toDouble()
            val nearest = VenezuelaGeoData.nearestCity(lat, lon)
            VenezuelanCity(
                id = "gps",
                name = "Mi ubicación (${nearest.name})",
                state = nearest.state,
                shortCode = "GPS",
                lat = lat,
                lon = lon,
                isGps = true
            )
        } else {
            VenezuelaGeoData.cities.find { it.id == cityId } ?: VenezuelaGeoData.defaultCity
        }
        return UserAlertSettings(
            alertsEnabled = prefs.getBoolean(KEY_ALERTS_ENABLED, true),
            minMagnitude = prefs.getFloat(KEY_MIN_MAG, 2.0f).toDouble(),
            alertRadiusKm = prefs.getInt(KEY_RADIUS_KM, 1200),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            localSensorEnabled = prefs.getBoolean(KEY_LOCAL_SENSOR, true),
            sensorSensitivity = prefs.getFloat(KEY_SENSOR_THRESHOLD, 0.65f),
            showFaultLines = prefs.getBoolean(KEY_SHOW_FAULTS, true),
            backgroundMonitorEnabled = prefs.getBoolean(KEY_BG_MONITOR, true),
            selectedCity = city,
            checkedKitItems = prefs.getStringSet(KEY_CHECKED_KIT, emptySet())?.toSet() ?: emptySet(),
            hasRequestedNotifications = prefs.getBoolean(KEY_REQ_NOTIF, false)
        )
    }

    fun setAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(alertsEnabled = enabled)
    }

    fun setMinMagnitude(mag: Double) {
        prefs.edit().putFloat(KEY_MIN_MAG, mag.toFloat()).apply()
        _settings.value = _settings.value.copy(minMagnitude = mag)
    }

    fun setAlertRadiusKm(km: Int) {
        prefs.edit().putInt(KEY_RADIUS_KM, km).apply()
        _settings.value = _settings.value.copy(alertRadiusKm = km)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        _settings.value = _settings.value.copy(soundEnabled = enabled)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATION, enabled).apply()
        _settings.value = _settings.value.copy(vibrationEnabled = enabled)
    }

    fun setLocalSensorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCAL_SENSOR, enabled).apply()
        _settings.value = _settings.value.copy(localSensorEnabled = enabled)
    }

    fun setSensorSensitivity(threshold: Float) {
        prefs.edit().putFloat(KEY_SENSOR_THRESHOLD, threshold).apply()
        _settings.value = _settings.value.copy(sensorSensitivity = threshold)
    }

    fun setShowFaultLines(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_FAULTS, show).apply()
        _settings.value = _settings.value.copy(showFaultLines = show)
    }

    fun setBackgroundMonitorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BG_MONITOR, enabled).apply()
        _settings.value = _settings.value.copy(backgroundMonitorEnabled = enabled)
    }

    fun selectCity(city: VenezuelanCity) {
        prefs.edit()
            .putBoolean(KEY_USE_GPS, false)
            .putString(KEY_CITY_ID, city.id)
            .apply()
        _settings.value = _settings.value.copy(selectedCity = city)
    }

    fun setGpsLocation(lat: Double, lon: Double) {
        val nearest = VenezuelaGeoData.nearestCity(lat, lon)
        val gpsCity = VenezuelanCity(
            id = "gps",
            name = "Mi ubicación (${nearest.name})",
            state = nearest.state,
            shortCode = "GPS",
            lat = lat,
            lon = lon,
            isGps = true
        )
        prefs.edit()
            .putBoolean(KEY_USE_GPS, true)
            .putFloat(KEY_GPS_LAT, lat.toFloat())
            .putFloat(KEY_GPS_LON, lon.toFloat())
            .apply()
        _settings.value = _settings.value.copy(selectedCity = gpsCity)
    }

    fun toggleKitItem(itemId: String) {
        val current = _settings.value.checkedKitItems.toMutableSet()
        if (!current.add(itemId)) current.remove(itemId)
        prefs.edit().putStringSet(KEY_CHECKED_KIT, current).apply()
        _settings.value = _settings.value.copy(checkedKitItems = current)
    }

    fun markNotificationsRequested() {
        prefs.edit().putBoolean(KEY_REQ_NOTIF, true).apply()
        _settings.value = _settings.value.copy(hasRequestedNotifications = true)
    }

    companion object {
        private const val KEY_ALERTS_ENABLED = "alerts_enabled"
        private const val KEY_MIN_MAG = "min_mag"
        private const val KEY_RADIUS_KM = "radius_km"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_LOCAL_SENSOR = "local_sensor_enabled"
        private const val KEY_SENSOR_THRESHOLD = "sensor_threshold"
        private const val KEY_SHOW_FAULTS = "show_faults"
        private const val KEY_BG_MONITOR = "bg_monitor_24_7"
        private const val KEY_CITY_ID = "city_id"
        private const val KEY_USE_GPS = "use_gps"
        private const val KEY_GPS_LAT = "gps_lat"
        private const val KEY_GPS_LON = "gps_lon"
        private const val KEY_CHECKED_KIT = "checked_kit"
        private const val KEY_REQ_NOTIF = "req_notif"
    }
}
