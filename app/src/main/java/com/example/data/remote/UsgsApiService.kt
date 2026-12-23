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
data class UsgsResponse(
    val type: String?,
    val features: List<UsgsFeature> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UsgsFeature(
    val id: String,
    val properties: UsgsProperties,
    val geometry: UsgsGeometry
)

@JsonClass(generateAdapter = true)
data class UsgsProperties(
    val mag: Double?,
    val place: String?,
    val time: Long?,
    val updated: Long?,
    val url: String?,
    val felt: Int?,
    val alert: String?,
    val type: String?
)

@JsonClass(generateAdapter = true)
data class UsgsGeometry(
    val type: String?,
    val coordinates: List<Double> = emptyList() // [lon, lat, depthKm]
)

interface UsgsApiService {
    @GET("fdsnws/event/1/query")
    suspend fun getVenezuelaEarthquakes(
        @Query("format") format: String = "geojson",
        @Query("minlatitude") minLat: Double,
        @Query("maxlatitude") maxLat: Double,
        @Query("minlongitude") minLon: Double,
        @Query("maxlongitude") maxLon: Double,
        @Query("minmagnitude") minMag: Double = 1.0,
        @Query("starttime") startTimeIso: String,
        @Query("orderby") orderBy: String = "time",
        @Query("limit") limit: Int = 150
    ): UsgsResponse

    companion object {
        private const val BASE_URL = "https://earthquake.usgs.gov/"

        fun create(): UsgsApiService {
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
                .create(UsgsApiService::class.java)
        }
    }
}
