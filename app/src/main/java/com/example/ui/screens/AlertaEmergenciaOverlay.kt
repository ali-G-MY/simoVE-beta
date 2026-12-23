package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Earthquake
import com.example.data.model.GeoMath
import com.example.data.model.VenezuelanCity
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertContainer
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlin.math.ceil

@Composable
fun AlertaEmergenciaOverlay(
    earthquake: Earthquake,
    userCity: VenezuelanCity,
    isMuted: Boolean,
    onMute: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val distKm = remember(earthquake, userCity) { earthquake.distanceKmFrom(userCity) }
    var remainingSec by remember(earthquake.id) {
        mutableDoubleStateOf(earthquake.estimatedSRemainingSeconds(distKm))
    }

    LaunchedEffect(earthquake.id, distKm) {
        while (remainingSec > 0) {
            delay(250L)
            remainingSec = earthquake.estimatedSRemainingSeconds(distKm)
        }
    }

    val pulse = rememberInfiniteTransition(label = "alert_pulse")
    val ringProgress by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_progress"
    )

    val severityColor = com.example.ui.theme.magnitudeColor(earthquake.magnitude)
    val severityBg = com.example.ui.theme.magnitudeContainerColor(earthquake.magnitude)
    val severityLabel = com.example.ui.theme.magnitudeLabelEs(earthquake.magnitude).uppercase()
    val darkButtonText = earthquake.magnitude < 5.0 // Dark text for high contrast on green/yellow

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        severityBg,
                        ObsidianBg,
                        ObsidianBg
                    )
                )
            )
    ) {
        // Dramatic pulsing concentric warning rings matching seismic severity color
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.36f)
            val maxR = size.maxDimension * 0.65f
            for (i in 0..2) {
                val p = (ringProgress + i * 0.33f) % 1f
                drawCircle(
                    color = severityColor.copy(alpha = (1f - p) * 0.44f),
                    radius = 60f + p * maxR,
                    center = center,
                    style = Stroke(width = 3.8f)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            // Top Warning Badge
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (earthquake.isDrill) {
                    Surface(
                        color = severityColor,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = "MODO SIMULACRO · NO ES UN SISMO REAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (darkButtonText) ObsidianBg else InkPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = null,
                        tint = severityColor,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (earthquake.isDrill) "PRUEBA · $severityLabel" else "¡SISMO $severityLabel!",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = InkPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Venezuela · ${earthquake.stateName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkSecondary
                )
            }

            // Center Countdown & Magnitude
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val secsDisplay = ceil(remainingSec).toInt()
                Text(
                    text = if (secsDisplay > 0) "ONDA S ESTIMADA EN" else "SACUDIDA EN CURSO",
                    style = MaterialTheme.typography.labelMedium,
                    color = severityColor
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (secsDisplay > 0) "${secsDisplay}s" else "0s",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 84.sp,
                    lineHeight = 88.sp,
                    color = InkPrimary
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(
                        1.5.dp,
                        severityColor.copy(alpha = 0.7f),
                        RoundedCornerShape(16.dp)
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        Surface(
                            color = severityColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "NIVEL: $severityLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = severityColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Magnitud M ${String.format("%.1f", earthquake.magnitude)}",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = severityColor
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = earthquake.placeSpanish,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "A ${GeoMath.formatDistanceKm(distKm)} de ${userCity.name} · Prof. ${String.format("%.0f", earthquake.depthKm)} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // 3 Life-saving Instructions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ActionPill("1", "AGÁCHATE", severityColor, Modifier.weight(1f))
                    ActionPill("2", "CÚBRETE", severityColor, Modifier.weight(1f))
                    ActionPill("3", "SUJÉTATE", severityColor, Modifier.weight(1f))
                }
            }

            // Bottom Actions
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (!isMuted) {
                    OutlinedButton(
                        onClick = onMute,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("alert_mute_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = null,
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Silenciar sonido", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = severityColor,
                        contentColor = if (darkButtonText) ObsidianBg else InkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("alert_dismiss_button")
                ) {
                    Text(
                        text = if (earthquake.isDrill) "Finalizar simulacro" else "Estoy a salvo · Cerrar",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPill(num: String, label: String, accentColor: Color, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Text(
                text = num,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkPrimary,
                maxLines = 1
            )
        }
    }
}
