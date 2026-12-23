package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Earthquake
import com.example.ui.SismoUiState
import com.example.ui.SyncStatus
import com.example.ui.components.DayResetTimerStrip
import com.example.ui.components.EarthquakeCard
import com.example.ui.components.LiveSeismographCard
import com.example.ui.components.VenezuelaSeismicMap
import com.example.ui.components.rememberVenezuelaDaySnapshot
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanMinor
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MapFaultLine
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrangeStrong
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TealSafe
import com.example.ui.theme.magnitudeColor

@Composable
fun RadarScreen(
    uiState: SismoUiState,
    onRefresh: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onToggleFaultLines: (Boolean) -> Unit,
    onToggleLocalSensor: (Boolean) -> Unit,
    onSelectMapEvent: (Earthquake) -> Unit,
    onOpenEventDetail: (Earthquake) -> Unit,
    onOpenAllEvents: () -> Unit,
    onQuickDrill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedEvent = uiState.earthquakes.find { it.id == uiState.selectedEventId }
        ?: uiState.earthquakes.firstOrNull()

    val daySnap = rememberVenezuelaDaySnapshot()
    val todayQuakes = uiState.earthquakes.filter { it.timeMillis >= daySnap.startOfTodayMillis }
    val weekQuakes = uiState.earthquakes.filter { it.timeMillis >= daySnap.startOf7DaysMillis }
    val maxMagWeek = weekQuakes.maxOfOrNull { it.magnitude }

    val lightToday = todayQuakes.count { it.magnitude < 3.5 }
    val moderateToday = todayQuakes.count { it.magnitude in 3.5..4.99 }
    val strongToday = todayQuakes.count { it.magnitude in 5.0..6.49 }
    val megaToday = todayQuakes.count { it.magnitude >= 6.5 }

    val todayLevelLabel: String
    val todayLevelColor: androidx.compose.ui.graphics.Color
    when {
        megaToday > 0 -> {
            todayLevelLabel = "MEGA FUERTE HOY"
            todayLevelColor = com.example.ui.theme.LevelPurple
        }
        strongToday > 0 -> {
            todayLevelLabel = "FUERTE HOY"
            todayLevelColor = com.example.ui.theme.LevelRed
        }
        moderateToday > 0 -> {
            todayLevelLabel = "MEDIO HOY"
            todayLevelColor = com.example.ui.theme.LevelYellow
        }
        lightToday > 0 -> {
            todayLevelLabel = "SUAVE HOY"
            todayLevelColor = com.example.ui.theme.LevelGreen
        }
        else -> {
            todayLevelLabel = "SUAVE / EN CALMA"
            todayLevelColor = com.example.ui.theme.LevelGreen
        }
    }

    val statusColor by animateColorAsState(
        targetValue = when (uiState.syncStatus) {
            SyncStatus.LIVE -> TealSafe
            SyncStatus.SYNCING, SyncStatus.INITIALIZING -> AmberModerate
            SyncStatus.OFFLINE -> CrimsonAlert
        },
        label = "sync_status_color"
    )
    val statusText = when (uiState.syncStatus) {
        SyncStatus.LIVE -> "${uiState.activeSources} · ${uiState.nextSyncSeconds}s"
        SyncStatus.SYNCING -> "SINCRONIZANDO..."
        SyncStatus.INITIALIZING -> "CONECTANDO..."
        SyncStatus.OFFLINE -> "SIN RED · CACHÉ"
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Atmospheric Brand Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_seismic_header_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                    alpha = 0.62f
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.88f),
                                    ObsidianBg.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SismoVE",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = statusColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(statusColor)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Leves a fuertes · Alerta temprana Venezuela",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("radar_refresh_button")
                        ) {
                            if (uiState.syncStatus == SyncStatus.SYNCING) {
                                CircularProgressIndicator(
                                    color = TealSafe,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Location picker + Quick Alarm Test Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = SlateSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenCityPicker)
                                .testTag("city_selector_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = stringResource(R.string.cd_location),
                                    tint = TealSafe,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${uiState.settings.selectedCity.name}, ${uiState.settings.selectedCity.state}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, CrimsonAlert.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onQuickDrill)
                                .testTag("quick_alarm_test_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Campaign,
                                    contentDescription = "Probar alarma sísmica",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Alarma",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrimsonAlert
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live 24-hour calendar day reset timer (Venezuela UTC-4)
        item {
            DayResetTimerStrip(snapshot = daySnap)
        }

        // Today's Activity Summary Card (Verde/Amarillo/Rojo/Morado)
        item {
            Surface(
                color = todayLevelColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, todayLevelColor.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenAllEvents)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(todayLevelColor)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = todayLevelLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = todayLevelColor
                            )
                        }
                        Text(
                            text = "${todayQuakes.size} hoy (${daySnap.todayShortDate}) · ${weekQuakes.size} en 7 d",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TodayPill("Suave", lightToday.toString(), com.example.ui.theme.LevelGreen, Modifier.weight(1f))
                        TodayPill("Medio", moderateToday.toString(), com.example.ui.theme.LevelYellow, Modifier.weight(1f))
                        TodayPill("Fuerte", strongToday.toString(), com.example.ui.theme.LevelRed, Modifier.weight(1f))
                        TodayPill("Mega", megaToday.toString(), com.example.ui.theme.LevelPurple, Modifier.weight(1f))
                    }
                }
            }
        }

        // Offline notice if needed
        uiState.syncErrorEs?.let { err ->
            item {
                Surface(
                    color = AmberModerate.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberModerate.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberModerate,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Interactive Venezuela Tectonic Map
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                VenezuelaSeismicMap(
                    earthquakes = uiState.earthquakes,
                    userCity = uiState.settings.selectedCity,
                    alertRadiusKm = uiState.settings.alertRadiusKm,
                    selectedEventId = selectedEvent?.id,
                    showFaultLines = uiState.settings.showFaultLines,
                    onSelectEvent = onSelectMapEvent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(302.dp)
                )

                Surface(
                    color = if (uiState.settings.showFaultLines) {
                        MapFaultLine.copy(alpha = 0.22f)
                    } else {
                        SlateSurface.copy(alpha = 0.88f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (uiState.settings.showFaultLines) MapFaultLine.copy(alpha = 0.7f) else SlateBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onToggleFaultLines(!uiState.settings.showFaultLines) }
                        .testTag("toggle_faults_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = if (uiState.settings.showFaultLines) MapFaultLine else InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Fallas",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.settings.showFaultLines) MapFaultLine else InkSecondary
                        )
                    }
                }
            }
        }

        // Compact 3-stat Strip
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatTile(
                    label = "Últimos 7 días",
                    value = weekQuakes.size.toString(),
                    sub = "en Venezuela",
                    accent = TealSafe,
                    icon = Icons.Outlined.Timeline,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Mayor Mag.",
                    value = maxMagWeek?.let { String.format("%.1f", it) } ?: "—",
                    sub = "7 días",
                    accent = maxMagWeek?.let { magnitudeColor(it) } ?: InkSecondary,
                    icon = Icons.Outlined.Timeline,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Alerta desde",
                    value = "M ${String.format("%.1f", uiState.settings.minMagnitude)}+",
                    sub = if (uiState.settings.alertRadiusKm >= 1200) "Todo VE" else "${uiState.settings.alertRadiusKm} km",
                    accent = if (uiState.settings.alertsEnabled) TealSafe else InkTertiary,
                    icon = Icons.Outlined.Shield,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Highlighted / Selected Earthquake Card
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (selectedEvent?.id == uiState.earthquakes.firstOrNull()?.id) {
                        "Sismo más reciente en Venezuela"
                    } else {
                        "Epicentro seleccionado"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ver todos",
                    style = MaterialTheme.typography.labelLarge,
                    color = TealSafe,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAllEvents)
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                )
            }
        }

        item {
            if (selectedEvent != null) {
                EarthquakeCard(
                    earthquake = selectedEvent,
                    userCity = uiState.settings.selectedCity,
                    highlightLatest = true,
                    onClick = { onOpenEventDetail(selectedEvent) },
                    modifier = Modifier.testTag("radar_latest_event_card")
                )
            } else {
                Surface(
                    color = SlateSurfaceElevated,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        if (uiState.syncStatus == SyncStatus.INITIALIZING || uiState.syncStatus == SyncStatus.SYNCING) {
                            CircularProgressIndicator(color = TealSafe, strokeWidth = 2.5.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Consultando sismos reales (USGS + EMSC)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        } else {
                            Text(
                                text = "Sin sismos recientes en este rango",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "La red sigue vigilando Venezuela en vivo cada 15 segundos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Real Hardware Accelerometer Seismograph
        item {
            LiveSeismographCard(
                telemetry = uiState.sensorTelemetry,
                enabled = uiState.settings.localSensorEnabled,
                onToggle = onToggleLocalSensor
            )
        }

        // Honest Scientific Note
        item {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = "Datos en vivo de USGS y EMSC filtrados solo para Venezuela (incluyendo sismos leves desde M 1.5+). " +
                        "La alerta temprana detecta la onda P inicial y el acelerómetro del teléfono para avisarte antes " +
                        "de la sacudida fuerte (onda S). Ningún sistema puede predecir la fecha exacta de un sismo futuro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun TodayPill(
    label: String,
    count: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1
            )
            Text(
                text = count,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = color
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = InkTertiary,
                maxLines = 1
            )
        }
    }
}
