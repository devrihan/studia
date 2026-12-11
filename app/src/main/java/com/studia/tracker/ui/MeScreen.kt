package com.studia.tracker.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.studia.tracker.data.LocalCache
import com.studia.tracker.data.PresetReasons
import com.studia.tracker.notify.Reminders
import com.studia.tracker.ui.theme.Palette
import com.studia.tracker.ui.theme.ThemeMode
import com.studia.tracker.ui.theme.ThemeName
import com.studia.tracker.ui.theme.themeAccent
import com.studia.tracker.ui.theme.themeBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeScreen(state: UiState, vm: AppViewModel, onOpen: (SheetReq) -> Unit, onGoogle: () -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var newReason by remember { mutableStateOf("") }
    var remindersOn by remember { mutableStateOf(LocalCache.remindersOn(ctx)) }
    var checkInsOn by remember { mutableStateOf(LocalCache.checkInsOn(ctx)) }
    var canNotify by remember { mutableStateOf(Reminders.canNotify(ctx)) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { canNotify = Reminders.canNotify(ctx) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canNotify = it }
    val account = state.account

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 120.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(92.dp).clip(CircleShape).background(Palette.Blush), contentAlignment = Alignment.Center) {
                Text(
                    if (state.profile.name.isBlank()) "🌸" else state.profile.name.take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium, color = Palette.Ink,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(state.profile.name.ifBlank { "Hello, you" }, style = MaterialTheme.typography.headlineMedium, color = Palette.Ink)
            Text(
                if (account?.anonymous == false) account.email ?: "Signed in with Google" else "Small steps, every day ✨",
                style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
            )
        }

        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Account
            AppCard(Modifier.fillMaxWidth(), color = if (account?.anonymous == true) Palette.Peach else Palette.Paper) {
                if (account?.anonymous == true) {
                    Text("Keep your progress safe", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                    Text(
                        "Right now your data is tied to this phone. Back it up with Google so it survives reinstalls and new phones — everything you've logged stays.",
                        style = MaterialTheme.typography.bodySmall, color = Palette.Ink.copy(alpha = 0.75f),
                    )
                    Spacer(Modifier.height(14.dp))
                    GoogleButton(state.busy, "Back up with Google", onGoogle)
                } else {
                    Text("Account", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                    Text(
                        "Synced with ${account?.email ?: "Google"}. Sign in with the same account on any phone to get everything back.",
                        style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (!confirmSignOut) {
                        Pill("Sign out", style = PillStyle.Outline, height = 40.dp) { confirmSignOut = true }
                    } else {
                        Text("Reminders and the widget stop until you sign in again.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("Cancel", style = PillStyle.Light, height = 40.dp) { confirmSignOut = false }
                            Pill("Sign out", height = 40.dp) { vm.signOut() }
                        }
                    }
                }
            }

            // Name
            AppCard(Modifier.fillMaxWidth()) {
                Text("Your name", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(24) },
                        placeholder = { Text("What should we call you?") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = studiaFieldColors(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { vm.setName(name); focus.clearFocus() }),
                        modifier = Modifier.weight(1f),
                    )
                    if (name.trim() != state.profile.name) {
                        Spacer(Modifier.width(8.dp))
                        CircleIcon(Icons.Rounded.Check, "Save name", background = Palette.Strong, tint = Palette.OnStrong) {
                            vm.setName(name); focus.clearFocus()
                        }
                    }
                }
            }

            // Appearance
            AppCard(Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ThemeName.entries.forEach { t ->
                        val on = t == state.theme
                        Column(Modifier.press { vm.setTheme(t) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .then(if (on) Modifier.border(2.5.dp, Palette.Ink, CircleShape) else Modifier)
                                    .padding(5.dp)
                                    .clip(CircleShape)
                                    .background(themeBg(t)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(20.dp).clip(CircleShape).background(themeAccent(t)))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(t.label, style = MaterialTheme.typography.labelMedium, color = if (on) Palette.Ink else Palette.Muted)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().clip(CircleShape).background(Palette.Mist).padding(4.dp),
                ) {
                    ThemeMode.entries.forEach { m ->
                        val on = m == state.mode
                        Box(
                            Modifier.weight(1f).height(38.dp).clip(CircleShape)
                                .background(if (on) Palette.Strong else Palette.Mist)
                                .clickable { vm.setMode(m) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                when (m) { ThemeMode.SYSTEM -> "Auto"; ThemeMode.LIGHT -> "☀️ Light"; ThemeMode.DARK -> "🌙 Dark" },
                                style = MaterialTheme.typography.labelLarge, color = if (on) Palette.OnStrong else Palette.Ink,
                            )
                        }
                    }
                }
            }

            // Subjects
            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Subjects", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                        Text("Tap one to rename it or change its colour.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    CircleIcon(Icons.Rounded.Add, "Add subject", background = Palette.Strong, tint = Palette.OnStrong, size = 40.dp) {
                        onOpen(SheetReq.EditSubject(null))
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (state.subjects.isEmpty()) {
                    Text("No subjects yet. Add Physics, Maths… and give each a colour 🎨", style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.subjects.forEach { s ->
                            Box(Modifier.press { onOpen(SheetReq.EditSubject(s)) }) { SubjectTag(s) }
                        }
                    }
                }
            }

            // Reminders
            AppCard(Modifier.fillMaxWidth(), color = Palette.LavenderSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIcon(Icons.Rounded.Notifications, null, size = 40.dp, tint = Palette.Indigo)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Slot reminders", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                        Text("30, 20 and 10 min before each slot, and when it starts", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    Switch(remindersOn, { remindersOn = it; vm.setReminders(it) }, colors = studiaSwitchColors())
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(52.dp))
                    Column(Modifier.weight(1f)) {
                        Text("\"Did you study?\" check-in", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
                        Text("When a slot ends — log it right from the notification", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    Switch(checkInsOn, { checkInsOn = it; vm.setCheckIns(it) }, enabled = remindersOn, colors = studiaSwitchColors())
                }
                if (!canNotify && Build.VERSION.SDK_INT >= 33) {
                    Spacer(Modifier.height(14.dp))
                    Text("Notifications are blocked, so reminders can't show.", style = MaterialTheme.typography.bodySmall, color = Palette.Rose)
                    Spacer(Modifier.height(8.dp))
                    Pill("Allow notifications", style = PillStyle.Dark, height = 40.dp) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Not working? Open app settings",
                        style = MaterialTheme.typography.labelMedium, color = Palette.Indigo,
                        modifier = Modifier.padding(4.dp).press {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                    )
                } else {
                    Spacer(Modifier.height(14.dp))
                    Pill("Send a test reminder", style = PillStyle.Glass, height = 40.dp) {
                        Reminders.show(ctx, 7, "🌸 This is how reminders look", "You'll get one 30, 20 and 10 minutes before each slot, then one when it starts.")
                    }
                }
            }

            // Reasons
            AppCard(Modifier.fillMaxWidth()) {
                Text("Reasons for days off", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                Text("Shown when you can't study a slot. Tap × to remove your own.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetReasons.forEach { ReasonChip(it.display, false) {} }
                    state.profile.customReasons.forEach { r ->
                        ReasonChip("🌙  $r", false, onRemove = { vm.removeReason(r) }) {}
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newReason,
                        onValueChange = { newReason = it.take(40) },
                        placeholder = { Text("Add your own, e.g. Exam duty") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = studiaFieldColors(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { vm.addReason(newReason); newReason = ""; focus.clearFocus() }),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    CircleIcon(Icons.Rounded.Add, "Add reason", background = Palette.Strong, tint = Palette.OnStrong) {
                        vm.addReason(newReason); newReason = ""; focus.clearFocus()
                    }
                }
            }

            AppCard(Modifier.fillMaxWidth(), color = Palette.Mist) {
                Text("Tip: home-screen widget", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Long-press your home screen → Widgets → Studia to see today's slots and tick them off without opening the app.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                )
            }
        }
    }
}

/** Dark pill with a Google "G". */
@Composable
fun GoogleButton(busy: Boolean, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(Palette.Strong)
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(color = Palette.OnStrong, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Box(Modifier.size(22.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White), contentAlignment = Alignment.Center) {
                Text("G", style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color(0xFF4285F4))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Palette.OnStrong)
    }
}
