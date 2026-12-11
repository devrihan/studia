package com.studia.tracker.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.studia.tracker.MainActivity
import com.studia.tracker.R
import com.studia.tracker.data.LocalCache
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.TimeUtil
import java.time.LocalDate
import java.time.ZoneId

/** One reminder moment: [offset] minutes before [slot] starts on [date]. */
data class ReminderEvent(val slot: Slot, val date: LocalDate, val offset: Int, val at: Long)

object Reminders {
    const val CHANNEL = "study_reminders"

    /** Minutes before the slot: three reminders 10 minutes apart in the last half hour, then one at the start. */
    val OFFSETS = listOf(30, 20, 10, 0)

    private const val REQ = 4242

    fun createChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Heads-ups before each study slot"
            enableVibration(true)
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun events(ctx: Context, from: Long, to: Long): List<ReminderEvent> {
        val slots = LocalCache.slots(ctx)
        val skip = LocalCache.loggedKeys(ctx)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val out = mutableListOf<ReminderEvent>()
        for (d in -1..8) {
            val date = today.plusDays(d.toLong())
            for (slot in slots) {
                if (slot.day != date.dayOfWeek.value) continue
                if (SlotLog.key(date, slot.id) in skip) continue
                val start = date.atStartOfDay().plusMinutes(slot.start.toLong())
                for (off in OFFSETS) {
                    val at = start.minusMinutes(off.toLong()).atZone(zone).toInstant().toEpochMilli()
                    if (at in (from + 1)..to) out += ReminderEvent(slot, date, off, at)
                }
            }
        }
        return out.sortedBy { it.at }
    }

    /** Arm a single alarm for the next reminder. Called whenever the schedule changes, on boot, and after each alarm. */
    fun reschedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, REQ, Intent(ctx, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
        if (!LocalCache.remindersOn(ctx)) return
        val now = System.currentTimeMillis()
        val after = maxOf(now, LocalCache.lastFired(ctx))
        val next = events(ctx, after, now + 9L * 24 * 3600 * 1000).firstOrNull() ?: return
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
        }
    }

    /** Called when the alarm fires: show every reminder that is due (a few slots may share a moment). */
    fun fireDue(ctx: Context) {
        val now = System.currentTimeMillis()
        // Alarms can arrive late in deep sleep; anything more than 15 min stale is dropped, not shown.
        val from = maxOf(LocalCache.lastFired(ctx), now - 15 * 60 * 1000)
        val due = events(ctx, from, now + 60 * 1000)
        due.forEach { notify(ctx, it) }
        LocalCache.setLastFired(ctx, now + 60 * 1000)
        reschedule(ctx)
    }

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun message(e: ReminderEvent): Pair<String, String> {
        val what = e.slot.label.ifBlank { "study slot" }
        val time = TimeUtil.range(e.slot.start, e.slot.end)
        return when (e.offset) {
            30 -> "🌸 30 minutes to your $what" to "$time · Get ready to study — clear your desk and fill your water bottle."
            20 -> "✨ 20 minutes to go" to "$time · Gather your notes and put on something comfy."
            10 -> "📚 10 minutes! Almost time" to "$time · Phone on Do Not Disturb, books open. You've got this."
            else -> "💜 It's study time" to "$time · Your $what starts now. One focused session at a time."
        }
    }

    private fun notify(ctx: Context, e: ReminderEvent) {
        val (title, text) = message(e)
        show(ctx, (SlotLog.key(e.date, e.slot.id)).hashCode(), title, text)
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        if (!canNotify(ctx)) return
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF5E62C8.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.fireDue(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.reschedule(context)
    }
}
