package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.Earthquake
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "earthquakes")
data class EarthquakeEntity(
    @PrimaryKey val id: String,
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
    val source: String = "USGS"
) {
    fun toDomain(): Earthquake = Earthquake(
        id = id,
        magnitude = magnitude,
        placeSpanish = placeSpanish,
        rawPlace = rawPlace,
        stateName = stateName,
        timeMillis = timeMillis,
        updatedMillis = updatedMillis,
        lat = lat,
        lon = lon,
        depthKm = depthKm,
        url = url,
        feltReports = feltReports,
        alertLevel = alertLevel,
        isDrill = false,
        source = source
    )

    companion object {
        fun fromDomain(eq: Earthquake): EarthquakeEntity = EarthquakeEntity(
            id = eq.id,
            magnitude = eq.magnitude,
            placeSpanish = eq.placeSpanish,
            rawPlace = eq.rawPlace,
            stateName = eq.stateName,
            timeMillis = eq.timeMillis,
            updatedMillis = eq.updatedMillis,
            lat = eq.lat,
            lon = eq.lon,
            depthKm = eq.depthKm,
            url = eq.url,
            feltReports = eq.feltReports,
            alertLevel = eq.alertLevel,
            source = eq.source
        )
    }
}

@Entity(tableName = "alerted_events")
data class AlertedEventEntity(
    @PrimaryKey val eventId: String,
    val alertedAtMillis: Long
)

@Dao
interface EarthquakeDao {
    @Query("SELECT * FROM earthquakes ORDER BY timeMillis DESC")
    fun observeAll(): Flow<List<EarthquakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EarthquakeEntity>)

    @Query("DELETE FROM earthquakes WHERE timeMillis < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM alerted_events WHERE eventId = :eventId)")
    suspend fun wasAlerted(eventId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markAlerted(item: AlertedEventEntity)

    @Query("SELECT COUNT(*) FROM earthquakes")
    suspend fun count(): Int
}

@Database(
    entities = [EarthquakeEntity::class, AlertedEventEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SismoDatabase : RoomDatabase() {
    abstract fun earthquakeDao(): EarthquakeDao

    companion object {
        @Volatile
        private var INSTANCE: SismoDatabase? = null

        fun getInstance(context: Context): SismoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SismoDatabase::class.java,
                    "sismove_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
