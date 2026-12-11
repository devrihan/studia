package com.studia.tracker

import android.Manifest
import android.content.Intent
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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studia.tracker.auth.GoogleAuth
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.notify.Reminders
import com.studia.tracker.ui.AppViewModel
import com.studia.tracker.ui.MeScreen
import com.studia.tracker.ui.OtherTimeSheet
import com.studia.tracker.ui.ProgressScreen
import com.studia.tracker.ui.ScheduleScreen
import com.studia.tracker.ui.SheetReq
import com.studia.tracker.ui.SlotOptionsSheet
import com.studia.tracker.ui.SlotSheet
import com.studia.tracker.ui.SubjectSheet
import com.studia.tracker.ui.TaskActions
import com.studia.tracker.ui.TodayScreen
import com.studia.tracker.ui.UiState
import com.studia.tracker.ui.UnavailableSheet
import com.studia.tracker.ui.WelcomeScreen
import com.studia.tracker.ui.press
import com.studia.tracker.ui.theme.Palette
import com.studia.tracker.ui.theme.StudiaTheme
import com.studia.tracker.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/** A request from a notification button to open a sheet: (what, slotId, date). */
data class DeepLink(val open: String, val slotId: String, val date: LocalDate)

class MainActivity : ComponentActivity() {
    private val deepLink: MutableState<DeepLink?> = mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        readIntent(intent)
        setContent { StudiaRoot(deepLink) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(i: Intent?) {
        val open = i?.getStringExtra(Reminders.EXTRA_OPEN) ?: return
        val slot = i.getStringExtra(Reminders.EXTRA_SLOT) ?: return
        val date = i.getStringExtra(Reminders.EXTRA_DATE)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return
        deepLink.value = DeepLink(open, slot, date)
        i.removeExtra(Reminders.EXTRA_OPEN)
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Today("Home", Icons.Rounded.Home),
    Schedule("Schedule", Icons.Rounded.DateRange),
    Progress("Progress", Icons.Rounded.Star),
    Me("Me", Icons.Rounded.Person),
}

@Composable
private fun StudiaRoot(deepLink: MutableState<DeepLink?>, vm: AppViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val dark = when (state.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val activity = LocalContext.current as ComponentActivity
    DisposableEffect(dark) {
        val t = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose { }
    }
    StudiaTheme(state.theme, dark) {
        CompositionLocalProvider(LocalContentColor provides Palette.Ink) {
            AppContent(state, vm, deepLink)
        }
    }
}

@Composable
private fun AppContent(state: UiState, vm: AppViewModel, deepLink: MutableState<DeepLink?>) {
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    var sheet by remember { mutableStateOf<SheetReq?>(null) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val google: () -> Unit = {
        scope.launch {
            try {
                GoogleAuth.idToken(ctx)?.let { vm.signInWithGoogle(it) }
            } catch (e: Exception) {
                vm.googleFailed()
            }
        }
    }

    // Ask for notification permission once signed in (Android 13+).
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Reminders.reschedule(ctx) }
    LaunchedEffect(state.uid != null) {
        if (state.uid != null && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // Open the sheet a notification button asked for, once the slots have loaded.
    val link = deepLink.value
    LaunchedEffect(link, state.slots) {
        val l = link ?: return@LaunchedEffect
        val slot = state.slots.firstOrNull { it.id == l.slotId } ?: return@LaunchedEffect
        tab = Tab.Today
        sheet = if (l.open == Reminders.OPEN_OTHER) SheetReq.OtherTime(slot, l.date) else SheetReq.Unavailable(slot, l.date)
        deepLink.value = null
    }

    val bg by animateColorAsState(
        if (tab == Tab.Progress && state.uid != null) Palette.Surface else Palette.Lavender, tween(350), label = "bg",
    )
    Box(Modifier.fillMaxSize().background(bg)) {
        when {
            !state.authKnown -> Splash()
            state.uid == null -> WelcomeScreen(state.busy, onGoogle = google, onSkip = vm::startWithoutAccount)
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
                        tasks = remember { TaskActions(vm::addTask, vm::toggleTask, vm::removeTask) },
                        goSchedule = { tab = Tab.Schedule },
                        goProgress = { tab = Tab.Progress },
                        goMe = { tab = Tab.Me },
                    )
                    Tab.Schedule -> ScheduleScreen(state, onOpen = { sheet = it })
                    Tab.Progress -> ProgressScreen(state)
                    Tab.Me -> MeScreen(state, vm, onOpen = { sheet = it }, onGoogle = google)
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

        Toast(state.message, vm::consumeMessage, Modifier.align(Alignment.TopCenter))
    }

    if (state.uid != null) SheetHost(sheet, state, vm, onChange = { sheet = it })
}

@Composable
private fun Splash() {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Studia", style = MaterialTheme.typography.displayLarge, color = Palette.Ink)
        Spacer(Modifier.height(20.dp))
        CircularProgressIndicator(color = Palette.Indigo, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun Toast(message: String?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(3500)
            onDone()
        }
    }
    if (message != null) {
        Box(
            modifier
                .statusBarsPadding()
                .padding(16.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Palette.Strong)
                .press(onDone)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(message, style = MaterialTheme.typography.labelLarge, color = Palette.OnStrong)
        }
    }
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
        ) { Icon(Icons.Rounded.Add, "Add study slot", tint = Palette.OnAccent, modifier = Modifier.size(28.dp)) }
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
private fun SheetHost(sheet: SheetReq?, state: UiState, vm: AppViewModel, onChange: (SheetReq?) -> Unit) {
    val close = { onChange(null) }
    val subjects = state.subjectMap
    // A slot may have been deleted while its sheet was open.
    fun live(slot: Slot): Slot? = state.slots.firstOrNull { it.id == slot.id }
    when (sheet) {
        null -> Unit
        is SheetReq.AddSlot -> SlotSheet(
            existing = null, defaultDay = sheet.day, subjects = state.subjects, onDismiss = close,
            onAdd = vm::addSlots, onUpdate = vm::saveSlot, onDelete = { vm.deleteSlot(it.id) }, onCreateSubject = vm::saveSubject,
        )
        is SheetReq.EditSlot -> SlotSheet(
            existing = live(sheet.slot) ?: sheet.slot, defaultDay = sheet.slot.day, subjects = state.subjects, onDismiss = close,
            onAdd = vm::addSlots, onUpdate = vm::saveSlot, onDelete = { vm.deleteSlot(it.id) }, onCreateSubject = vm::saveSubject,
        )
        is SheetReq.Options -> {
            val slot = live(sheet.slot) ?: return
            SlotOptionsSheet(
                slot.title(subjects), slot, sheet.date, state.logs[SlotLog.key(sheet.date, slot.id)],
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
                sheet.slot.title(subjects), sheet.slot, sheet.date, others.size, state.profile.customReasons, close,
            ) { reason, wholeDay, remember ->
                vm.markUnavailable(sheet.date, if (wholeDay) others + sheet.slot else listOf(sheet.slot), reason, remember)
            }
        }
        is SheetReq.EditSubject -> SubjectSheet(
            sheet.subject, usedBy = state.slots.count { it.subjectId == sheet.subject?.id }, onDismiss = close,
            onSave = { vm.saveSubject(it) }, onDelete = { vm.deleteSubject(it.id) },
        )
    }
}
