package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class EmscResponse(
    val type: String?,
    val features: List<EmscFeature> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EmscFeature(
    val id: String,
    val properties: EmscProperties,
    val geometry: EmscGeometry
)

@JsonClass(generateAdapter = true)
data class EmscProperties(
    val mag: Double?,
    val time: String?, // ISO-8601 UTC e.g. "2026-12-22T15:10:02.0Z"
    val lastupdate: String?,
    val flynn_region: String?,
    val lat: Double?,
    val lon: Double?,
    val depth: Double?,
    val unid: String?,
    val source_catalog: String?
)

@JsonClass(generateAdapter = true)
data class EmscGeometry(
    val type: String?,
    val coordinates: List<Double> = emptyList() // [lon, lat, -depthKm]
)

/**
 * European-Mediterranean Seismological Centre (SeismicPortal) public FDSN JSON API.
 * Catches smaller Venezuelan tremors (M 2.0–3.5) that global USGS often omits or delays.
 */
interface EmscApiService {
    @GET("fdsnws/event/1/query")
    suspend fun getVenezuelaEarthquakes(
        @Query("format") format: String = "json",
        @Query("minlat") minLat: Double,
        @Query("maxlat") maxLat: Double,
        @Query("minlon") minLon: Double,
        @Query("maxlon") maxLon: Double,
        @Query("minmagnitude") minMag: Double = 1.5,
        @Query("start") startTimeIso: String,
        @Query("orderby") orderBy: String = "time",
        @Query("limit") limit: Int = 120
    ): EmscResponse

    companion object {
        private const val BASE_URL = "https://www.seismicportal.eu/"

        fun create(): EmscApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(EmscApiService::class.java)
        }
    }
}
