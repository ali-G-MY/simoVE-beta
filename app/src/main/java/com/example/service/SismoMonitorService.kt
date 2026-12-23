package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.alert.SeismicAlertManager
import com.example.data.local.SismoDatabase
import com.example.data.prefs.AlertPreferences
import com.example.data.remote.EmscApiService
import com.example.data.remote.UsgsApiService
import com.example.data.repository.SismoRepository
import com.example.data.repository.SyncResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Persistent 24/7 foreground service that keeps monitoring Venezuela seismic feeds
 * (USGS + EMSC) even when the app is closed or the screen is turned off.
 */
class SismoMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    private lateinit var preferences: AlertPreferences
    private lateinit var alertManager: SeismicAlertManager
    private lateinit var repository: SismoRepository

    override fun onCreate() {
        super.onCreate()
        preferences = AlertPreferences(this)
        alertManager = SeismicAlertManager(this)
        repository = SismoRepository(
            usgsApi = UsgsApiService.create(),
            emscApi = EmscApiService.create(),
            dao = SismoDatabase.getInstance(this).earthquakeDao()
        )
        createMonitorChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoring()
            return START_NOT_STICKY
        }

        val notification = buildPersistentNotification("Conectando con USGS + EMSC...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        _isRunning.value = true
        startLoop()
        return START_STICKY
    }

    private fun startLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (isActive) {
                val settings = preferences.settings.value
                if (!settings.backgroundMonitorEnabled || !settings.alertsEnabled) {
                    delay(10_000L)
                    continue
                }
                val result = repository.syncVenezuelaEarthquakes(settings)
                when (result) {
                    is SyncResult.Success -> {
                        val magText = String.format("%.1f", settings.minMagnitude)
                        updateNotification(
                            "Activo 24/7 · ${result.activeSources} · Avisando M $magText+ en Venezuela"
                        )
                        result.newlyAlerted?.let { eq ->
                            alertManager.postEarthquakeNotification(eq, settings.selectedCity)
                            alertManager.triggerAlarmFeedback(
                                playSound = settings.soundEnabled,
                                vibrate = settings.vibrationEnabled,
                                magnitude = eq.magnitude
                            )
                        }
                    }
                    is SyncResult.Error -> {
                        updateNotification("Sin red · Reintentando vigilancia en Venezuela...")
                    }
                }
                delay(POLL_INTERVAL_MILLIS)
            }
        }
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createMonitorChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_MONITOR_ID,
                getString(R.string.notification_channel_monitor_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_monitor_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildPersistentNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_MONITOR_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("SismoVE · Vigilancia sísmica 24/7")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildPersistentNotification(statusText))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        _isRunning.value = false
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_MONITOR_ID = "sismove_vigilancia_24_7"
        const val NOTIFICATION_ID = 4201
        const val ACTION_START = "com.example.action.START_MONITOR"
        const val ACTION_STOP = "com.example.action.STOP_MONITOR"
        private const val POLL_INTERVAL_MILLIS = 30_000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, SismoMonitorService::class.java).apply {
                action = ACTION_START
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Restricted on certain OEM battery modes
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SismoMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
