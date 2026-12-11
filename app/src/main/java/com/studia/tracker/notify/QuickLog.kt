package com.studia.tracker.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.studia.tracker.data.LocalCache
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.Repository
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.widget.StudiaWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Logging a slot from outside the app (notification button, widget tick). */
object QuickLog {
    /** Returns the minutes logged, or null if the slot or the account isn't available. */
    suspend fun markDone(ctx: Context, slotId: String, date: LocalDate): Int? {
        val repo = Repository()
        val uid = repo.currentUid ?: return null
        val slot = LocalCache.slots(ctx).firstOrNull { it.id == slotId } ?: return null
        val log = SlotLog.done(date, slot)
        LocalCache.markLogged(ctx, log.id, LogStatus.DONE)
        Reminders.reschedule(ctx)
        StudiaWidget.refresh(ctx)
        repo.saveLogAndWait(uid, log)
        return slot.minutes
    }
}

class NotifActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DONE = "com.studia.tracker.DONE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DONE) return
        val slotId = intent.getStringExtra(Reminders.EXTRA_SLOT) ?: return
        val date = intent.getStringExtra(Reminders.EXTRA_DATE)?.let(LocalDate::parse) ?: return
        val notifId = Reminders.notificationId(date, slotId)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                NotificationManagerCompat.from(context).cancel(notifId)
                val min = QuickLog.markDone(context, slotId, date)
                if (min != null) {
                    Reminders.show(
                        context, notifId, "✓ Logged — ${TimeUtil.hours(min)} studied",
                        "Lovely work. Your streak is safe 💜",
                        channel = Reminders.CHANNEL_CHECKIN, timeoutMs = 5_000,
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
