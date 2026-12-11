package com.studia.tracker.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object TimeUtil {
    /** Minutes between start and end; an end at or before the start runs past midnight (10 PM – 12 AM = 2h). */
    fun duration(start: Int, end: Int): Int = if (end > start) end - start else end + 1440 - start

    fun clock(min: Int): String {
        val m = ((min % 1440) + 1440) % 1440
        val h = m / 60
        val mm = m % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        val ampm = if (h < 12) "AM" else "PM"
        return "%d:%02d %s".format(h12, mm, ampm)
    }

    fun range(start: Int, end: Int): String = "${clock(start)} – ${clock(end)}"

    fun hours(min: Int): String {
        if (min <= 0) return "0h"
        val h = min / 60
        val m = min % 60
        return when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    /** Decimal hours for tiles, e.g. 7.5 */
    fun hoursDecimal(min: Int): String {
        val v = min / 60.0
        return if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
    }

    fun dayShort(day: Int): String = DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, Locale.getDefault())
    fun dayLong(day: Int): String = DayOfWeek.of(day).getDisplayName(TextStyle.FULL, Locale.getDefault())

    private val nice = DateTimeFormatter.ofPattern("EEE, d MMM")
    private val niceLong = DateTimeFormatter.ofPattern("EEEE, d MMMM")
    fun nice(d: LocalDate): String = d.format(nice)
    fun niceLong(d: LocalDate): String = d.format(niceLong)

    fun weekStart(d: LocalDate): LocalDate = d.minusDays((d.dayOfWeek.value - 1).toLong())
    fun weekOf(d: LocalDate): List<LocalDate> = (0..6).map { weekStart(d).plusDays(it.toLong()) }

    fun weekLabel(d: LocalDate): String {
        val s = weekStart(d)
        val e = s.plusDays(6)
        val f = DateTimeFormatter.ofPattern("d MMM")
        return if (s.month == e.month) "${s.dayOfMonth} – ${e.format(f)}" else "${s.format(f)} – ${e.format(f)}"
    }
}
