package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class VenezuelaDaySnapshot(
    val nowMillis: Long,
    val startOfTodayMillis: Long,
    val startOfYesterdayMillis: Long,
    val startOfTomorrowMillis: Long,
    val startOf7DaysMillis: Long,
    val startOf30DaysMillis: Long,
    val todayShortDate: String,      // e.g. "22 dic"
    val todayFullDate: String,       // e.g. "22 dic 2026"
    val countdownText: String,       // e.g. "07:45:12"
    val dayProgress: Float           // 0f..1f progress through current day
)

object VenezuelaClock {
    val venezuelaTz: TimeZone = TimeZone.getTimeZone("America/Caracas")
    private val esVeLocale = Locale("es", "VE")

    fun snapshot(nowMillis: Long = System.currentTimeMillis()): VenezuelaDaySnapshot {
        val cal = Calendar.getInstance(venezuelaTz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfToday = cal.timeInMillis

        val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val startOfTomorrow = tomorrowCal.timeInMillis

        val yesterdayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val startOfYesterday = yesterdayCal.timeInMillis

        val weekCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
        val startOf7Days = weekCal.timeInMillis

        val monthCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -29) }
        val startOf30Days = monthCal.timeInMillis

        val remainingMs = (startOfTomorrow - nowMillis).coerceAtLeast(0L)
        val totalSec = remainingMs / 1000L
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        val countdown = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

        val elapsedMs = (nowMillis - startOfToday).coerceIn(0L, 86_400_000L)
        val progress = (elapsedMs / 86_400_000f).coerceIn(0f, 1f)

        val shortFmt = SimpleDateFormat("d MMM", esVeLocale).apply { timeZone = venezuelaTz }
        val fullFmt = SimpleDateFormat("d MMM yyyy", esVeLocale).apply { timeZone = venezuelaTz }

        return VenezuelaDaySnapshot(
            nowMillis = nowMillis,
            startOfTodayMillis = startOfToday,
            startOfYesterdayMillis = startOfYesterday,
            startOfTomorrowMillis = startOfTomorrow,
            startOf7DaysMillis = startOf7Days,
            startOf30DaysMillis = startOf30Days,
            todayShortDate = shortFmt.format(Date(startOfToday)).lowercase(),
            todayFullDate = fullFmt.format(Date(startOfToday)).lowercase(),
            countdownText = countdown,
            dayProgress = progress
        )
    }

    fun formatShortDate(timeMillis: Long): String {
        val fmt = SimpleDateFormat("d MMM", esVeLocale).apply { timeZone = venezuelaTz }
        return fmt.format(Date(timeMillis)).lowercase()
    }

    fun formatEventClock(timeMillis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", esVeLocale).apply { timeZone = venezuelaTz }
        return fmt.format(Date(timeMillis))
    }

    fun calendarBucketLabel(timeMillis: Long, snap: VenezuelaDaySnapshot): String {
        val dateStr = formatShortDate(timeMillis)
        return when {
            timeMillis >= snap.startOfTodayMillis -> "HOY · $dateStr"
            timeMillis >= snap.startOfYesterdayMillis -> "AYER · $dateStr (ÚLTIMOS 7 DÍAS)"
            timeMillis >= snap.startOf7DaysMillis -> "ÚLTIMOS 7 DÍAS · $dateStr"
            else -> "ANTERIORES · $dateStr"
        }
    }
}
