package com.studia.tracker.data

import java.time.LocalDate

enum class DayState { STUDIED, FREE, MISSED }

/** Pure helpers over the schedule and the log history. */
class Stats(
    private val slots: List<Slot>,
    private val logs: Map<String, SlotLog>,
) {
    private val byDate: Map<String, List<SlotLog>> = logs.values.groupBy { it.date }
    private val earliest: LocalDate? = logs.values.minOfOrNull { LocalDate.parse(it.date) }

    fun slotsOn(date: LocalDate): List<Slot> =
        slots.filter { it.day == date.dayOfWeek.value }.sortedBy { it.start }

    fun logsOn(date: LocalDate): List<SlotLog> = byDate[date.toString()].orEmpty()

    fun minutesOn(date: LocalDate): Int = logsOn(date).sumOf { it.studiedMinutes }

    fun minutesInWeek(anyDay: LocalDate): Int = TimeUtil.weekOf(anyDay).sumOf { minutesOn(it) }

    /** Studied minutes per subject id ("" = no subject) for a week, largest first. */
    fun minutesBySubject(anyDay: LocalDate): List<Pair<String, Int>> =
        TimeUtil.weekOf(anyDay).flatMap { logsOn(it) }
            .filter { it.studied }
            .groupBy { it.subjectId }
            .map { (id, l) -> id to l.sumOf { it.studiedMinutes } }
            .sortedByDescending { it.second }

    /**
     * A day counts as studied if any slot was studied. It is "free" (does not break a streak) if it had
     * no slots, or every slot was marked unavailable. Otherwise it is missed.
     */
    fun state(date: LocalDate): DayState {
        val dayLogs = logsOn(date)
        if (dayLogs.any { it.studied }) return DayState.STUDIED
        val planned = slotsOn(date)
        if (planned.isEmpty()) return DayState.FREE
        val off = dayLogs.filter { it.status == LogStatus.UNAVAILABLE }.map { it.slotId }.toSet()
        return if (planned.all { it.id in off }) DayState.FREE else DayState.MISSED
    }

    fun currentStreak(today: LocalDate): Int {
        val start = earliest ?: return 0
        var streak = 0
        var d = today
        // Today only adds to the streak; an unfinished today never breaks it.
        if (state(d) == DayState.STUDIED) streak++
        d = d.minusDays(1)
        while (!d.isBefore(start)) {
            when (state(d)) {
                DayState.STUDIED -> streak++
                DayState.FREE -> Unit
                DayState.MISSED -> return streak
            }
            d = d.minusDays(1)
        }
        return streak
    }

    fun bestStreak(today: LocalDate): Int {
        val start = earliest ?: return 0
        var best = 0
        var run = 0
        var d = start
        while (!d.isAfter(today)) {
            when (state(d)) {
                DayState.STUDIED -> { run++; if (run > best) best = run }
                DayState.FREE -> Unit
                DayState.MISSED -> if (d != today) run = 0
            }
            d = d.plusDays(1)
        }
        return best
    }

    /** Share of planned slots (up to today) in a week that were studied, ignoring ones marked unavailable. */
    fun keptPercent(anyDay: LocalDate, today: LocalDate): Int? {
        var planned = 0
        var kept = 0
        for (d in TimeUtil.weekOf(anyDay)) {
            if (d.isAfter(today)) continue
            for (s in slotsOn(d)) {
                val log = logs[SlotLog.key(d, s.id)]
                if (log?.status == LogStatus.UNAVAILABLE) continue
                if (d == today && log == null) continue
                planned++
                if (log != null && log.studied) kept++
            }
        }
        return if (planned == 0) null else kept * 100 / planned
    }
}
