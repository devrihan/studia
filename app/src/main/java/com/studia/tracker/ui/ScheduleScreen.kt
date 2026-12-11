package com.studia.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.ui.theme.Palette
import java.time.LocalDate

@Composable
fun ScheduleScreen(state: UiState, onOpen: (SheetReq) -> Unit) {
    var day by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    val subjects = state.subjectMap
    val byDay = state.slots.groupBy { it.day }
    val slots = byDay[day].orEmpty().sortedBy { it.start }
    val weekTotal = state.slots.sumOf { it.minutes }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 120.dp),
    ) {
        Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your study", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Normal), color = Palette.Indigo.copy(alpha = 0.8f))
                Text("schedule.", style = MaterialTheme.typography.displayMedium, color = Palette.Ink)
            }
            CircleIcon(Icons.Rounded.Add, "Add slot", background = Palette.Strong, tint = Palette.OnStrong, size = 52.dp) {
                onOpen(SheetReq.AddSlot(day))
            }
        }
        Text(
            if (state.slots.isEmpty()) "Set up the times you study each week." else "${state.slots.size} weekly slots · ${TimeUtil.hours(weekTotal)} planned per week",
            style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (1..7).forEach { d ->
                val count = byDay[d]?.size ?: 0
                val on = d == day
                Row(
                    Modifier
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(if (on) Palette.Strong else Palette.Paper)
                        .press { day = d }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(TimeUtil.dayShort(d), style = MaterialTheme.typography.labelLarge, color = if (on) Palette.OnStrong else Palette.Ink)
                    if (count > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier.size(20.dp).clip(CircleShape).background(if (on) Palette.Indigo else Palette.LavenderSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$count", style = MaterialTheme.typography.labelSmall, color = if (on) Palette.OnAccent else Palette.Indigo)
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (slots.isEmpty()) {
                EmptyCard(
                    "🗓️",
                    "Nothing on ${TimeUtil.dayLong(day)} yet",
                    "Add a slot like 5:00 – 7:00 AM. You can add as many as you like and repeat them on several days.",
                    action = "Add a slot",
                    onAction = { onOpen(SheetReq.AddSlot(day)) },
                )
            } else {
                slots.forEach { slot ->
                    val subject = subjects[slot.subjectId]
                    AppCard(Modifier.fillMaxWidth(), accent = subject?.composeColor(), onClick = { onOpen(SheetReq.EditSlot(slot)) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(TimeUtil.range(slot.start, slot.end), style = MaterialTheme.typography.labelLarge, color = Palette.Muted)
                                Spacer(Modifier.height(4.dp))
                                Text(slot.title(subjects), style = MaterialTheme.typography.headlineMedium, color = Palette.Ink)
                                slot.topic(subjects)?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = Palette.Indigo) }
                            }
                            CircleIcon(Icons.Rounded.Edit, "Edit slot", background = Palette.Mist, size = 42.dp) { onOpen(SheetReq.EditSlot(slot)) }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (subject != null) SubjectTag(subject) else Pill("Every ${TimeUtil.dayShort(slot.day)}", height = 40.dp)
                            Pill(TimeUtil.hours(slot.minutes), style = PillStyle.Light, height = 40.dp)
                            Spacer(Modifier.weight(1f))
                            ArrowCircle({ onOpen(SheetReq.EditSlot(slot)) }, contentDescription = "Edit slot")
                        }
                    }
                }
                Pill(
                    "Add another slot on ${TimeUtil.dayLong(day)}",
                    icon = Icons.Rounded.Add, style = PillStyle.Glass, height = 52.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) { onOpen(SheetReq.AddSlot(day)) }
            }
        }

        if (state.slots.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            AppCard(Modifier.padding(horizontal = 12.dp).fillMaxWidth(), color = Palette.LavenderSoft) {
                Text("Your week at a glance", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                Spacer(Modifier.height(12.dp))
                (1..7).forEach { d ->
                    val list = byDay[d].orEmpty().sortedBy { it.start }
                    Row(Modifier.padding(vertical = 5.dp).press { day = d }, verticalAlignment = Alignment.CenterVertically) {
                        Text(TimeUtil.dayShort(d), style = MaterialTheme.typography.labelLarge, color = Palette.Ink, modifier = Modifier.width(44.dp))
                        if (list.isEmpty()) {
                            Text("free", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        } else {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                list.take(5).forEach { s ->
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(subjects[s.subjectId]?.composeColor() ?: Palette.Indigo))
                                    Text(TimeUtil.clock(s.start), style = MaterialTheme.typography.bodySmall, color = Palette.Ink, maxLines = 1)
                                }
                            }
                            Text(TimeUtil.hours(list.sumOf { it.minutes }), style = MaterialTheme.typography.labelMedium, color = Palette.Indigo)
                        }
                    }
                }
            }
        }
    }
}
