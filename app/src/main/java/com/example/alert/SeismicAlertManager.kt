package com.example.alert

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.Earthquake
import com.example.data.model.GeoMath
import com.example.data.model.VenezuelanCity
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

class SeismicAlertManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)

    @Volatile
    private var isAlarmPlaying = false
    private val trackLock = Object()
    private var sirenThread: Thread? = null
    private var activeTrack: AudioTrack? = null
    private var previousAlarmVolume: Int? = null
    private var previousMusicVolume: Int? = null

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return

            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                appContext.getString(R.string.notification_channel_alert_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = appContext.getString(R.string.notification_channel_alert_desc)
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 200, 450, 200, 650)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }

            val sensorChannel = NotificationChannel(
                CHANNEL_SENSOR_ID,
                appContext.getString(R.string.notification_channel_sensor_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = appContext.getString(R.string.notification_channel_sensor_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(alertChannel)
            manager.createNotificationChannel(sensorChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postEarthquakeNotification(earthquake: Earthquake, userCity: VenezuelanCity) {
        if (!hasNotificationPermission()) return

        val distKm = earthquake.distanceKmFrom(userCity)
        val distStr = GeoMath.formatDistanceKm(distKm)
        val sSec = GeoMath.formatDurationSeconds(earthquake.estimatedSRemainingSeconds(distKm))

        val title = if (earthquake.isDrill) {
            "SIMULACRO · Alerta Sísmica M ${String.format("%.1f", earthquake.magnitude)}"
        } else {
            "¡ALERTA SÍSMICA! M ${String.format("%.1f", earthquake.magnitude)} en Venezuela"
        }

        val body = if (earthquake.isDrill) {
            "Prueba del sistema. Epicentro simulado a $distStr de ${userCity.name}. No es un sismo real."
        } else {
            "${earthquake.placeSpanish} · A $distStr de ${userCity.name}. Onda S est.: $sSec. ¡Agáchate, cúbrete y sujétate!"
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            earthquake.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext)
                .notify(if (earthquake.isDrill) DRILL_NOTIF_ID else earthquake.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun triggerAlarmFeedback(
        playSound: Boolean,
        vibrate: Boolean,
        magnitude: Double = 5.5
    ) {
        if (vibrate) {
            vibrateUrgentPattern()
        }
        if (playSound) {
            startLoudSirenMelody(magnitude)
        }
    }

    fun stopAlarmFeedback() {
        stopSirenOnly()
        restoreVolumes()
        try {
            getVibrator()?.cancel()
        } catch (_: Exception) {
        }
    }

    /**
     * Temporarily boosts alarm (and media fallback) stream volume to maximum so
     * early-warning alarms are clearly heard even if the phone was lowered.
     */
    private fun boostVolumes() {
        val am = audioManager ?: return
        try {
            if (previousAlarmVolume == null) {
                previousAlarmVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            }
            val maxAlarm = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, maxAlarm, 0)
        } catch (_: SecurityException) {
            // Do Not Disturb may block alarm volume change
        } catch (_: Exception) {
        }

        try {
            if (previousMusicVolume == null) {
                previousMusicVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
            val maxMusic = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            // Keep media volume high too for devices/emulators that route AudioTrack over media
            am.setStreamVolume(AudioManager.STREAM_MUSIC, maxMusic, 0)
        } catch (_: Exception) {
        }
    }

    private fun restoreVolumes() {
        val am = audioManager ?: return
        previousAlarmVolume?.let { prev ->
            try {
                am.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0)
            } catch (_: Exception) {
            }
            previousAlarmVolume = null
        }
        previousMusicVolume?.let { prev ->
            try {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, prev, 0)
            } catch (_: Exception) {
            }
            previousMusicVolume = null
        }
    }

    /**
     * Plays a loud, built-in PCM seismic alert melody / siren directly via AudioTrack.
     * Works 100% offline with zero dependency on device ringtone files or emulators.
     */
    private fun startLoudSirenMelody(magnitude: Double) {
        stopSirenOnly()
        boostVolumes()
        isAlarmPlaying = true

        // Distinct alert melody / urgency pattern per 4-color severity tier
        val melodyNotes: List<Pair<Double, Double>> = when {
            magnitude >= 6.5 -> listOf( // Morado · Mega fuerte: rapid intense high-low siren
                980.0 to 0.16, 1320.0 to 0.16, 980.0 to 0.16, 1320.0 to 0.16,
                880.0 to 0.14, 1480.0 to 0.24, 0.0 to 0.08
            )
            magnitude >= 5.0 -> listOf( // Rojo · Fuerte: classic urgent seismic dual-tone alert
                880.0 to 0.20, 1175.0 to 0.20, 880.0 to 0.20, 1175.0 to 0.20,
                0.0 to 0.12
            )
            magnitude >= 3.5 -> listOf( // Amarillo · Medio: clear rising 3-note warning chime
                659.0 to 0.20, 784.0 to 0.20, 988.0 to 0.28, 0.0 to 0.22
            )
            else -> listOf( // Verde · Suave: distinct audible double-chime notification melody
                587.0 to 0.18, 740.0 to 0.22, 880.0 to 0.26, 0.0 to 0.34
            )
        }

        sirenThread = thread(start = true, name = "SismoVE-Siren") {
            val sampleRate = 44_100
            val pcmPattern = synthesizePattern(melodyNotes, sampleRate)
            val bufferSize = maxOf(
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ),
                pcmPattern.size * 2
            )

            val track = buildAudioTrack(sampleRate, bufferSize) ?: run {
                isAlarmPlaying = false
                return@thread
            }

            try {
                synchronized(trackLock) { activeTrack = track }
                track.play()
                while (isAlarmPlaying && !Thread.currentThread().isInterrupted) {
                    val written = track.write(pcmPattern, 0, pcmPattern.size)
                    if (written <= 0) break
                }
            } catch (_: Exception) {
            } finally {
                synchronized(trackLock) {
                    try {
                        track.stop()
                    } catch (_: Exception) {
                    }
                    try {
                        track.release()
                    } catch (_: Exception) {
                    }
                    if (activeTrack === track) activeTrack = null
                }
            }
        }
    }

    private fun buildAudioTrack(sampleRate: Int, bufferSize: Int): AudioTrack? {
        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun synthesizePattern(notes: List<Pair<Double, Double>>, sampleRate: Int): ShortArray {
        val totalSamples = notes.sumOf { (_, dur) -> (dur * sampleRate).toInt() }
        val output = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, durationSec) in notes) {
            val count = (durationSec * sampleRate).toInt()
            if (freq <= 0.0) {
                cursor += count
                continue
            }
            val fadeSamples = (sampleRate * 0.012).toInt().coerceAtMost(count / 4)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                // Fundamental + slight harmonic overtone so the siren cuts clearly through phone speakers
                val raw = 0.72 * sin(2.0 * PI * freq * t) + 0.28 * sin(2.0 * PI * freq * 2.0 * t)
                val env = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > count - fadeSamples -> (count - i).toDouble() / fadeSamples
                    else -> 1.0
                }
                val sample = (raw * env * 0.92 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                output[cursor + i] = sample.toShort()
            }
            cursor += count
        }
        return output
    }

    private fun stopSirenOnly() {
        isAlarmPlaying = false
        synchronized(trackLock) {
            try {
                activeTrack?.pause()
                activeTrack?.flush()
            } catch (_: Exception) {
            }
        }
        sirenThread?.interrupt()
        sirenThread = null
    }

    private fun vibrateUrgentPattern() {
        try {
            val vibrator = getVibrator() ?: return
            val pattern = longArrayOf(0, 500, 220, 500, 220, 700)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
    }

    fun vibrateLightTick() {
        try {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(45, 110))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(45)
            }
        } catch (_: Exception) {
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    companion object {
        const val CHANNEL_ALERTS_ID = "sismove_alerta_temprana"
        const val CHANNEL_SENSOR_ID = "sismove_sensor_local"
        private const val DRILL_NOTIF_ID = 9901
    }
}
