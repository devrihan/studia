package com.studia.tracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studia.tracker.data.LocalCache
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.Profile
import com.studia.tracker.data.Repository
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.notify.Reminders
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class UiState(
    val uid: String? = null,
    val error: String? = null,
    val slots: List<Slot> = emptyList(),
    val logs: Map<String, SlotLog> = emptyMap(),
    val profile: Profile = Profile(),
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository()
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val ctx get() = getApplication<Application>()

    init {
        connect()
    }

    fun connect() {
        _state.value = _state.value.copy(error = null)
        viewModelScope.launch {
            val uid = try {
                repo.signIn()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "Couldn't connect. Check your internet and try again.")
                return@launch
            }
            _state.value = _state.value.copy(uid = uid)
            launch {
                repo.slots(uid).collect { slots ->
                    _state.value = _state.value.copy(slots = slots)
                    LocalCache.saveSlots(ctx, slots)
                    Reminders.reschedule(ctx)
                }
            }
            launch {
                repo.logs(uid).collect { logs ->
                    _state.value = _state.value.copy(logs = logs)
                    val recent = LocalDate.now().minusDays(2).toString()
                    LocalCache.saveLoggedKeys(ctx, logs.values.filter { it.date >= recent }.map { it.id }.toSet())
                    Reminders.reschedule(ctx)
                }
            }
            launch { repo.profile(uid).collect { _state.value = _state.value.copy(profile = it) } }
        }
    }

    private inline fun withUid(block: (String) -> Unit) {
        _state.value.uid?.let(block)
    }

    // --- schedule ---
    fun saveSlot(slot: Slot) = withUid { repo.saveSlot(it, slot) }
    fun addSlots(days: Set<Int>, start: Int, end: Int, label: String) = withUid { uid ->
        days.forEach { repo.saveSlot(uid, Slot(day = it, start = start, end = end, label = label)) }
    }
    fun deleteSlot(id: String) = withUid { repo.deleteSlot(it, id) }

    // --- daily logging ---
    fun markDone(date: LocalDate, slot: Slot) = withUid {
        repo.saveLog(it, SlotLog(date.toString(), slot.id, LogStatus.DONE, slot.start, slot.end, "", slot.start, slot.end, slot.label))
    }

    fun markOtherTime(date: LocalDate, slot: Slot, start: Int, end: Int) = withUid {
        repo.saveLog(it, SlotLog(date.toString(), slot.id, LogStatus.OTHER_TIME, start, end, "", slot.start, slot.end, slot.label))
    }

    fun markUnavailable(date: LocalDate, slots: List<Slot>, reason: String, remember: Boolean) = withUid { uid ->
        slots.forEach { slot ->
            repo.saveLog(uid, SlotLog(date.toString(), slot.id, LogStatus.UNAVAILABLE, 0, 0, reason, slot.start, slot.end, slot.label))
        }
        val isPreset = com.studia.tracker.data.PresetReasons.any { it.text.equals(reason, true) }
        if (remember && !isPreset && reason !in _state.value.profile.customReasons) repo.addReason(uid, reason)
    }

    fun clearLog(date: LocalDate, slot: Slot) = withUid { repo.clearLog(it, SlotLog.key(date, slot.id)) }

    // --- profile ---
    fun setName(name: String) = withUid { repo.setName(it, name) }
    fun addReason(r: String) = withUid { if (r.isNotBlank()) repo.addReason(it, r) }
    fun removeReason(r: String) = withUid { repo.removeReason(it, r) }

    fun setReminders(on: Boolean) {
        LocalCache.setRemindersOn(ctx, on)
        Reminders.reschedule(ctx)
    }
}
