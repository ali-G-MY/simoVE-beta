package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.SismoUiState
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrangeStrong
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TealSafe
import com.example.ui.theme.TealSafeContainer
import kotlin.math.roundToInt

@Composable
fun AlertasScreen(
    uiState: SismoUiState,
    onRequestNotificationPermission: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onToggleBackgroundMonitor: (Boolean) -> Unit,
    onChangeMinMagnitude: (Double) -> Unit,
    onChangeRadiusKm: (Int) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleLocalSensor: (Boolean) -> Unit,
    onChangeSensorSensitivity: (Float) -> Unit,
    onOpenCityPicker: () -> Unit,
    onRunDrill: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "Alertas tempranas",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Configura cuándo y cómo debe avisarte tu teléfono en Venezuela.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }

        // Notification Permission Banner (API 33+)
        if (!uiState.hasNotificationPermission) {
            item {
                Surface(
                    color = AmberModerate.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberModerate.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = AmberModerate,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Notificaciones desactivadas",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberModerate
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Activa el permiso para recibir avisos prioritarios con sonido y vibración ante un sismo real.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRequestNotificationPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberModerate,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_notification_permission_button")
                        ) {
                            Text("Permitir notificaciones", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Master Toggle Card
        item {
            Surface(
                color = if (settings.alertsEnabled) TealSafeContainer else SlateSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (settings.alertsEnabled) TealSafe.copy(alpha = 0.45f) else SlateBorder,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (settings.alertsEnabled) TealSafe.copy(alpha = 0.18f) else SlateSurfaceElevated
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (settings.alertsEnabled) TealSafe else InkTertiary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.alertsEnabled) "Vigilancia activa" else "Alertas pausadas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.alertsEnabled) {
                                "Avisando sismos M ${String.format("%.1f", settings.minMagnitude)}+ cerca de ${settings.selectedCity.name}"
                            } else {
                                "Activa para recibir avisos automáticos"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    Switch(
                        checked = settings.alertsEnabled,
                        onCheckedChange = onToggleAlerts,
                        modifier = Modifier.testTag("master_alerts_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = TealSafe
                        )
                    )
                }
            }
        }

        // Reference City Card
        item {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenCityPicker)
                    .testTag("alert_city_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = TealSafe,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ciudad de referencia",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkTertiary
                        )
                        Text(
                            text = "${settings.selectedCity.name}, ${settings.selectedCity.state}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Cambiar",
                        style = MaterialTheme.typography.labelLarge,
                        color = TealSafe
                    )
                }
            }
        }

        // Thresholds Card (Magnitude & Radius)
        item {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Magnitud mínima",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "M ${String.format("%.1f", settings.minMagnitude)}+",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AmberModerate
                        )
                    }
                    Text(
                        text = when {
                            settings.minMagnitude <= 1.5 -> "Ultra sensible: incluye microsismos desde M 1.0 (ej. 1.1)."
                            settings.minMagnitude < 2.5 -> "Muy sensible: avisa sismos muy leves y locales."
                            settings.minMagnitude < 3.5 -> "Alta sensibilidad: avisa sismos leves (ej. M 2.5–3.0)."
                            settings.minMagnitude < 4.5 -> "Intermedio: solo sismos claramente perceptibles."
                            else -> "Solo sismos moderados a fuertes."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Slider(
                        value = settings.minMagnitude.toFloat(),
                        onValueChange = { raw ->
                            val snapped = (raw * 10f).roundToInt() / 10.0
                            onChangeMinMagnitude(snapped.coerceIn(1.0, 6.0))
                        },
                        valueRange = 1.0f..6.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberModerate,
                            activeTrackColor = AmberModerate,
                            inactiveTrackColor = SlateSurfaceElevated
                        ),
                        modifier = Modifier.testTag("min_mag_slider")
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Radio de cobertura",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.alertRadiusKm >= 1200) "Todo Venezuela" else "${settings.alertRadiusKm} km",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TealSafe
                        )
                    }
                    Text(
                        text = "Solo dispara alarma si el epicentro está dentro de esta distancia de ${settings.selectedCity.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Slider(
                        value = settings.alertRadiusKm.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(50, 1200)
                            onChangeRadiusKm(snapped)
                        },
                        valueRange = 50f..1200f,
                        colors = SliderDefaults.colors(
                            thumbColor = TealSafe,
                            activeTrackColor = TealSafe,
                            inactiveTrackColor = SlateSurfaceElevated
                        ),
                        modifier = Modifier.testTag("radius_slider")
                    )
                }
            }
        }

        // Sound, Vibration & Local Sensor Controls
        item {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Respuesta del teléfono",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ToggleSettingRow(
                        icon = Icons.Outlined.Shield,
                        title = "Vigilancia 24/7 en segundo plano",
                        subtitle = "Sigue vigilando todos los días con la pantalla apagada y al reiniciar el teléfono.",
                        checked = settings.backgroundMonitorEnabled,
                        onCheckedChange = onToggleBackgroundMonitor,
                        testTag = "bg_monitor_toggle"
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("battery_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BatteryAlert,
                            contentDescription = null,
                            tint = AmberModerate,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Configurar batería sin restricción",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberModerate
                        )
                    }
                    ToggleSettingRow(
                        icon = Icons.Outlined.VolumeUp,
                        title = "Sonido de alarma continuo",
                        subtitle = "Suena en bucle hasta que presiones Silenciar o Cerrar.",
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "sound_toggle"
                    )
                    ToggleSettingRow(
                        icon = Icons.Outlined.Vibration,
                        title = "Vibración intensa",
                        subtitle = "Patrón de pulsos rápidos para despertar o avisar.",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        testTag = "vibration_toggle"
                    )
                    ToggleSettingRow(
                        icon = Icons.Outlined.Sensors,
                        title = "Detector local (acelerómetro)",
                        subtitle = "Detecta vibraciones sostenidas con la app abierta.",
                        checked = settings.localSensorEnabled,
                        onCheckedChange = onToggleLocalSensor,
                        testTag = "sensor_toggle_settings"
                    )

                    if (settings.localSensorEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SlateSurfaceElevated)
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Umbral del sensor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "${String.format("%.2f", settings.sensorSensitivity)} m/s²",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TealSafe
                                )
                            }
                            Slider(
                                value = settings.sensorSensitivity,
                                onValueChange = onChangeSensorSensitivity,
                                valueRange = 0.35f..1.50f,
                                colors = SliderDefaults.colors(
                                    thumbColor = TealSafe,
                                    activeTrackColor = TealSafe,
                                    inactiveTrackColor = ObsidianBg
                                )
                            )
                            Text(
                                text = "Coloca el teléfono sobre una mesa plana para evitar falsos avisos por movimiento.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkTertiary
                            )
                        }
                    }
                }
            }
        }

        // 4-Color Seismic Scale Card
        item {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Código de colores de alerta",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ColorScaleRow(com.example.ui.theme.LevelGreen, "Verde · Suave", "Menor a M 3.5 — Temblor leve o local.")
                    ColorScaleRow(com.example.ui.theme.LevelYellow, "Amarillo · Medio", "M 3.5 a 4.9 — Movimiento moderado perceptible.")
                    ColorScaleRow(com.example.ui.theme.LevelRed, "Rojo · Fuerte", "M 5.0 a 6.4 — Sacudida fuerte, protégete de inmediato.")
                    ColorScaleRow(com.example.ui.theme.LevelPurple, "Morado · Mega fuerte", "M 6.5 o mayor — Emergencia severa.")
                }
            }
        }

        // Drill / Test Button (Clearly marked as simulacro)
        item {
            Surface(
                color = OrangeStrong.copy(alpha = 0.12f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OrangeStrong.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = OrangeStrong,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Prueba el sonido y la alarma",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ejecuta un simulacro seguro para verificar que la pantalla de cuenta regresiva, sonido, vibración y notificación funcionen en tu teléfono.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DrillColorButton(
                            label = "Suave (2.8)",
                            color = com.example.ui.theme.LevelGreen,
                            darkText = true,
                            onClick = { onRunDrill(2.8) },
                            modifier = Modifier.weight(1f).testTag("drill_green_button")
                        )
                        DrillColorButton(
                            label = "Medio (4.2)",
                            color = com.example.ui.theme.LevelYellow,
                            darkText = true,
                            onClick = { onRunDrill(4.2) },
                            modifier = Modifier.weight(1f).testTag("drill_yellow_button")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DrillColorButton(
                            label = "Fuerte (5.6)",
                            color = com.example.ui.theme.LevelRed,
                            darkText = false,
                            onClick = { onRunDrill(5.6) },
                            modifier = Modifier.weight(1f).testTag("drill_red_button")
                        )
                        DrillColorButton(
                            label = "Mega (7.0)",
                            color = com.example.ui.theme.LevelPurple,
                            darkText = false,
                            onClick = { onRunDrill(7.0) },
                            modifier = Modifier.weight(1f).testTag("drill_purple_button")
                        )
                    }
                }
            }
        }

        // Honest Scientific Explanation
        item {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
            ) {
                Row(modifier = Modifier.padding(14.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = TealSafe,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "¿Cómo funciona la alerta temprana?",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SismoVE vigila Venezuela 24/7 (incluso con la pantalla apagada) en USGS y EMSC desde M 1.0+ (incluye 1.1). " +
                                "Ninguna app puede saber la fecha exacta antes de que empiece un sismo, pero al detectar la ruptura inicial " +
                                "o vibración sostenida hace sonar la alarma continua. Durante la sacudida fuerte, agáchate, cúbrete y sujétate; " +
                                "evacúa con calma al terminar si hay riesgo estructural.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) TealSafe else InkTertiary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = TealSafe
            )
        )
    }
}

@Composable
private fun ColorScaleRow(
    color: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = color)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
    }
}

@Composable
private fun DrillColorButton(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    darkText: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = if (darkText) ObsidianBg else MaterialTheme.colorScheme.onBackground
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}
