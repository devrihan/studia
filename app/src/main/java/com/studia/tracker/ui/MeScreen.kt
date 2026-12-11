package com.studia.tracker.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeScreen(state: UiState, vm: AppViewModel) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var newReason by remember { mutableStateOf("") }
    var remindersOn by remember { mutableStateOf(LocalCache.remindersOn(ctx)) }
    var canNotify by remember { mutableStateOf(Reminders.canNotify(ctx)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { canNotify = Reminders.canNotify(ctx) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canNotify = it }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 120.dp),
    ) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(92.dp).clip(CircleShape).background(Palette.Blush), contentAlignment = Alignment.Center) {
                    Text(
                        if (state.profile.name.isBlank()) "🌸" else state.profile.name.take(1).uppercase(),
                        style = MaterialTheme.typography.displayMedium,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(state.profile.name.ifBlank { "Hello, you" }, style = MaterialTheme.typography.headlineMedium)
            Text("Small steps, every day ✨", style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
        }

        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppCard(Modifier.fillMaxWidth()) {
                Text("Your name", style = MaterialTheme.typography.titleMedium)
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
                        CircleIcon(Icons.Rounded.Check, "Save name", background = Palette.Ink, tint = androidx.compose.ui.graphics.Color.White) {
                            vm.setName(name); focus.clearFocus()
                        }
                    }
                }
            }

            AppCard(Modifier.fillMaxWidth(), color = Palette.LavenderSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIcon(Icons.Rounded.Notifications, null, size = 40.dp, tint = Palette.Indigo)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Slot reminders", style = MaterialTheme.typography.titleMedium)
                        Text("30, 20 and 10 min before each slot, and when it starts", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    Switch(
                        remindersOn,
                        { remindersOn = it; vm.setReminders(it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = Palette.Indigo),
                    )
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

            AppCard(Modifier.fillMaxWidth()) {
                Text("Reasons for days off", style = MaterialTheme.typography.titleMedium)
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
                    CircleIcon(Icons.Rounded.Add, "Add reason", background = Palette.Ink, tint = androidx.compose.ui.graphics.Color.White) {
                        vm.addReason(newReason); newReason = ""; focus.clearFocus()
                    }
                }
            }

            AppCard(Modifier.fillMaxWidth(), color = Palette.Mist) {
                Text("About your data", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Everything syncs to your private Firebase space and works offline too. You're signed in anonymously, " +
                        "so uninstalling the app or clearing its data starts a fresh account.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                )
            }
        }
    }
}
