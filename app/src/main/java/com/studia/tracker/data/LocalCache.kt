package com.studia.tracker.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * A small on-device copy of the schedule, so reminders can be scheduled from a
 * BroadcastReceiver (after reboot, at alarm time) without waiting on the network.
 */
object LocalCache {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("studia", Context.MODE_PRIVATE)

    fun saveSlots(ctx: Context, slots: List<Slot>) {
        val arr = JSONArray()
        slots.forEach {
            arr.put(JSONObject().put("id", it.id).put("day", it.day).put("start", it.start).put("end", it.end).put("label", it.label))
        }
        prefs(ctx).edit().putString("slots", arr.toString()).apply()
    }

    fun slots(ctx: Context): List<Slot> {
        val raw = prefs(ctx).getString("slots", null) ?: return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Slot(o.getString("id"), o.getInt("day"), o.getInt("start"), o.getInt("end"), o.optString("label"))
        }
    }

    /** Keys ({date}_{slotId}) of slots already logged, so we don't nag about them. Only recent ones are kept. */
    fun saveLoggedKeys(ctx: Context, keys: Set<String>) {
        prefs(ctx).edit().putStringSet("logged", keys).apply()
    }

    fun loggedKeys(ctx: Context): Set<String> = prefs(ctx).getStringSet("logged", emptySet()) ?: emptySet()

    fun remindersOn(ctx: Context): Boolean = prefs(ctx).getBoolean("reminders", true)
    fun setRemindersOn(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("reminders", on).apply()

    fun lastFired(ctx: Context): Long = prefs(ctx).getLong("lastFired", 0L)
    fun setLastFired(ctx: Context, t: Long) = prefs(ctx).edit().putLong("lastFired", t).apply()
}
