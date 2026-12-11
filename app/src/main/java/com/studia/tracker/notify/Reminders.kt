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

/**
 * One notification moment for a slot on a date.
 * [offset] = minutes before the start (30, 20, 10, 0), or [CHECK_IN] for the "did you study?" at the end.
 */
data class ReminderEvent(val slot: Slot, val date: LocalDate, val offset: Int, val at: Long)

const val CHECK_IN = -1

object Reminders {
    const val CHANNEL = "study_reminders"
    const val CHANNEL_CHECKIN = "study_checkins"

    /** Minutes before the slot: three reminders 10 minutes apart in the last half hour, then one at the start. */
    val OFFSETS = listOf(30, 20, 10, 0)

    const val EXTRA_OPEN = "open"
    const val EXTRA_SLOT = "slotId"
    const val EXTRA_DATE = "date"
    const val OPEN_OTHER = "other"
    const val OPEN_OFF = "off"

    private const val REQ = 4242

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Heads-ups before each study slot"
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CHECKIN, "Check-ins", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "\"Did you study?\" when a slot ends"
            }
        )
    }

    fun notificationId(date: LocalDate, slotId: String) = SlotLog.key(date, slotId).hashCode()

    private fun events(ctx: Context, from: Long, to: Long): List<ReminderEvent> {
        val slots = LocalCache.slots(ctx)
        val skip = LocalCache.loggedKeys(ctx)
        val checkIns = LocalCache.checkInsOn(ctx)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val out = mutableListOf<ReminderEvent>()
        for (d in -1..8) {
            val date = today.plusDays(d.toLong())
            for (slot in slots) {
                if (slot.day != date.dayOfWeek.value) continue
                if (SlotLog.key(date, slot.id) in skip) continue
                val start = date.atStartOfDay().plusMinutes(slot.start.toLong())
                val moments = OFFSETS.map { it to start.minusMinutes(it.toLong()) } +
                    if (checkIns) listOf(CHECK_IN to start.plusMinutes(slot.minutes.toLong())) else emptyList()
                for ((off, t) in moments) {
                    val at = t.atZone(zone).toInstant().toEpochMilli()
                    if (at in (from + 1)..to) out += ReminderEvent(slot, date, off, at)
                }
            }
        }
        return out.sortedBy { it.at }
    }

    /** Arm a single alarm for the next moment. Called whenever the schedule changes, on boot, and after each alarm. */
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

    /** Called when the alarm fires: show everything that is due (a few slots may share a moment). */
    fun fireDue(ctx: Context) {
        val now = System.currentTimeMillis()
        // Alarms can arrive late in deep sleep; anything more than 15 min stale is dropped, not shown.
        val from = maxOf(LocalCache.lastFired(ctx), now - 15 * 60 * 1000)
        val due = events(ctx, from, now + 60 * 1000)
        // If a slot has several due moments (late delivery), only show its latest one.
        due.groupBy { SlotLog.key(it.date, it.slot.id) }.values.map { it.last() }.forEach { notify(ctx, it) }
        LocalCache.setLastFired(ctx, now + 60 * 1000)
        reschedule(ctx)
    }

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notify(ctx: Context, e: ReminderEvent) {
        val subjects = LocalCache.subjects(ctx)
        val what = e.slot.title(subjects).let { if (it == "Study session") "study session" else it }
        val time = TimeUtil.range(e.slot.start, e.slot.end)
        val id = notificationId(e.date, e.slot.id)
        val color = subjects[e.slot.subjectId]?.color?.toInt()

        if (e.offset == CHECK_IN) {
            show(
                ctx, id, "💜 Did you study $what?", "$time · Log it in one tap so your streak stays right.",
                channel = CHANNEL_CHECKIN, color = color,
                actions = listOf(
                    "✓ Studied" to actionBroadcast(ctx, NotifActionReceiver.ACTION_DONE, e.slot.id, e.date),
                    "Other time" to openApp(ctx, OPEN_OTHER, e.slot.id, e.date),
                    "Couldn't" to openApp(ctx, OPEN_OFF, e.slot.id, e.date),
                ),
            )
            return
        }
        val (title, text) = when (e.offset) {
            30 -> "🌸 30 minutes to your $what" to "$time · Get ready to study — clear your desk and fill your water bottle."
            20 -> "✨ 20 minutes to go" to "$time · Gather your notes for $what and get comfy."
            10 -> "📚 10 minutes! Almost time" to "$time · Phone on Do Not Disturb, books open. You've got this."
            else -> "💜 It's study time" to "$time · Your $what starts now. One focused session at a time."
        }
        show(
            ctx, id, title, text, color = color,
            actions = listOf("Can't make it" to openApp(ctx, OPEN_OFF, e.slot.id, e.date)),
        )
    }

    private fun actionBroadcast(ctx: Context, action: String, slotId: String, date: LocalDate): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, (action + SlotLog.key(date, slotId)).hashCode(),
            Intent(ctx, NotifActionReceiver::class.java).setAction(action)
                .putExtra(EXTRA_SLOT, slotId).putExtra(EXTRA_DATE, date.toString()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun openApp(ctx: Context, open: String?, slotId: String?, date: LocalDate?): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (open != null) i.putExtra(EXTRA_OPEN, open).putExtra(EXTRA_SLOT, slotId).putExtra(EXTRA_DATE, date.toString())
        return PendingIntent.getActivity(
            ctx, ((open ?: "") + (slotId ?: "") + date).hashCode(), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun show(
        ctx: Context,
        id: Int,
        title: String,
        text: String,
        channel: String = CHANNEL,
        color: Int? = null,
        actions: List<Pair<String, PendingIntent>> = emptyList(),
        timeoutMs: Long? = null,
    ) {
        if (!canNotify(ctx)) return
        val b = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(color ?: 0xFF5E62C8.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (channel == CHANNEL) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx, null, null, null))
            .setAutoCancel(true)
        actions.forEach { (label, pi) -> b.addAction(0, label, pi) }
        if (timeoutMs != null) b.setTimeoutAfter(timeoutMs)
        try {
            NotificationManagerCompat.from(ctx).notify(id, b.build())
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
