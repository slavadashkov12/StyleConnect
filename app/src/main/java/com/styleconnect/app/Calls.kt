package com.styleconnect.app

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import org.json.JSONObject
import com.google.firebase.auth.FirebaseAuth
import java.net.HttpURLConnection
import java.net.URL

class ActiveCall(val id: String, val other: String, val video: Boolean, val caller: Boolean, val offer: String?)
class IncomingCall(val id: String, val from: String, val video: Boolean, val offer: String)

/** Voice and video calls: signalling over Firestore, media over WebRTC inside a hidden WebView page (assets/call.html). */
object Calls {
    var active by mutableStateOf<ActiveCall?>(null)
    var incoming by mutableStateOf<IncomingCall?>(null)
    var status by mutableStateOf("")
    var startedAt = 0L
    var web: WebView? = null
    private val db get() = FirebaseFirestore.getInstance()
    private var listeners = ArrayList<ListenerRegistration>()
    private var incomingReg: ListenerRegistration? = null
    private var answered = false

    private fun doc(id: String) = db.collection("calls").document(id)
    private fun js(code: String) { web?.post { web?.evaluateJavascript(code, null) } }
    private fun q(s: String) = JSONObject.quote(s)

    /** Starts watching for incoming calls for the signed-in user. */
    fun listen() {
        val uid = Repo.me?.uid ?: return
        incomingReg?.remove()
        incomingReg = db.collection("calls").whereEqualTo("callee", uid).whereEqualTo("state", "ringing")
            .addSnapshotListener { snap, _ ->
                snap?.documentChanges?.forEach { ch ->
                    if (ch.type == DocumentChange.Type.ADDED) {
                        val d = ch.document
                        val t = d.getTimestamp("created")?.toDate()?.time ?: return@forEach
                        if (System.currentTimeMillis() - t > 60000 || active != null || incoming != null) return@forEach
                        val offer = (d.get("offer") as? Map<*, *>)?.let { JSONObject(it).toString() } ?: return@forEach
                        incoming = IncomingCall(d.id, d.getString("caller").orEmpty(), d.getBoolean("video") == true, offer)
                        val from = d.getString("caller").orEmpty()
                        Repo.peek(from)
                    } else if (ch.type == DocumentChange.Type.REMOVED && incoming?.id == ch.document.id) incoming = null
                }
            }
    }

    fun place(other: String, video: Boolean) {
        if (active != null) return
        val ref = db.collection("calls").document()
        answered = false; status = "Вызов…"
        active = ActiveCall(ref.id, other, video, true, null)
    }

    fun accept(i: IncomingCall) {
        incoming = null; answered = true; status = "Соединение…"
        active = ActiveCall(i.id, i.from, i.video, false, i.offer)
    }

    fun decline(i: IncomingCall) {
        incoming = null
        doc(i.id).update("state", "declined")
    }

    fun end() {
        val a = active ?: return
        doc(a.id).update("state", "ended")
        cleanup()
    }

    private fun cleanup() {
        listeners.forEach { it.remove() }; listeners.clear()
        js("Call.end()")
        active = null; status = ""; startedAt = 0L
    }

    /** Called when the page is ready: begins the call as caller or callee. */
    fun pageReady() {
        val a = active ?: return
        Thread {
            val ice = fetchIce()
            if (a.caller) js("Call.caller(${a.video}, $ice)") else {
                js("Call.callee(${a.video}, ${q(a.offer.orEmpty())}, $ice)")
            }
        }.start()
        if (!a.caller) listenCand(a.id, "callerCand")
        if (!a.caller) watchDoc(a)
    }

    /** The caller may listen only after the call document exists, or the security rules reject the listener. */
    private fun watchDoc(a: ActiveCall) {
        listeners.add(doc(a.id).addSnapshotListener { s, _ ->
            val d = s?.data ?: return@addSnapshotListener
            val st = d["state"] as? String
            if (a.caller) {
                val ans = d["answer"] as? Map<*, *>
                if (ans != null && !answered) { answered = true; status = "Соединение…"; js("Call.answer(${q(JSONObject(ans).toString())})") }
            }
            if (st == "ended" || st == "declined") {
                status = if (st == "declined") "Звонок отклонён" else "Звонок завершён"
                val cur = active
                if (cur != null && cur.id == a.id) cleanup()
            }
        })
    }

    /** Temporary Cloudflare TURN keys from our Worker; "null" falls back to the built-in servers. */
    private fun fetchIce(): String {
        try {
            val user = FirebaseAuth.getInstance().currentUser ?: return "null"
            val token = com.google.android.gms.tasks.Tasks.await(user.getIdToken(false), 8, java.util.concurrent.TimeUnit.SECONDS).token ?: return "null"
            val c = URL(Notify.URL.trimEnd('/') + "/turn").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.connectTimeout = 8000; c.readTimeout = 8000
            c.setRequestProperty("Authorization", "Bearer $token")
            if (c.responseCode !in 200..299) return "null"
            return JSONObject(c.inputStream.bufferedReader().readText()).getJSONArray("iceServers").toString()
        } catch (e: Exception) { return "null" }
    }

    private fun listenCand(id: String, coll: String) {
        listeners.add(doc(id).collection(coll).addSnapshotListener { s, _ ->
            s?.documentChanges?.forEach { ch ->
                if (ch.type == DocumentChange.Type.ADDED) js("Call.cand(${q(JSONObject(ch.document.data).toString())})")
            }
        })
    }

    class Bridge {
        @JavascriptInterface fun onReady(v: String) { pageReady() }
        @JavascriptInterface fun onOffer(json: String) {
            val a = active ?: return
            val uid = Repo.me?.uid ?: return
            val offer = JSONObject(json)
            doc(a.id).set(mapOf("caller" to uid, "callee" to a.other, "video" to a.video, "state" to "ringing",
                "offer" to mapOf("type" to offer.getString("type"), "sdp" to offer.getString("sdp")),
                "created" to FieldValue.serverTimestamp()))
                .addOnSuccessListener { watchDoc(a); listenCand(a.id, "calleeCand") }
            Notify.send(Repo.chatId(a.other), false, mapOf("text" to (if (a.video) "📹 Входящий видеозвонок" else "📞 Входящий звонок")))
        }
        @JavascriptInterface fun onAnswer(json: String) {
            val a = active ?: return
            val ans = JSONObject(json)
            doc(a.id).update("answer", mapOf("type" to ans.getString("type"), "sdp" to ans.getString("sdp")), "state", "active")
        }
        @JavascriptInterface fun onCand(json: String) {
            val a = active ?: return
            val c = JSONObject(json)
            val m = HashMap<String, Any>()
            m["candidate"] = c.optString("candidate"); m["sdpMid"] = c.optString("sdpMid"); m["sdpMLineIndex"] = c.optInt("sdpMLineIndex")
            doc(a.id).collection(if (a.caller) "callerCand" else "calleeCand").add(m)
        }
        @JavascriptInterface fun onState(s: String) {
            when (s) {
                "connected" -> { if (startedAt == 0L) startedAt = System.currentTimeMillis(); status = "Разговор" }
                "failed", "closed" -> if (active != null) end()
                "nomedia" -> { status = "Нет доступа к микрофону или камере"; end() }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CallScreen(call: ActiveCall) {
    val person = Repo.person(call.other)
    var muted by remember { mutableStateOf(false) }
    var camOn by remember { mutableStateOf(call.video) }
    var loud by remember { mutableStateOf(call.video) }
    val am = androidx.compose.ui.platform.LocalContext.current.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(500) } }
    DisposableEffect(Unit) { onDispose { Calls.web = null } }
    Box(Modifier.fillMaxSize().background(Color(0xFF101820))) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest) { request.grant(request.resources) }
                }
                addJavascriptInterface(Calls.Bridge(), "Android")
                Calls.web = this
                val page = ctx.assets.open("call.html").bufferedReader().readText()
                val lib = ctx.assets.open("rtc.js").bufferedReader().readText()
                // https base URL makes the page a secure context, which getUserMedia requires
                loadDataWithBaseURL("https://sc.styleconnect.app/", page.replace("<script src=\"rtc.js\"></script>", "<script>$lib</script>"), "text/html", "utf-8", null)
            }
        })
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Text(person?.name ?: "…", color = Color.White, fontSize = 26.sp)
            val t = if (Calls.startedAt > 0L && Calls.status == "Разговор") {
                val s = ((now - Calls.startedAt) / 1000).toInt(); "%d:%02d".format(s / 60, s % 60)
            } else Calls.status
            Text(t, color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(60.dp).background(if (muted) Color.White else Color(0x44FFFFFF), CircleShape).clickable {
                    muted = !muted; Calls.web?.evaluateJavascript("Call.mute($muted)", null)
                }, Alignment.Center) { Ico("mic", 28.dp, if (muted) Color.Black else Color.White) }
                Box(Modifier.size(60.dp).background(if (loud) Color.White else Color(0x44FFFFFF), CircleShape).clickable {
                    loud = !loud
                    @Suppress("DEPRECATION") run { am.isSpeakerphoneOn = loud }
                }, Alignment.Center) { Ico("speaker", 28.dp, if (loud) Color.Black else Color.White) }
                if (call.video) Box(Modifier.size(60.dp).background(if (!camOn) Color.White else Color(0x44FFFFFF), CircleShape).clickable {
                    camOn = !camOn; Calls.web?.evaluateJavascript("Call.camera($camOn)", null)
                }, Alignment.Center) { Ico("video", 28.dp, if (!camOn) Color.Black else Color.White) }
                Box(Modifier.size(72.dp).background(Color(0xFFE53935), CircleShape).clickable { Calls.end() }, Alignment.Center) {
                    Box(Modifier.graphicsLayer { rotationZ = 135f }) { Ico("phone", 32.dp, Color.White) }
                }
            }
        }
    }
}

@Composable
fun IncomingCallScreen(i: IncomingCall, onAccept: () -> Unit) {
    val person = Repo.person(i.from)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    DisposableEffect(i.id) {
        val r = try { android.media.RingtoneManager.getRingtone(ctx, android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)).also { it.play() } } catch (_: Exception) { null }
        onDispose { try { r?.stop() } catch (_: Exception) { } }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF0A5CE6)).statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(80.dp))
        Box(Modifier.size(120.dp).background(Color(0x33FFFFFF), CircleShape), Alignment.Center) {
            Text((person?.name ?: "?").take(1).uppercase(), color = Color.White, fontSize = 48.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text(person?.name ?: "Входящий звонок", color = Color.White, fontSize = 28.sp)
        Text(if (i.video) "Видеозвонок" else "Голосовой звонок", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Box(Modifier.size(72.dp).background(Color(0xFFE53935), CircleShape).clickable { Calls.decline(i) }, Alignment.Center) {
                Box(Modifier.graphicsLayer { rotationZ = 135f }) { Ico("phone", 32.dp, Color.White) }
            }
            Box(Modifier.size(72.dp).background(Color(0xFF2EB85C), CircleShape).clickable { onAccept() }, Alignment.Center) {
                Ico(if (i.video) "video" else "phone", 32.dp, Color.White)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
