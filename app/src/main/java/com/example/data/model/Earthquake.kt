package com.example.data.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class Earthquake(
    val id: String,
    val magnitude: Double,
    val placeSpanish: String,
    val rawPlace: String,
    val stateName: String,
    val timeMillis: Long,
    val updatedMillis: Long,
    val lat: Double,
    val lon: Double,
    val depthKm: Double,
    val url: String?,
    val feltReports: Int,
    val alertLevel: String?,
    val isDrill: Boolean = false,
    val source: String = "USGS"
) {
    fun distanceKmFrom(city: VenezuelanCity): Double =
        GeoMath.haversineKm(lat, lon, city.lat, city.lon)

    fun pWaveTravelSeconds(distanceKm: Double): Double =
        distanceKm / 6.0 // Typical crustal P-wave velocity ~6.0 km/s

    fun sWaveTravelSeconds(distanceKm: Double): Double =
        distanceKm / 3.5 // Typical crustal S-wave (destructive) velocity ~3.5 km/s

    fun estimatedSRemainingSeconds(distanceKm: Double, nowMillis: Long = System.currentTimeMillis()): Double {
        val elapsedSec = max(0.0, (nowMillis - timeMillis) / 1000.0)
        return max(0.0, sWaveTravelSeconds(distanceKm) - elapsedSec)
    }

    fun estimatedMmiAt(distanceKm: Double): Int {
        // Simplified regional attenuation approximation for felt intensity display (I–X)
        val hypoDist = sqrt(distanceKm * distanceKm + depthKm * depthKm + 100.0)
        val raw = 1.5 * magnitude - 3.2 * (ln(hypoDist) / ln(10.0)) + 2.4
        return raw.roundToInt().coerceIn(1, 10)
    }

    fun mmiLabelEs(mmi: Int): String = when (mmi) {
        1 -> "I · No perceptible"
        2 -> "II · Muy leve"
        3 -> "III · Leve en interiores"
        4 -> "IV · Moderado / perceptible"
        5 -> "V · Fuerte / objetos vibran"
        6 -> "VI · Muy fuerte"
        7 -> "VII · Daños leves"
        8 -> "VIII · Daños considerables"
        9 -> "IX · Severo"
        else -> "X · Extremo"
    }

    fun depthCategoryEs(): String = when {
        depthKm < 35.0 -> "Superficial"
        depthKm < 100.0 -> "Intermedio"
        else -> "Profundo"
    }
}

object GeoMath {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun compassDirectionEs(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): String {
        val dLon = Math.toRadians(toLon - fromLon)
        val y = sin(dLon) * cos(Math.toRadians(toLat))
        val x = cos(Math.toRadians(fromLat)) * sin(Math.toRadians(toLat)) -
            sin(Math.toRadians(fromLat)) * cos(Math.toRadians(toLat)) * cos(dLon)
        val bearing = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return when (bearing) {
            in 22.5..67.5 -> "NE"
            in 67.5..112.5 -> "E"
            in 112.5..157.5 -> "SE"
            in 157.5..202.5 -> "S"
            in 202.5..247.5 -> "SO"
            in 247.5..292.5 -> "O"
            in 292.5..337.5 -> "NO"
            else -> "N"
        }
    }

    fun formatDistanceKm(km: Double): String = when {
        km < 1.0 -> "< 1 km"
        km < 10.0 -> String.format("%.1f km", km)
        else -> "${km.roundToInt()} km"
    }

    fun formatRelativeTimeEs(eventTimeMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSec = max(0L, (nowMillis - eventTimeMillis) / 1000L)
        return when {
            diffSec < 45L -> "Hace instantes"
            diffSec < 90L -> "Hace 1 min"
            diffSec < 3600L -> "Hace ${diffSec / 60L} min"
            diffSec < 7200L -> "Hace 1 hora"
            diffSec < 86_400L -> "Hace ${diffSec / 3600L} h"
            diffSec < 172_800L -> "Ayer"
            else -> "Hace ${diffSec / 86_400L} días"
        }
    }

    fun formatPlaceSpanish(rawPlace: String, lat: Double, lon: Double): Pair<String, String> {
        val nearest = VenezuelaGeoData.nearestCity(lat, lon)
        val distToNearest = haversineKm(nearest.lat, nearest.lon, lat, lon)
        val dir = compassDirectionEs(nearest.lat, nearest.lon, lat, lon)

        // Translate standard USGS English phrasing cleanly when available
        val regex = Regex("""(\d+)\s*km\s+([NSEW]{1,3})\s+of\s+([^,]+)(?:,\s*(.+))?""", RegexOption.IGNORE_CASE)
        val match = regex.find(rawPlace)
        if (match != null) {
            val km = match.groupValues[1]
            val enDir = match.groupValues[2].uppercase()
            val esDir = enDir
                .replace("W", "O")
            val city = match.groupValues[3].trim()
            val region = match.groupValues[4].trim()
            val displayCity = if (city.contains("Trinidad", ignoreCase = true)) {
                "Golfo de Paria"
            } else {
                city
            }
            val state = if (region.contains("Venezuela", ignoreCase = true) || region.isBlank()) {
                nearest.state
            } else if (region.contains("Colombia", ignoreCase = true)) {
                "Frontera · ${nearest.state}"
            } else {
                nearest.state
            }
            val prefix = if (displayCity == "Golfo de Paria") {
                "A $km km al $esDir de ${nearest.name}"
            } else {
                "A $km km al $esDir de $displayCity"
            }
            return prefix to state
        }

        val cleanRegion = if (lat > 10.65 && lon in -68.5..-61.5) {
            "Mar Caribe · ${nearest.state}"
        } else {
            nearest.state
        }
        val rounded = max(1, distToNearest.roundToInt())
        val label = if (distToNearest < 12.0) {
            "Cerca de ${nearest.name}, ${nearest.state}"
        } else {
            "A $rounded km al $dir de ${nearest.name}"
        }
        return label to cleanRegion
    }

    fun formatDurationSeconds(seconds: Double): String {
        val total = max(0, seconds.roundToInt())
        val mins = total / 60
        val secs = total % 60
        return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }

    fun createDrillEarthquake(targetCity: VenezuelanCity, magnitude: Double = 5.4): Earthquake {
        // Synthetic drill event ~95 km from user along nearest fault direction, ALWAYS flagged isDrill = true
        val drillLat = min(11.4, targetCity.lat + 0.52)
        val drillLon = targetCity.lon + 0.68
        val (place, state) = formatPlaceSpanish("", drillLat, drillLon)
        return Earthquake(
            id = "drill_${System.currentTimeMillis()}",
            magnitude = magnitude,
            placeSpanish = "SIMULACRO · $place",
            rawPlace = "Simulacro de Alerta Temprana SismoVE",
            stateName = state,
            timeMillis = System.currentTimeMillis(),
            updatedMillis = System.currentTimeMillis(),
            lat = drillLat,
            lon = drillLon,
            depthKm = 18.0,
            url = null,
            feltReports = 0,
            alertLevel = null,
            isDrill = true
        )
    }
}
