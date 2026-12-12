package com.example.pomodoro.ui.stats

import android.app.Application
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.R
import com.example.pomodoro.data.AppData
import com.example.pomodoro.data.stats.DayStat
import com.example.pomodoro.data.stats.Stats
import com.example.pomodoro.data.stats.StatsCalculator
import com.example.pomodoro.sound.Sfx
import com.example.pomodoro.ui.components.DangerConfirmDialog
import com.example.pomodoro.ui.components.DangerResetSection
import com.example.pomodoro.ui.tasks.RipeTomato
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// İstatistik ekranının kayıtlara ve seslere erişimi
class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApplication
    val data = app.repository.data
    fun play(sfx: Sfx) = app.sounds.play(sfx)
    fun clearStats() {
        app.sounds.play(Sfx.DELETE)
        app.repository.clearStats()
    }
}

// Bir günde çizilecek en fazla domates, fazlası sayıyla yazılır
private const val MAX_DRAWN = 10

// Bahçe ve Rapor görünümleri arasında geçilen istatistik ekranı
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(),
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val stats = remember(data) { StatsCalculator.compute(data) }
    var garden by rememberSaveable { mutableStateOf(true) }
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        item {
            ViewSwitch(garden) {
                if (it != garden) viewModel.play(Sfx.SELECT)
                garden = it
            }
        }
        if (garden) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile(stringResource(R.string.stat_today), "${stats.todayCount} 🍅")
                    Tile(stringResource(R.string.stat_streak), pluralStringResource(R.plurals.days, stats.streak, stats.streak))
                    Tile(stringResource(R.string.stat_harvest), "${stats.harvested} 🧺")
                }
            }
            item { GardenCard(data, onNav = { viewModel.play(Sfx.SKIP) }) }
            item { BadgesSection(data, stats, onTap = { viewModel.play(Sfx.SELECT) }) }
        } else {
            item { ReportTiles(stats) }
            item { WeekChart(stats.last7) }
            item { Summary(stats) }
            if (stats.byTask.isNotEmpty()) item { ByTask(stats) }
        }
        item {
            DangerResetSection(stringResource(R.string.clear_stats), data.sessions.isNotEmpty()) { confirmClear = true }
        }
    }

    if (confirmClear) {
        DangerConfirmDialog(
            title = stringResource(R.string.clear_stats_title),
            message = stringResource(R.string.clear_stats_message),
            confirm = stringResource(R.string.delete),
            onConfirm = viewModel::clearStats,
            onDismiss = { confirmClear = false },
        )
    }
}

// Tam genişlikte ve seçili tarafı dolu olan Bahçe Rapor seçimi
@Composable
private fun ViewSwitch(garden: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        listOf(true to stringResource(R.string.view_garden), false to stringResource(R.string.view_report)).forEach { (isGarden, label) ->
            val selected = isGarden == garden
            val bg by animateColorAsState(if (selected) colors.primary else Color.Transparent, label = "switch")
            Text(
                label,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onChange(isGarden) }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun RowScope.Tile(label: String, value: String, sub: String? = null) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

// Haftanın her günü toprakta bir sıra, biten her pomodoro o sıraya bir domates
@Composable
private fun GardenCard(data: AppData, onNav: () -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val oldest = remember(data) { StatsCalculator.oldestWeekOffset(data) }
    val days = remember(data, offset) { StatsCalculator.week(data, offset) }
    val today = LocalDate.now()
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val fmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onNav(); offset++ }, enabled = offset < oldest) { Text("‹", fontSize = 22.sp) }
            Text(
                when (offset) {
                    0 -> stringResource(R.string.this_week)
                    1 -> stringResource(R.string.last_week)
                    else -> "${days.first().date.format(fmt)} – ${days.last().date.format(fmt)}"
                },
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = { onNav(); offset-- }, enabled = offset > 0) { Text("›", fontSize = 22.sp) }
        }
        Text(
            stringResource(R.string.week_total, days.sumOf { it.count }, String.format(locale, "%.1f", days.sumOf { it.minutes } / 60f)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        days.forEach { day -> GardenRow(day, isToday = day.date == today, isPast = day.date.isBefore(today), locale = locale) }
        // Bahçedeki işaretlerin açıklaması
        Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Legend("🍅", stringResource(R.string.legend_tomato))
            Legend("🌱", stringResource(R.string.legend_sprout))
            Legend("+3", stringResource(R.string.legend_more, MAX_DRAWN))
        }
    }
}

@Composable
private fun GardenRow(day: DayStat, isToday: Boolean, isPast: Boolean, locale: Locale) {
    val colors = MaterialTheme.colorScheme
    val soil = Color(0xFF8B5A3C)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isToday) colors.primaryContainer else Color.Transparent)
            .border(if (isToday) 1.5.dp else 0.dp, if (isToday) colors.primary else Color.Transparent, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
            modifier = Modifier.width(44.dp),
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.labelLarge,
        )
        Box(Modifier.weight(1f).height(30.dp), contentAlignment = Alignment.CenterStart) {
            // Toprak çizgisi
            Canvas(Modifier.fillMaxWidth().height(30.dp)) {
                drawRoundRect(soil.copy(alpha = .35f), Offset(0f, size.height - 5.dp.toPx()), Size(size.width, 4.dp.toPx()), CornerRadius(4f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    day.count > 0 -> repeat(minOf(day.count, MAX_DRAWN)) { RipeTomato(1f, size = 20) }
                    isPast -> Text("🌱", fontSize = 16.sp)
                }
                if (day.count > MAX_DRAWN) Text("+${day.count - MAX_DRAWN}", fontWeight = FontWeight.Bold, color = colors.primary)
            }
        }
        Text("${day.count}", modifier = Modifier.width(28.dp), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun Legend(mark: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(mark, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// Raporun üstündeki dört kutu
@Composable
private fun ReportTiles(s: Stats) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(stringResource(R.string.stat_today), "${s.todayCount} 🍅", formatMinutes(s.todayMinutes))
            Tile(stringResource(R.string.stat_week), "${s.weekCount} 🍅", formatMinutes(s.weekMinutes))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(
                stringResource(R.string.stat_streak),
                pluralStringResource(R.plurals.days, s.streak, s.streak),
                stringResource(R.string.longest_streak, s.longestStreak),
            )
            Tile(stringResource(R.string.stat_total), formatMinutes(s.totalMinutes), "${s.totalCount} 🍅")
        }
    }
}

@Composable
private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) stringResource(R.string.hours_minutes, h, m) else stringResource(R.string.minutes_only, m)
}

// Son yedi günün çubuk grafiği, bugünün çubuğu vurgulu
@Composable
private fun WeekChart(days: List<DayStat>) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val max = (days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .padding(14.dp),
    ) {
        Text(stringResource(R.string.last_7_days), fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().height(150.dp).padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEachIndexed { i, d ->
                val isToday = i == days.lastIndex
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${d.count}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((100f * d.count / max).coerceAtLeast(4f).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(if (isToday) colors.primary else colors.primary.copy(alpha = .35f)),
                    )
                    Text(
                        d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

// Sayıları cümlelere çeviren yazılı rapor
@Composable
private fun Summary(s: Stats) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val lines = buildList {
        if (s.weekCount == 0) {
            add("🌱" to stringResource(R.string.sum_empty))
        } else {
            add("🍅" to stringResource(R.string.sum_week, s.weekCount, formatMinutes(s.weekMinutes)))
            s.bestDay?.let { add("📅" to stringResource(R.string.sum_best_day, it.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale), it.count)) }
            s.busiestHour?.let { add("⏰" to stringResource(R.string.sum_hour, "%02d:00".format(it), "%02d:00".format((it + 1) % 24))) }
            add("📈" to stringResource(R.string.sum_average, String.format(locale, "%.1f", s.average7), s.activeDays7))
        }
        if (s.streak > 0) add("🔥" to stringResource(R.string.sum_streak, s.streak, s.longestStreak))
        add("✅" to stringResource(R.string.sum_tasks, s.harvested, s.growing))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.summary), fontWeight = FontWeight.Bold)
        // Her satırın başında yuvarlak zeminli bir emoji durur
        lines.forEach { (emoji, text) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) { Text(emoji, fontSize = 15.sp) }
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ByTask(s: Stats) {
    val max = s.byTask.maxOf { it.count }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.by_task), fontWeight = FontWeight.Bold)
        s.byTask.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t.title, modifier = Modifier.width(110.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(
                    Modifier
                        .weight(t.count.toFloat() / max)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                if (t.count < max) Box(Modifier.weight(1f - t.count.toFloat() / max))
                Text("${t.count} 🍅", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
