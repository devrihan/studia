package com.studia.tracker.data

import android.content.Context
import com.studia.tracker.ui.theme.ThemeMode
import com.studia.tracker.ui.theme.ThemeName
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * A small on-device copy of what reminders and the widget need, so they work from a
 * BroadcastReceiver (after reboot, at alarm time) without waiting on the network.
 */
object LocalCache {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("studia", Context.MODE_PRIVATE)

    // --- schedule ---
    fun saveSlots(ctx: Context, slots: List<Slot>) {
        val arr = JSONArray()
        slots.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("day", it.day).put("start", it.start).put("end", it.end)
                    .put("label", it.label).put("subjectId", it.subjectId)
            )
        }
        prefs(ctx).edit().putString("slots", arr.toString()).apply()
    }

    fun slots(ctx: Context): List<Slot> {
        val raw = prefs(ctx).getString("slots", null) ?: return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Slot(o.getString("id"), o.getInt("day"), o.getInt("start"), o.getInt("end"), o.optString("label"), o.optString("subjectId"))
        }
    }

    fun saveSubjects(ctx: Context, subjects: List<Subject>) {
        val o = JSONObject()
        subjects.forEach { o.put(it.id, JSONObject().put("name", it.name).put("color", it.color)) }
        prefs(ctx).edit().putString("subjects", o.toString()).apply()
    }

    fun subjects(ctx: Context): Map<String, Subject> {
        val o = JSONObject(prefs(ctx).getString("subjects", null) ?: return emptyMap())
        return o.keys().asSequence().associateWith { id ->
            val s = o.getJSONObject(id)
            Subject(id, s.optString("name"), s.optLong("color"))
        }
    }

    // --- what has been logged (recent days): key {date}_{slotId} -> status name ---
    fun saveLogged(ctx: Context, logs: Map<String, SlotLog>) {
        val recent = LocalDate.now().minusDays(2).toString()
        val o = JSONObject()
        logs.values.filter { it.date >= recent }.forEach { o.put(it.id, it.status.name) }
        prefs(ctx).edit().putString("loggedV2", o.toString()).apply()
    }

    fun logged(ctx: Context): Map<String, String> {
        val o = JSONObject(prefs(ctx).getString("loggedV2", null) ?: return emptyMap())
        return o.keys().asSequence().associateWith { o.getString(it) }
    }

    fun markLogged(ctx: Context, key: String, status: LogStatus) {
        val o = JSONObject(prefs(ctx).getString("loggedV2", null) ?: "{}")
        o.put(key, status.name)
        prefs(ctx).edit().putString("loggedV2", o.toString()).apply()
    }

    fun loggedKeys(ctx: Context): Set<String> = logged(ctx).keys

    // --- widget extras ---
    fun saveStreak(ctx: Context, streak: Int) = prefs(ctx).edit().putInt("streak", streak).apply()
    fun streak(ctx: Context): Int = prefs(ctx).getInt("streak", 0)

    // --- settings ---
    fun remindersOn(ctx: Context): Boolean = prefs(ctx).getBoolean("reminders", true)
    fun setRemindersOn(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("reminders", on).apply()

    fun checkInsOn(ctx: Context): Boolean = prefs(ctx).getBoolean("checkins", true)
    fun setCheckInsOn(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("checkins", on).apply()

    fun theme(ctx: Context): ThemeName =
        runCatching { ThemeName.valueOf(prefs(ctx).getString("theme", "") ?: "") }.getOrDefault(ThemeName.LAVENDER)
    fun setTheme(ctx: Context, t: ThemeName) = prefs(ctx).edit().putString("theme", t.name).apply()

    fun mode(ctx: Context): ThemeMode =
        runCatching { ThemeMode.valueOf(prefs(ctx).getString("mode", "") ?: "") }.getOrDefault(ThemeMode.SYSTEM)
    fun setMode(ctx: Context, m: ThemeMode) = prefs(ctx).edit().putString("mode", m.name).apply()

    fun lastFired(ctx: Context): Long = prefs(ctx).getLong("lastFired", 0L)
    fun setLastFired(ctx: Context, t: Long) = prefs(ctx).edit().putLong("lastFired", t).apply()

    /** Wipe the schedule copy when signing out, so reminders stop. */
    fun clearAccountData(ctx: Context) {
        prefs(ctx).edit().remove("slots").remove("subjects").remove("loggedV2").remove("streak").apply()
    }
}
