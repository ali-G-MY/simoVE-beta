package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Earthquake
import com.example.data.model.GeoMath
import com.example.data.model.VenezuelanCity
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.magnitudeColor
import com.example.ui.theme.magnitudeContainerColor
import com.example.ui.theme.magnitudeLabelEs

@Composable
fun EarthquakeCard(
    earthquake: Earthquake,
    userCity: VenezuelanCity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightLatest: Boolean = false
) {
    val magColor = magnitudeColor(earthquake.magnitude)
    val magBg = magnitudeContainerColor(earthquake.magnitude)
    val distKm = earthquake.distanceKmFrom(userCity)
    val sWaveSec = earthquake.sWaveTravelSeconds(distKm)

    Surface(
        color = if (highlightLatest) SlateSurfaceElevated else SlateSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = if (highlightLatest) magColor.copy(alpha = 0.45f) else SlateBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Magnitude Badge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 62.dp, height = 62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(magBg)
                    .border(1.dp, magColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format("%.1f", earthquake.magnitude),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 24.sp,
                        color = magColor
                    )
                    Text(
                        text = magnitudeLabelEs(earthquake.magnitude).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.5.sp,
                        color = magColor.copy(alpha = 0.9f),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (highlightLatest) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(magColor.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ÚLTIMO",
                                style = MaterialTheme.typography.labelSmall,
                                color = magColor
                            )
                        }
                    }
                    Text(
                        text = earthquake.stateName,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(SlateSurface)
                            .border(0.8.dp, SlateBorder, RoundedCornerShape(5.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = earthquake.source,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            color = InkTertiary,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(3.dp))

                Text(
                    text = earthquake.placeSpanish,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetaTag(Icons.Outlined.Schedule, GeoMath.formatRelativeTimeEs(earthquake.timeMillis))
                    MetaTag(Icons.Outlined.NearMe, GeoMath.formatDistanceKm(distKm))
                    if (highlightLatest) {
                        MetaTag(Icons.Outlined.Waves, "S: ~${GeoMath.formatDurationSeconds(sWaveSec)}")
                    }
                }
            }

            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = InkTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MetaTag(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = InkTertiary,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary,
            maxLines = 1
        )
    }
}
