package com.studia.tracker.data

import java.time.LocalDate

/** A recurring weekly study slot. [day] is ISO day-of-week (1 = Monday … 7 = Sunday). Times are minutes from midnight. */
data class Slot(
    val id: String = "",
    val day: Int = 1,
    val start: Int = 0,
    val end: Int = 0,
    val label: String = "",
    val subjectId: String = "",
) {
    val minutes: Int get() = TimeUtil.duration(start, end)

    fun title(subjects: Map<String, Subject>): String =
        subjects[subjectId]?.name ?: label.ifBlank { "Study session" }

    /** The free-text topic, shown under the subject name when both are set. */
    fun topic(subjects: Map<String, Subject>): String? =
        if (subjects[subjectId] != null && label.isNotBlank()) label else null
}

/** A subject the user creates, with a colour (ARGB). */
data class Subject(val id: String = "", val name: String = "", val color: Long = 0xFFB59CF5)

val SubjectColors: List<Long> = listOf(
    0xFFF28AB2, 0xFFD98FE0, 0xFFB59CF5, 0xFF8EA8F7, 0xFF7CC6E8, 0xFF6FCFB8,
    0xFF9BD48A, 0xFFF2C46D, 0xFFF5A372, 0xFFEF7F7F, 0xFFC9A27E, 0xFF9AA3B5,
)

enum class LogStatus { DONE, OTHER_TIME, UNAVAILABLE }

/** What happened to one slot on one date. Stored at users/{uid}/logs/{date}_{slotId}. */
data class SlotLog(
    val date: String,
    val slotId: String,
    val status: LogStatus,
    /** Actual study time (DONE = slot time, OTHER_TIME = what was entered). */
    val start: Int = 0,
    val end: Int = 0,
    val reason: String = "",
    /** Snapshot of the slot when logged, so history survives edits and deletes. */
    val slotStart: Int = 0,
    val slotEnd: Int = 0,
    val label: String = "",
    val subjectId: String = "",
) {
    val id: String get() = key(date, slotId)
    val studiedMinutes: Int
        get() = if (status == LogStatus.UNAVAILABLE) 0 else TimeUtil.duration(start, end)
    val studied: Boolean get() = status != LogStatus.UNAVAILABLE

    companion object {
        fun key(date: String, slotId: String) = "${date}_$slotId"
        fun key(date: LocalDate, slotId: String) = key(date.toString(), slotId)

        fun done(date: LocalDate, s: Slot) =
            SlotLog(date.toString(), s.id, LogStatus.DONE, s.start, s.end, "", s.start, s.end, s.label, s.subjectId)
    }
}

/** One to-do inside a slot's session on a given day. */
data class TaskItem(val id: String, val text: String, val done: Boolean = false)

data class Profile(
    val name: String = "",
    val customReasons: List<String> = emptyList(),
)

data class Reason(val emoji: String, val text: String) {
    val display: String get() = if (emoji.isEmpty()) text else "$emoji  $text"
}

val PresetReasons = listOf(
    Reason("✈️", "Traveling"),
    Reason("🤒", "Unwell"),
    Reason("💼", "Busy with work"),
    Reason("👨‍👩‍👧", "Family time"),
    Reason("🎉", "Event / outing"),
    Reason("😴", "Rest day"),
)

fun reasonEmoji(text: String): String =
    PresetReasons.firstOrNull { it.text.equals(text, ignoreCase = true) }?.emoji ?: "🌙"
