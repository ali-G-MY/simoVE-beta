package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class SensorTelemetry(
    val isAvailable: Boolean = false,
    val isMonitoring: Boolean = false,
    val samples: List<Float> = List(72) { 0f },
    val currentMagnitudeMs2: Float = 0f,
    val peakRecentMs2: Float = 0f,
    val tremorDetected: Boolean = false,
    val statusLabelEs: String = "En espera",
    val sensorTypeLabel: String = "Acelerómetro"
)

class SeismicSensorEngine(context: Context) : SensorEventListener {
    private val sensorManager = context.applicationContext.getSystemService(SensorManager::class.java)
    private val linearAccel: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val fallbackAccel: Sensor? = if (linearAccel == null) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    } else {
        null
    }
    private val activeSensor: Sensor? = linearAccel ?: fallbackAccel
    private val usingLinearAccel: Boolean = linearAccel != null

    private val _telemetry = MutableStateFlow(
        SensorTelemetry(
            isAvailable = activeSensor != null,
            sensorTypeLabel = if (usingLinearAccel) "Aceleración lineal" else "Acelerómetro (filtro HP)"
        )
    )
    val telemetry: StateFlow<SensorTelemetry> = _telemetry.asStateFlow()

    private val ringBuffer = FloatArray(72)
    private var gravity = FloatArray(3)
    private var consecutiveAboveThreshold = 0
    private var lastUiUpdateMillis = 0L
    private var lastTriggerMillis = 0L
    private var currentThreshold = 0.65f
    private var peakRecent = 0f
    private var onTremorListener: ((Float) -> Unit)? = null

    fun setSensitivityThreshold(thresholdMs2: Float) {
        currentThreshold = thresholdMs2.coerceIn(0.25f, 2.5f)
    }

    fun setOnTremorDetected(listener: (Float) -> Unit) {
        onTremorListener = listener
    }

    fun start() {
        val sensor = activeSensor ?: run {
            _telemetry.value = _telemetry.value.copy(
                isAvailable = false,
                isMonitoring = false,
                statusLabelEs = "Sin sensor en este equipo"
            )
            return
        }
        if (_telemetry.value.isMonitoring) return
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        _telemetry.value = _telemetry.value.copy(
            isAvailable = true,
            isMonitoring = true,
            statusLabelEs = "Activo · Estable"
        )
    }

    fun stop() {
        if (!_telemetry.value.isMonitoring) return
        sensorManager?.unregisterListener(this)
        consecutiveAboveThreshold = 0
        _telemetry.value = _telemetry.value.copy(
            isMonitoring = false,
            tremorDetected = false,
            statusLabelEs = "Pausado"
        )
    }

    fun clearTremorFlag() {
        _telemetry.value = _telemetry.value.copy(
            tremorDetected = false,
            statusLabelEs = if (_telemetry.value.isMonitoring) "Activo · Estable" else "Pausado"
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val x: Float
        val y: Float
        val z: Float
        if (usingLinearAccel) {
            x = event.values[0]
            y = event.values[1]
            z = event.values[2]
        } else {
            val alpha = 0.85f
            gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
            gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
            gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]
            x = event.values[0] - gravity[0]
            y = event.values[1] - gravity[1]
            z = event.values[2] - gravity[2]
        }

        val netAccel = sqrt(x * x + y * y + z * z)
        // Signed dominant waveform value for natural seismograph trace
        val dominant = listOf(x, y, z).maxByOrNull { abs(it) } ?: netAccel
        val now = System.currentTimeMillis()

        // Shift ring buffer
        for (i in 0 until ringBuffer.lastIndex) {
            ringBuffer[i] = ringBuffer[i + 1]
        }
        ringBuffer[ringBuffer.lastIndex] = dominant.coerceIn(-4.5f, 4.5f)
        peakRecent = max(peakRecent * 0.985f, netAccel)

        // STA/LTA-inspired sustained vibration detection: ignore single taps, flag sustained waves
        if (netAccel >= currentThreshold && netAccel <= 6.5f) {
            consecutiveAboveThreshold++
        } else if (netAccel > 6.5f) {
            // Very sharp jolt usually indicates user picking up or dropping phone
            consecutiveAboveThreshold = 0
        } else {
            consecutiveAboveThreshold = max(0, consecutiveAboveThreshold - 1)
        }

        var tremorNow = _telemetry.value.tremorDetected
        val cooldownPassed = (now - lastTriggerMillis) > 15_000L
        if (consecutiveAboveThreshold >= 16 && cooldownPassed) {
            lastTriggerMillis = now
            tremorNow = true
            onTremorListener?.invoke(netAccel)
        } else if (tremorNow && (now - lastTriggerMillis) > 6_000L && netAccel < currentThreshold * 0.6f) {
            tremorNow = false
        }

        // Throttle UI emissions to ~18 FPS to keep Compose battery-friendly
        if (now - lastUiUpdateMillis >= 55L) {
            lastUiUpdateMillis = now
            val status = when {
                tremorNow -> "¡Vibración sostenida!"
                netAccel > 4.0f -> "Equipo en movimiento"
                netAccel >= currentThreshold -> "Leve oscilación"
                else -> "Activo · Estable"
            }
            _telemetry.value = SensorTelemetry(
                isAvailable = true,
                isMonitoring = true,
                samples = ringBuffer.toList(),
                currentMagnitudeMs2 = netAccel,
                peakRecentMs2 = peakRecent,
                tremorDetected = tremorNow,
                statusLabelEs = status,
                sensorTypeLabel = if (usingLinearAccel) "Aceleración lineal" else "Acelerómetro (filtro HP)"
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
