package com.studia.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studia.tracker.data.DayState
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.Stats
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.data.reasonEmoji
import com.studia.tracker.ui.theme.Palette

@Composable
fun ProgressScreen(state: UiState) {
    val (today, _) = rememberNow()
    var selected by remember { mutableStateOf(today) }
    LaunchedEffect(today) { selected = today }
    val stats = remember(state.slots, state.logs) { Stats(state.slots, state.logs) }
    val week = TimeUtil.weekOf(selected)
    val minutes = week.map { stats.minutesOn(it) }
    val weekTotal = minutes.sum()
    val maxMin = maxOf(minutes.maxOrNull() ?: 0, 60)
    val daysSoFar = week.count { !it.isAfter(today) }.coerceAtLeast(1)
    val selMin = stats.minutesOn(selected)

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Surface)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 120.dp),
    ) {
        Text("Your Progress", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 20.dp, top = 20.dp))
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (TimeUtil.weekStart(selected) == TimeUtil.weekStart(today)) "This week, ${TimeUtil.weekLabel(selected)}" else TimeUtil.weekLabel(selected),
                style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
            )
            CircleIcon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous week", size = 36.dp, background = Palette.Mist) { selected = selected.minusWeeks(1) }
            Spacer(Modifier.width(6.dp))
            CircleIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next week", size = 36.dp, background = Palette.Mist) { selected = selected.plusWeeks(1) }
        }

        Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            week.forEach { d ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(Palette.Sky.copy(alpha = 0.6f))) {
                    DayPill(TimeUtil.dayShort(d.dayOfWeek.value), d.dayOfMonth.toString(), d == selected, dot = if (stats.state(d) == DayState.STUDIED) Palette.Indigo else null) { selected = d }
                }
            }
        }

        // Chart card
        Spacer(Modifier.height(14.dp))
        AppCard(Modifier.padding(horizontal = 12.dp).fillMaxWidth(), color = Palette.LavenderSoft) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (selMin > 0) "${TimeUtil.hours(selMin)} on ${TimeUtil.dayLong(selected.dayOfWeek.value)}" else "${TimeUtil.dayLong(selected.dayOfWeek.value)}: no study logged",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "avg ${TimeUtil.hours(weekTotal / daysSoFar)} per day · ${TimeUtil.hours(weekTotal)} this week",
                        style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                    )
                }
                ArrowCircle({ selected = today }, dark = true, contentDescription = "Jump to today")
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().height(190.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                week.forEachIndexed { i, d ->
                    Column(Modifier.weight(1f).fillMaxHeight().press { selected = d }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (minutes[i] > 0) TimeUtil.hoursDecimal(minutes[i]) + "h" else "",
                            style = MaterialTheme.typography.labelSmall, color = Palette.Muted,
                        )
                        Spacer(Modifier.height(4.dp))
                        StudyBar(
                            minutes[i].toFloat() / maxMin, highlighted = d == selected,
                            modifier = Modifier.weight(1f).width(34.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(TimeUtil.dayShort(d.dayOfWeek.value), style = MaterialTheme.typography.labelMedium, color = if (d == selected) Palette.Ink else Palette.Muted)
                    }
                }
            }
        }

        // Tiles
        Spacer(Modifier.height(10.dp))
        val cur = stats.currentStreak(today)
        val best = stats.bestStreak(today)
        val kept = stats.keptPercent(selected, today)
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigTile("$cur", "day streak 🔥", if (cur == 0) "Study today to start one" else "Keep it glowing", Palette.Peach, Modifier.weight(1f))
            BigTile("$best", "best streak ⭐", "Days off don't break it", Palette.Sky, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigTile(TimeUtil.hoursDecimal(weekTotal), "hours this week", "${week.count { stats.state(it) == DayState.STUDIED }} study days", Palette.Blush, Modifier.weight(1f))
            BigTile(kept?.let { "$it%" } ?: "–", "slots kept", "Excused slots don't count", Palette.Mint, Modifier.weight(1f))
        }

        // Hours per subject this week
        val bySubject = stats.minutesBySubject(selected)
        if (bySubject.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            SectionTitle("By subject this week", Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(10.dp))
            AppCard(Modifier.padding(horizontal = 12.dp).fillMaxWidth(), color = Palette.Mist) {
                val top = bySubject.first().second.coerceAtLeast(1)
                bySubject.forEachIndexed { i, (id, min) ->
                    val subject = state.subjectMap[id]
                    val color = subject?.composeColor() ?: Palette.Muted
                    if (i > 0) Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(subject?.name ?: "No subject", style = MaterialTheme.typography.titleSmall, color = Palette.Ink, modifier = Modifier.weight(1f))
                        Text(TimeUtil.hours(min), style = MaterialTheme.typography.labelLarge, color = Palette.Ink)
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Palette.Paper)) {
                        Box(Modifier.fillMaxWidth(min.toFloat() / top).height(10.dp).clip(RoundedCornerShape(50)).background(color))
                    }
                }
            }
        }

        // Day detail
        Spacer(Modifier.height(22.dp))
        SectionTitle(TimeUtil.niceLong(selected), Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(8.dp))
        val dayLogs = stats.logsOn(selected).sortedBy { it.slotStart }
        val planned = stats.slotsOn(selected)
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (dayLogs.isEmpty()) {
                AppCard(Modifier.fillMaxWidth(), color = Palette.Mist) {
                    Text(
                        when {
                            selected.isAfter(today) -> "This day hasn't happened yet 🌱"
                            planned.isEmpty() -> "No slots planned — a free day 🌷"
                            else -> "${planned.size} slot${if (planned.size > 1) "s" else ""} planned, nothing logged."
                        },
                        style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                    )
                }
            }
            dayLogs.forEach { log ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.Mist).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when (log.status) { LogStatus.DONE -> "✅"; LogStatus.OTHER_TIME -> "🔁"; LogStatus.UNAVAILABLE -> reasonEmoji(log.reason) },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.subjectMap[log.subjectId]?.name ?: log.label.ifBlank { "Study session" }, style = MaterialTheme.typography.titleSmall)
                        Text(
                            when (log.status) {
                                LogStatus.DONE -> TimeUtil.range(log.start, log.end)
                                LogStatus.OTHER_TIME -> "${TimeUtil.range(log.start, log.end)} (planned ${TimeUtil.clock(log.slotStart)})"
                                LogStatus.UNAVAILABLE -> "${log.reason} · ${TimeUtil.range(log.slotStart, log.slotEnd)}"
                            },
                            style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                        )
                    }
                    if (log.studied) Text(TimeUtil.hours(log.studiedMinutes), style = MaterialTheme.typography.labelLarge, color = Palette.Indigo)
                }
            }
        }

        // 12-week heatmap
        Spacer(Modifier.height(22.dp))
        SectionTitle("Last 12 weeks", Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        AppCard(Modifier.padding(horizontal = 12.dp).fillMaxWidth(), color = Palette.Mist) {
            val start = TimeUtil.weekStart(today).minusWeeks(11)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..7).forEach { d ->
                        Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                            Text(TimeUtil.dayShort(d).take(1), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, modifier = Modifier.width(14.dp))
                        }
                    }
                }
                (0 until 12).forEach { w ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (0 until 7).forEach { d ->
                            val date = start.plusWeeks(w.toLong()).plusDays(d.toLong())
                            val m = stats.minutesOn(date)
                            val color = when {
                                date.isAfter(today) -> Color.Transparent
                                m == 0 -> Palette.Paper
                                else -> lerp(Palette.LavenderSoft, Palette.Indigo, (m / 240f).coerceIn(0f, 1f))
                            }
                            Box(
                                Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(5.dp)).background(color)
                                    .press { if (!date.isAfter(today)) selected = date },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("less", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                listOf(Palette.Paper, Palette.LavenderSoft, lerp(Palette.LavenderSoft, Palette.Indigo, 0.5f), Palette.Indigo).forEach {
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(it))
                }
                Spacer(Modifier.width(4.dp))
                Text("4h+", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
            }
        }
    }
}

@Composable
private fun BigTile(value: String, label: String, hint: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(26.dp)).background(color).padding(18.dp),
    ) {
        Text(value, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Normal))
        Text(label, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(2.dp))
        Text(hint, style = MaterialTheme.typography.bodySmall, color = Palette.Ink.copy(alpha = 0.6f))
    }
}
