package com.studia.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.studia.tracker.data.PresetReasons
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.Subject
import com.studia.tracker.data.SubjectColors
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.ui.theme.Palette
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val handle = Palette.Outline
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Palette.Paper,
        contentColor = Palette.Ink,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 40.dp, height = 4.dp).clip(CircleShape).background(handle))
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 24.dp),
        ) { content() }
    }
}

@Composable
fun studiaFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Palette.Indigo,
    unfocusedBorderColor = Palette.Outline,
    focusedContainerColor = Palette.Mist,
    unfocusedContainerColor = Palette.Mist,
    focusedTextColor = Palette.Ink,
    unfocusedTextColor = Palette.Ink,
    focusedPlaceholderColor = Palette.Muted,
    unfocusedPlaceholderColor = Palette.Muted,
    cursorColor = Palette.Indigo,
)

@Composable
fun SheetTitle(title: String, sub: String?) {
    Text(title, style = MaterialTheme.typography.headlineMedium, color = Palette.Ink)
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
}

// ---------------------------------------------------------------- add / edit slot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SlotSheet(
    existing: Slot?,
    defaultDay: Int,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onAdd: (days: Set<Int>, start: Int, end: Int, label: String, subjectId: String) -> Unit,
    onUpdate: (Slot) -> Unit,
    onDelete: (Slot) -> Unit,
    onCreateSubject: (Subject) -> String?,
) {
    var start by remember { mutableIntStateOf(existing?.start ?: 17 * 60) }
    var end by remember { mutableIntStateOf(existing?.end ?: 19 * 60) }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: "") }
    var days by remember { mutableStateOf(setOf(existing?.day ?: defaultDay)) }
    var picking by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var newSubject by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableLongStateOf(SubjectColors[subjects.size % SubjectColors.size]) }

    Sheet(onDismiss) {
        SheetTitle(
            if (existing == null) "New study slot" else "Edit slot",
            if (existing == null) "Pick a subject, the days and the time you want to study." else "Changes apply from now on — past logs stay as they were.",
        )
        Spacer(Modifier.height(20.dp))

        Text("Subject", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubjectChoice(null, subjectId.isBlank()) { subjectId = "" }
            subjects.forEach { s -> SubjectChoice(s, subjectId == s.id) { subjectId = s.id } }
            Row(
                Modifier.height(38.dp).clip(CircleShape).border(1.dp, Palette.Outline, CircleShape).clickable { newSubject = !newSubject }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = Palette.Ink, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New", style = MaterialTheme.typography.labelLarge, color = Palette.Ink)
            }
        }
        if (newSubject) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.Mist).padding(14.dp)) {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it.take(24) },
                    placeholder = { Text("Subject name, e.g. Physics") }, singleLine = true,
                    shape = RoundedCornerShape(18.dp), colors = studiaFieldColors(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                ColorDots(SubjectColors, newColor, { newColor = it })
                Spacer(Modifier.height(12.dp))
                Pill("Add subject", icon = Icons.Rounded.Check, height = 40.dp, style = if (newName.isBlank()) PillStyle.Light else PillStyle.Dark) {
                    if (newName.isNotBlank()) {
                        onCreateSubject(Subject(name = newName.trim(), color = newColor))?.let { subjectId = it }
                        newName = ""; newSubject = false
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = label,
            onValueChange = { label = it.take(40) },
            placeholder = { Text(if (subjectId.isBlank()) "Name it (optional), e.g. Revision" else "Topic (optional), e.g. Chapter 4") },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = studiaFieldColors(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeBox("Starts", start, Modifier.weight(1f)) { picking = "start" }
            TimeBox("Ends", end, Modifier.weight(1f)) { picking = "end" }
        }
        Spacer(Modifier.height(8.dp))
        val invalid = start == end
        Text(
            if (invalid) "Start and end can't be the same."
            else "⏱  ${TimeUtil.hours(TimeUtil.duration(start, end))} of study" + (if (end < start) " · ends after midnight" else ""),
            style = MaterialTheme.typography.bodySmall,
            color = if (invalid) Palette.Rose else Palette.Muted,
            modifier = Modifier.padding(start = 6.dp),
        )

        Spacer(Modifier.height(20.dp))
        Text(if (existing == null) "Repeat on" else "Day", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..7).forEach { d ->
                val on = d in days
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (on) Palette.Strong else Palette.Mist)
                        .clickable {
                            days = if (existing != null) setOf(d)
                            else if (on && days.size > 1) days - d else days + d
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(TimeUtil.dayShort(d).take(2), style = MaterialTheme.typography.labelLarge, color = if (on) Palette.OnStrong else Palette.Ink)
                }
            }
        }
        if (existing == null) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Weekdays", style = PillStyle.Light, height = 34.dp) { days = (1..5).toSet() }
                Pill("Every day", style = PillStyle.Light, height = 34.dp) { days = (1..7).toSet() }
            }
        }

        Spacer(Modifier.height(28.dp))
        Pill(
            if (existing == null) ("Add slot" + (if (days.size > 1) " to ${days.size} days" else "")) else "Save changes",
            icon = Icons.Rounded.Check,
            height = 54.dp,
            style = if (invalid) PillStyle.Light else PillStyle.Dark,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (invalid) return@Pill
                if (existing == null) onAdd(days, start, end, label.trim(), subjectId)
                else onUpdate(existing.copy(day = days.first(), start = start, end = end, label = label.trim(), subjectId = subjectId))
                onDismiss()
            },
        )
        if (existing != null) {
            Spacer(Modifier.height(10.dp))
            DeleteRow("Delete slot", confirmDelete, { confirmDelete = it }) { onDelete(existing); onDismiss() }
        }
    }

    when (picking) {
        "start" -> TimePickerDialog("Starts at", start, { picking = null }) { start = it; picking = null }
        "end" -> TimePickerDialog("Ends at", end, { picking = null }) { end = it; picking = null }
    }
}

@Composable
private fun SubjectChoice(subject: Subject?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (selected) Palette.Strong else Palette.Mist)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (subject != null) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(subject.composeColor()))
            Spacer(Modifier.width(6.dp))
        }
        Text(subject?.name ?: "None", style = MaterialTheme.typography.labelLarge, color = if (selected) Palette.OnStrong else Palette.Ink)
    }
}

@Composable
private fun DeleteRow(label: String, confirming: Boolean, setConfirming: (Boolean) -> Unit, onDelete: () -> Unit) {
    if (!confirming) {
        Pill(label, icon = Icons.Rounded.Delete, style = PillStyle.Outline, height = 50.dp, modifier = Modifier.fillMaxWidth()) { setConfirming(true) }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Keep it", style = PillStyle.Light, height = 50.dp, modifier = Modifier.weight(1f)) { setConfirming(false) }
            Box(
                Modifier.weight(1f).height(50.dp).clip(CircleShape).background(Palette.Rose).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) { Text("Yes, delete", color = Color.White, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

// ---------------------------------------------------------------- subject

@Composable
fun SubjectSheet(existing: Subject?, usedBy: Int, onDismiss: () -> Unit, onSave: (Subject) -> Unit, onDelete: (Subject) -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var color by remember { mutableLongStateOf(existing?.color ?: SubjectColors[0]) }
    var confirmDelete by remember { mutableStateOf(false) }
    Sheet(onDismiss) {
        SheetTitle(if (existing == null) "New subject" else "Edit subject", "Pick a colour — it shows on your slots and in Progress.")
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it.take(24) },
            placeholder = { Text("e.g. Physics, Maths, English") }, singleLine = true,
            shape = RoundedCornerShape(20.dp), colors = studiaFieldColors(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        ColorDots(SubjectColors, color, { color = it })
        Spacer(Modifier.height(16.dp))
        if (name.isNotBlank()) {
            SubjectTag(Subject(name = name.trim(), color = color))
            Spacer(Modifier.height(16.dp))
        }
        Pill(
            if (existing == null) "Add subject" else "Save", icon = Icons.Rounded.Check, height = 54.dp,
            style = if (name.isBlank()) PillStyle.Light else PillStyle.Dark, modifier = Modifier.fillMaxWidth(),
        ) {
            if (name.isNotBlank()) { onSave((existing ?: Subject()).copy(name = name.trim(), color = color)); onDismiss() }
        }
        if (existing != null) {
            Spacer(Modifier.height(10.dp))
            if (confirmDelete && usedBy > 0) {
                Text(
                    "$usedBy slot${if (usedBy > 1) "s use" else " uses"} this subject — they'll keep their times but lose the subject.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted, modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            DeleteRow("Delete subject", confirmDelete, { confirmDelete = it }) { onDelete(existing); onDismiss() }
        }
    }
}

// ---------------------------------------------------------------- options for one slot on one day

@Composable
fun SlotOptionsSheet(
    title: String,
    slot: Slot,
    date: LocalDate,
    log: SlotLog?,
    isFuture: Boolean,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
    onOtherTime: () -> Unit,
    onUnavailable: () -> Unit,
    onClear: () -> Unit,
    onEditSlot: () -> Unit,
) {
    Sheet(onDismiss) {
        SheetTitle(title, "${TimeUtil.nice(date)} · ${TimeUtil.range(slot.start, slot.end)}")
        Spacer(Modifier.height(20.dp))
        if (!isFuture) {
            OptionRow("✅", "I studied in this slot", "Counts ${TimeUtil.hours(slot.minutes)} toward the day") { onDone(); onDismiss() }
            OptionRow("🔁", "Didn't follow the slot", "Enter the time you actually studied") { onOtherTime() }
        }
        OptionRow("🌙", "Can't study this slot", "Traveling, unwell, busy… it won't break your streak") { onUnavailable() }
        if (log != null) OptionRow("↩️", "Clear what I logged", "Set this slot back to not logged") { onClear(); onDismiss() }
        OptionRow("✏️", "Edit this weekly slot", "Change its subject, time or day") { onEditSlot() }
    }
}

@Composable
private fun OptionRow(emoji: String, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.Mist)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Palette.Paper), contentAlignment = Alignment.Center) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
    }
}

// ---------------------------------------------------------------- studied at another time

@Composable
fun OtherTimeSheet(slot: Slot, date: LocalDate, log: SlotLog?, onDismiss: () -> Unit, onSave: (Int, Int) -> Unit) {
    var start by remember { mutableIntStateOf(log?.takeIf { it.studied }?.start ?: slot.start) }
    var end by remember { mutableIntStateOf(log?.takeIf { it.studied }?.end ?: slot.end) }
    var picking by remember { mutableStateOf<String?>(null) }
    Sheet(onDismiss) {
        SheetTitle(
            "Didn't follow the slot?",
            "No worries 💜 Enter the time you studied on ${TimeUtil.nice(date)} instead of ${TimeUtil.range(slot.start, slot.end)}.",
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeBox("From", start, Modifier.weight(1f)) { picking = "start" }
            TimeBox("To", end, Modifier.weight(1f)) { picking = "end" }
        }
        Spacer(Modifier.height(8.dp))
        val invalid = start == end
        Text(
            if (invalid) "Start and end can't be the same." else "⏱  ${TimeUtil.hours(TimeUtil.duration(start, end))} studied",
            style = MaterialTheme.typography.bodySmall, color = if (invalid) Palette.Rose else Palette.Muted,
            modifier = Modifier.padding(start = 6.dp),
        )
        Spacer(Modifier.height(24.dp))
        Pill("Save", icon = Icons.Rounded.Check, height = 54.dp, style = if (invalid) PillStyle.Light else PillStyle.Dark, modifier = Modifier.fillMaxWidth()) {
            if (!invalid) { onSave(start, end); onDismiss() }
        }
    }
    when (picking) {
        "start" -> TimePickerDialog("Studied from", start, { picking = null }) { start = it; picking = null }
        "end" -> TimePickerDialog("Studied until", end, { picking = null }) { end = it; picking = null }
    }
}

// ---------------------------------------------------------------- can't study

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnavailableSheet(
    title: String,
    slot: Slot,
    date: LocalDate,
    otherSlotsThatDay: Int,
    customReasons: List<String>,
    onDismiss: () -> Unit,
    onSave: (reason: String, wholeDay: Boolean, remember: Boolean) -> Unit,
) {
    var chosen by remember { mutableStateOf<String?>(null) }
    var custom by remember { mutableStateOf("") }
    var wholeDay by remember { mutableStateOf(false) }
    var rememberIt by remember { mutableStateOf(true) }
    val reason = custom.trim().ifBlank { chosen ?: "" }

    Sheet(onDismiss) {
        SheetTitle(
            "Can't study this slot?",
            "$title · ${TimeUtil.nice(date)}, ${TimeUtil.range(slot.start, slot.end)}. Life happens — this won't break your streak.",
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetReasons.forEach { r ->
                ReasonChip(r.display, chosen == r.text && custom.isBlank()) { chosen = r.text; custom = "" }
            }
            customReasons.forEach { r ->
                ReasonChip("🌙  $r", chosen == r && custom.isBlank()) { chosen = r; custom = "" }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = custom,
            onValueChange = { custom = it.take(40) },
            placeholder = { Text("Something else? Type it here") },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = studiaFieldColors(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        if (custom.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { rememberIt = !rememberIt }) {
                Checkbox(rememberIt, { rememberIt = it }, colors = CheckboxDefaults.colors(checkedColor = Palette.Indigo, checkmarkColor = Palette.OnAccent))
                Text("Save it as an option for next time", style = MaterialTheme.typography.bodyMedium, color = Palette.Ink)
            }
        }
        if (otherSlotsThatDay > 0) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Mist).clickable { wholeDay = !wholeDay }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Whole day off", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
                    Text("Also mark the other $otherSlotsThatDay slot${if (otherSlotsThatDay > 1) "s" else ""} that day", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                }
                Switch(wholeDay, { wholeDay = it }, colors = studiaSwitchColors())
            }
        }
        Spacer(Modifier.height(24.dp))
        Pill(
            "Save", icon = Icons.Rounded.Check, height = 54.dp,
            style = if (reason.isBlank()) PillStyle.Light else PillStyle.Dark,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (reason.isNotBlank()) { onSave(reason, wholeDay, custom.isNotBlank() && rememberIt); onDismiss() }
        }
    }
}

@Composable
fun studiaSwitchColors() = SwitchDefaults.colors(
    checkedTrackColor = Palette.Indigo,
    checkedThumbColor = Palette.OnAccent,
    uncheckedTrackColor = Palette.Chip,
    uncheckedBorderColor = Palette.Outline,
    uncheckedThumbColor = Palette.Muted,
)

@Composable
fun ReasonChip(text: String, selected: Boolean, onRemove: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (selected) Palette.Strong else Palette.Paper)
            .border(1.dp, if (selected) Palette.Strong else Palette.Outline, CircleShape)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = if (onRemove != null) 6.dp else 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) Palette.OnStrong else Palette.Ink)
        if (onRemove != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Close, "Remove", tint = Palette.Muted, modifier = Modifier.size(20.dp).clip(CircleShape).clickable(onClick = onRemove).padding(2.dp))
        }
    }
}
