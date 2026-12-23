package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Earthquake
import com.example.data.model.GeoPoint
import com.example.data.model.VenezuelaGeoData
import com.example.data.model.VenezuelanCity
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanMinor
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MapFaultLine
import com.example.ui.theme.MapGridLine
import com.example.ui.theme.MapLand
import com.example.ui.theme.MapLandStroke
import com.example.ui.theme.MapUserBeacon
import com.example.ui.theme.MapWater
import com.example.ui.theme.OrangeStrong
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealSafe
import com.example.ui.theme.magnitudeColor
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min

private data class MapProjection(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
) {
    fun toOffset(lat: Double, lon: Double): Offset {
        val x = left + ((lon - minLon) / (maxLon - minLon)).toFloat() * width
        val y = top + ((maxLat - lat) / (maxLat - minLat)).toFloat() * height
        return Offset(x, y)
    }

    fun kmToPixels(km: Double, atLat: Double): Float {
        val kmPerDegLon = 111.32 * cos(Math.toRadians(atLat)).coerceAtLeast(0.5)
        val degLonSpan = (maxLon - minLon).coerceAtLeast(0.1)
        val pxPerDegLon = width / degLonSpan.toFloat()
        return ((km / kmPerDegLon) * pxPerDegLon).toFloat()
    }
}

private fun computeProjection(
    canvasWidth: Float,
    canvasHeight: Float,
    minLat: Double = VenezuelaGeoData.MIN_LAT,
    maxLat: Double = VenezuelaGeoData.MAX_LAT,
    minLon: Double = VenezuelaGeoData.MIN_LON,
    maxLon: Double = VenezuelaGeoData.MAX_LON,
    paddingPx: Float = 24f
): MapProjection {
    val availW = (canvasWidth - paddingPx * 2f).coerceAtLeast(1f)
    val availH = (canvasHeight - paddingPx * 2f).coerceAtLeast(1f)
    val latSpan = maxLat - minLat
    val lonSpan = maxLon - minLon
    val geoAspect = (lonSpan * 0.99 / latSpan).toFloat() // Near equator (~8°N), cos(8°)≈0.99
    val viewAspect = availW / availH
    val drawW: Float
    val drawH: Float
    if (viewAspect > geoAspect) {
        drawH = availH
        drawW = drawH * geoAspect
    } else {
        drawW = availW
        drawH = drawW / geoAspect
    }
    val left = (canvasWidth - drawW) / 2f
    val top = (canvasHeight - drawH) / 2f
    return MapProjection(left, top, drawW, drawH, minLat, maxLat, minLon, maxLon)
}

@Composable
fun VenezuelaSeismicMap(
    earthquakes: List<Earthquake>,
    userCity: VenezuelanCity,
    alertRadiusKm: Int,
    selectedEventId: String?,
    showFaultLines: Boolean,
    onSelectEvent: (Earthquake) -> Unit,
    modifier: Modifier = Modifier,
    focusEarthquake: Earthquake? = null
) {
    val mapDesc = stringResource(R.string.cd_venezuela_map)
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val infiniteTransition = rememberInfiniteTransition(label = "seismic_pulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    val (minLat, maxLat, minLon, maxLon) = remember(focusEarthquake) {
        if (focusEarthquake != null) {
            val padLat = 2.6
            val padLon = 3.1
            listOf(
                (focusEarthquake.lat - padLat).coerceAtLeast(0.1),
                (focusEarthquake.lat + padLat).coerceAtMost(13.2),
                (focusEarthquake.lon - padLon).coerceAtLeast(-74.2),
                (focusEarthquake.lon + padLon).coerceAtMost(-59.2)
            )
        } else {
            listOf(
                VenezuelaGeoData.MIN_LAT,
                VenezuelaGeoData.MAX_LAT,
                VenezuelaGeoData.MIN_LON,
                VenezuelaGeoData.MAX_LON
            )
        }
    }

    val cityLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            color = InkSecondary.copy(alpha = 0.72f)
        )
    }
    val coordLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.sp,
            color = InkTertiary.copy(alpha = 0.5f)
        )
    }
    val faultLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = MapFaultLine.copy(alpha = 0.82f)
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MapWater)
            .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
            .semantics { contentDescription = mapDesc }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(earthquakes, minLat, maxLat, minLon, maxLon) {
                    detectTapGestures { tapOffset ->
                        if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                        val proj = computeProjection(
                            canvasSize.width.toFloat(),
                            canvasSize.height.toFloat(),
                            minLat, maxLat, minLon, maxLon
                        )
                        val hit = earthquakes.minByOrNull { eq ->
                            val pt = proj.toOffset(eq.lat, eq.lon)
                            hypot(tapOffset.x - pt.x, tapOffset.y - pt.y)
                        }
                        if (hit != null) {
                            val pt = proj.toOffset(hit.lat, hit.lon)
                            if (hypot(tapOffset.x - pt.x, tapOffset.y - pt.y) <= 58f) {
                                onSelectEvent(hit)
                            }
                        }
                    }
                }
        ) {
            val proj = computeProjection(size.width, size.height, minLat, maxLat, minLon, maxLon)

            // Ocean atmospheric vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0E1D2A), MapWater),
                    center = Offset(size.width * 0.52f, size.height * 0.40f),
                    radius = size.maxDimension * 0.85f
                )
            )

            // Subtle lat/lon graticule lines
            drawGraticule(proj, textMeasurer, coordLabelStyle)

            // Venezuela Mainland
            drawGeoPolygon(
                polygon = VenezuelaGeoData.mainlandPolygon,
                proj = proj,
                fillColor = MapLand,
                strokeColor = MapLandStroke,
                strokeWidth = 2.6f
            )

            // Isla de Margarita
            drawGeoPolygon(
                polygon = VenezuelaGeoData.margaritaPolygon,
                proj = proj,
                fillColor = MapLand,
                strokeColor = MapLandStroke,
                strokeWidth = 2f
            )

            // Lake Maracaibo cutout
            drawGeoPolygon(
                polygon = VenezuelaGeoData.lakeMaracaiboPolygon,
                proj = proj,
                fillColor = MapWater,
                strokeColor = MapLandStroke.copy(alpha = 0.6f),
                strokeWidth = 1.4f
            )

            // User Alert Radius Ring
            val userPt = proj.toOffset(userCity.lat, userCity.lon)
            if (alertRadiusKm < 1200 && focusEarthquake == null) {
                val radiusPx = proj.kmToPixels(alertRadiusKm.toDouble(), userCity.lat)
                    .coerceAtMost(size.maxDimension * 0.9f)
                drawCircle(
                    color = MapUserBeacon.copy(alpha = 0.05f),
                    radius = radiusPx,
                    center = userPt
                )
                drawCircle(
                    color = MapUserBeacon.copy(alpha = 0.32f),
                    radius = radiusPx,
                    center = userPt,
                    style = Stroke(
                        width = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }

            // Venezuela's 3 major active tectonic fault lines
            if (showFaultLines) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 7f), 0f)
                VenezuelaGeoData.faultLines.forEach { fault ->
                    val path = Path()
                    fault.points.forEachIndexed { idx, gp ->
                        val p = proj.toOffset(gp.lat, gp.lon)
                        if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    // Subtle glow under fault line
                    drawPath(
                        path = path,
                        color = MapFaultLine.copy(alpha = 0.16f),
                        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = MapFaultLine.copy(alpha = 0.72f),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round, pathEffect = dash)
                    )
                }
                if (focusEarthquake == null) {
                    val boconoPt = proj.toOffset(8.15, -71.85)
                    drawText(textMeasurer, "F. Boconó", Offset(boconoPt.x - 4f, boconoPt.y + 8f), faultLabelStyle)
                    val elPilarPt = proj.toOffset(10.85, -63.15)
                    drawText(textMeasurer, "F. El Pilar", Offset(elPilarPt.x - 30f, elPilarPt.y - 18f), faultLabelStyle)
                }
            }

            // City labels
            val labelCities = if (focusEarthquake == null) {
                VenezuelaGeoData.mapLabelCities
            } else {
                listOf(userCity)
            }
            labelCities.forEach { city ->
                val p = proj.toOffset(city.lat, city.lon)
                if (p.x in 8f..(size.width - 8f) && p.y in 8f..(size.height - 8f)) {
                    drawCircle(
                        color = InkSecondary.copy(alpha = 0.5f),
                        radius = 2.5f,
                        center = p
                    )
                    drawText(
                        textMeasurer = textMeasurer,
                        text = city.name,
                        topLeft = Offset(p.x + 6f, p.y - 7f),
                        style = cityLabelStyle
                    )
                }
            }

            // Plot earthquake epicenters (oldest first so latest/selected stays clearly on top)
            val ordered = earthquakes.take(65).reversed()
            ordered.forEachIndexed { _, eq ->
                val pt = proj.toOffset(eq.lat, eq.lon)
                if (pt.x !in -20f..(size.width + 20f) || pt.y !in -20f..(size.height + 20f)) return@forEachIndexed
                val isSelected = eq.id == selectedEventId || eq.id == focusEarthquake?.id
                val color = magnitudeColor(eq.magnitude)
                val baseRadius = ((eq.magnitude - 1.2) * 3.8).coerceIn(5.5, 19.0).toFloat()

                if (isSelected) {
                    val r1 = baseRadius + pulsePhase * 34f
                    val a1 = (1f - pulsePhase) * 0.65f
                    drawCircle(color.copy(alpha = a1), radius = r1, center = pt, style = Stroke(2.2f))

                    val phase2 = (pulsePhase + 0.5f) % 1f
                    val r2 = baseRadius + phase2 * 34f
                    val a2 = (1f - phase2) * 0.45f
                    drawCircle(color.copy(alpha = a2), radius = r2, center = pt, style = Stroke(1.6f))
                }

                // Soft halo
                drawCircle(
                    color = color.copy(alpha = if (isSelected) 0.34f else 0.18f),
                    radius = baseRadius * (if (isSelected) 1.75f else 1.45f),
                    center = pt
                )
                // Core dot
                drawCircle(
                    color = color,
                    radius = baseRadius,
                    center = pt
                )
                if (isSelected) {
                    drawCircle(
                        color = Color.White,
                        radius = baseRadius + 1.5f,
                        center = pt,
                        style = Stroke(2.2f)
                    )
                }
            }

            // User location beacon
            if (userPt.x in 0f..size.width && userPt.y in 0f..size.height) {
                drawCircle(
                    color = MapUserBeacon.copy(alpha = 0.22f + 0.15f * (1f - pulsePhase)),
                    radius = 12f + pulsePhase * 6f,
                    center = userPt
                )
                drawCircle(color = MapWater, radius = 7.5f, center = userPt)
                drawCircle(color = MapUserBeacon, radius = 5.5f, center = userPt)
                drawCircle(color = Color.White, radius = 2.1f, center = userPt)
            }
        }

        // Top-left Venezuela scope pill
        Surface(
            color = SlateSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .border(1.dp, SlateBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(TealSafe)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "SOLO VENEZUELA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Bottom legend strip (compact, clear)
        if (focusEarthquake == null) {
            Surface(
                color = SlateSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .border(1.dp, SlateBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    LegendDot(com.example.ui.theme.LevelGreen, "Suave")
                    LegendDot(com.example.ui.theme.LevelYellow, "Medio")
                    LegendDot(com.example.ui.theme.LevelRed, "Fuerte")
                    LegendDot(com.example.ui.theme.LevelPurple, "Mega")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
    }
}

private fun DrawScope.drawGeoPolygon(
    polygon: List<GeoPoint>,
    proj: MapProjection,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float
) {
    if (polygon.isEmpty()) return
    val path = Path()
    polygon.forEachIndexed { idx, gp ->
        val p = proj.toOffset(gp.lat, gp.lon)
        if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawGraticule(
    proj: MapProjection,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle
) {
    val startLat = kotlin.math.ceil(proj.minLat / 2.0).toInt() * 2
    val endLat = kotlin.math.floor(proj.maxLat / 2.0).toInt() * 2
    for (lat in startLat..endLat step 2) {
        val p1 = proj.toOffset(lat.toDouble(), proj.minLon)
        val p2 = proj.toOffset(lat.toDouble(), proj.maxLon)
        if (p1.y in 12f..(size.height - 12f)) {
            drawLine(MapGridLine, Offset(0f, p1.y), Offset(size.width, p2.y), strokeWidth = 1f)
            drawText(textMeasurer, "${lat}°N", Offset(size.width - 28f, p1.y - 12f), labelStyle)
        }
    }
    val startLon = kotlin.math.ceil(proj.minLon / 3.0).toInt() * 3
    val endLon = kotlin.math.floor(proj.maxLon / 3.0).toInt() * 3
    for (lon in startLon..endLon step 3) {
        val p1 = proj.toOffset(proj.minLat, lon.toDouble())
        val p2 = proj.toOffset(proj.maxLat, lon.toDouble())
        if (p1.x in 16f..(size.width - 28f)) {
            drawLine(MapGridLine, Offset(p1.x, 0f), Offset(p2.x, size.height), strokeWidth = 1f)
        }
    }
}
