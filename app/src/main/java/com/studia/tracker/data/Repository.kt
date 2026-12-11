package com.studia.tracker.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.util.UUID

/**
 * Firestore layout (all under users/{uid}):
 *   slots/{id}             weekly slots
 *   subjects/{id}          name + colour
 *   logs/{date}_{slotId}   what happened to a slot on a date
 *   tasks/{date}_{slotId}  the to-do list for that session
 *   (user doc fields)      name, customReasons
 * Writes are fire-and-forget: Firestore applies them locally at once and syncs when online.
 */
class Repository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val currentUid: String? get() = auth.currentUser?.uid

    private fun user(uid: String) = db.collection("users").document(uid)

    fun slots(uid: String): Flow<List<Slot>> = callbackFlow {
        val reg = user(uid).collection("slots").addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            trySend(snap.documents.map { d ->
                Slot(
                    id = d.id,
                    day = (d.getLong("day") ?: 1).toInt(),
                    start = (d.getLong("start") ?: 0).toInt(),
                    end = (d.getLong("end") ?: 0).toInt(),
                    label = d.getString("label") ?: "",
                    subjectId = d.getString("subjectId") ?: "",
                )
            })
        }
        awaitClose { reg.remove() }
    }

    fun subjects(uid: String): Flow<List<Subject>> = callbackFlow {
        val reg = user(uid).collection("subjects").addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            trySend(snap.documents.map { d ->
                Subject(d.id, d.getString("name") ?: "", d.getLong("color") ?: SubjectColors[2])
            }.sortedBy { it.name.lowercase() })
        }
        awaitClose { reg.remove() }
    }

    fun logs(uid: String): Flow<Map<String, SlotLog>> = callbackFlow {
        val reg = user(uid).collection("logs").addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            trySend(snap.documents.mapNotNull { d ->
                val status = runCatching { LogStatus.valueOf(d.getString("status") ?: "") }.getOrNull()
                    ?: return@mapNotNull null
                SlotLog(
                    date = d.getString("date") ?: return@mapNotNull null,
                    slotId = d.getString("slotId") ?: return@mapNotNull null,
                    status = status,
                    start = (d.getLong("start") ?: 0).toInt(),
                    end = (d.getLong("end") ?: 0).toInt(),
                    reason = d.getString("reason") ?: "",
                    slotStart = (d.getLong("slotStart") ?: 0).toInt(),
                    slotEnd = (d.getLong("slotEnd") ?: 0).toInt(),
                    label = d.getString("label") ?: "",
                    subjectId = d.getString("subjectId") ?: "",
                )
            }.associateBy { it.id })
        }
        awaitClose { reg.remove() }
    }

    /** Session to-dos from two weeks ago onwards, keyed by {date}_{slotId}. */
    fun tasks(uid: String): Flow<Map<String, List<TaskItem>>> = callbackFlow {
        val from = LocalDate.now().minusDays(14).toString()
        val reg = user(uid).collection("tasks").whereGreaterThanOrEqualTo("date", from).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            trySend(snap.documents.associate { d ->
                @Suppress("UNCHECKED_CAST")
                val raw = (d.get("items") as? List<Map<String, Any?>>).orEmpty()
                d.id to raw.map {
                    TaskItem(it["id"] as? String ?: UUID.randomUUID().toString(), it["text"] as? String ?: "", it["done"] as? Boolean ?: false)
                }
            })
        }
        awaitClose { reg.remove() }
    }

    fun profile(uid: String): Flow<Profile> = callbackFlow {
        val reg = user(uid).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            @Suppress("UNCHECKED_CAST")
            trySend(
                Profile(
                    name = snap.getString("name") ?: "",
                    customReasons = (snap.get("customReasons") as? List<String>).orEmpty(),
                )
            )
        }
        awaitClose { reg.remove() }
    }

    fun saveSlot(uid: String, slot: Slot) {
        val col = user(uid).collection("slots")
        val ref = if (slot.id.isBlank()) col.document() else col.document(slot.id)
        ref.set(
            mapOf(
                "day" to slot.day,
                "start" to slot.start,
                "end" to slot.end,
                "label" to slot.label.trim(),
                "subjectId" to slot.subjectId,
            )
        )
    }

    fun deleteSlot(uid: String, slotId: String) {
        user(uid).collection("slots").document(slotId).delete()
    }

    /** Returns the subject id (new ones get an id right away, so a slot can use it at once). */
    fun saveSubject(uid: String, subject: Subject): String {
        val col = user(uid).collection("subjects")
        val ref = if (subject.id.isBlank()) col.document() else col.document(subject.id)
        ref.set(mapOf("name" to subject.name.trim(), "color" to subject.color))
        return ref.id
    }

    fun deleteSubject(uid: String, id: String) {
        user(uid).collection("subjects").document(id).delete()
    }

    private fun logMap(log: SlotLog) = mapOf(
        "date" to log.date,
        "slotId" to log.slotId,
        "status" to log.status.name,
        "start" to log.start,
        "end" to log.end,
        "minutes" to log.studiedMinutes,
        "reason" to log.reason,
        "slotStart" to log.slotStart,
        "slotEnd" to log.slotEnd,
        "label" to log.label,
        "subjectId" to log.subjectId,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun saveLog(uid: String, log: SlotLog): Task<Void> =
        user(uid).collection("logs").document(log.id).set(logMap(log))

    /** For receivers: write, and wait a little for the server (the local write is kept either way). */
    suspend fun saveLogAndWait(uid: String, log: SlotLog) {
        val t = saveLog(uid, log)
        withTimeoutOrNull(8_000) { runCatching { t.await() } }
    }

    fun clearLog(uid: String, logId: String) {
        user(uid).collection("logs").document(logId).delete()
    }

    fun saveTasks(uid: String, date: String, slotId: String, items: List<TaskItem>) {
        val ref = user(uid).collection("tasks").document(SlotLog.key(date, slotId))
        if (items.isEmpty()) {
            ref.delete()
        } else {
            ref.set(
                mapOf(
                    "date" to date,
                    "slotId" to slotId,
                    "items" to items.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                )
            )
        }
    }

    fun setName(uid: String, name: String) {
        user(uid).set(mapOf("name" to name.trim()), SetOptions.merge())
    }

    fun addReason(uid: String, reason: String) {
        user(uid).set(mapOf("customReasons" to FieldValue.arrayUnion(reason.trim())), SetOptions.merge())
    }

    fun removeReason(uid: String, reason: String) {
        user(uid).set(mapOf("customReasons" to FieldValue.arrayRemove(reason)), SetOptions.merge())
    }
}
