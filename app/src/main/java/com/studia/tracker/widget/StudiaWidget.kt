package com.studia.tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.studia.tracker.MainActivity
import com.studia.tracker.data.LocalCache
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.Subject
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.notify.QuickLog
import com.studia.tracker.ui.theme.studiaColors
import java.time.LocalDate
import java.time.LocalTime

private data class WidgetRow(val slot: Slot, val title: String, val color: Color?, val status: String?)
private data class WidgetData(val date: LocalDate, val rows: List<WidgetRow>, val streak: Int, val nowMin: Int)

class StudiaWidget : GlanceAppWidget() {

    companion object {
        suspend fun refresh(ctx: Context) {
            runCatching { StudiaWidget().updateAll(ctx) }
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val subjects: Map<String, Subject> = LocalCache.subjects(context)
        val logged = LocalCache.logged(context)
        val rows = LocalCache.slots(context)
            .filter { it.day == today.dayOfWeek.value }
            .sortedBy { it.start }
            .map { s ->
                WidgetRow(s, s.title(subjects), subjects[s.subjectId]?.let { Color(it.color) }, logged[SlotLog.key(today, s.id)])
            }
        val now = LocalTime.now().let { it.hour * 60 + it.minute }
        val data = WidgetData(today, rows, LocalCache.streak(context), now)
        val theme = LocalCache.theme(context)
        val light = studiaColors(theme, false)
        val dark = studiaColors(theme, true)
        provideContent { Content(data, light, dark) }
    }
}

@Composable
private fun Content(d: WidgetData, l: com.studia.tracker.ui.theme.StudiaColors, n: com.studia.tracker.ui.theme.StudiaColors) {
    val bg = ColorProvider(l.Lavender, n.Lavender)
    val card = ColorProvider(l.Paper, n.Paper)
    val ink = ColorProvider(l.Ink, n.Ink)
    val muted = ColorProvider(l.Muted, n.Muted)
    val strong = ColorProvider(l.Strong, n.Strong)
    val onStrong = ColorProvider(l.OnStrong, n.OnStrong)
    val mint = ColorProvider(l.Mint, n.Mint)
    val chip = ColorProvider(l.Chip, n.Chip)
    val accent = ColorProvider(l.Indigo, n.Indigo)

    val done = d.rows.count { it.status == LogStatus.DONE.name || it.status == LogStatus.OTHER_TIME.name }
    Column(
        GlanceModifier.fillMaxSize().background(bg).cornerRadius(26.dp).padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Text("Today's study", style = TextStyle(color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                Text(
                    "${TimeUtil.nice(d.date)} · $done/${d.rows.size} done",
                    style = TextStyle(color = muted, fontSize = 12.sp),
                )
            }
            Box(
                GlanceModifier.background(card).cornerRadius(18.dp).padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("🔥 ${d.streak}", style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            }
        }
        Spacer(GlanceModifier.height(10.dp))
        if (d.rows.isEmpty()) {
            Box(
                GlanceModifier.fillMaxWidth().background(card).cornerRadius(18.dp).padding(14.dp),
            ) {
                Text("No slots today — enjoy the free day 🌷", style = TextStyle(color = muted, fontSize = 13.sp))
            }
        }
        d.rows.take(4).forEach { r ->
            Row(
                GlanceModifier.fillMaxWidth().background(card).cornerRadius(18.dp).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    GlanceModifier.size(width = 5.dp, height = 30.dp).cornerRadius(3.dp)
                        .background(r.color?.let { androidx.glance.unit.ColorProvider(it) } ?: accent),
                ) {}
                Spacer(GlanceModifier.width(10.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(r.title, style = TextStyle(color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium), maxLines = 1)
                    Text(
                        TimeUtil.range(r.slot.start, r.slot.end) + when {
                            r.status == LogStatus.UNAVAILABLE.name -> " · off"
                            r.status == null && d.nowMin in r.slot.start until (r.slot.start + r.slot.minutes) -> " · now"
                            else -> ""
                        },
                        style = TextStyle(color = muted, fontSize = 11.sp), maxLines = 1,
                    )
                }
                when (r.status) {
                    null -> Box(
                        GlanceModifier.size(34.dp).background(strong).cornerRadius(17.dp)
                            .clickable(actionRunCallback<WidgetDoneAction>(actionParametersOf(WidgetDoneAction.SlotKey to r.slot.id))),
                        contentAlignment = Alignment.Center,
                    ) { Text("✓", style = TextStyle(color = onStrong, fontSize = 15.sp, fontWeight = FontWeight.Bold)) }
                    LogStatus.UNAVAILABLE.name -> Box(
                        GlanceModifier.size(34.dp).background(chip).cornerRadius(17.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("🌙", style = TextStyle(fontSize = 13.sp)) }
                    else -> Box(
                        GlanceModifier.size(34.dp).background(mint).cornerRadius(17.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("✓", style = TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)) }
                }
            }
            Spacer(GlanceModifier.height(6.dp))
        }
        if (d.rows.size > 4) {
            Text("+${d.rows.size - 4} more", style = TextStyle(color = muted, fontSize = 12.sp))
        }
    }
}

class WidgetDoneAction : ActionCallback {
    companion object {
        val SlotKey = ActionParameters.Key<String>("slotId")
    }

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val slotId = parameters[SlotKey] ?: return
        QuickLog.markDone(context, slotId, LocalDate.now())
        StudiaWidget.refresh(context)
    }
}

class StudiaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StudiaWidget()
}
