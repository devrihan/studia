package com.studia.tracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.studia.tracker.data.DayState
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.Stats
import com.studia.tracker.data.Subject
import com.studia.tracker.data.TaskItem
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.data.reasonEmoji
import com.studia.tracker.ui.theme.Palette
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/** Current time, refreshed every 30 seconds so slot states ("Now", "Not logged") stay right. */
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

/** Callbacks for a slot card's to-do list. */
class TaskActions(
    val add: (LocalDate, Slot, String) -> Unit,
    val toggle: (LocalDate, Slot, String) -> Unit,
    val remove: (LocalDate, Slot, String) -> Unit,
)

@Composable
fun TodayScreen(
    state: UiState,
    onOpen: (SheetReq) -> Unit,
    onMarkDone: (LocalDate, Slot) -> Unit,
    tasks: TaskActions,
    goSchedule: () -> Unit,
    goProgress: () -> Unit,
    goMe: () -> Unit,
) {
    val (today, nowMin) = rememberNow()
    var selected by remember { mutableStateOf(today) }
    LaunchedEffect(today) { selected = today }
    val stats = remember(state.slots, state.logs) { Stats(state.slots, state.logs) }
    val subjects = state.subjectMap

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
                Text(if (state.profile.name.isBlank()) "🌸" else state.profile.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = Palette.Ink)
            }
            Spacer(Modifier.width(12.dp))
            Text("Hey, $name", style = MaterialTheme.typography.titleLarge, color = Palette.Ink, modifier = Modifier.weight(1f))
            CircleIcon(Icons.Rounded.Settings, "Settings", onClick = goMe)
        }

        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Palette.Indigo.copy(alpha = 0.8f), fontWeight = FontWeight.Normal)) { append(greeting(nowMin)) }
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
                style = MaterialTheme.typography.titleMedium, color = Palette.Ink,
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
                    DayState.STUDIED -> Palette.Indigo
                    DayState.MISSED -> if (d.isBefore(today)) Palette.Rose.copy(alpha = 0.6f) else null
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
                            slot, date, log, subjects,
                            items = state.tasks[SlotLog.key(date, slot.id)].orEmpty(),
                            phase = phaseOf(slot, date, log, today, nowMin),
                            isFuture = date.isAfter(today),
                            onDone = { onMarkDone(date, slot) },
                            onMore = { onOpen(SheetReq.Options(slot, date)) },
                            tasks = tasks,
                        )
                    }
                }
            }
        }
        val m = stats.minutesOn(selected)
        if (stats.slotsOn(selected).isNotEmpty()) {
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
    subjects: Map<String, Subject>,
    items: List<TaskItem>,
    phase: SlotPhase,
    isFuture: Boolean,
    onDone: () -> Unit,
    onMore: () -> Unit,
    tasks: TaskActions,
) {
    val subject = subjects[slot.subjectId]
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
        SlotPhase.UPCOMING -> if (isFuture) "Plan ahead: add to-dos, or mark it off if you'll be away" else "Starts at ${TimeUtil.clock(slot.start)}"
    }
    val faded = phase == SlotPhase.OFF
    AppCard(
        Modifier.fillMaxWidth().animateContentSize(),
        color = if (faded) Palette.Mist else Palette.Paper,
        accent = subject?.composeColor(),
        onClick = onMore,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(TimeUtil.range(slot.start, slot.end), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, modifier = Modifier.weight(1f))
            Tag(tag, tagColor)
        }
        Spacer(Modifier.height(4.dp))
        Text(slot.title(subjects), style = MaterialTheme.typography.headlineMedium, color = if (faded) Palette.Muted else Palette.Ink)
        slot.topic(subjects)?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = Palette.Indigo) }
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)

        if (!faded) TaskList(items, onAdd = { tasks.add(date, slot, it) }, onToggle = { tasks.toggle(date, slot, it) }, onRemove = { tasks.remove(date, slot, it) })

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                log != null -> Pill(if (phase == SlotPhase.OFF) "Day off" else TimeUtil.hours(log.studiedMinutes), style = PillStyle.Light)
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

@Composable
private fun TaskList(items: List<TaskItem>, onAdd: (String) -> Unit, onToggle: (String) -> Unit, onRemove: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    if (items.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        val done = items.count { it.done }
        Text("To-do · $done/${items.size}", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
        Spacer(Modifier.height(4.dp))
        items.forEach { t ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onToggle(t.id) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape)
                        .background(if (t.done) Palette.Indigo else Palette.Paper)
                        .border(1.5.dp, if (t.done) Palette.Indigo else Palette.Outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (t.done) Icon(Icons.Rounded.Check, null, tint = Palette.OnAccent, modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    t.text,
                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = if (t.done) TextDecoration.LineThrough else null),
                    color = if (t.done) Palette.Muted else Palette.Ink,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.Close, "Remove task", tint = Palette.Muted,
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable { onRemove(t.id) }.padding(6.dp),
                )
            }
        }
    }
    if (adding) {
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.Mist).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val submit = {
                if (text.isNotBlank()) onAdd(text)
                text = ""
            }
            Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
                if (text.isEmpty()) Text("e.g. Ch. 4 revision, 20 MCQs", style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Palette.Ink),
                    cursorBrush = SolidColor(Palette.Indigo),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (text.isBlank()) adding = false else submit() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            CircleIcon(Icons.Rounded.Check, "Add task", size = 36.dp, background = Palette.Strong, tint = Palette.OnStrong) {
                if (text.isBlank()) adding = false else submit()
            }
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    } else {
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.clip(CircleShape).clickable { adding = true }.padding(vertical = 6.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Add, null, tint = Palette.Indigo, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (items.isEmpty()) "Add a to-do for this session" else "Add another", style = MaterialTheme.typography.labelLarge, color = Palette.Indigo)
        }
    }
}
