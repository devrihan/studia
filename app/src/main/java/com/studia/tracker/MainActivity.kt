package com.studia.tracker

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.notify.Reminders
import com.studia.tracker.ui.AppViewModel
import com.studia.tracker.ui.MeScreen
import com.studia.tracker.ui.OtherTimeSheet
import com.studia.tracker.ui.Pill
import com.studia.tracker.ui.ProgressScreen
import com.studia.tracker.ui.ScheduleScreen
import com.studia.tracker.ui.SheetReq
import com.studia.tracker.ui.SlotOptionsSheet
import com.studia.tracker.ui.SlotSheet
import com.studia.tracker.ui.TodayScreen
import com.studia.tracker.ui.UnavailableSheet
import com.studia.tracker.ui.press
import com.studia.tracker.ui.theme.Palette
import com.studia.tracker.ui.theme.StudiaTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { StudiaTheme { StudiaRoot() } }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Today("Home", Icons.Rounded.Home),
    Schedule("Schedule", Icons.Rounded.DateRange),
    Progress("Progress", Icons.Rounded.Star),
    Me("Me", Icons.Rounded.Person),
}

@Composable
private fun StudiaRoot(vm: AppViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    var sheet by remember { mutableStateOf<SheetReq?>(null) }

    // Ask for notification permission once, on first launch (Android 13+).
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Reminders.reschedule(ctx) }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val bg by animateColorAsState(
        if (tab == Tab.Progress) Palette.Paper else Palette.Lavender, tween(350), label = "bg",
    )
    Box(Modifier.fillMaxSize().background(bg)) {
        when {
            state.uid == null && state.error != null -> Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("☁️", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(12.dp))
                Text(state.error!!, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                Pill("Try again", onClick = vm::connect)
            }
            state.uid == null -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Studia", style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(20.dp))
                CircularProgressIndicator(color = Palette.Indigo, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
            }
            else -> AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "tab",
            ) { t ->
                when (t) {
                    Tab.Today -> TodayScreen(
                        state,
                        onOpen = { sheet = it },
                        onMarkDone = vm::markDone,
                        goSchedule = { tab = Tab.Schedule },
                        goProgress = { tab = Tab.Progress },
                        goMe = { tab = Tab.Me },
                    )
                    Tab.Schedule -> ScheduleScreen(state, onOpen = { sheet = it })
                    Tab.Progress -> ProgressScreen(state)
                    Tab.Me -> MeScreen(state, vm)
                }
            }
        }

        if (state.uid != null) {
            BottomBar(
                current = tab,
                onSelect = { tab = it },
                onAdd = { sheet = SheetReq.AddSlot(LocalDate.now().dayOfWeek.value) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    SheetHost(sheet, state, vm, onChange = { sheet = it })
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(32.dp), spotColor = Palette.Indigo.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(32.dp))
            .background(Palette.Paper)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        NavItem(Tab.Today, current, onSelect)
        NavItem(Tab.Schedule, current, onSelect)
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(Palette.Indigo).press(onAdd),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Add, "Add study slot", tint = Color.White, modifier = Modifier.size(28.dp)) }
        NavItem(Tab.Progress, current, onSelect)
        NavItem(Tab.Me, current, onSelect)
    }
}

@Composable
private fun NavItem(tab: Tab, current: Tab, onSelect: (Tab) -> Unit) {
    val on = tab == current
    val color by animateColorAsState(if (on) Palette.Indigo else Palette.Muted, label = "nav")
    Column(
        Modifier.press { onSelect(tab) }.padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(tab.icon, tab.label, tint = color, modifier = Modifier.size(24.dp))
        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = color)
        Spacer(Modifier.height(3.dp))
        Box(Modifier.size(width = 14.dp, height = 3.dp).clip(CircleShape).background(if (on) Palette.Indigo else Color.Transparent))
    }
}

@Composable
private fun SheetHost(sheet: SheetReq?, state: com.studia.tracker.ui.UiState, vm: AppViewModel, onChange: (SheetReq?) -> Unit) {
    val close = { onChange(null) }
    // A slot may have been deleted while its sheet was open.
    fun live(slot: Slot): Slot? = state.slots.firstOrNull { it.id == slot.id }
    when (sheet) {
        null -> Unit
        is SheetReq.AddSlot -> SlotSheet(
            existing = null, defaultDay = sheet.day, onDismiss = close,
            onAdd = vm::addSlots, onUpdate = vm::saveSlot, onDelete = { vm.deleteSlot(it.id) },
        )
        is SheetReq.EditSlot -> SlotSheet(
            existing = live(sheet.slot) ?: sheet.slot, defaultDay = sheet.slot.day, onDismiss = close,
            onAdd = vm::addSlots, onUpdate = vm::saveSlot, onDelete = { vm.deleteSlot(it.id) },
        )
        is SheetReq.Options -> {
            val slot = live(sheet.slot) ?: return
            SlotOptionsSheet(
                slot, sheet.date, state.logs[SlotLog.key(sheet.date, slot.id)],
                isFuture = sheet.date.isAfter(LocalDate.now()),
                onDismiss = close,
                onDone = { vm.markDone(sheet.date, slot) },
                onOtherTime = { onChange(SheetReq.OtherTime(slot, sheet.date)) },
                onUnavailable = { onChange(SheetReq.Unavailable(slot, sheet.date)) },
                onClear = { vm.clearLog(sheet.date, slot) },
                onEditSlot = { onChange(SheetReq.EditSlot(slot)) },
            )
        }
        is SheetReq.OtherTime -> OtherTimeSheet(
            sheet.slot, sheet.date, state.logs[SlotLog.key(sheet.date, sheet.slot.id)], close,
        ) { s, e -> vm.markOtherTime(sheet.date, sheet.slot, s, e) }
        is SheetReq.Unavailable -> {
            val others = state.slots.filter { it.day == sheet.date.dayOfWeek.value && it.id != sheet.slot.id }
            UnavailableSheet(
                sheet.slot, sheet.date, others.size, state.profile.customReasons, close,
            ) { reason, wholeDay, remember ->
                vm.markUnavailable(sheet.date, if (wholeDay) others + sheet.slot else listOf(sheet.slot), reason, remember)
            }
        }
    }
}
