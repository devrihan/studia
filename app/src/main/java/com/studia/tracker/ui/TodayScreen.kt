package com.studia.tracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.Stats
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.data.reasonEmoji
import com.studia.tracker.ui.theme.Palette
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/** Current time, refreshed every 30 seconds so slot states ("Now", "Missed?") stay right. */
@Composable
fun rememberNow(): Pair<LocalDate, Int> {
    val v by produceState(LocalDate.now() to LocalTime.now().let { it.hour * 60 + it.minute }) {
        while (true) {
            delay(30_000)
            value = LocalDate.now() to LocalTime.now().let { it.hour * 60 + it.minute }
        }
    }
    return v
}

enum class SlotPhase { UPCOMING, NOW, UNLOGGED, DONE, OTHER, OFF }

fun phaseOf(slot: Slot, date: LocalDate, log: SlotLog?, today: LocalDate, nowMin: Int): SlotPhase {
    if (log != null) return when (log.status) {
        LogStatus.DONE -> SlotPhase.DONE
        LogStatus.OTHER_TIME -> SlotPhase.OTHER
        LogStatus.UNAVAILABLE -> SlotPhase.OFF
    }
    if (date.isBefore(today)) return SlotPhase.UNLOGGED
    if (date.isAfter(today)) return SlotPhase.UPCOMING
    val endAbs = slot.start + slot.minutes
    return when {
        nowMin < slot.start -> SlotPhase.UPCOMING
        nowMin < endAbs -> SlotPhase.NOW
        else -> SlotPhase.UNLOGGED
    }
}

@Composable
fun TodayScreen(
    state: UiState,
    onOpen: (SheetReq) -> Unit,
    onMarkDone: (LocalDate, Slot) -> Unit,
    goSchedule: () -> Unit,
    goProgress: () -> Unit,
    goMe: () -> Unit,
) {
    val (today, nowMin) = rememberNow()
    var selected by remember { mutableStateOf(today) }
    LaunchedEffect(today) { selected = today }
    val stats = remember(state.slots, state.logs) { Stats(state.slots, state.logs) }

    val todaySlots = stats.slotsOn(today)
    val doneToday = todaySlots.count { state.logs[SlotLog.key(today, it.id)]?.studied == true }
    val streak = stats.currentStreak(today)
    val weekMin = stats.minutesInWeek(today)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 120.dp),
    ) {
        // Header
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val name = state.profile.name.ifBlank { "there" }
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(Palette.Blush).press(goMe),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (state.profile.name.isBlank()) "🌸" else state.profile.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(12.dp))
            Text("Hey, $name", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            CircleIcon(Icons.Rounded.Settings, "Settings", onClick = goMe)
        }

        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Palette.Indigo.copy(alpha = 0.75f), fontWeight = FontWeight.Normal)) { append(greeting(nowMin)) }
                append("\n")
                withStyle(SpanStyle(color = Palette.Ink)) { append("let's study.") }
            },
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )

        // Stat tiles
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Rounded.DateRange, "Today", "%02d".format(todaySlots.size), if (todaySlots.size == 1) "slot" else "slots", Modifier.weight(1f), onClick = goSchedule)
                StatTile(Icons.Rounded.Star, "Streak", "%02d".format(streak), if (streak == 1) "day" else "days", Modifier.weight(1f), onClick = goProgress)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Rounded.Favorite, "This week", TimeUtil.hoursDecimal(weekMin), "hrs", Modifier.weight(1f), onClick = goProgress)
                StatTile(Icons.Rounded.CheckCircle, "Done today", "$doneToday/${todaySlots.size}", "slots", Modifier.weight(1f))
            }
        }

        // Week strip
        Spacer(Modifier.height(10.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (selected == today) "Today's slots" else TimeUtil.niceLong(selected),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            CircleIcon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous week", size = 34.dp, background = Palette.Glass) { selected = selected.minusWeeks(1) }
            Spacer(Modifier.width(6.dp))
            CircleIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next week", size = 34.dp, background = Palette.Glass) { selected = selected.plusWeeks(1) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TimeUtil.weekOf(selected).forEach { d ->
                val dot = when (stats.state(d)) {
                    com.studia.tracker.data.DayState.STUDIED -> Palette.Indigo
                    com.studia.tracker.data.DayState.MISSED -> if (d.isBefore(today)) Palette.Rose.copy(alpha = 0.6f) else null
                    else -> null
                }
                DayPill(
                    TimeUtil.dayShort(d.dayOfWeek.value),
                    d.dayOfMonth.toString(),
                    selected = d == selected,
                    dot = if (d.isAfter(today)) null else dot,
                    modifier = Modifier.weight(1f),
                ) { selected = d }
            }
        }
        if (selected != today) {
            Text(
                "Back to today",
                style = MaterialTheme.typography.labelLarge,
                color = Palette.Indigo,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp).press { selected = today },
            )
        }

        // Slots for the selected date
        Spacer(Modifier.height(12.dp))
        val daySlots = stats.slotsOn(selected)
        AnimatedContent(targetState = selected, label = "day") { date ->
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val list = stats.slotsOn(date)
                if (list.isEmpty()) {
                    EmptyCard(
                        "🌷",
                        "No slots on ${TimeUtil.dayLong(date.dayOfWeek.value)}",
                        "A free day! Add a weekly study slot if you'd like to study on ${TimeUtil.dayLong(date.dayOfWeek.value)}s.",
                        action = "Add a slot",
                        onAction = { onOpen(SheetReq.AddSlot(date.dayOfWeek.value)) },
                    )
                } else {
                    list.forEach { slot ->
                        val log = state.logs[SlotLog.key(date, slot.id)]
                        SlotDayCard(
                            slot, date, log,
                            phase = phaseOf(slot, date, log, today, nowMin),
                            isFuture = date.isAfter(today),
                            onDone = { onMarkDone(date, slot) },
                            onMore = { onOpen(SheetReq.Options(slot, date)) },
                        )
                    }
                }
            }
        }
        if (daySlots.isNotEmpty()) {
            val m = stats.minutesOn(selected)
            CenteredText(
                if (m > 0) "${TimeUtil.hours(m)} studied on ${TimeUtil.nice(selected)} ✨" else "Tap ✓ when you finish a slot",
                Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        }
    }
}

private fun greeting(nowMin: Int) = when (nowMin / 60) {
    in 4..11 -> "Good morning,"
    in 12..16 -> "Good afternoon,"
    in 17..20 -> "Good evening,"
    else -> "Hello night owl,"
}

@Composable
fun SlotDayCard(
    slot: Slot,
    date: LocalDate,
    log: SlotLog?,
    phase: SlotPhase,
    isFuture: Boolean,
    onDone: () -> Unit,
    onMore: () -> Unit,
) {
    val (tag, tagColor) = when (phase) {
        SlotPhase.UPCOMING -> "Upcoming" to Palette.LavenderSoft
        SlotPhase.NOW -> "Now" to Palette.Peach
        SlotPhase.UNLOGGED -> "Not logged" to Palette.Blush
        SlotPhase.DONE -> "Done ✓" to Palette.Mint
        SlotPhase.OTHER -> "Studied ✓" to Palette.Sky
        SlotPhase.OFF -> "Off" to Palette.Chip
    }
    val subtitle = when (phase) {
        SlotPhase.DONE -> "Studied ${TimeUtil.hours(log!!.studiedMinutes)} — well done 💜"
        SlotPhase.OTHER -> "Studied ${TimeUtil.range(log!!.start, log.end)} instead"
        SlotPhase.OFF -> "${reasonEmoji(log!!.reason)}  ${log.reason}"
        SlotPhase.NOW -> "Happening now — you've got this"
        SlotPhase.UNLOGGED -> "Did you study? Log it below"
        SlotPhase.UPCOMING -> if (isFuture) "Plan ahead: mark it off if you'll be away" else "Starts at ${TimeUtil.clock(slot.start)}"
    }
    val faded = phase == SlotPhase.OFF
    AppCard(Modifier.fillMaxWidth(), color = if (faded) Palette.Mist else Palette.Paper, onClick = onMore) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(TimeUtil.range(slot.start, slot.end), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, modifier = Modifier.weight(1f))
            Tag(tag, tagColor)
        }
        Spacer(Modifier.height(4.dp))
        Text(slot.title, style = MaterialTheme.typography.headlineMedium, color = if (faded) Palette.Muted else Palette.Ink)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                log != null -> Pill(
                    if (phase == SlotPhase.OFF) "Day off" else TimeUtil.hours(log.studiedMinutes),
                    style = PillStyle.Light,
                )
                isFuture -> Pill(TimeUtil.hours(slot.minutes), style = PillStyle.Light)
                else -> {
                    Pill("Studied", icon = Icons.Rounded.Check, onClick = onDone)
                    Pill(TimeUtil.hours(slot.minutes), style = PillStyle.Light)
                }
            }
            Spacer(Modifier.weight(1f))
            ArrowCircle(onMore, contentDescription = "More options")
        }
    }
}
