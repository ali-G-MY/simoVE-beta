package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Earthquake
import com.example.data.model.GeoMath
import com.example.data.model.VenezuelanCity
import com.example.ui.components.VenezuelaSeismicMap
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CyanMinor
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TealSafe
import com.example.ui.theme.magnitudeColor
import com.example.ui.theme.magnitudeContainerColor
import com.example.ui.theme.magnitudeLabelEs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailSheet(
    earthquake: Earthquake,
    userCity: VenezuelanCity,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val magColor = magnitudeColor(earthquake.magnitude)
    val magBg = magnitudeContainerColor(earthquake.magnitude)
    val distKm = earthquake.distanceKmFrom(userCity)
    val pSec = earthquake.pWaveTravelSeconds(distKm)
    val sSec = earthquake.sWaveTravelSeconds(distKm)
    val mmi = earthquake.estimatedMmiAt(distKm)
    val dateFormat = SimpleDateFormat("dd MMM yyyy · HH:mm:ss", Locale("es", "VE"))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBg,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 32.dp)
        ) {
            // Title Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 68.dp, height = 68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(magBg)
                        .border(1.5.dp, magColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format("%.1f", earthquake.magnitude),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = magColor
                        )
                        Text(
                            text = magnitudeLabelEs(earthquake.magnitude).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = magColor
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = earthquake.stateName,
                        style = MaterialTheme.typography.labelMedium,
                        color = TealSafe
                    )
                    Text(
                        text = earthquake.placeSpanish,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = dateFormat.format(Date(earthquake.timeMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar",
                        tint = InkSecondary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Focused Epicenter Map
            VenezuelaSeismicMap(
                earthquakes = listOf(earthquake),
                userCity = userCity,
                alertRadiusKm = 1200,
                selectedEventId = earthquake.id,
                showFaultLines = true,
                onSelectEvent = {},
                focusEarthquake = earthquake,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            )

            Spacer(Modifier.height(16.dp))

            // P-Wave vs S-Wave Arrival Estimator for user's city
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Propagación de ondas hacia ${userCity.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Distancia epicentral: ${GeoMath.formatDistanceKm(distKm)} · Ventana útil estimada: ${GeoMath.formatDurationSeconds(sSec - pSec)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(12.dp))

                    WaveRow(
                        label = "Onda P (aviso inicial)",
                        timeLabel = GeoMath.formatDurationSeconds(pSec),
                        progress = (pSec / sSec.coerceAtLeast(1.0)).toFloat().coerceIn(0.15f, 1f),
                        color = CyanMinor
                    )
                    Spacer(Modifier.height(10.dp))
                    WaveRow(
                        label = "Onda S (sacudida fuerte)",
                        timeLabel = GeoMath.formatDurationSeconds(sSec),
                        progress = 1f,
                        color = AmberModerate
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Technical Grid
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DetailMetric(
                    label = "Profundidad",
                    value = "${String.format("%.1f", earthquake.depthKm)} km",
                    sub = earthquake.depthCategoryEs(),
                    modifier = Modifier.weight(1f)
                )
                DetailMetric(
                    label = "Intensidad est.",
                    value = "MMI $mmi",
                    sub = earthquake.mmiLabelEs(mmi).substringAfter("· ").trim(),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                color = SlateSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Coordenadas",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary
                    )
                    Text(
                        text = "${String.format("%.3f", earthquake.lat)}° N, ${String.format("%.3f", kotlin.math.abs(earthquake.lon))}° O",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Actions: Share & USGS source
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val shareText = "Sismo en Venezuela (SismoVE)\n" +
                            "Magnitud: M ${String.format("%.1f", earthquake.magnitude)} (${magnitudeLabelEs(earthquake.magnitude)})\n" +
                            "Zona: ${earthquake.placeSpanish} (${earthquake.stateName})\n" +
                            "Profundidad: ${String.format("%.1f", earthquake.depthKm)} km\n" +
                            "Distancia a ${userCity.name}: ${GeoMath.formatDistanceKm(distKm)}\n" +
                            "Fecha: ${dateFormat.format(Date(earthquake.timeMillis))}"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Compartir reporte sísmico"))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealSafe,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_event_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.cd_share_event),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir", style = MaterialTheme.typography.labelLarge)
                }

                if (!earthquake.url.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(earthquake.url))
                            context.startActivity(viewIntent)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_usgs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = stringResource(R.string.cd_open_source),
                            tint = TealSafe,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (earthquake.source.contains("EMSC") && !earthquake.source.contains("USGS")) {
                                "Fuente EMSC"
                            } else {
                                "Fuente USGS"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TealSafe
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveRow(
    label: String,
    timeLabel: String,
    progress: Float,
    color: androidx.compose.ui.graphics.Color
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            Text(text = timeLabel, style = MaterialTheme.typography.labelMedium, color = color)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = SlateSurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun DetailMetric(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = InkTertiary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(text = sub, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
    }
}
