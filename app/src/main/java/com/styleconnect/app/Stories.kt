package com.styleconnect.app

import androidx.compose.runtime.mutableStateMapOf
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Stories: a photo or a short video that everyone in the app can see for 24 hours. */
object Stories {
    const val DAY = 24L * 60 * 60 * 1000

    class Story(val id: String, val uid: String, val url: String, val video: Boolean, val time: Long, val views: Set<String>, val likes: Set<String> = emptySet())

    val items = mutableStateMapOf<String, List<Story>>()
    private var reg: ListenerRegistration? = null
    private val db get() = FirebaseFirestore.getInstance()

    fun active(uid: String): List<Story> {
        val from = System.currentTimeMillis() - DAY
        return items[uid].orEmpty().filter { it.time > from }
    }

    fun start(uid: String) {
        stop()
        val cutoff = Timestamp(java.util.Date(System.currentTimeMillis() - DAY))
        reg = db.collection("stories").whereGreaterThan("created", cutoff).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            val all = snap.documents.mapNotNull { d ->
                val u = d.getString("uid") ?: return@mapNotNull null
                val url = d.getString("url") ?: return@mapNotNull null
                val t = d.getDate("created", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.time ?: System.currentTimeMillis()
                val v = (d.get("views") as? Map<*, *>)?.keys?.filterIsInstance<String>()?.toSet().orEmpty()
                val l = (d.get("likes") as? Map<*, *>)?.keys?.filterIsInstance<String>()?.toSet().orEmpty()
                Story(d.id, u, url, d.getBoolean("video") == true, t, v, l)
            }
            val grouped = all.groupBy { it.uid }.mapValues { e -> e.value.sortedBy { it.time } }
            items.keys.toList().filter { it !in grouped }.forEach { items.remove(it) }
            items.putAll(grouped)
            grouped.keys.forEach { Repo.peek(it) }
        }
        // remove my own stories that have expired
        db.collection("stories").whereEqualTo("uid", uid).get().addOnSuccessListener { s ->
            val from = System.currentTimeMillis() - DAY
            s.documents.forEach { d ->
                val t = d.getDate("created")?.time ?: return@forEach
                if (t < from) d.reference.delete()
            }
        }
    }

    fun stop() { reg?.remove(); reg = null; items.clear() }

    fun post(url: String, video: Boolean) {
        val uid = Repo.me?.uid ?: return
        db.collection("stories").add(mapOf("uid" to uid, "url" to url, "video" to video, "created" to FieldValue.serverTimestamp()))
            .addOnFailureListener { Repo.info = "Не удалось добавить историю: " + (it.localizedMessage ?: "") }
    }

    fun view(s: Story) {
        val uid = Repo.me?.uid ?: return
        if (uid == s.uid || uid in s.views) return
        db.collection("stories").document(s.id).update("views.$uid", true)
    }

    fun like(s: Story, on: Boolean) {
        val uid = Repo.me?.uid ?: return
        db.collection("stories").document(s.id).update("likes.$uid", if (on) true else FieldValue.delete())
    }

    fun delete(s: Story) { db.collection("stories").document(s.id).delete() }
}
