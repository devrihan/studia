package com.studia.tracker.data

import java.time.LocalDate

/** A recurring weekly study slot. [day] is ISO day-of-week (1 = Monday … 7 = Sunday). Times are minutes from midnight. */
data class Slot(
    val id: String = "",
    val day: Int = 1,
    val start: Int = 0,
    val end: Int = 0,
    val label: String = "",
) {
    val minutes: Int get() = TimeUtil.duration(start, end)
    val title: String get() = label.ifBlank { "Study session" }
}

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
) {
    val id: String get() = key(date, slotId)
    val studiedMinutes: Int
        get() = if (status == LogStatus.UNAVAILABLE) 0 else TimeUtil.duration(start, end)
    val studied: Boolean get() = status != LogStatus.UNAVAILABLE

    companion object {
        fun key(date: String, slotId: String) = "${date}_$slotId"
        fun key(date: LocalDate, slotId: String) = key(date.toString(), slotId)
    }
}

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
