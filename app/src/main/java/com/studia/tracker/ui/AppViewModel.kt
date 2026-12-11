package com.studia.tracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.studia.tracker.data.LocalCache
import com.studia.tracker.data.LogStatus
import com.studia.tracker.data.PresetReasons
import com.studia.tracker.data.Profile
import com.studia.tracker.data.Repository
import com.studia.tracker.data.Slot
import com.studia.tracker.data.SlotLog
import com.studia.tracker.data.Stats
import com.studia.tracker.data.Subject
import com.studia.tracker.data.TaskItem
import com.studia.tracker.notify.Reminders
import com.studia.tracker.ui.theme.ThemeMode
import com.studia.tracker.ui.theme.ThemeName
import com.studia.tracker.widget.StudiaWidget
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.UUID

data class Account(val uid: String, val anonymous: Boolean, val email: String?, val displayName: String?)

data class UiState(
    /** False until we know whether someone is signed in. */
    val authKnown: Boolean = false,
    val account: Account? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val slots: List<Slot> = emptyList(),
    val logs: Map<String, SlotLog> = emptyMap(),
    val subjects: List<Subject> = emptyList(),
    val tasks: Map<String, List<TaskItem>> = emptyMap(),
    val profile: Profile = Profile(),
    val theme: ThemeName = ThemeName.LAVENDER,
    val mode: ThemeMode = ThemeMode.SYSTEM,
) {
    val uid: String? get() = account?.uid
    val subjectMap: Map<String, Subject> by lazy { subjects.associateBy { it.id } }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository()
    private val auth = FirebaseAuth.getInstance()
    private val _state = MutableStateFlow(UiState(theme = LocalCache.theme(app), mode = LocalCache.mode(app)))
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val ctx get() = getApplication<Application>()
    private var dataJob: Job? = null
    private var boundUid: String? = null

    private val authListener = FirebaseAuth.AuthStateListener { a -> onUser(a.currentUser) }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
    }

    private fun onUser(u: com.google.firebase.auth.FirebaseUser?) {
        val acc = u?.let { Account(it.uid, it.isAnonymous, it.email, it.displayName) }
        _state.update { it.copy(authKnown = true, account = acc) }
        if (acc?.uid != boundUid) bind(acc?.uid)
    }

    private fun bind(uid: String?) {
        boundUid = uid
        dataJob?.cancel()
        _state.update { it.copy(slots = emptyList(), logs = emptyMap(), subjects = emptyList(), tasks = emptyMap(), profile = Profile()) }
        if (uid == null) return
        dataJob = viewModelScope.launch {
            launch { repo.slots(uid).collect { s -> _state.update { it.copy(slots = s) }; syncDevice() } }
            launch { repo.logs(uid).collect { l -> _state.update { it.copy(logs = l) }; syncDevice() } }
            launch { repo.subjects(uid).collect { s -> _state.update { it.copy(subjects = s) }; syncDevice() } }
            launch { repo.tasks(uid).collect { t -> _state.update { it.copy(tasks = t) } } }
            launch { repo.profile(uid).collect { p -> _state.update { it.copy(profile = p) } } }
        }
    }

    /** Keep the on-device copy (reminders, widget) in step with Firestore. */
    private fun syncDevice() {
        val s = _state.value
        LocalCache.saveSlots(ctx, s.slots)
        LocalCache.saveSubjects(ctx, s.subjects)
        LocalCache.saveLogged(ctx, s.logs)
        LocalCache.saveStreak(ctx, Stats(s.slots, s.logs).currentStreak(LocalDate.now()))
        Reminders.reschedule(ctx)
        viewModelScope.launch { StudiaWidget.refresh(ctx) }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
    private fun say(m: String) = _state.update { it.copy(message = m) }

    // --- account ---
    fun startWithoutAccount() = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        try {
            auth.signInAnonymously().await()
        } catch (e: Exception) {
            say("Couldn't connect. Check your internet and try again.")
        }
        _state.update { it.copy(busy = false) }
    }

    /** Signs in with Google. An anonymous account is upgraded in place, so its data is kept. */
    fun signInWithGoogle(idToken: String) = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        try {
            val cur = auth.currentUser
            if (cur != null && cur.isAnonymous) {
                cur.linkWithCredential(cred).await()
                say("Backed up to Google ✨ Your data is safe now.")
            } else {
                auth.signInWithCredential(cred).await()
                say("Welcome back 💜")
            }
        } catch (_: FirebaseAuthUserCollisionException) {
            // That Google account already has Studia data: switch to it.
            if (runCatching { auth.signInWithCredential(cred).await() }.isSuccess) {
                say("This Google account already had Studia data, so we switched to it.")
            } else {
                say("Google sign-in didn't work. Please try again.")
            }
        } catch (e: Exception) {
            say("Google sign-in didn't work. Please try again.")
        }
        auth.currentUser?.let { u ->
            onUser(u)
            if (_state.value.profile.name.isBlank()) u.displayName?.substringBefore(' ')?.let { repo.setName(u.uid, it) }
        }
        _state.update { it.copy(busy = false) }
    }

    fun signOut() {
        auth.signOut()
        LocalCache.clearAccountData(ctx)
        Reminders.reschedule(ctx)
        viewModelScope.launch { StudiaWidget.refresh(ctx) }
    }

    fun googleFailed() = say("Google sign-in didn't work. Please try again.")

    private inline fun withUid(block: (String) -> Unit) {
        _state.value.uid?.let(block)
    }

    // --- schedule ---
    fun saveSlot(slot: Slot) = withUid { repo.saveSlot(it, slot) }
    fun addSlots(days: Set<Int>, start: Int, end: Int, label: String, subjectId: String) = withUid { uid ->
        days.forEach { repo.saveSlot(uid, Slot(day = it, start = start, end = end, label = label, subjectId = subjectId)) }
    }
    fun deleteSlot(id: String) = withUid { repo.deleteSlot(it, id) }

    // --- subjects ---
    fun saveSubject(s: Subject): String? {
        val uid = _state.value.uid ?: return null
        return repo.saveSubject(uid, s)
    }
    fun deleteSubject(id: String) = withUid { uid ->
        repo.deleteSubject(uid, id)
        _state.value.slots.filter { it.subjectId == id }.forEach { repo.saveSlot(uid, it.copy(subjectId = "")) }
    }

    // --- daily logging ---
    fun markDone(date: LocalDate, slot: Slot) = withUid { repo.saveLog(it, SlotLog.done(date, slot)) }

    fun markOtherTime(date: LocalDate, slot: Slot, start: Int, end: Int) = withUid {
        repo.saveLog(it, SlotLog(date.toString(), slot.id, LogStatus.OTHER_TIME, start, end, "", slot.start, slot.end, slot.label, slot.subjectId))
    }

    fun markUnavailable(date: LocalDate, slots: List<Slot>, reason: String, remember: Boolean) = withUid { uid ->
        slots.forEach { slot ->
            repo.saveLog(uid, SlotLog(date.toString(), slot.id, LogStatus.UNAVAILABLE, 0, 0, reason, slot.start, slot.end, slot.label, slot.subjectId))
        }
        val isPreset = PresetReasons.any { it.text.equals(reason, true) }
        if (remember && !isPreset && reason !in _state.value.profile.customReasons) repo.addReason(uid, reason)
    }

    fun clearLog(date: LocalDate, slot: Slot) = withUid { repo.clearLog(it, SlotLog.key(date, slot.id)) }

    // --- session to-dos ---
    private fun tasksFor(date: LocalDate, slot: Slot) = _state.value.tasks[SlotLog.key(date, slot.id)].orEmpty()

    private fun writeTasks(date: LocalDate, slot: Slot, items: List<TaskItem>) = withUid { uid ->
        // Update locally first so typing feels instant; the snapshot listener will confirm.
        _state.update { it.copy(tasks = it.tasks + (SlotLog.key(date, slot.id) to items)) }
        repo.saveTasks(uid, date.toString(), slot.id, items)
    }

    fun addTask(date: LocalDate, slot: Slot, text: String) {
        if (text.isBlank()) return
        writeTasks(date, slot, tasksFor(date, slot) + TaskItem(UUID.randomUUID().toString(), text.trim()))
    }

    fun toggleTask(date: LocalDate, slot: Slot, id: String) =
        writeTasks(date, slot, tasksFor(date, slot).map { if (it.id == id) it.copy(done = !it.done) else it })

    fun removeTask(date: LocalDate, slot: Slot, id: String) =
        writeTasks(date, slot, tasksFor(date, slot).filterNot { it.id == id })

    // --- profile & settings ---
    fun setName(name: String) = withUid { repo.setName(it, name) }
    fun addReason(r: String) = withUid { if (r.isNotBlank()) repo.addReason(it, r) }
    fun removeReason(r: String) = withUid { repo.removeReason(it, r) }

    fun setReminders(on: Boolean) {
        LocalCache.setRemindersOn(ctx, on)
        Reminders.reschedule(ctx)
    }

    fun setCheckIns(on: Boolean) {
        LocalCache.setCheckInsOn(ctx, on)
        Reminders.reschedule(ctx)
    }

    fun setTheme(t: ThemeName) {
        LocalCache.setTheme(ctx, t)
        _state.update { it.copy(theme = t) }
        viewModelScope.launch { StudiaWidget.refresh(ctx) }
    }

    fun setMode(m: ThemeMode) {
        LocalCache.setMode(ctx, m)
        _state.update { it.copy(mode = m) }
    }
}
