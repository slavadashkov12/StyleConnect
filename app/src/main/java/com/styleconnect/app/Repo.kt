package com.styleconnect.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuthActionCodeException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import javax.crypto.spec.SecretKeySpec

enum class Step { LOADING, SIGNED_OUT, PROFILE, READY }

private const val DOMAIN = "styleconnect-7f91c.firebaseapp.com"

data class Person(val uid: String, val name: String, val handle: String, val key: String, val keyChanged: Boolean)

/** status: pending, sent, delivered or read */
data class Message(val id: String, val text: String, val mine: Boolean, val time: Long, val status: String)

/** All Firebase work. Callbacks arrive on the main thread. */
object Repo {
    private lateinit var app: Context
    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    var step by mutableStateOf(Step.LOADING)
    var info by mutableStateOf("")
    var busy by mutableStateOf(false)
    var me by mutableStateOf<Person?>(null)
    val people = mutableStateMapOf<String, Person>()
    val messages = mutableStateMapOf<String, List<Message>>()
    private var vault: KeyVault? = null
    private var viewing: String? = null
    private var chatList: ListenerRegistration? = null
    private val listeners = HashMap<String, List<ListenerRegistration>>()
    private val raw = HashMap<String, List<DocumentSnapshot>>()

    private val login get() = app.getSharedPreferences("login", Context.MODE_PRIVATE)
    /** The address a sign-in letter was sent to, empty when none is awaited. */
    var waiting by mutableStateOf("")

    fun start(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        auth.setLanguageCode("ru")
        waiting = login.getString("email", "").orEmpty()
        check()
    }

    private fun fail(e: Exception) {
        busy = false
        info = when (e) {
            is FirebaseNetworkException -> "Нет связи с сервером. Проверьте интернет"
            is FirebaseTooManyRequestsException -> "Лимит писем исчерпан. Попробуйте завтра"
            is FirebaseAuthInvalidCredentialsException -> "Неверная почта или ссылка"
            is FirebaseAuthActionCodeException -> "Ссылка устарела или уже использована. Запросите новую"
            else -> "Ошибка: " + e.localizedMessage
        }
    }

    private fun check() {
        val user = auth.currentUser
        if (user == null) { step = Step.SIGNED_OUT; return }
        if (!user.isEmailVerified) { auth.signOut(); step = Step.SIGNED_OUT; return }
        step = Step.LOADING
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                busy = false
                if (!doc.exists()) step = Step.PROFILE else enter(user.uid, doc)
            }
            .addOnFailureListener { fail(it) }
    }

    fun retry() { info = ""; check() }

    fun sendLink(email: String) {
        val address = email.trim()
        busy = true; info = ""
        val settings = ActionCodeSettings.newBuilder()
            .setUrl("https://$DOMAIN/")
            .setHandleCodeInApp(true)
            .setAndroidPackageName(app.packageName, true, null)
            .setLinkDomain(DOMAIN)
            .build()
        auth.sendSignInLinkToEmail(address, settings)
            .addOnSuccessListener {
                busy = false
                login.edit().putString("email", address).apply()
                waiting = address
            }
            .addOnFailureListener { fail(it) }
    }

    fun changeEmail() {
        login.edit().remove("email").apply()
        waiting = ""; info = ""
    }

    /** The link comes from tapping it in the letter or from pasting it by hand. */
    fun openLink(link: String) {
        val url = link.trim()
        if (auth.currentUser != null) return
        if (!auth.isSignInWithEmailLink(url)) { info = "Это не ссылка для входа"; return }
        if (waiting.isEmpty()) { info = "Сначала запросите письмо на этом телефоне"; return }
        busy = true; info = ""
        auth.signInWithEmailLink(waiting, url)
            .addOnSuccessListener { busy = false; changeEmail(); check() }
            .addOnFailureListener { fail(it) }
    }

    fun createProfile(invite: String, name: String, handle: String) {
        val uid = auth.currentUser?.uid ?: return
        val code = invite.trim()
        val login = handle.trim().removePrefix("@").lowercase()
        if (code.isEmpty() || code.contains("/") || name.isBlank()) { info = "Заполните приглашение и имя"; return }
        if (!login.matches(Regex("[a-z0-9_]{3,20}"))) { info = "@имя: 3–20 латинских букв, цифр или _"; return }
        busy = true; info = ""
        val key = KeyVault(app, uid).publicKey
        val batch = db.batch()
        batch.update(db.collection("invites").document(code), "usedBy", uid)
        batch.set(db.collection("users").document(uid),
            mapOf("name" to name.trim().take(60), "handle" to login, "key" to key, "invite" to code))
        batch.set(db.collection("handles").document(login), mapOf("uid" to uid))
        batch.commit()
            .addOnSuccessListener { check() }
            .addOnFailureListener { busy = false; info = "Не получилось: приглашение неверно или использовано, либо @имя занято" }
    }

    private fun enter(uid: String, doc: DocumentSnapshot) {
        val keys = try { KeyVault(app, uid) } catch (e: Exception) { fail(e); return }
        vault = keys
        // After a reinstall the phone has a new key; older messages stay unreadable.
        if (doc.getString("key") != keys.publicKey) doc.reference.update("key", keys.publicKey)
        me = Person(uid, doc.getString("name").orEmpty(), doc.getString("handle").orEmpty(), keys.publicKey, false)
        step = Step.READY
        chatList = db.collection("chats").whereArrayContains("members", uid).addSnapshotListener { snap, error ->
            if (error != null) info = "Нет доступа к чатам: " + error.code
            snap?.documents?.forEach { chat ->
                val members = (chat.get("members") as? List<*>).orEmpty()
                members.filterIsInstance<String>().firstOrNull { it != uid }?.let { watch(it) }
            }
        }
    }

    fun chatId(other: String) = listOf(me!!.uid, other).sorted().joinToString("_")

    /** Follows the profile and the messages of one conversation. */
    fun watch(other: String) {
        if (listeners.containsKey(other)) return
        val chat = chatId(other)
        val profile = db.collection("users").document(other).addSnapshotListener { doc, _ ->
            if (doc == null || !doc.exists()) return@addSnapshotListener
            val key = doc.getString("key").orEmpty()
            val known = app.getSharedPreferences("peers", Context.MODE_PRIVATE)
            val first = known.getString(other, null)
            if (first == null) known.edit().putString(other, key).apply()
            people[other] = Person(other, doc.getString("name").orEmpty(), doc.getString("handle").orEmpty(), key,
                first != null && first != key)
            decrypt(other)
        }
        val list = db.collection("chats").document(chat).collection("messages").orderBy("time").limitToLast(100)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, _ ->
                if (snap == null) return@addSnapshotListener
                raw[other] = snap.documents
                decrypt(other)
                if (!snap.metadata.isFromCache) mark(other)
            }
        listeners[other] = listOf(profile, list)
    }

    private fun key(other: String): SecretKeySpec? {
        val theirs = people[other]?.key ?: return null
        val mine = vault ?: return null
        return try { E2E.chatKey(mine.privateKey, theirs, chatId(other)) } catch (_: Exception) { null }
    }

    private fun decrypt(other: String) {
        val key = key(other) ?: return
        val chat = chatId(other)
        val uid = me?.uid ?: return
        messages[other] = raw[other].orEmpty().map { d ->
            val from = d.getString("from").orEmpty()
            val text = try {
                E2E.open(key, d.getString("iv")!!, d.getString("data")!!, "$chat|$from|${d.id}")
            } catch (_: Exception) { "🔒 Не удалось расшифровать (ключ изменился)" }
            val time = d.getTimestamp("time", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L
            val status = if (d.metadata.hasPendingWrites() && from == uid) "pending" else d.getString("status") ?: "sent"
            Message(d.id, text, from == uid, time, status)
        }
    }

    /** Tells the author that a message arrived or was read. */
    private fun mark(other: String) {
        val uid = me?.uid ?: return
        val next = if (viewing == other) "read" else "delivered"
        raw[other].orEmpty().forEach { d ->
            val status = d.getString("status")
            if (d.getString("from") != uid && status != "read" && status != next) d.reference.update("status", next)
        }
    }

    fun view(other: String?) {
        viewing = other
        if (other != null) mark(other)
    }

    /** Works offline too: Firestore keeps the message and sends it later. */
    fun send(other: String, text: String): Boolean {
        val uid = me?.uid ?: return false
        val key = key(other) ?: return false
        val chat = chatId(other)
        val chatRef = db.collection("chats").document(chat)
        val message = chatRef.collection("messages").document()
        val (iv, data) = E2E.seal(key, text, "$chat|$uid|${message.id}")
        val batch = db.batch()
        batch.set(chatRef, mapOf("members" to chat.split("_"), "updated" to FieldValue.serverTimestamp()), SetOptions.merge())
        batch.set(message, mapOf("from" to uid, "iv" to iv, "data" to data,
            "time" to FieldValue.serverTimestamp(), "status" to "sent"))
        batch.commit().addOnFailureListener { fail(it) }
        return true
    }

    fun find(handle: String, found: (String) -> Unit) {
        val login = handle.trim().removePrefix("@").lowercase()
        if (!login.matches(Regex("[a-z0-9_]{3,20}"))) { info = "Такого @имени нет"; return }
        info = "Ищу…"
        db.collection("handles").document(login).get()
            .addOnSuccessListener { doc ->
                val uid = doc.getString("uid")
                if (uid == null) info = "Пользователь не найден"
                else if (uid == me?.uid) info = "Это вы"
                else { info = ""; watch(uid); found(uid) }
            }
            .addOnFailureListener { fail(it) }
    }

    /** The user has compared the safety code and accepts the new key. */
    fun trust(other: String) {
        val p = people[other] ?: return
        app.getSharedPreferences("peers", Context.MODE_PRIVATE).edit().putString(other, p.key).apply()
        people[other] = p.copy(keyChanged = false)
    }

    fun signOut() {
        chatList?.remove(); chatList = null
        listeners.values.flatten().forEach { it.remove() }
        listeners.clear(); raw.clear(); people.clear(); messages.clear()
        me = null; vault = null; viewing = null; info = ""
        auth.signOut()
        step = Step.SIGNED_OUT
    }
}
