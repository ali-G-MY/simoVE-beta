package com.example.data.repository

import com.example.data.local.AlertedEventEntity
import com.example.data.local.EarthquakeDao
import com.example.data.local.EarthquakeEntity
import com.example.data.model.Earthquake
import com.example.data.model.GeoMath
import com.example.data.model.VenezuelaGeoData
import com.example.data.prefs.UserAlertSettings
import com.example.data.remote.EmscApiService
import com.example.data.remote.UsgsApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

sealed interface SyncResult {
    data class Success(
        val fetchedCount: Int,
        val activeSources: String,
        val newlyAlerted: Earthquake?,
        val syncedAtMillis: Long
    ) : SyncResult

    data class Error(val messageEs: String) : SyncResult
}

class SismoRepository(
    private val usgsApi: UsgsApiService,
    private val emscApi: EmscApiService,
    private val dao: EarthquakeDao
) {
    val earthquakes: Flow<List<Earthquake>> = dao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    suspend fun syncVenezuelaEarthquakes(
        settings: UserAlertSettings,
        daysBack: Int = 30
    ): SyncResult = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        val startMillis = nowMillis - daysBack * 86_400_000L
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val startTimeIso = isoFormat.format(Date(startMillis))
        val hadCachedBefore = dao.count() > 0

        // Fetch BOTH USGS and EMSC concurrently to catch both major quakes and lighter M 2.0–3.5 tremors
        val (usgsResult, emscResult) = coroutineScope {
            val usgsDeferred = async { fetchFromUsgs(startTimeIso) }
            val emscDeferred = async { fetchFromEmsc(startTimeIso) }
            usgsDeferred.await() to emscDeferred.await()
        }

        val usgsOk = usgsResult != null
        val emscOk = emscResult != null

        if (!usgsOk && !emscOk) {
            return@withContext SyncResult.Error(
                messageEs = "Sin conexión con USGS ni EMSC. Mostrando último registro guardado."
            )
        }

        val combined = mergeAndDeduplicate(
            usgsEvents = usgsResult.orEmpty(),
            emscEvents = emscResult.orEmpty()
        ).sortedByDescending { it.timeMillis }

        if (combined.isNotEmpty()) {
            dao.upsertAll(combined.map { EarthquakeEntity.fromDomain(it) })
        }
        // Keep 35 days of history cached locally
        dao.pruneOlderThan(nowMillis - 35L * 86_400_000L)

        // Evaluate early-warning alert trigger for genuinely recent, unseen earthquakes
        var newlyAlerted: Earthquake? = null
        if (settings.alertsEnabled) {
            val freshThresholdMillis = nowMillis - 20L * 60_000L // last 20 minutes (catches delayed EMSC/USGS reports)
            for (eq in combined) {
                val isRecent = eq.timeMillis >= freshThresholdMillis
                val meetsMag = eq.magnitude >= settings.minMagnitude
                val distKm = eq.distanceKmFrom(settings.selectedCity)
                val withinRadius = settings.alertRadiusKm >= 1200 || distKm <= settings.alertRadiusKm
                if (isRecent && meetsMag && withinRadius && !dao.wasAlerted(eq.id)) {
                    dao.markAlerted(AlertedEventEntity(eq.id, nowMillis))
                    if (hadCachedBefore || (nowMillis - eq.timeMillis) < 10L * 60_000L) {
                        if (newlyAlerted == null || eq.magnitude > newlyAlerted.magnitude) {
                            newlyAlerted = eq
                        }
                    }
                }
            }
        }

        val sourcesLabel = when {
            usgsOk && emscOk -> "USGS + EMSC"
            usgsOk -> "USGS"
            else -> "EMSC"
        }

        SyncResult.Success(
            fetchedCount = combined.size,
            activeSources = sourcesLabel,
            newlyAlerted = newlyAlerted,
            syncedAtMillis = nowMillis
        )
    }

    private suspend fun fetchFromUsgs(startTimeIso: String): List<Earthquake>? {
        return try {
            val response = usgsApi.getVenezuelaEarthquakes(
                minLat = VenezuelaGeoData.QUERY_MIN_LAT,
                maxLat = VenezuelaGeoData.QUERY_MAX_LAT,
                minLon = VenezuelaGeoData.QUERY_MIN_LON,
                maxLon = VenezuelaGeoData.QUERY_MAX_LON,
                minMag = 0.5,
                startTimeIso = startTimeIso,
                limit = 200
            )
            response.features.mapNotNull { feature ->
                val coords = feature.geometry.coordinates
                if (coords.size < 2) return@mapNotNull null
                val lon = coords[0]
                val lat = coords[1]
                val depth = coords.getOrNull(2)?.coerceAtLeast(0.0) ?: 10.0
                val mag = feature.properties.mag ?: return@mapNotNull null
                val time = feature.properties.time ?: return@mapNotNull null
                val rawPlace = feature.properties.place.orEmpty()
                val eventType = feature.properties.type ?: "earthquake"
                if (eventType != "earthquake") return@mapNotNull null
                if (!VenezuelaGeoData.isVenezuelaRelevant(lat, lon, rawPlace)) return@mapNotNull null

                val (placeEs, stateEs) = GeoMath.formatPlaceSpanish(rawPlace, lat, lon)
                Earthquake(
                    id = "usgs_${feature.id}",
                    magnitude = mag,
                    placeSpanish = placeEs,
                    rawPlace = rawPlace,
                    stateName = stateEs,
                    timeMillis = time,
                    updatedMillis = feature.properties.updated ?: time,
                    lat = lat,
                    lon = lon,
                    depthKm = depth,
                    url = feature.properties.url,
                    feltReports = feature.properties.felt ?: 0,
                    alertLevel = feature.properties.alert,
                    isDrill = false,
                    source = "USGS"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchFromEmsc(startTimeIso: String): List<Earthquake>? {
        return try {
            val response = emscApi.getVenezuelaEarthquakes(
                minLat = VenezuelaGeoData.QUERY_MIN_LAT,
                maxLat = VenezuelaGeoData.QUERY_MAX_LAT,
                minLon = VenezuelaGeoData.QUERY_MIN_LON,
                maxLon = VenezuelaGeoData.QUERY_MAX_LON,
                minMag = 0.5,
                startTimeIso = startTimeIso,
                limit = 200
            )
            response.features.mapNotNull { feature ->
                val props = feature.properties
                val coords = feature.geometry.coordinates
                val lon = props.lon ?: coords.getOrNull(0) ?: return@mapNotNull null
                val lat = props.lat ?: coords.getOrNull(1) ?: return@mapNotNull null
                val rawDepth = props.depth ?: coords.getOrNull(2)?.let { abs(it) } ?: 10.0
                val depth = rawDepth.coerceAtLeast(0.0)
                val mag = props.mag ?: return@mapNotNull null
                val time = parseIsoToMillis(props.time) ?: return@mapNotNull null
                val updated = parseIsoToMillis(props.lastupdate) ?: time
                val region = props.flynn_region.orEmpty()
                if (!VenezuelaGeoData.isVenezuelaRelevant(lat, lon, region)) return@mapNotNull null

                val (placeEs, stateEs) = GeoMath.formatPlaceSpanish(region, lat, lon)
                val emscUrl = props.unid?.let { "https://www.emsc-csem.org/Earthquake_information/earthquake.php?id=$it" }
                Earthquake(
                    id = "emsc_${props.unid ?: feature.id}",
                    magnitude = mag,
                    placeSpanish = placeEs,
                    rawPlace = region,
                    stateName = stateEs,
                    timeMillis = time,
                    updatedMillis = updated,
                    lat = lat,
                    lon = lon,
                    depthKm = depth,
                    url = emscUrl,
                    feltReports = 0,
                    alertLevel = null,
                    isDrill = false,
                    source = "EMSC"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun mergeAndDeduplicate(
        usgsEvents: List<Earthquake>,
        emscEvents: List<Earthquake>
    ): List<Earthquake> {
        val merged = usgsEvents.toMutableList()
        for (emsc in emscEvents) {
            val matchIndex = merged.indexOfFirst { existing ->
                val timeDiff = abs(existing.timeMillis - emsc.timeMillis)
                if (timeDiff > 120_000L) return@indexOfFirst false
                val distKm = GeoMath.haversineKm(existing.lat, existing.lon, emsc.lat, emsc.lon)
                distKm <= 65.0
            }
            if (matchIndex >= 0) {
                // Confirmed by both global networks
                merged[matchIndex] = merged[matchIndex].copy(source = "USGS · EMSC")
            } else {
                merged.add(emsc)
            }
        }
        return merged
    }

    private fun parseIsoToMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return try {
            val withoutZone = iso.trim().removeSuffix("Z").substringBefore("+")
            val parts = withoutZone.split(".")
            val dateTimePart = parts[0] // yyyy-MM-dd'T'HH:mm:ss
            val fracPart = parts.getOrNull(1)?.filter { it.isDigit() } ?: ""
            val millisStr = when {
                fracPart.isEmpty() -> "000"
                fracPart.length >= 3 -> fracPart.take(3)
                else -> fracPart.padEnd(3, '0')
            }
            val normalized = "$dateTimePart.$millisStr"
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            fmt.parse(normalized)?.time
        } catch (_: Exception) {
            null
        }
    }
}
