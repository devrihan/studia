package com.studia.tracker.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firestore layout (all under users/{uid}):
 *   slots/{id}            weekly slots
 *   logs/{date}_{slotId}  what happened to a slot on a date
 *   (user doc fields)     name, customReasons
 * Writes are fire-and-forget: Firestore applies them locally at once and syncs when online.
 */
class Repository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    suspend fun signIn(): String =
        auth.currentUser?.uid ?: auth.signInAnonymously().await().user!!.uid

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
                )
            })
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
                )
            }.associateBy { it.id })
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
            )
        )
    }

    fun deleteSlot(uid: String, slotId: String) {
        user(uid).collection("slots").document(slotId).delete()
    }

    fun saveLog(uid: String, log: SlotLog) {
        user(uid).collection("logs").document(log.id).set(
            mapOf(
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
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
    }

    fun clearLog(uid: String, logId: String) {
        user(uid).collection("logs").document(logId).delete()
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
