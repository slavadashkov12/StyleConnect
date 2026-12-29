package com.styleconnect.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import java.security.MessageDigest
import javax.crypto.spec.SecretKeySpec

enum class Step { LOADING, SIGNED_OUT, PROFILE, READY }

data class Person(val uid: String, val name: String, val handle: String, val key: String, val keyChanged: Boolean, val bio: String = "",
    val seen: Long = 0L, val blocked: List<String> = emptyList(),
    val avatar: String = "", val group: Boolean = false,
    val members: List<String> = emptyList(), val admins: List<String> = emptyList(), val hid: Boolean = false, val bday: String = "", val channel: Boolean = false, val hidFwd: Boolean = false,
    val owner: String = "", val rights: Map<String, List<String>> = emptyMap(), val perm: Map<String, Boolean> = emptyMap(), val desc: String = "", val real: String = "")

/** status: pending, sent, delivered or read */
data class Message(val id: String, val text: String, val mine: Boolean, val time: Long, val status: String,
    val edited: Boolean = false, val reactions: String = "",
    val url: String = "", val image: Boolean = false, val fname: String = "",
    val from: String = "", val voice: Boolean = false, val dur: Int = 0,
    val replyName: String = "", val replyText: String = "", val fwd: String = "",
    val reactMap: Map<String, Int> = emptyMap(), val myReact: String = "", val circle: Boolean = false,
    val opts: List<String> = emptyList(), val votes: Map<String, Int> = emptyMap(),
    val fwdUid: String = "", val replyId: String = "")

/** All Firebase work. Callbacks arrive on the main thread. */
object Repo {
    private lateinit var app: Context
    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    val typing = mutableStateMapOf<String, Long>()
    private val typingSeen = HashMap<String, Long>()
    private var lastTyping = 0L
    var pins by mutableStateOf(setOf<String>())
    var step by mutableStateOf(Step.LOADING)
    var info by mutableStateOf("")
    var pushStatus by mutableStateOf("проверяю…")
    var busy by mutableStateOf(false)
    /** Chats (uid or group id) with notifications switched off, and when each history was cleared. Stored in the user document. */
    var muted by mutableStateOf(setOf<String>())
    var hideSeen by mutableStateOf(false)
    var hideAvatar by mutableStateOf(false)
    var hideBirthday by mutableStateOf(false)
    var noRead by mutableStateOf(false)
    var noTyping by mutableStateOf(false)
    var hideFwd by mutableStateOf(false)
    /** When each group was last read (time of its last message), stored in the user document. */
    val gread = mutableStateMapOf<String, Long>()
    private var greadLoaded = false
    /** Pinned message of a chat or group: id to preview text. */
    val pinned = mutableStateMapOf<String, Pair<String, String>>()
    val invites = mutableStateMapOf<String, String>()
    val cleared = mutableStateMapOf<String, Long>()
    private var ownList: ListenerRegistration? = null
    var me by mutableStateOf<Person?>(null)
    val people = mutableStateMapOf<String, Person>()
    val messages = mutableStateMapOf<String, List<Message>>()
    private var vault: KeyVault? = null
    private var viewing: String? = null
    private var chatList: ListenerRegistration? = null
    private val listeners = HashMap<String, List<ListenerRegistration>>()
    val names = mutableStateMapOf<String, Person>()
    private val groupIds = HashSet<String>()
    private val groupListeners = HashMap<String, ListenerRegistration>()
    private val peekListeners = HashMap<String, ListenerRegistration>()
    private var groupList: ListenerRegistration? = null
    private val raw = HashMap<String, List<DocumentSnapshot>>()

    fun start(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        auth.setLanguageCode("ru")
        pins = app.getSharedPreferences("pins", Context.MODE_PRIVATE).getStringSet("ids", emptySet()).orEmpty().toSet()
        check()
    }

    private fun fail(e: Exception) {
        busy = false
        info = when (e) {
            is FirebaseNetworkException -> "Нет связи с сервером. Проверьте интернет"
            is FirebaseTooManyRequestsException -> "Слишком много попыток. Попробуйте позже"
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

    fun signInWithGoogle(idToken: String) {
        busy = true; info = ""
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .addOnSuccessListener { busy = false; check() }
            .addOnFailureListener { fail(it) }
    }

    fun createProfile(name: String, handle: String) {
        val uid = auth.currentUser?.uid ?: return
        val nick = handle.trim().removePrefix("@").lowercase()
        if (name.isBlank()) { info = "Введите имя"; return }
        if (!nick.matches(Regex("[a-z0-9_]{3,20}"))) { info = "@имя: 3–20 латинских букв, цифр или _"; return }
        busy = true; info = ""
        val key = KeyVault(app, uid).publicKey
        val batch = db.batch()
        batch.set(db.collection("users").document(uid),
            mapOf("name" to name.trim().take(60), "handle" to nick, "key" to key, "bio" to ""))
        batch.set(db.collection("handles").document(nick), mapOf("uid" to uid))
        batch.commit()
            .addOnSuccessListener { check() }
            .addOnFailureListener { busy = false; info = "Это @имя занято или нет доступа" }
    }

    fun updateProfile(name: String, handle: String, bio: String, birthday: String = "") {
        val old = me ?: return
        val nick = handle.trim().removePrefix("@").lowercase()
        if (name.isBlank()) { info = "Введите имя"; return }
        if (!nick.matches(Regex("[a-z0-9_]{3,20}"))) { info = "@имя: 3–20 латинских букв, цифр или _"; return }
        val bd = birthday.trim()
        if (bd.isNotEmpty() && !bd.matches(Regex("(0[1-9]|[12][0-9]|3[01])\\.(0[1-9]|1[0-2])\\.(19|20)[0-9]{2}"))) { info = "Дата рождения: ДД.ММ.ГГГГ"; return }
        busy = true; info = ""
        val newName = name.trim().take(60)
        val newBio = bio.trim().take(140)
        val batch = db.batch()
        batch.update(db.collection("users").document(old.uid),
            mapOf<String, Any>("name" to newName, "handle" to nick, "bio" to newBio, "birthday" to bd))
        if (nick != old.handle) {
            batch.delete(db.collection("handles").document(old.handle))
            batch.set(db.collection("handles").document(nick), mapOf("uid" to old.uid))
        }
        batch.commit()
            .addOnSuccessListener { busy = false; me = old.copy(name = newName, handle = nick, bio = newBio, bday = bd); info = "Сохранено" }
            .addOnFailureListener { busy = false; info = "Не сохранено: @имя занято или нет доступа" }
    }

    private fun enter(uid: String, doc: DocumentSnapshot) {
        val keys = try { KeyVault(app, uid) } catch (e: Exception) { fail(e); return }
        vault = keys
        // After a reinstall the phone has a new key; older messages stay unreadable.
        if (doc.getString("key") != keys.publicKey) doc.reference.update("key", keys.publicKey)
        me = Person(uid, doc.getString("name").orEmpty(), doc.getString("handle").orEmpty(), keys.publicKey, false, doc.getString("bio").orEmpty(),
            0L, (doc.get("blocked") as? List<*>).orEmpty().filterIsInstance<String>(),
            doc.getString("avatar").orEmpty(), bday = doc.getString("birthday").orEmpty())
        step = Step.READY
        listenContacts(uid)
        Stories.start(uid)
        listenBanned()
        watch(uid)
        registerPush()
        ownList = db.collection("users").document(uid).addSnapshotListener { d, _ ->
            if (d == null || !d.exists()) return@addSnapshotListener
            muted = (d.get("muted") as? List<*>).orEmpty().filterIsInstance<String>().toSet()
            hideSeen = d.getBoolean("hideSeen") == true
            hideAvatar = d.getBoolean("hideAvatar") == true
            hideBirthday = d.getBoolean("hideBirthday") == true
            noRead = d.getBoolean("noRead") == true
            noTyping = d.getBoolean("noTyping") == true
            hideFwd = d.getBoolean("hideFwd") == true
            (d.get("gread") as? Map<*, *>)?.forEach { (k, v) -> if (k is String && v is Number) gread[k] = v.toLong() }
            greadLoaded = true
            val map = d.get("cleared") as? Map<*, *>
            cleared.clear()
            map?.forEach { (k, v) -> if (k is String && v is Number) cleared[k] = v.toLong() }
            messages.keys.toList().forEach { decrypt(it) }
        }
        auth.currentUser?.email?.let { db.collection("emails").document(emailHash(it)).set(mapOf("uid" to uid)) }
        groupList = db.collection("groups").whereArrayContains("members", uid).addSnapshotListener { snap, error ->
            if (snap == null) { if (error != null) info = "Нет доступа к группам: " + error.code; return@addSnapshotListener }
            val ids = snap.documents.map { it.id }.toSet()
            (groupIds - ids).forEach { gid ->
                groupListeners.remove(gid)?.remove(); groupIds.remove(gid)
                people.remove(gid); messages.remove(gid); raw.remove(gid); pinned.remove(gid); invites.remove(gid)
            }
            snap.documents.forEach { g ->
                val gid = g.id
                val members = (g.get("members") as? List<*>).orEmpty().filterIsInstance<String>()
                val admins = (g.get("admins") as? List<*>).orEmpty().filterIsInstance<String>()
                groupIds.add(gid)
                (g.get("pin") as? Map<*, *>)?.let { pinned[gid] = Pair(it["id"] as? String ?: "", it["text"] as? String ?: "") } ?: pinned.remove(gid)
                g.getString("inv")?.let { invites[gid] = it }
                val rights = (g.get("rights") as? Map<*, *>)?.entries?.mapNotNull { e ->
                    (e.key as? String)?.let { it to (e.value as? List<*>).orEmpty().filterIsInstance<String>() } }?.toMap().orEmpty()
                val perm = (g.get("perm") as? Map<*, *>)?.entries?.mapNotNull { e ->
                    (e.key as? String)?.let { k -> (e.value as? Boolean)?.let { k to it } } }?.toMap().orEmpty()
                people[gid] = Person(gid, g.getString("name").orEmpty(), "", "", false, "", 0L, emptyList(), g.getString("avatar").orEmpty(), true, members, admins,
                    channel = g.getBoolean("ch") == true, owner = g.getString("owner").orEmpty(), rights = rights, perm = perm,
                    desc = g.getString("desc").orEmpty())
                members.forEach { peek(it) }
                if (!groupListeners.containsKey(gid)) groupListeners[gid] = groupMsgListener(gid)
            }
        }
        chatList = db.collection("chats").whereArrayContains("members", uid).addSnapshotListener { snap, error ->
            if (error != null) info = "Нет доступа к чатам: " + error.code
            snap?.documents?.forEach { chat ->
                val members = (chat.get("members") as? List<*>).orEmpty().filterIsInstance<String>()
                val other = members.firstOrNull { it != uid } ?: return@forEach
                watch(other)
                (chat.get("pin") as? Map<*, *>)?.let { pinned[other] = Pair(it["id"] as? String ?: "", it["text"] as? String ?: "") } ?: pinned.remove(other)
                val t = (chat.get("typing") as? Map<*, *>)?.get(other) as? Long
                if (t != null) {
                    val before = typingSeen.put(other, t)
                    if (before != null && before != t) typing[other] = System.currentTimeMillis()
                }
            }
        }
    }

    private val emailCache = HashMap<String, String>()

    fun emailHash(email: String): String = MessageDigest.getInstance("SHA-256")
        .digest(email.trim().lowercase().toByteArray()).joinToString("") { "%02x".format(it) }

    /** Finds a registered user by e-mail without exposing any list of users. */
    fun lookupEmail(email: String, found: (String?) -> Unit) {
        val hash = emailHash(email)
        emailCache[hash]?.let { found(it.ifEmpty { null }); return }
        db.collection("emails").document(hash).get().addOnSuccessListener { d ->
            val uid = d.getString("uid")?.takeIf { it != me?.uid }
            emailCache[hash] = uid.orEmpty()
            found(uid)
        }
    }

    fun isGroup(id: String) = id in groupIds

    fun person(uid: String): Person? = people[uid] ?: names[uid]

    private fun msgs(other: String) =
        if (isGroup(other)) db.collection("groups").document(other).collection("messages")
        else db.collection("chats").document(chatId(other)).collection("messages")

    /** Follows only the profile of a group member, without opening a chat with them. */
    fun peek(uid: String) {
        if (uid == me?.uid || peekListeners.containsKey(uid)) return
        peekListeners[uid] = db.collection("users").document(uid).addSnapshotListener { doc, _ ->
            if (doc == null || !doc.exists()) return@addSnapshotListener
            names[uid] = Person(uid, shown(uid, doc.getString("name").orEmpty()), doc.getString("handle").orEmpty(),
                doc.getString("key").orEmpty(), false, doc.getString("bio").orEmpty(),
                doc.getTimestamp("seen")?.toDate()?.time ?: 0L, emptyList(), if (doc.getBoolean("hideAvatar") == true) "" else doc.getString("avatar").orEmpty(), hid = doc.getBoolean("hideSeen") == true,
                bday = if (doc.getBoolean("hideBirthday") == true) "" else doc.getString("birthday").orEmpty(),
                hidFwd = doc.getBoolean("hideFwd") == true, real = doc.getString("name").orEmpty()).let { clean(uid, it) }
        }
    }

    fun createGroup(name: String, others: List<String>, channel: Boolean = false, done: (String) -> Unit) {
        val uid = me?.uid ?: return
        if (name.isBlank()) { info = "Введите название группы"; return }
        val ref = db.collection("groups").document()
        ref.set(mapOf("name" to name.trim().take(60), "owner" to uid, "admins" to listOf(uid),
            "members" to (listOf(uid) + others).distinct(), "created" to FieldValue.serverTimestamp(), "ch" to channel))
            .addOnSuccessListener { done(ref.id) }
            .addOnFailureListener { fail(it) }
    }

    fun addMember(gid: String, handle: String) {
        val login = handle.trim().removePrefix("@").lowercase()
        if (!login.matches(Regex("[a-z0-9_]{3,20}"))) { info = "Такого @имени нет"; return }
        db.collection("handles").document(login).get().addOnSuccessListener { d ->
            val uid = d.getString("uid")
            if (uid == null) info = "Пользователь не найден"
            else db.collection("groups").document(gid).update("members", FieldValue.arrayUnion(uid))
                .addOnSuccessListener { info = "" }.addOnFailureListener { fail(it) }
        }.addOnFailureListener { fail(it) }
    }

    fun removeMember(gid: String, uid: String) {
        db.collection("groups").document(gid)
            .update("members", FieldValue.arrayRemove(uid), "admins", FieldValue.arrayRemove(uid))
            .addOnFailureListener { fail(it) }
    }

    /** Owner only: removes the messages (best effort, the latest 500) and then the group itself. */
    fun deleteGroup(gid: String) {
        if (!isOwner(gid)) { info = "Удалить может только владелец"; return }
        val g = db.collection("groups").document(gid)
        g.collection("messages").limit(500).get().addOnCompleteListener { t ->
            val batch = db.batch()
            t.result?.documents?.forEach { batch.delete(it.reference) }
            batch.commit().addOnCompleteListener { bt ->
                val be = bt.exception
                g.delete().addOnFailureListener { e ->
                    val code = (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                    info = "Не удалось удалить группу (" + code + ")" + (if (be != null) "; сообщения: " + be.localizedMessage else "")
                }
            }
        }
    }

    fun leaveGroup(gid: String): Boolean {
        val uid = me?.uid ?: return false
        if (people[gid]?.owner == uid) { info = "Сначала передайте владение другому участнику"; return false }
        removeMember(gid, uid)
        return true
    }

    // ---- roles, rights and permissions in groups and channels ----
    val ALL_RIGHTS = listOf("info", "delete", "ban", "pin", "invite", "admins")
    private val DEFAULT_RIGHTS = listOf("info", "delete", "ban", "pin", "invite")

    fun rightsOf(gid: String, uid: String): List<String> {
        val g = people[gid] ?: return emptyList()
        if (uid == g.owner) return ALL_RIGHTS
        if (uid !in g.admins) return emptyList()
        return g.rights[uid] ?: DEFAULT_RIGHTS
    }
    fun hasRight(gid: String, r: String): Boolean = me?.uid?.let { r in rightsOf(gid, it) } == true
    fun isOwner(gid: String): Boolean = people[gid]?.owner == me?.uid
    fun isAdmin(gid: String): Boolean = me?.uid?.let { it in (people[gid]?.admins ?: emptyList()) } == true

    /** What an ordinary member may do. Admins may always send; pin and invite need the permission or the right. */
    fun can(gid: String, key: String): Boolean {
        val g = people[gid] ?: return true
        if (isAdmin(gid)) return true
        return when (key) {
            "send", "media", "poll" -> !g.channel && (g.perm[key] ?: true)
            else -> g.perm[key] ?: false
        }
    }
    fun canPin(gid: String) = hasRight(gid, "pin") || people[gid]?.perm?.get("pin") == true
    fun canInvite(gid: String) = hasRight(gid, "invite") || people[gid]?.perm?.get("invite") == true

    fun setAdmin(gid: String, uid: String, rights: List<String>?) {
        val g = db.collection("groups").document(gid)
        if (rights == null) g.update("admins", FieldValue.arrayRemove(uid), "rights.$uid", FieldValue.delete())
        else g.update("admins", FieldValue.arrayUnion(uid), "rights.$uid", rights)
            .addOnFailureListener { fail(it) }
    }

    fun transferOwner(gid: String, uid: String) {
        val mine = me?.uid ?: return
        db.collection("groups").document(gid).update("owner", uid, "admins", FieldValue.arrayUnion(uid),
            "rights.$uid", FieldValue.delete(), "rights.$mine", ALL_RIGHTS)
            .addOnFailureListener { fail(it) }
    }

    fun setPerm(gid: String, key: String, on: Boolean) {
        db.collection("groups").document(gid).update("perm.$key", on).addOnFailureListener { fail(it) }
    }

    fun editGroup(gid: String, name: String, desc: String) {
        if (name.isBlank()) return
        db.collection("groups").document(gid).update("name", name.trim().take(60), "desc", desc.trim().take(300))
            .addOnFailureListener { fail(it) }
    }

    fun chatId(other: String) = listOf(me!!.uid, other).sorted().joinToString("_")

    /** Follows the profile and the messages of one conversation. */
    fun watch(other: String) {
        if (listeners.containsKey(other) || isGroup(other)) return
        val chat = chatId(other)
        val profile = db.collection("users").document(other).addSnapshotListener { doc, _ ->
            if (doc == null || !doc.exists()) return@addSnapshotListener
            val key = doc.getString("key").orEmpty()
            val known = app.getSharedPreferences("peers", Context.MODE_PRIVATE)
            val first = known.getString(other, null)
            if (first == null) known.edit().putString(other, key).apply()
            val self = other == me?.uid
            people[other] = Person(other, if (self) "Избранное" else shown(other, doc.getString("name").orEmpty()),
                doc.getString("handle").orEmpty(), key, !self && first != null && first != key,
                doc.getString("bio").orEmpty(), doc.getTimestamp("seen")?.toDate()?.time ?: 0L,
                (doc.get("blocked") as? List<*>).orEmpty().filterIsInstance<String>(),
                if (doc.getBoolean("hideAvatar") == true) "" else doc.getString("avatar").orEmpty(), hid = doc.getBoolean("hideSeen") == true,
                bday = if (doc.getBoolean("hideBirthday") == true) "" else doc.getString("birthday").orEmpty(),
                hidFwd = doc.getBoolean("hideFwd") == true, real = doc.getString("name").orEmpty()).let { clean(other, it) }
            decrypt(other)
        }
        listeners[other] = listOf(profile, chatMsgListener(other))
    }

    private val limits = HashMap<String, Int>()
    private fun limitOf(id: String) = limits[id] ?: 100

    private fun groupMsgListener(gid: String) = msgs(gid).orderBy("time").limitToLast(limitOf(gid))
        .addSnapshotListener(MetadataChanges.INCLUDE) { s, _ ->
            if (s != null) { raw[gid] = s.documents; decrypt(gid) }
        }

    private fun chatMsgListener(other: String) = db.collection("chats").document(chatId(other)).collection("messages")
        .orderBy("time").limitToLast(limitOf(other))
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, _ ->
            if (snap == null) return@addSnapshotListener
            raw[other] = snap.documents
            decrypt(other)
            if (!snap.metadata.isFromCache) mark(other)
        }

    /** True when the loaded window is full, so older messages probably exist. */
    fun canMore(id: String) = (raw[id]?.size ?: 0) >= limitOf(id)

    fun loadMore(id: String) {
        limits[id] = limitOf(id) + 100
        if (isGroup(id)) { groupListeners.remove(id)?.remove(); groupListeners[id] = groupMsgListener(id) }
        else { val ls = listeners[id] ?: return; ls.getOrNull(1)?.remove(); listeners[id] = listOf(ls[0], chatMsgListener(id)) }
    }

    private fun key(other: String): SecretKeySpec? {
        val theirs = people[other]?.key ?: return null
        val mine = vault ?: return null
        return try { E2E.chatKey(mine.privateKey, theirs, chatId(other)) } catch (_: Exception) { null }
    }

    private fun decrypt(other: String) {
        decryptRaw(other)
        if (isGroup(other)) groupSeen(other)
    }

    private fun groupSeen(gid: String) {
        if (!greadLoaded) return
        val last = messages[gid].orEmpty().lastOrNull()?.time ?: return
        val cur = gread[gid]
        if (cur == null || (viewing == gid && last > cur)) setGread(gid, last)
    }

    private fun setGread(gid: String, t: Long) {
        val uid = me?.uid ?: return
        gread[gid] = t
        db.collection("users").document(uid).update("gread.$gid", t)
    }

    fun groupUnread(gid: String): Int {
        val g = gread[gid] ?: return 0
        return messages[gid].orEmpty().count { !it.mine && it.time > g }
    }

    fun mentions(text: String): Boolean {
        val h = me?.handle.orEmpty()
        if (h.isEmpty()) return false
        return Regex("(^|[^A-Za-z0-9_])@" + Regex.escape(h) + "(?![A-Za-z0-9_])", RegexOption.IGNORE_CASE).containsMatchIn(text)
    }

    fun groupMentions(gid: String): Int {
        val g = gread[gid] ?: return 0
        return messages[gid].orEmpty().count { !it.mine && it.time > g && mentions(it.text) }
    }

    fun pinMessage(other: String, m: Message?) {
        val value: Any = if (m == null) FieldValue.delete() else mapOf("id" to m.id, "text" to previewText(m).take(100))
        if (isGroup(other)) db.collection("groups").document(other).update("pin", value)
            .addOnFailureListener { info = "У вас нет права закреплять сообщения" }
        else {
            val chat = chatId(other)
            db.collection("chats").document(chat).set(mapOf("members" to chat.split("_"), "pin" to value), SetOptions.merge())
                .addOnFailureListener { fail(it) }
        }
    }

    fun makeInvite(gid: String, done: (String) -> Unit) {
        val existing = invites[gid]
        if (existing != null) { done("sc-join:$gid:$existing"); return }
        val code = java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        db.collection("groups").document(gid).update("inv", code)
            .addOnSuccessListener { done("sc-join:$gid:$code") }
            .addOnFailureListener { info = "Ссылку создают админы группы" }
    }

    fun resetInvite(gid: String, done: (String) -> Unit) { invites.remove(gid); db.collection("groups").document(gid).update("inv", FieldValue.delete()).addOnCompleteListener { makeInvite(gid, done) } }

    fun joinByCode(text: String, done: (String) -> Unit) {
        val uid = me?.uid ?: return
        val m = Regex("sc-join:([A-Za-z0-9]{10,40}):([A-Za-z0-9]{8,40})").find(text)
        if (m == null) { info = "Это не ссылка-приглашение"; return }
        val gid = m.groupValues[1]
        db.collection("groups").document(gid).update(mapOf("members" to FieldValue.arrayUnion(uid), "jc" to m.groupValues[2]))
            .addOnSuccessListener { info = ""; done(gid) }
            .addOnFailureListener { info = "Ссылка недействительна или устарела" }
    }

    // ---- own contact list: people saved with a name of your choice (visible only to you) ----
    var contacts by mutableStateOf<Map<String, String>>(emptyMap())
    private var contactsReg: ListenerRegistration? = null

    private fun contactsDoc(uid: String) = db.collection("users").document(uid).collection("private").document("contacts")
    @Volatile var banned: Set<String> = emptySet()
    private const val DELETED = "Удалённый аккаунт"
    private fun shown(uid: String, real: String) = if (uid in banned) DELETED else contacts[uid]?.takeIf { it.isNotBlank() } ?: real
    private fun clean(uid: String, p: Person) =
        if (uid in banned) p.copy(name = DELETED, real = DELETED, handle = "", bio = "", avatar = "", bday = "", seen = 0L, hid = true) else p

    private var bannedReg: ListenerRegistration? = null
    private fun listenBanned() {
        bannedReg?.remove()
        bannedReg = db.collection("banned").addSnapshotListener { s, _ ->
            if (s == null) return@addSnapshotListener
            val old = banned
            banned = s.documents.map { it.id }.toSet()
            val self = me?.uid
            people.entries.toList().forEach { (k, p) -> if (!p.group && k != self && k in banned) people[k] = clean(k, p) }
            names.entries.toList().forEach { (k, p) -> if (k != self && k in banned) names[k] = clean(k, p) }
            // unbanned: re-read the profile
            (old - banned).forEach { u -> peekListeners.remove(u)?.remove(); names.remove(u); peek(u) }
        }
    }

    private fun listenContacts(uid: String) {
        contactsReg?.remove()
        contactsReg = contactsDoc(uid).addSnapshotListener { d, _ ->
            contacts = (d?.get("n") as? Map<*, *>)?.entries?.mapNotNull { e ->
                (e.key as? String)?.let { it to (e.value as? String).orEmpty() } }?.toMap().orEmpty()
            val self = me?.uid
            people.entries.toList().forEach { (k, p) -> if (!p.group && k != self) people[k] = p.copy(name = shown(k, p.real.ifEmpty { p.name })) }
            names.entries.toList().forEach { (k, p) -> if (k != self) names[k] = p.copy(name = shown(k, p.real.ifEmpty { p.name })) }
            contacts.keys.forEach { peek(it) }
        }
    }

    /** alias == null removes the contact; an empty alias saves it under the real name. */
    fun setContact(uid: String, alias: String?) {
        val me = me?.uid ?: return
        val v: Any = if (alias == null) FieldValue.delete() else alias.trim().take(60)
        contactsDoc(me).set(mapOf("n" to mapOf(uid to v)), SetOptions.merge()).addOnFailureListener { fail(it) }
    }

    fun setGroupAvatar(gid: String, url: String) {
        db.collection("groups").document(gid).update("avatar", url).addOnFailureListener { fail(it) }
    }

    fun setFlag(field: String, on: Boolean) {
        val uid = me?.uid ?: return
        when (field) { "hideAvatar" -> hideAvatar = on; "hideBirthday" -> hideBirthday = on; "noRead" -> noRead = on; "noTyping" -> noTyping = on; "hideFwd" -> hideFwd = on }
        db.collection("users").document(uid).update(field, on).addOnFailureListener { fail(it) }
    }

    fun changeHideSeen(on: Boolean) {
        val uid = me?.uid ?: return
        hideSeen = on
        val u = db.collection("users").document(uid)
        if (on) u.update("hideSeen", true, "seen", FieldValue.delete())
        else u.update("hideSeen", false).addOnSuccessListener { ping() }
    }

    private fun decryptRaw(other: String) {
        // The key is only needed for messages sent before cloud chats.
        val group = isGroup(other)
        val key = if (group) null else key(other)
        val chat = if (group) other else chatId(other)
        val uid = me?.uid ?: return
        val clearedAt = cleared[other] ?: 0L
        messages[other] = raw[other].orEmpty().mapNotNull { d ->
            val from = d.getString("from").orEmpty()
            if ((d.get("hidden") as? List<*>)?.contains(uid) == true) return@mapNotNull null
            val text = d.getString("text") ?: try {
                E2E.open(key!!, d.getString("iv")!!, d.getString("data")!!, "$chat|$from|${d.id}")
            } catch (_: Exception) { return@mapNotNull null }
            val time = d.getTimestamp("time", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L
            val status = if (d.metadata.hasPendingWrites() && from == uid) "pending" else d.getString("status") ?: "sent"
            val rmap = d.get("reactions") as? Map<*, *>
            val reactions = rmap?.values?.joinToString(" ").orEmpty()
            val counts = rmap?.values?.filterIsInstance<String>()?.groupingBy { it }?.eachCount().orEmpty()
            val myReact = rmap?.get(uid) as? String ?: ""
            if (clearedAt > 0L && time in 1L..clearedAt) return@mapNotNull null
            val reply = d.get("reply") as? Map<*, *>
            Message(d.id, text, from == uid, time, status, d.getBoolean("edited") == true, reactions,
                d.getString("url").orEmpty(), d.getString("kind") == "image", d.getString("fname").orEmpty(),
                from, d.getString("kind") == "voice", (d.getLong("dur") ?: 0L).toInt(),
                reply?.get("name") as? String ?: "", reply?.get("text") as? String ?: "", d.getString("fwd").orEmpty(),
                counts, myReact, d.getString("kind") == "circle",
                (d.get("opts") as? List<*>)?.filterIsInstance<String>().orEmpty(),
                (d.get("votes") as? Map<*, *>)?.entries?.mapNotNull { e -> (e.key as? String)?.let { it to ((e.value as? Number)?.toInt() ?: -1) } }?.toMap().orEmpty(),
                d.getString("fwdUid").orEmpty(), reply?.get("id") as? String ?: "")
        }
    }

    /** Tells the author that a message arrived or was read. */
    private fun mark(other: String) {
        if (isGroup(other)) return
        val uid = me?.uid ?: return
        val next = if (viewing == other && !noRead) "read" else "delivered"
        raw[other].orEmpty().forEach { d ->
            val status = d.getString("status")
            if (d.getString("from") != uid && status != "read" && status != next) d.reference.update("status", next)
        }
    }

    fun view(other: String?) {
        viewing = other
        if (other != null) { mark(other); if (isGroup(other)) groupSeen(other) }
    }

    private fun post(other: String, fields: Map<String, Any>) {
        val uid = me?.uid ?: return
        val data = fields + mapOf("from" to uid, "time" to FieldValue.serverTimestamp(), "status" to "sent")
        if (isGroup(other)) {
            msgs(other).document().set(data).addOnSuccessListener { Notify.send(other, true, fields) }.addOnFailureListener { fail(it) }
            return
        }
        val chat = chatId(other)
        val chatRef = db.collection("chats").document(chat)
        val batch = db.batch()
        batch.set(chatRef, mapOf("members" to chat.split("_"), "updated" to FieldValue.serverTimestamp()), SetOptions.merge())
        batch.set(chatRef.collection("messages").document(), data)
        batch.commit().addOnSuccessListener { Notify.send(chat, false, fields) }.addOnFailureListener { fail(it) }
    }

    /** Works offline too: Firestore keeps the message and sends it later. */
    fun send(other: String, text: String, reply: Message? = null): Boolean {
        if (me == null) return false
        val fields = HashMap<String, Any>()
        fields["text"] = text
        if (reply != null) fields["reply"] = mapOf("name" to authorOf(reply, other), "text" to previewText(reply), "id" to reply.id)
        post(other, fields)
        return true
    }

    fun previewText(m: Message): String = when {
        m.circle -> "⭕ Видеокружок"
        m.opts.isNotEmpty() -> "📊 " + m.text
        m.voice -> "🎤 Голосовое сообщение"
        m.image -> "🖼 Фото"
        m.url.isNotEmpty() -> "📎 " + m.fname
        else -> m.text.replace('\n', ' ').take(100)
    }

    fun authorOf(m: Message, chat: String): String =
        if (m.mine) me?.name.orEmpty() else (person(m.from)?.name ?: person(chat)?.name).orEmpty()

    /** Sends a copy of a message to another chat. */
    fun forward(to: String, m: Message, chat: String) {
        val fields = HashMap<String, Any>()
        fields["text"] = m.text
        fields["fwd"] = authorOf(m, chat)
        (if (m.mine) me?.uid else m.from.ifEmpty { chat })?.let { if (!isGroup(it)) fields["fwdUid"] = it }
        if (m.opts.isNotEmpty()) { fields["kind"] = "poll"; fields["opts"] = m.opts; if (m.votes.isNotEmpty()) fields["votes"] = m.votes }
        if (m.url.isNotEmpty()) {
            fields["url"] = m.url
            fields["fname"] = if (m.voice) "voice" else m.fname
            fields["kind"] = if (m.voice) "voice" else if (m.image) "image" else "file"
            if (m.voice) fields["dur"] = m.dur
            if (m.circle) { fields["kind"] = "circle"; fields["fname"] = "circle"; fields["dur"] = m.dur }
        }
        post(to, fields)
    }

    fun sendStoryReply(other: String, text: String, video: Boolean) {
        post(other, mapOf("text" to text, "reply" to mapOf("name" to "История", "text" to (if (video) "🎬 История" else "📷 История"))))
    }

    fun sendFile(other: String, url: String, name: String, image: Boolean, caption: String) {
        post(other, mapOf("text" to caption, "url" to url, "fname" to name, "kind" to (if (image) "image" else "file")))
    }

    fun sendPoll(other: String, question: String, options: List<String>) {
        post(other, mapOf("text" to question, "kind" to "poll", "opts" to options))
    }

    fun vote(other: String, id: String, idx: Int) {
        val uid = me?.uid ?: return
        val old = (raw[other]?.firstOrNull { it.id == id }?.get("votes") as? Map<*, *>)?.get(uid)
        val value: Any = if (old is Number && old.toInt() == idx) FieldValue.delete() else idx
        doc(other, id).update("votes.$uid", value).addOnFailureListener { fail(it) }
    }

    fun sendCircle(other: String, url: String, seconds: Int) {
        post(other, mapOf("text" to "", "url" to url, "fname" to "circle", "kind" to "circle", "dur" to seconds))
    }

    fun sendVoice(other: String, url: String, seconds: Int) {
        post(other, mapOf("text" to "", "url" to url, "fname" to "voice", "kind" to "voice", "dur" to seconds))
    }

    fun ping() {
        val uid = me?.uid ?: return
        if (hideSeen) return
        db.collection("users").document(uid).update("seen", FieldValue.serverTimestamp())
    }

    /** Tells the other person we are typing, at most once every 3 seconds. */
    fun typing(other: String) {
        val uid = me?.uid ?: return
        val now = System.currentTimeMillis()
        if (now - lastTyping < 3000 || other == uid || isGroup(other) || noTyping) return
        lastTyping = now
        val chat = chatId(other)
        db.collection("chats").document(chat)
            .set(mapOf("members" to chat.split("_"), "typing" to mapOf(uid to now)), SetOptions.merge())
    }

    fun block(other: String, on: Boolean) {
        val m = me ?: return
        db.collection("users").document(m.uid)
            .update("blocked", if (on) FieldValue.arrayUnion(other) else FieldValue.arrayRemove(other))
            .addOnFailureListener { fail(it) }
        me = m.copy(blocked = if (on) m.blocked + other else m.blocked - other)
    }

    fun registerPush() {
        val uid = me?.uid ?: return
        pushStatus = "получаю код…"
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                db.collection("users").document(uid).update("fcm", FieldValue.arrayUnion(token))
                    .addOnSuccessListener { pushStatus = "включены" }
                    .addOnFailureListener { pushStatus = "не удалось записать код: " + it.message }
            }
            .addOnFailureListener { pushStatus = "не удалось получить код: " + it.message }
    }

    fun newToken(token: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).update("fcm", FieldValue.arrayUnion(token))
    }

    fun setAvatar(url: String) {
        val m = me ?: return
        db.collection("users").document(m.uid).update("avatar", url)
            .addOnSuccessListener { info = "" }
            .addOnFailureListener { fail(it) }
        me = m.copy(avatar = url)
    }

    fun togglePin(other: String) {
        pins = if (other in pins) pins - other else pins + other
        app.getSharedPreferences("pins", Context.MODE_PRIVATE).edit().putStringSet("ids", pins).apply()
    }

    private fun doc(other: String, id: String) = msgs(other).document(id)

    fun edit(other: String, id: String, text: String): Boolean {
        if (me == null) return false
        doc(other, id).update(mapOf<String, Any>("text" to text, "edited" to true,
            "iv" to FieldValue.delete(), "data" to FieldValue.delete()))
            .addOnFailureListener { fail(it) }
        return true
    }

    /** Hides a message only for this account. */
    fun deleteForMe(other: String, id: String) {
        val uid = me?.uid ?: return
        doc(other, id).update("hidden", FieldValue.arrayUnion(uid)).addOnFailureListener { fail(it) }
    }

    /** Hides everything written so far, only for this account. */
    fun clearHistory(other: String) {
        val uid = me?.uid ?: return
        val last = messages[other].orEmpty().maxOfOrNull { it.time } ?: System.currentTimeMillis()
        db.collection("users").document(uid).update("cleared.$other", last).addOnFailureListener { fail(it) }
    }

    fun toggleMute(other: String) {
        val uid = me?.uid ?: return
        val on = other !in muted
        db.collection("users").document(uid)
            .update("muted", if (on) FieldValue.arrayUnion(other) else FieldValue.arrayRemove(other))
            .addOnFailureListener { fail(it) }
    }

    fun delete(other: String, id: String) {
        doc(other, id).delete().addOnFailureListener { fail(it) }
    }

    /** The same reaction a second time removes it. */
    fun react(other: String, id: String, emoji: String) {
        val uid = me?.uid ?: return
        val old = (raw[other]?.firstOrNull { it.id == id }?.get("reactions") as? Map<*, *>)?.get(uid)
        val value: Any = if (old == emoji) FieldValue.delete() else emoji
        doc(other, id).update("reactions.$uid", value).addOnFailureListener { fail(it) }
    }

    fun find(handle: String, found: (String) -> Unit) {
        val login = handle.trim().removePrefix("@").lowercase()
        if (!login.matches(Regex("[a-z0-9_]{3,20}"))) { info = "Такого @имени нет"; return }
        info = "Ищу…"
        db.collection("handles").document(login).get()
            .addOnSuccessListener { doc ->
                val uid = doc.getString("uid")
                if (uid == null) info = "Пользователь не найден"
                else if (uid == me?.uid) { info = ""; watch(uid); found(uid) }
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
        Stories.stop()
        ownList?.remove(); ownList = null; muted = emptySet(); cleared.clear()
        chatList?.remove(); chatList = null
        groupList?.remove(); groupList = null
        groupListeners.values.forEach { it.remove() }; groupListeners.clear(); groupIds.clear()
        peekListeners.values.forEach { it.remove() }; peekListeners.clear(); names.clear()
        listeners.values.flatten().forEach { it.remove() }
        listeners.clear(); raw.clear(); people.clear(); messages.clear()
        typing.clear(); typingSeen.clear()
        me = null; vault = null; viewing = null; info = ""
        FirebaseMessaging.getInstance().deleteToken()
        auth.signOut()
        step = Step.SIGNED_OUT
    }
}
