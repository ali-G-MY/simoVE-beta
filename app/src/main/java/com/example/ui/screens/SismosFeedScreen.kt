package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Earthquake
import com.example.data.model.VenezuelaClock
import com.example.ui.FeedFilter
import com.example.ui.FeedSort
import com.example.ui.SismoUiState
import com.example.ui.SyncStatus
import com.example.ui.TimeRange
import com.example.ui.components.DayResetTimerStrip
import com.example.ui.components.EarthquakeCard
import com.example.ui.components.rememberVenezuelaDaySnapshot
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.LevelPurple
import com.example.ui.theme.LevelRed
import com.example.ui.theme.LevelYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TealSafe
import com.example.ui.theme.TealSafeContainer

@Composable
fun SismosFeedScreen(
    uiState: SismoUiState,
    onSetFilter: (FeedFilter) -> Unit,
    onSetSort: (FeedSort) -> Unit,
    onSetTimeRange: (TimeRange) -> Unit,
    onRefresh: () -> Unit,
    onOpenEventDetail: (Earthquake) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val daySnap = rememberVenezuelaDaySnapshot()

    val matchingBase = remember(uiState.earthquakes, uiState.feedFilter, uiState.settings.selectedCity) {
        uiState.earthquakes.filter { eq ->
            when (uiState.feedFilter) {
                FeedFilter.ALL -> true
                FeedFilter.LIGHT -> eq.magnitude < 3.5
                FeedFilter.MAG_3 -> eq.magnitude >= 3.5
                FeedFilter.MAG_4 -> eq.magnitude >= 5.0
                FeedFilter.NEAR -> eq.distanceKmFrom(uiState.settings.selectedCity) <= 250.0
            }
        }
    }

    // Strict Venezuela calendar-day counts that auto-reset at 00:00:00 VET
    val countDay = remember(matchingBase, daySnap.startOfTodayMillis) {
        matchingBase.count { it.timeMillis >= daySnap.startOfTodayMillis }
    }
    val countWeek = remember(matchingBase, daySnap.startOf7DaysMillis) {
        matchingBase.count { it.timeMillis >= daySnap.startOf7DaysMillis }
    }
    val countMonth = remember(matchingBase, daySnap.startOf30DaysMillis) {
        matchingBase.count { it.timeMillis >= daySnap.startOf30DaysMillis }
    }

    val filtered = remember(matchingBase, uiState.feedSort, uiState.timeRange, daySnap.startOfTodayMillis) {
        val cutoff = when (uiState.timeRange) {
            TimeRange.DAY -> daySnap.startOfTodayMillis
            TimeRange.WEEK -> daySnap.startOf7DaysMillis
            TimeRange.MONTH -> daySnap.startOf30DaysMillis
        }
        val list = matchingBase.filter { it.timeMillis >= cutoff }
        when (uiState.feedSort) {
            FeedSort.RECENT -> list.sortedByDescending { it.timeMillis }
            FeedSort.HIGHEST -> list.sortedByDescending { it.magnitude }
        }
    }

    val groupedByBucket = remember(filtered, uiState.feedSort, daySnap.startOfTodayMillis) {
        if (uiState.feedSort == FeedSort.RECENT) {
            filtered.groupBy { VenezuelaClock.calendarBucketLabel(it.timeMillis, daySnap) }
        } else {
            emptyMap()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sismos en Venezuela",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "$countDay hoy (${daySnap.todayShortDate}) · $countWeek en 7 días (${uiState.activeSources})",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            IconButton(
                onClick = {
                    onSetSort(if (uiState.feedSort == FeedSort.RECENT) FeedSort.HIGHEST else FeedSort.RECENT)
                },
                modifier = Modifier.testTag("feed_sort_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Ordenar por fecha o magnitud",
                    tint = if (uiState.feedSort == FeedSort.HIGHEST) TealSafe else MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("feed_refresh_button")
            ) {
                if (uiState.syncStatus == SyncStatus.SYNCING) {
                    CircularProgressIndicator(color = TealSafe, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Live 24-hour reset timer strip
        DayResetTimerStrip(
            snapshot = daySnap,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Time range segmented row using calendar-day reset counts
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SlateSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            TimeRange.entries.forEach { range ->
                val selected = range == uiState.timeRange
                val count = when (range) {
                    TimeRange.DAY -> countDay
                    TimeRange.WEEK -> countWeek
                    TimeRange.MONTH -> countMonth
                }
                val shortLabel = when (range) {
                    TimeRange.DAY -> "Hoy ($count)"
                    TimeRange.WEEK -> "7 días ($count)"
                    TimeRange.MONTH -> "30 d ($count)"
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) TealSafeContainer else SlateSurface)
                        .clickable { onSetTimeRange(range) }
                        .testTag("time_tab_${range.name.lowercase()}")
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) TealSafe else InkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Magnitude & distance filter chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            FeedFilter.entries.forEach { filter ->
                val selected = filter == uiState.feedFilter
                FilterChip(
                    selected = selected,
                    onClick = { onSetFilter(filter) },
                    label = {
                        Text(
                            text = filter.labelEs,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SlateSurface,
                        labelColor = InkSecondary,
                        selectedContainerColor = TealSafe,
                        selectedLabelColor = ObsidianBg
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = SlateBorder,
                        selectedBorderColor = TealSafe
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }
        }

        // 4-color intensity legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
        ) {
            FeedColorDot(LevelGreen, "Suave")
            FeedColorDot(LevelYellow, "Medio")
            FeedColorDot(LevelRed, "Fuerte")
            FeedColorDot(LevelPurple, "Mega fuerte")
        }

        // Sort indicator + official FUNVISIS cross-check link
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
        ) {
            Text(
                text = "Orden: ${uiState.feedSort.labelEs}",
                style = MaterialTheme.typography.labelSmall,
                color = InkTertiary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.funvisis.gob.ve/"))
                        context.startActivity(intent)
                    }
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Verificar en FUNVISIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealSafe
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.OpenInNew,
                    contentDescription = "Abrir portal oficial FUNVISIS",
                    tint = TealSafe,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        // List content
        if (filtered.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Surface(
                    color = SlateSurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        if (uiState.syncStatus == SyncStatus.INITIALIZING) {
                            CircularProgressIndicator(color = TealSafe)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Cargando sismos reales de Venezuela...",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = InkTertiary,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (uiState.timeRange == TimeRange.DAY) {
                                    "Sin sismos registrados hoy (${daySnap.todayShortDate})"
                                } else {
                                    "Sin eventos para este filtro"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (uiState.timeRange == TimeRange.DAY) {
                                    "El contador se reinicia cada medianoche (hora de Venezuela) para no mezclar sismos de ayer con los de hoy."
                                } else {
                                    "Prueba ampliando el rango de días o revisa FUNVISIS para microsismos muy locales."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.timeRange == TimeRange.DAY && countWeek > 0) {
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = { onSetTimeRange(TimeRange.WEEK) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealSafe,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("jump_to_7days_button")
                                ) {
                                    Text(
                                        text = "Ver últimos 7 días ($countWeek)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else if (uiState.timeRange != TimeRange.MONTH && countMonth > 0) {
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = { onSetTimeRange(TimeRange.MONTH) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealSafe,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("jump_to_30days_button")
                                ) {
                                    Text(
                                        text = "Ver últimos 30 días ($countMonth)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.feedSort == FeedSort.RECENT) {
                    groupedByBucket.forEach { (bucketLabel, events) ->
                        val isToday = bucketLabel.startsWith("HOY ·")
                        val isYesterdayOrWeek = bucketLabel.startsWith("AYER") || bucketLabel.startsWith("ÚLTIMOS 7 DÍAS")
                        item(key = "header_$bucketLabel") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp)
                            ) {
                                Text(
                                    text = bucketLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isToday -> LevelYellow
                                        isYesterdayOrWeek -> TealSafe
                                        else -> InkSecondary
                                    }
                                )
                                Text(
                                    text = "${events.size} evento${if (events.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkTertiary
                                )
                            }
                        }
                        items(items = events, key = { it.id }) { eq ->
                            EarthquakeCard(
                                earthquake = eq,
                                userCity = uiState.settings.selectedCity,
                                onClick = { onOpenEventDetail(eq) },
                                highlightLatest = eq.id == uiState.earthquakes.firstOrNull()?.id
                            )
                        }
                    }
                } else {
                    item(key = "header_highest") {
                        Text(
                            text = "ORDENADOS DE MAYOR A MENOR MAGNITUD",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TealSafe,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(items = filtered, key = { it.id }) { eq ->
                        EarthquakeCard(
                            earthquake = eq,
                            userCity = uiState.settings.selectedCity,
                            onClick = { onOpenEventDetail(eq) },
                            highlightLatest = eq.id == filtered.firstOrNull()?.id
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedColorDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
    }
}
