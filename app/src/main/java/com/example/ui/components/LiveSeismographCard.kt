package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.sensor.SensorTelemetry
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderSoft
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealSafe

@Composable
fun LiveSeismographCard(
    telemetry: SensorTelemetry,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val traceColor = when {
        !telemetry.isAvailable || !enabled -> InkTertiary
        telemetry.tremorDetected -> CrimsonAlert
        telemetry.currentMagnitudeMs2 >= 0.45f -> AmberModerate
        else -> TealSafe
    }
    val cd = stringResource(R.string.cd_seismograph)

    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (telemetry.tremorDetected) CrimsonAlert else SlateBorder,
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(traceColor.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sensors,
                        contentDescription = null,
                        tint = traceColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sismógrafo del teléfono",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(traceColor)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (enabled) telemetry.statusLabelEs else "Monitor local pausado",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("local_sensor_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBg,
                        checkedTrackColor = TealSafe
                    )
                )
            }

            Spacer(Modifier.height(12.dp))

            // Real-time oscilloscope waveform canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBg)
                    .border(1.dp, SlateBorderSoft, RoundedCornerShape(12.dp))
                    .semantics { contentDescription = cd }
            ) {
                val midY = size.height / 2f
                // Subtle grid lines
                drawLine(SlateBorderSoft, Offset(0f, midY), Offset(size.width, midY), 1f)
                drawLine(SlateBorderSoft.copy(alpha = 0.5f), Offset(0f, midY * 0.45f), Offset(size.width, midY * 0.45f), 1f)
                drawLine(SlateBorderSoft.copy(alpha = 0.5f), Offset(0f, midY * 1.55f), Offset(size.width, midY * 1.55f), 1f)
                for (i in 1..5) {
                    val x = size.width * (i / 6f)
                    drawLine(SlateBorderSoft.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), 1f)
                }

                val samples = telemetry.samples
                if (samples.size > 1) {
                    val path = Path()
                    val stepX = size.width / (samples.size - 1).toFloat()
                    // Scale: 1.5 m/s² fills nearly half height for clear micro-vibration feedback
                    val scale = (midY * 0.82f) / 1.8f
                    samples.forEachIndexed { idx, value ->
                        val x = idx * stepX
                        val y = (midY - value * scale).coerceIn(4f, size.height - 4f)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    // Glow stroke
                    drawPath(
                        path = path,
                        color = traceColor.copy(alpha = 0.25f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Sharp trace
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            colors = listOf(traceColor.copy(alpha = 0.25f), traceColor)
                        ),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Acel.: ${String.format("%.2f", telemetry.currentMagnitudeMs2)} m/s²",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
                Text(
                    text = "Pico: ${String.format("%.2f", telemetry.peakRecentMs2)} m/s²",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
                Text(
                    text = telemetry.sensorTypeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkTertiary
                )
            }
        }
    }
}
