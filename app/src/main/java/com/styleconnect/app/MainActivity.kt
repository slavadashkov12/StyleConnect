package com.styleconnect.app

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.core.animateFloat
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.provider.ContactsContract
import android.media.MediaRecorder
import java.io.File
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import java.security.MessageDigest
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Light = lightColorScheme(
    primary = Color(0xFF0A6CFF), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E9FF), onPrimaryContainer = Color(0xFF0B1E3A),
    background = Color.White, surface = Color.White, onSurface = Color(0xFF111418),
    surfaceVariant = Color(0xFFF1F3F5), onSurfaceVariant = Color(0xFF7B858F),
    outlineVariant = Color(0xFFE8EAED)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF3D9BFF), onPrimary = Color.White,
    primaryContainer = Color(0xFF1F4F9A), onPrimaryContainer = Color.White,
    background = Color(0xFF17212B), surface = Color(0xFF1F2C38), onSurface = Color(0xFFF2F5F7),
    surfaceVariant = Color(0xFF2A3947), onSurfaceVariant = Color(0xFF8C9DAD),
    outlineVariant = Color(0xFF2A3947)
)

private val AvatarColors = listOf(0xFFE17076, 0xFF7BC862, 0xFF65AADD, 0xFFA695E7, 0xFFEE7AAE, 0xFF6EC9CB, 0xFFFAA774)

private val Emojis = ("😀 😁 😂 🤣 😊 😍 😘 😎 🤔 😐 🙄 😴 😢 😭 😡 😱 🥳 🤝 👍 👎 👌 🙏 👏 💪 " +
    "❤️ 💔 🔥 ✨ 🎉 🎁 ✅ ❌").split(" ")
private val Stickers = ("😂 😍 🥰 😘 😎 🤩 😭 😡 🥳 😱 🤯 😴 🤔 🙄 😇 🤗 👍 👎 👏 🙏 💪 🤝 🙌 👀 " +
    "❤️ 💔 🔥 ✨ 🎉 🎁 🍕 🍻 ☕ 🎂 🌹 🐶 🐱 🦄 🚀 💯").split(" ")
private fun isBigEmoji(t: String) = t.isNotEmpty() && t.length <= 12 && t.all { it.code > 127 && !it.isLetterOrDigit() }
private val Accents = listOf(
    Triple("Синий", Color(0xFF0A6CFF), Color(0xFF3D9BFF)), Triple("Зелёный", Color(0xFF1FA35C), Color(0xFF45C07D)),
    Triple("Фиолетовый", Color(0xFF7C4DFF), Color(0xFFA07BFF)), Triple("Оранжевый", Color(0xFFF57C00), Color(0xFFFFA040)),
    Triple("Розовый", Color(0xFFE91E63), Color(0xFFFF5C8D)))
private val Walls = listOf(
    Triple("Стандартный", Color(0xFFD6E4C9), Color(0xFF0E1621)), Triple("Небо", Color(0xFFDCEBFA), Color(0xFF0B1A2B)),
    Triple("Мята", Color(0xFFD8F0E6), Color(0xFF0F2420)), Triple("Песок", Color(0xFFF2E8D8), Color(0xFF241E14)),
    Triple("Сирень", Color(0xFFE6E0F5), Color(0xFF1B1830)), Triple("Чистый", Color(0xFFFFFFFF), Color(0xFF000000)))
private fun sha(s: String) = java.security.MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
private val Reactions = listOf("👍", "👎", "❤️", "🔥", "🎉", "😂", "😮", "😢", "😡", "🙏", "👏", "🤔")

private fun preview(m: Message) = when {
    m.opts.isNotEmpty() -> "Опрос: " + m.text
    m.circle -> "Видеокружок"
    m.voice -> "Голосовое сообщение"
    m.url.isEmpty() -> m.text
    m.image -> "Фото" + if (m.text.isNotEmpty()) ": " + m.text else ""
    else -> "Файл: " + m.fname
}

private val bitmaps = object : android.util.LruCache<String, android.graphics.Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: android.graphics.Bitmap) = value.byteCount
}

private fun square(url: String, px: Int) = url.replace("/upload/", "/upload/w_$px,h_$px,c_fill,g_auto/")

private fun thumb(url: String) = url.replace("/upload/", "/upload/w_700,q_auto/")

private fun day(time: Long) = SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(Date(time))

private fun clock(time: Long) = SimpleDateFormat("HH:mm", Locale("ru")).format(Date(time))

class MainActivity : ComponentActivity() {
    private var open by mutableStateOf<String?>(null)
    private var viewer by mutableStateOf<String?>(null)
    private var storyView by mutableStateOf<String?>(null)
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private var profile by mutableStateOf<String?>(null)
    private var tab by mutableStateOf(0)
    private var themeMode by mutableStateOf(0)
    private var accent by mutableStateOf(0)
    private var wall by mutableStateOf(0)
    private var pattern by mutableStateOf(true)
    private var recDx by mutableStateOf(0f)
    private var locked by mutableStateOf(false)
    private var leftAt = 0L
    private var textScale by mutableStateOf(1f)
    private class Contact(val name: String, val phones: List<String>, val emails: List<String>)
    private var contacts by mutableStateOf<List<Contact>?>(null)
    private var contactsAllowed by mutableStateOf(false)
    private val registered = androidx.compose.runtime.mutableStateMapOf<String, String>()
    private val askContacts = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsAllowed = granted
        if (granted) loadContacts()
    }
    private var recorder: MediaRecorder? = null
    private var recStart = 0L
    private var recording by mutableStateOf(false)
    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private val askCam = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private var afterPerms: (() -> Unit)? = null
    private val askCall = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val go = afterPerms; afterPerms = null
        if (r[android.Manifest.permission.RECORD_AUDIO] == true) go?.invoke()
        else android.widget.Toast.makeText(this, "Разрешите микрофон для звонков", android.widget.Toast.LENGTH_LONG).show()
    }
    private fun withCallPerms(video: Boolean, go: () -> Unit) {
        val need = ArrayList<String>()
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) need.add(android.Manifest.permission.RECORD_AUDIO)
        if (video && checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) need.add(android.Manifest.permission.CAMERA)
        if (need.isEmpty()) go() else { afterPerms = go; askCall.launch(need.toTypedArray()) }
    }
    private var player: MediaPlayer? = null
    private var playingUrl by mutableStateOf<String?>(null)
    private var recFile: File? = null
    private var inForeground by mutableStateOf(false)
    private var updateUrl by mutableStateOf<String?>(null)
    private var updateAsk by mutableStateOf(false)
    private var updateChecked = 0L
    private var updateStatus by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Repo.start(this)
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("messages", "Сообщения", NotificationManager.IMPORTANCE_HIGH))
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        contactsAllowed = checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        intent.getStringExtra("open")?.let { open = it }
        val ui = getSharedPreferences("ui", MODE_PRIVATE)
        themeMode = ui.getInt("theme", 0)
        textScale = ui.getFloat("scale", 1f)
        accent = ui.getInt("accent", 0)
        wall = ui.getInt("wall", 0)
        pattern = ui.getBoolean("pat", true)
        locked = ui.getString("pin", "").orEmpty().isNotEmpty()
        setContent {
            val dark = themeMode == 2 || (themeMode == 0 && isSystemInDarkTheme())
            val dens = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides
                androidx.compose.ui.unit.Density(dens.density, dens.fontScale * textScale)) {
            MaterialTheme(colorScheme = (if (dark) Dark else Light).let { base ->
                val a = Accents[accent.coerceIn(0, Accents.lastIndex)]
                val p = if (dark) a.third else a.second
                if (accent == 0) base else base.copy(primary = p, primaryContainer = p.copy(alpha = 0.22f).compositeOver(base.background))
            }) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (locked) { PinScreen(); return@Surface }
                    LaunchedEffect(Repo.step) { if (Repo.step == Step.READY) Calls.listen() }
                    LaunchedEffect(Calls.active) {
                        val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
                        am.mode = if (Calls.active != null) android.media.AudioManager.MODE_IN_COMMUNICATION else android.media.AudioManager.MODE_NORMAL
                        @Suppress("DEPRECATION") run { am.isSpeakerphoneOn = Calls.active?.video == true }
                    }
                    val liveCall = Calls.active
                    val ringing = Calls.incoming
                    if (liveCall != null) { CallScreen(liveCall); return@Surface }
                    if (ringing != null) { IncomingCallScreen(ringing) { withCallPerms(ringing.video) { Calls.accept(ringing) } }; return@Surface }
                    val chat = open
                    LaunchedEffect(chat, Repo.step) { if (chat != null && Repo.step == Step.READY) Repo.watch(chat) }
                    LaunchedEffect(inForeground, Repo.step) {
                        while (inForeground && Repo.step == Step.READY) { Repo.ping(); delay(60000) }
                    }
                    LaunchedEffect(chat, inForeground, Repo.step) { Repo.view(if (inForeground) chat else null) }
                    when (Repo.step) {
                        Step.LOADING -> Splash()
                        Step.SIGNED_OUT -> Login()
                        Step.PROFILE -> Profile()
                        Step.READY -> Home(chat)
                    }
                }
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open")?.let { open = it }
    }

    @Suppress("DEPRECATION")
    private fun currentVersion(): Long {
        val info = packageManager.getPackageInfo(packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
    }

    /** Looks for a newer APK among the GitHub releases published by the build. */
    private fun checkUpdate() {
        if (System.currentTimeMillis() - updateChecked < 30 * 60 * 1000L) return
        updateChecked = System.currentTimeMillis()
        Thread {
            try {
                val c = URL("https://api.github.com/repos/slavadashkov12/StyleConnect/releases?per_page=30")
                    .openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 10000
                c.readTimeout = 10000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                val body = c.inputStream.bufferedReader().use { it.readText() }
                val list = org.json.JSONArray(body)
                val mine = currentVersion()
                for (i in 0 until list.length()) {
                    val r = list.getJSONObject(i)
                    val tag = r.optString("tag_name")
                    if (!tag.startsWith("apk-")) continue
                    val n = tag.removePrefix("apk-").toLongOrNull() ?: continue
                    val assets = r.optJSONArray("assets")
                    val url = if (assets != null && assets.length() > 0) assets.getJSONObject(0).optString("browser_download_url") else ""
                    if (n > mine && url.isNotEmpty()) runOnUiThread { updateUrl = url; updateAsk = true }
                    break
                }
            } catch (_: Exception) { }
        }.start()
    }

    /** Downloads the new APK inside the app and opens the system installer. */
    private fun openUpdate(url: String) {
        if (updateStatus.startsWith("Загрузка")) return
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            android.widget.Toast.makeText(this, "Разрешите установку из StyleConnect и нажмите «Обновить» ещё раз", android.widget.Toast.LENGTH_LONG).show()
            try {
                startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            } catch (_: Exception) { }
            return
        }
        updateStatus = "Загрузка 0%"
        Thread {
            try {
                val dir = File(cacheDir, "updates")
                dir.mkdirs()
                val f = File(dir, "StyleConnect.apk")
                val c = URL(url).openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 20000
                c.readTimeout = 30000
                val total = c.contentLengthLong
                var done = 0L
                var shown = -1
                c.inputStream.use { input ->
                    f.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            val pct = if (total > 0) (done * 100 / total).toInt() else 0
                            if (pct != shown) { shown = pct; runOnUiThread { updateStatus = "Загрузка $pct%" } }
                        }
                    }
                }
                runOnUiThread { updateStatus = ""; installApk(f) }
            } catch (_: Exception) {
                runOnUiThread { updateStatus = "Не удалось скачать. Нажмите ещё раз" }
            }
        }.start()
    }

    private fun installApk(f: File) {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
            startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { updateStatus = "Не удалось открыть установщик" }
    }

    private fun loadContacts() {
        Thread {
            val names = HashMap<Long, String>()
            val phones = HashMap<Long, MutableList<String>>()
            val emails = HashMap<Long, MutableList<String>>()
            try {
                contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.Contacts.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        names[id] = c.getString(1).orEmpty()
                        phones.getOrPut(id) { mutableListOf() }.add(c.getString(2).orEmpty())
                    }
                }
                contentResolver.query(ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Email.CONTACT_ID, ContactsContract.Contacts.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Email.ADDRESS), null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        names[id] = c.getString(1).orEmpty()
                        emails.getOrPut(id) { mutableListOf() }.add(c.getString(2).orEmpty())
                    }
                }
            } catch (_: Exception) { }
            val list = names.map { (id, name) -> Contact(name, phones[id].orEmpty().distinct(), emails[id].orEmpty().distinct()) }
                .filter { it.name.isNotBlank() }.sortedBy { it.name.lowercase() }
            runOnUiThread {
                contacts = list
                list.flatMap { it.emails }.distinct().take(800).forEach { email ->
                    Repo.lookupEmail(email) { uid -> if (uid != null) { registered[email] = uid; Repo.peek(uid) } }
                }
            }
        }.start()
    }

    private fun invite(c: Contact) {
        val text = "Привет! Общайся со мной в StyleConnect: https://styleconnect-7f91c.web.app (мой ник @" + Repo.me?.handle + ")"
        val intent = when {
            c.phones.isNotEmpty() -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(c.phones[0])))
                .putExtra("sms_body", text)
            c.emails.isNotEmpty() -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + c.emails[0]))
                .putExtra(Intent.EXTRA_SUBJECT, "StyleConnect").putExtra(Intent.EXTRA_TEXT, text)
            else -> Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)
        }
        try { startActivity(intent) } catch (_: Exception) {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
        }
    }

    private fun startRecording() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askMic.launch(android.Manifest.permission.RECORD_AUDIO)
            return
        }
        try {
            val file = File(cacheDir, "voice_" + System.currentTimeMillis() + ".m4a")
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64000)
            r.setAudioSamplingRate(44100)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r; recFile = file; recStart = System.currentTimeMillis(); recording = true
        } catch (e: Exception) {
            recorder = null; recording = false
            Repo.info = "Не удалось начать запись"
        }
    }

    /** other == null cancels the recording. */
    private fun stopRecording(other: String?) {
        val r = recorder ?: return
        recorder = null; recording = false
        val seconds = ((System.currentTimeMillis() - recStart) / 1000).toInt()
        try { r.stop() } catch (_: Exception) { }
        r.release()
        val file = recFile
        if (other == null || file == null || seconds < 1) return
        if (!Cloud.ready) { Repo.info = "Загрузка файлов пока не настроена"; return }
        Repo.info = "Отправляю…"
        Cloud.upload(this, Uri.fromFile(file), "voice.m4a", "audio/mp4") { res, err ->
            if (res == null) Repo.info = err ?: "Не удалось отправить"
            else { Repo.info = ""; Repo.sendVoice(other, res.url, seconds) }
        }
    }

    @Composable
    private fun PollView(m: Message) {
        val colors = MaterialTheme.colorScheme
        val chat = open ?: return
        val total = m.votes.size
        val mine = Repo.me?.uid?.let { m.votes[it] } ?: -1
        Column(Modifier.widthIn(min = 220.dp).padding(vertical = 2.dp)) {
            Text(m.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(if (total == 0) "Опрос" else "Проголосовало: $total", fontSize = 12.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            m.opts.forEachIndexed { i, o ->
                val n = m.votes.values.count { it == i }
                val frac = if (total == 0) 0f else n / total.toFloat()
                Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp))
                    .background(colors.primary.copy(alpha = 0.10f))
                    .drawBehind { drawRect(colors.primary.copy(alpha = 0.28f), size = androidx.compose.ui.geometry.Size(size.width * frac, size.height)) }
                    .clickable { Repo.vote(chat, m.id, i) }) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (mine == i) { Ico("check", 18.dp, colors.primary); Spacer(Modifier.width(6.dp)) }
                        Text(o, Modifier.weight(1f))
                        if (total > 0) Text((frac * 100).toInt().toString() + "%", fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }

    @Composable
    private fun CircleVideo(url: String) {
        var playing by remember(url) { mutableStateOf(false) }
        val ref = remember(url) { arrayOfNulls<android.widget.VideoView>(1) }
        Box(Modifier.size(200.dp).clip(CircleShape).background(Color.Black).clickable {
            val v = ref[0]
            if (v != null) { if (v.isPlaying) { v.pause(); playing = false } else { v.start(); playing = true } }
        }, Alignment.Center) {
            androidx.compose.ui.viewinterop.AndroidView(factory = { ctx ->
                android.widget.VideoView(ctx).apply {
                    setVideoURI(Uri.parse(url))
                    setOnPreparedListener { seekTo(100) }
                    setOnCompletionListener { playing = false; seekTo(100) }
                    ref[0] = this
                }
            }, modifier = Modifier.fillMaxSize())
            if (!playing) Box(Modifier.size(48.dp).background(Color(0x66000000), CircleShape), Alignment.Center) { Ico("play", 24.dp, Color.White) }
        }
    }

    @Composable
    private fun RecBar(modifier: Modifier) {
        val colors = MaterialTheme.colorScheme
        var now by remember { mutableStateOf(System.currentTimeMillis()) }
        LaunchedEffect(recording) { while (recording) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(100) } }
        val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "rec").animateFloat(
            1f, 0.25f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(700),
                androidx.compose.animation.core.RepeatMode.Reverse), label = "pulse")
        val t = ((now - recStart).coerceAtLeast(0) / 100).toInt()
        Row(modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).graphicsLayer { alpha = pulse }.background(Color(0xFFE53935), CircleShape))
            Spacer(Modifier.width(10.dp))
            Text("%d:%02d,%d".format(t / 600, (t / 10) % 60, t % 10), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text("‹  Проведите влево для отмены", color = colors.onSurfaceVariant, fontSize = 14.sp,
                modifier = Modifier.graphicsLayer { translationX = recDx / 2; alpha = (1f + recDx / 400f).coerceIn(0.2f, 1f) })
            Spacer(Modifier.width(12.dp))
        }
    }

    private fun togglePlay(url: String) {
        val old = player
        old?.release(); player = null
        if (playingUrl == url) { playingUrl = null; return }
        try {
            val p = MediaPlayer()
            p.setDataSource(url)
            p.setOnPreparedListener { it.start() }
            p.setOnCompletionListener { it.release(); if (player === it) { player = null; playingUrl = null } }
            p.setOnErrorListener { mp, _, _ -> mp.release(); if (player === mp) { player = null; playingUrl = null }; true }
            p.prepareAsync()
            player = p; playingUrl = url
        } catch (e: Exception) {
            playingUrl = null
        }
    }

    override fun onDestroy() {
        player?.release(); player = null
        recorder?.let { try { it.stop() } catch (_: Exception) { }; it.release() }; recorder = null
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart(); inForeground = true
        if (leftAt > 0 && System.currentTimeMillis() - leftAt > 30000 && getSharedPreferences("ui", MODE_PRIVATE).getString("pin", "").orEmpty().isNotEmpty()) locked = true
    }
    override fun onStop() { inForeground = false; leftAt = System.currentTimeMillis(); super.onStop() }

    @Composable
    private fun Splash() {
        val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "splash")
        val k by pulse.animateFloat(0.92f, 1.06f, androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse), label = "k")
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF0A5CE6), Color(0xFF1BA0FF)))),
            contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.safeDrawingPadding().padding(32.dp)) {
                Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null,
                    Modifier.size(132.dp).graphicsLayer(scaleX = k, scaleY = k).clip(RoundedCornerShape(30.dp)))
                Spacer(Modifier.height(22.dp))
                Text("StyleConnect", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(20.dp))
                if (Repo.info.isEmpty()) {
                    CircularProgressIndicator(Modifier.size(26.dp), color = Color.White, strokeWidth = 2.5.dp)
                } else {
                    Text(Repo.info, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { Repo.retry() }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A5CE6))) { Text("Повторить") }
                    TextButton(onClick = { Repo.signOut() }) { Text("Выйти", color = Color.White) }
                }
            }
        }
    }

    @Composable
    private fun Page(title: String, text: String, content: @Composable ColumnScope.() -> Unit) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(48.dp))
            Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null, Modifier.size(104.dp).clip(RoundedCornerShape(24.dp)))
            Spacer(Modifier.height(8.dp))
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (text.isNotEmpty()) Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            content()
        }
    }

    @Composable
    private fun Field(value: String, change: (String) -> Unit, label: String, type: KeyboardType = KeyboardType.Text) {
        OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
            shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = type))
    }

    @Composable
    private fun Main(text: String, enabled: Boolean, click: () -> Unit) {
        Button(onClick = click, enabled = enabled && !Repo.busy, shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (Repo.busy) "Подождите…" else text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    @Composable
    private fun Input(value: String, change: (String) -> Unit, hint: String, modifier: Modifier, lines: Int) {
        TextField(value, change, modifier, placeholder = { Text(hint) }, maxLines = lines, singleLine = lines == 1,
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ))
    }

    @Composable
    private fun Login() {
        val scope = rememberCoroutineScope()
        var failed by remember { mutableStateOf(false) }
        var loading by remember { mutableStateOf(false) }
        Page("StyleConnect", "") {
            Main("Войти через Google", !loading) {
                loading = true; failed = false; Repo.info = ""
                scope.launch {
                    try {
                        val id = resources.getIdentifier("default_web_client_id", "string", packageName)
                        if (id == 0) {
                            Repo.info = "Обновите google-services.json"
                            failed = true
                        } else {
                            val request = GetCredentialRequest.Builder()
                                .addCredentialOption(GetSignInWithGoogleOption.Builder(getString(id)).build())
                                .build()
                            val result = CredentialManager.create(this@MainActivity)
                                .getCredential(this@MainActivity, request).credential
                            if (result is CustomCredential &&
                                result.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                Repo.signInWithGoogle(GoogleIdTokenCredential.createFrom(result.data).idToken)
                            } else Repo.info = "Не удалось получить аккаунт Google"
                        }
                    } catch (e: GetCredentialException) {
                        Repo.info = "Вход не выполнен: " + e.message
                        failed = true
                    } catch (e: Exception) {
                        Repo.info = "Ошибка: " + e.message
                        failed = true
                    } finally {
                        loading = false
                    }
                }
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, textAlign = TextAlign.Center)
            if (failed) SelectionContainer {
                Text("SHA-1: " + fingerprint(), fontSize = 12.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    /** SHA-1 of the signing certificate, needed in Firebase project settings. */
    private fun fingerprint(): String {
        if (Build.VERSION.SDK_INT < 28) return "недоступно на этой версии Android"
        val cert = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo?.apkContentsSigners?.firstOrNull() ?: return "не найден"
        return MessageDigest.getInstance("SHA-1").digest(cert.toByteArray()).joinToString(":") { "%02X".format(it) }
    }

    @Composable
    private fun Profile() {
        var name by remember { mutableStateOf("") }
        var handle by remember { mutableStateOf("") }
        Page("Ваш профиль", "") {
            Field(name, { name = it }, "Имя")
            Field(handle, { handle = it }, "@имя")
            Main("Готово", name.isNotBlank() && handle.isNotBlank()) { Repo.createProfile(name, handle) }
            TextButton(onClick = { Repo.signOut() }) { Text("Выйти") }
            Text(Repo.info, textAlign = TextAlign.Center)
        }
    }

    @Composable
    private fun Home(chat: String?) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 700.dp) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(340.dp).fillMaxHeight()) { Tabs() }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        if (chat != null) Chat(chat)
                        else Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Text("Выберите чат", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                if (chat != null) Chat(chat) else Tabs()
            }
            profile?.let { UserProfile(it) }
            viewer?.let { Viewer(it) }
            storyView?.let { StoryViewer(it) }
        }
    }

    @Composable
    private fun Tabs() {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { when (tab) { 0 -> Chats(); 1 -> Contacts(); 2 -> Settings(); else -> ProfileTab() } }
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0; Repo.info = "" },
                    icon = { Ico("chat", 24.dp) }, label = { Text("Чаты") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1; Repo.info = "" },
                    icon = { Ico("contacts", 24.dp) }, label = { Text("Контакты") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2; Repo.info = "" },
                    icon = { Ico("settings", 24.dp) }, label = { Text("Настройки") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3; Repo.info = "" },
                    icon = { Ico("user", 24.dp) }, label = { Text("Профиль") })
            }
        }
    }

    @Composable
    private fun Viewer(url: String) {
        val b = rememberBitmap(url.replace("/upload/", "/upload/w_1600,q_auto/"))
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        BackHandler { viewer = null }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (b == null) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            else Image(b.asImageBitmap(), null,
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                contentScale = ContentScale.Fit)
            TextButton(onClick = { viewer = null }, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding()) {
                Ico("close", 26.dp, Color.White)
            }
        }
    }

    @Composable
    private fun GroupProfile(gid: String) {
        val g = Repo.people[gid] ?: return
        val colors = MaterialTheme.colorScheme
        val myId = Repo.me?.uid
        val owner = Repo.isOwner(gid)
        val noun = if (g.channel) "канала" else "группы"
        val who = if (g.channel) "подписчиков" else "участников"
        var handle by remember { mutableStateOf("") }
        var menuFor by remember { mutableStateOf<String?>(null) }
        var rightsFor by remember { mutableStateOf<String?>(null) }
        var ownerFor by remember { mutableStateOf<String?>(null) }
        var editInfo by remember { mutableStateOf(false) }
        var permDialog by remember { mutableStateOf(false) }
        var delAsk by remember { mutableStateOf(false) }
        val rightNames = linkedMapOf(
            "info" to "Менять название, описание и разрешения",
            "delete" to "Удалять сообщения других",
            "ban" to "Исключать " + who,
            "pin" to "Закреплять сообщения",
            "invite" to "Приглашать и управлять ссылкой",
            "admins" to "Назначать администраторов")
        BackHandler { profile = null }
        val gpicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                if (!Cloud.ready) Repo.info = "Загрузка фото пока не настроена"
                else {
                    Repo.info = "Загружаю…"
                    Cloud.upload(this@MainActivity, uri) { r, err ->
                        if (r == null || !r.image) Repo.info = err ?: "Выберите фото"
                        else { Repo.info = ""; Repo.setGroupAvatar(gid, r.url) }
                    }
                }
            }
        }

        // actions on one member
        menuFor?.let { uid ->
            val p = Repo.person(uid)
            val isAdm = uid in g.admins
            val isOwn = uid == g.owner
            AlertDialog(onDismissRequest = { menuFor = null },
                title = { Text(p?.name ?: "…") },
                text = { Column {
                    TextButton(onClick = { menuFor = null; profile = uid }) { Text("Открыть профиль") }
                    if (Repo.hasRight(gid, "admins") && !isOwn && !isAdm)
                        TextButton(onClick = { menuFor = null; rightsFor = uid }) { Text("Назначить администратором") }
                    if (Repo.hasRight(gid, "admins") && !isOwn && isAdm) {
                        TextButton(onClick = { menuFor = null; rightsFor = uid }) { Text("Изменить права администратора") }
                        TextButton(onClick = { menuFor = null; Repo.setAdmin(gid, uid, null) }) { Text("Снять с должности админа") }
                    }
                    if (owner && !isOwn) TextButton(onClick = { menuFor = null; ownerFor = uid }) { Text("Передать владение") }
                    if (Repo.hasRight(gid, "ban") && !isOwn && (!isAdm || owner))
                        TextButton(onClick = { menuFor = null; Repo.removeMember(gid, uid) }) { Text("Исключить", color = colors.error) }
                } },
                confirmButton = { TextButton(onClick = { menuFor = null }) { Text("Закрыть") } })
        }
        // rights of an administrator
        rightsFor?.let { uid ->
            val p = Repo.person(uid)
            val sel = remember(uid) { mutableStateListOf<String>().also { l -> l.addAll(if (uid in g.admins) Repo.rightsOf(gid, uid) else listOf("info", "delete", "ban", "pin", "invite")) } }
            AlertDialog(onDismissRequest = { rightsFor = null },
                title = { Text("Права: " + (p?.name ?: "…")) },
                text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                    rightNames.forEach { (k, label) ->
                        if (k != "admins" || owner) Row(Modifier.fillMaxWidth().clickable { if (k in sel) sel.remove(k) else sel.add(k) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = k in sel, onCheckedChange = null)
                            Spacer(Modifier.width(10.dp)); Text(label)
                        }
                    }
                } },
                confirmButton = { TextButton(onClick = { Repo.setAdmin(gid, uid, sel.toList()); rightsFor = null }) { Text("Сохранить") } },
                dismissButton = { TextButton(onClick = { rightsFor = null }) { Text("Отмена") } })
        }
        // ownership transfer
        ownerFor?.let { uid ->
            AlertDialog(onDismissRequest = { ownerFor = null },
                title = { Text("Передать владение?") },
                text = { Text((Repo.person(uid)?.name ?: "Участник") + " станет владельцем " + noun + ". Вы останетесь администратором со всеми правами, но вернуть владение сможете только с согласия нового владельца.") },
                confirmButton = { TextButton(onClick = { Repo.transferOwner(gid, uid); ownerFor = null }) { Text("Передать", color = colors.error) } },
                dismissButton = { TextButton(onClick = { ownerFor = null }) { Text("Отмена") } })
        }
        if (delAsk) {
            AlertDialog(onDismissRequest = { delAsk = false },
                title = { Text("Удалить " + (if (g.channel) "канал" else "группу") + "?") },
                text = { Text("«" + g.name + "» и вся переписка удалятся у всех " + who + ". Это нельзя отменить.") },
                confirmButton = { TextButton(onClick = { delAsk = false; Repo.deleteGroup(gid); profile = null; open = null }) { Text("Удалить", color = colors.error) } },
                dismissButton = { TextButton(onClick = { delAsk = false }) { Text("Отмена") } })
        }
        // name and description
        if (editInfo) {
            var nm by remember { mutableStateOf(g.name) }
            var ds by remember { mutableStateOf(g.desc) }
            AlertDialog(onDismissRequest = { editInfo = false },
                title = { Text("Название и описание") },
                text = { Column { Field(nm, { nm = it.take(60) }, "Название"); Spacer(Modifier.height(8.dp)); Field(ds, { ds = it.take(300) }, "Описание") } },
                confirmButton = { TextButton(enabled = nm.isNotBlank(), onClick = { Repo.editGroup(gid, nm, ds); editInfo = false }) { Text("Сохранить") } },
                dismissButton = { TextButton(onClick = { editInfo = false }) { Text("Отмена") } })
        }
        // permissions of ordinary members
        if (permDialog) {
            AlertDialog(onDismissRequest = { permDialog = false },
                title = { Text("Разрешения " + who) },
                text = { Column {
                    if (!g.channel) {
                        SetSwitch("Отправлять сообщения", "", g.perm["send"] ?: true) { Repo.setPerm(gid, "send", it) }
                        SetSwitch("Отправлять фото, файлы, голосовые и кружки", "", g.perm["media"] ?: true) { Repo.setPerm(gid, "media", it) }
                        SetSwitch("Создавать опросы", "", g.perm["poll"] ?: true) { Repo.setPerm(gid, "poll", it) }
                    } else Text("В канале писать могут только администраторы.", color = colors.onSurfaceVariant)
                    SetSwitch("Приглашать новых", "Добавлять по @имени и делиться ссылкой", g.perm["invite"] ?: false) { Repo.setPerm(gid, "invite", it) }
                    SetSwitch("Закреплять сообщения", "", g.perm["pin"] ?: false) { Repo.setPerm(gid, "pin", it) }
                } },
                confirmButton = { TextButton(onClick = { permDialog = false }) { Text("Готово") } })
        }

        Column(Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().background(colors.primary).statusBarsPadding().padding(bottom = 24.dp)) {
                TextButton(onClick = { profile = null }) { Text("←", fontSize = 24.sp, color = Color.White) }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.clip(CircleShape).clickable(enabled = Repo.hasRight(gid, "info")) { gpicker.launch("image/*") }) {
                        Avatar(g.name, 110, url = g.avatar)
                    }
                    if (Repo.hasRight(gid, "info")) Text("Нажмите на фото, чтобы сменить", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(g.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(g.members.size.toString() + " " + who, color = Color.White.copy(alpha = 0.8f))
                    if (g.desc.isNotEmpty()) Text(g.desc, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Main(if (g.channel) "Открыть канал" else "Написать в группу", true) { open = gid; profile = null }
                if (Repo.hasRight(gid, "info")) {
                    OutlinedButton(onClick = { editInfo = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("Название и описание") }
                    OutlinedButton(onClick = { permDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("Разрешения " + who) }
                }
                if (Repo.canInvite(gid)) Row(verticalAlignment = Alignment.CenterVertically) {
                    Input(handle, { handle = it }, "@имя нового", Modifier.weight(1f), 1)
                    TextButton(enabled = handle.isNotBlank(), onClick = { Repo.addMember(gid, handle); handle = "" }) { Text("Добавить") }
                }
                if (Repo.info.isNotEmpty()) Text(Repo.info, color = colors.onSurfaceVariant)
                Text(if (g.channel) "Подписчики" else "Участники", fontWeight = FontWeight.SemiBold)
                g.members.sortedBy { if (it == g.owner) 0 else if (it in g.admins) 1 else 2 }.forEach { uid ->
                    val p = if (uid == myId) Repo.me else Repo.person(uid)
                    val manage = uid != myId && (Repo.hasRight(gid, "admins") || Repo.hasRight(gid, "ban") || owner)
                    Row(Modifier.fillMaxWidth().clickable(enabled = uid != myId) { if (manage) menuFor = uid else profile = uid }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p?.name ?: "?", 40, url = p?.avatar.orEmpty())
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text((p?.name ?: "…") + if (uid == myId) " (вы)" else "", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (uid == g.owner) "владелец" else if (uid in g.admins) "админ" else "@" + p?.handle.orEmpty(), fontSize = 13.sp,
                                color = if (uid in g.admins) colors.primary else colors.onSurfaceVariant)
                        }
                        if (manage) Text("⋮", fontSize = 20.sp, color = colors.onSurfaceVariant)
                    }
                }
                if (owner) {
                    OutlinedButton(onClick = { delAsk = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(if (g.channel) "Удалить канал" else "Удалить группу", color = colors.error)
                    }
                    Text("Вы владелец. Чтобы просто выйти, сначала передайте владение: нажмите на участника → «Передать владение».",
                        color = colors.onSurfaceVariant, fontSize = 13.sp)
                } else OutlinedButton(onClick = { if (Repo.leaveGroup(gid)) { profile = null; open = null } },
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(if (g.channel) "Отписаться" else "Выйти из группы", color = colors.error)
                }
            }
        }
    }

    @Composable
    private fun InfoRow(label: String, value: String, click: (() -> Unit)? = null) {
        Column(Modifier.fillMaxWidth().then(if (click != null) Modifier.clickable { click() } else Modifier).padding(vertical = 4.dp)) {
            Text(value, fontSize = 16.sp)
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    @Composable
    private fun UserProfile(uid: String) {
        if (Repo.people[uid]?.group == true) { GroupProfile(uid); return }
        val person = Repo.person(uid)
        val colors = MaterialTheme.colorScheme
        val clipboard = LocalClipboardManager.current
        val myId = Repo.me?.uid
        val iBlocked = Repo.me?.blocked?.contains(uid) == true
        val now by produceState(System.currentTimeMillis()) { while (true) { delay(1000); value = System.currentTimeMillis() } }
        var contactDialog by remember { mutableStateOf(false) }
        if (contactDialog && person != null) {
            var alias by remember { mutableStateOf("") }
            AlertDialog(onDismissRequest = { contactDialog = false },
                title = { Text(if (Repo.contacts.containsKey(uid)) "Имя в контактах" else "Добавить в контакты") },
                text = { Column { Field(alias, { alias = it.take(60) }, "Имя для контакта"); Spacer(Modifier.height(6.dp))
                    Text("Это имя видите только вы." + (if (Repo.contacts[uid].orEmpty().isNotBlank()) " Сейчас: " + person.name + "." else "") + " Настоящее имя: " + person.real.ifEmpty { person.name } + ". Оставьте пустым, чтобы показывать настоящее.", fontSize = 13.sp, color = colors.onSurfaceVariant) } },
                confirmButton = { TextButton(onClick = {
                    Repo.setContact(uid, alias.trim().let { if (it.isEmpty() || it == person.real) "" else it }); contactDialog = false
                }) { Text("Сохранить") } },
                dismissButton = { TextButton(onClick = { contactDialog = false }) { Text("Отмена") } })
        }
        val media = Repo.messages[uid].orEmpty().filter { it.url.isNotEmpty() }.asReversed()
        BackHandler { profile = null }
        Column(Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().background(colors.primary).statusBarsPadding().padding(bottom = 24.dp)) {
                TextButton(onClick = { profile = null }) { Text("←", fontSize = 24.sp, color = Color.White) }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.clip(CircleShape).clickable(enabled = person?.avatar.orEmpty().isNotEmpty()) { viewer = person?.avatar }) {
                        Avatar(person?.name ?: "?", 110, url = person?.avatar.orEmpty())
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(person?.name ?: "Загрузка…", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    if (person != null) {
                        val status = when {
                            uid == myId -> "Ваши заметки"
                            person.hid -> "был(а) недавно"
                            person.seen > 0 && now - person.seen < 120000 -> "в сети"
                            person.seen > 0 -> "был(а) " + (if (day(person.seen) == day(now)) "в " + clock(person.seen) else day(person.seen))
                            else -> ""
                        }
                        if (status.isNotEmpty()) Text(status, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
            if (person != null) Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (person.bio.isNotEmpty()) InfoRow("О себе", person.bio)
                if (person.bday.isNotEmpty()) InfoRow("День рождения", person.bday)
                InfoRow("Имя пользователя (нажмите, чтобы скопировать)", "@" + person.handle) {
                    clipboard.setText(AnnotatedString("@" + person.handle))
                }
                if (uid != myId && person.real.isNotEmpty() && person.real != person.name) InfoRow("Настоящее имя", person.real)
                Main("Написать сообщение", true) { open = uid; profile = null }
                if (uid != myId) {
                    OutlinedButton(onClick = { contactDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(if (Repo.contacts.containsKey(uid)) "Изменить имя в контактах" else "Добавить в контакты")
                    }
                    if (Repo.contacts.containsKey(uid)) OutlinedButton(onClick = { Repo.setContact(uid, null) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Удалить из контактов", color = colors.error)
                    }
                }
                OutlinedButton(onClick = { Repo.togglePin(uid) }, shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(if (uid in Repo.pins) "Открепить чат" else "Закрепить чат")
                }
                if (uid != myId) OutlinedButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, person.name + " — @" + person.handle + " в StyleConnect")
                    }
                    startActivity(Intent.createChooser(send, null))
                }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Поделиться контактом")
                }
                val common = Repo.people.values.filter { it.group && uid in it.members }
                if (uid != myId && common.isNotEmpty()) {
                    Text("Общие группы: " + common.size, fontWeight = FontWeight.SemiBold)
                    common.forEach { g ->
                        Row(Modifier.fillMaxWidth().clickable { open = g.uid; profile = null }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Avatar(g.name, 40)
                            Text(g.name, Modifier.padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (uid != myId) OutlinedButton(onClick = { Repo.block(uid, !iBlocked) }, shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(if (iBlocked) "Разблокировать" else "Заблокировать", color = if (iBlocked) colors.primary else colors.error)
                }
                val photos = media.filter { it.image }
                val files = media.filter { !it.image }
                if (photos.isNotEmpty()) {
                    Text("Фото: " + photos.size, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(photos, key = { it.id }) { m ->
                            val b = rememberBitmap(square(m.url, 300))
                            Box(Modifier.size(104.dp).clip(RoundedCornerShape(10.dp)).background(colors.surfaceVariant)
                                .clickable { viewer = m.url }) {
                                if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                        }
                    }
                }
                if (files.isNotEmpty()) {
                    Text("Файлы: " + files.size, fontWeight = FontWeight.SemiBold)
                    files.forEach { m ->
                        Text(m.fname, color = colors.primary, modifier = Modifier.fillMaxWidth()
                            .clickable { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(m.url))) }.padding(vertical = 4.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun MyContactRow(p: Person) {
        val colors = MaterialTheme.colorScheme
        Row(Modifier.fillMaxWidth().clickable { Repo.info = ""; open = p.uid }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.name, 46, url = p.avatar)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("@" + p.handle, fontSize = 13.sp, color = colors.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(start = 70.dp), color = colors.outlineVariant)
    }

    @Composable
    private fun Contacts() {
        var q by remember { mutableStateOf("") }
        var asked by remember { mutableStateOf<Contact?>(null) }
        val colors = MaterialTheme.colorScheme
        LaunchedEffect(contactsAllowed) { if (contactsAllowed && contacts == null) loadContacts() }
        val mine = Repo.contacts.keys.mapNotNull { Repo.person(it) }.filter { !it.group }.sortedBy { it.name.lowercase() }
        Column(Modifier.fillMaxSize().imePadding()) {
            Bar { Text("Контакты", Modifier.padding(start = 8.dp), fontSize = 21.sp, fontWeight = FontWeight.Bold) }
            if (!contactsAllowed && mine.isNotEmpty()) LazyColumn(Modifier.heightIn(max = 320.dp)) {
                item { Text("Мои контакты", Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                items(mine.size) { i -> MyContactRow(mine[i]) }
            }
            if (!contactsAllowed) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Разрешите доступ к контактам, чтобы увидеть, кто из знакомых уже в StyleConnect",
                        textAlign = TextAlign.Center, color = colors.onSurfaceVariant)
                    Main("Разрешить", true) { askContacts.launch(android.Manifest.permission.READ_CONTACTS) }
                }
            } else {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { Input(q, { q = it }, "Поиск контактов", Modifier.weight(1f), 1) }
                val list = contacts.orEmpty()
                    .filter { c -> q.isBlank() || c.name.contains(q, true) || c.phones.any { it.contains(q) } }
                    .sortedWith(compareByDescending<Contact> { c -> c.emails.any { it in registered } }
                        .thenBy { it.name.lowercase() })
                if (contacts == null) Text("Загружаю…", Modifier.padding(16.dp), color = colors.onSurfaceVariant)
                LazyColumn(Modifier.weight(1f)) {
                    if (mine.isNotEmpty()) {
                        item { Text("Мои контакты", Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                        items(mine.size) { i -> MyContactRow(mine[i]) }
                        item { Text("Из телефона", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp), color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                    }
                    items(list.size) { i ->
                        val c = list[i]
                        val uid = c.emails.firstNotNullOfOrNull { registered[it] }
                        val p = uid?.let { Repo.person(it) }
                        Row(Modifier.fillMaxWidth().clickable {
                            if (uid != null) { Repo.info = ""; open = uid } else asked = c
                        }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(c.name, 46, url = p?.avatar.orEmpty())
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(c.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (uid != null) "В StyleConnect" + (p?.handle?.let { " · @$it" } ?: "") else "Не в StyleConnect",
                                    fontSize = 13.sp, color = if (uid != null) colors.primary else colors.onSurfaceVariant)
                            }
                            if (uid == null) Text("Пригласить", color = colors.primary, fontSize = 13.sp)
                        }
                        HorizontalDivider(Modifier.padding(start = 70.dp), color = colors.outlineVariant)
                    }
                }
            }
        }
        asked?.let { c ->
            AlertDialog(
                onDismissRequest = { asked = null },
                title = { Text("Не зарегистрирован") },
                text = { Text(c.name + " не зарегистрирован в StyleConnect. Пригласить?") },
                confirmButton = { TextButton(onClick = { invite(c); asked = null }) { Text("Пригласить") } },
                dismissButton = { TextButton(onClick = { asked = null }) { Text("Отмена") } }
            )
        }
    }

    @Composable
    private fun SetHeader(t: String) =
        Text(t, Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)

    @Composable
    private fun SetRow(icon: String, title: String, sub: String = "", danger: Boolean = false, onClick: () -> Unit) {
        val c = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(icon, 24.dp, if (danger) c else MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = c, fontSize = 16.sp)
                if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    @Composable
    private fun SetSwitch(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp)
                if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }

    private fun saveUi() {
        getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("theme", themeMode).putFloat("scale", textScale).apply()
    }

    @Composable
    private fun Settings() {
        var page by remember { mutableStateOf("") }
        val colors = MaterialTheme.colorScheme
        BackHandler(enabled = page != "") { page = "" }
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (page != "") TextButton(onClick = { page = "" }) { Ico("back", 24.dp) } else Spacer(Modifier.width(12.dp))
                Text(when (page) {
                    "notif" -> "Уведомления и звук"; "privacy" -> "Конфиденциальность"; "chat" -> "Настройки чатов"
                    "data" -> "Данные и память"; "about" -> "О приложении"; "blocked" -> "Заблокированные"; else -> "Настройки"
                }, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (page) {
                    "notif" -> {
                        Text(Repo.pushStatus, Modifier.padding(20.dp), color = colors.onSurfaceVariant)
                        SetRow("bell", "Включить уведомления заново", "Если сообщения перестали приходить") { Repo.registerPush() }
                        SetRow("settings", "Системные настройки уведомлений", "Звук, вибрация, баннеры") {
                            try {
                                startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
                            } catch (_: Exception) { }
                        }
                        Text("Отключить звук отдельного чата или группы можно в его меню ⋮.", Modifier.padding(20.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                    "privacy" -> {
                        SetHeader("Кто видит мои данные")
                        SetSwitch("Скрывать «был(а) в сети»", "Остальные увидят «был(а) недавно»", Repo.hideSeen) { Repo.changeHideSeen(it) }
                        SetSwitch("Скрывать фото профиля", "Другие увидят только букву вместо фото", Repo.hideAvatar) { Repo.setFlag("hideAvatar", it) }
                        SetSwitch("Скрывать дату рождения", "Она не будет видна в вашем профиле", Repo.hideBirthday) { Repo.setFlag("hideBirthday", it) }
                        SetHeader("Сообщения")
                        SetSwitch("Не отправлять отчёт о прочтении", "Собеседники не увидят, что вы прочитали сообщение", Repo.noRead) { Repo.setFlag("noRead", it) }
                        SetSwitch("Не показывать, что я печатаю", "", Repo.noTyping) { Repo.setFlag("noTyping", it) }
                        SetSwitch("Скрывать ссылку на профиль", "При пересылке ваших сообщений на имя нельзя будет нажать", Repo.hideFwd) { Repo.setFlag("hideFwd", it) }
                        SetHeader("Безопасность")
                        var pinDialog by remember { mutableStateOf(false) }
                        var pinText by remember { mutableStateOf("") }
                        val pinSet = getSharedPreferences("ui", MODE_PRIVATE).getString("pin", "").orEmpty().isNotEmpty()
                        var pinOn by remember { mutableStateOf(pinSet) }
                        SetRow("lock", "Код-пароль", if (pinOn) "Включён: приложение просит код при входе" else "Выключен") { pinDialog = true; pinText = "" }
                        if (pinDialog) AlertDialog(
                            onDismissRequest = { pinDialog = false },
                            title = { Text("Код-пароль") },
                            text = { Column {
                                Text("Введите 4 цифры. Приложение будет спрашивать код, когда вы возвращаетесь в него.", color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                Field(pinText, { pinText = it.filter { c -> c.isDigit() }.take(4) }, "4 цифры", KeyboardType.NumberPassword)
                            } },
                            confirmButton = { TextButton(enabled = pinText.length == 4, onClick = {
                                getSharedPreferences("ui", MODE_PRIVATE).edit().putString("pin", sha(pinText)).apply()
                                pinOn = true; pinDialog = false
                            }) { Text("Сохранить") } },
                            dismissButton = { Row {
                                if (pinOn) TextButton(onClick = {
                                    getSharedPreferences("ui", MODE_PRIVATE).edit().remove("pin").apply(); pinOn = false; pinDialog = false
                                }) { Text("Отключить", color = colors.error) }
                                TextButton(onClick = { pinDialog = false }) { Text("Отмена") }
                            } }
                        )
                        SetRow("block", "Заблокированные", (Repo.me?.blocked?.size ?: 0).toString()) { page = "blocked" }
                    }
                    "blocked" -> {
                        val list = Repo.me?.blocked.orEmpty()
                        LaunchedEffect(list) { list.forEach { Repo.peek(it) } }
                        if (list.isEmpty()) Text("Нет заблокированных", Modifier.padding(20.dp), color = colors.onSurfaceVariant)
                        list.forEach { uid ->
                            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(Repo.person(uid)?.name ?: uid.take(6), Modifier.weight(1f), fontSize = 16.sp)
                                TextButton(onClick = { Repo.block(uid, false) }) { Text("Разблокировать") }
                            }
                        }
                    }
                    "chat" -> {
                        SetHeader("Тема")
                        listOf("Как в системе", "Светлая", "Тёмная").forEachIndexed { n, label ->
                            Row(Modifier.fillMaxWidth().clickable { themeMode = n; saveUi() }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = themeMode == n, onClick = { themeMode = n; saveUi() })
                                Text(label, fontSize = 16.sp)
                            }
                        }
                        SetHeader("Цвет интерфейса")
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Accents.forEachIndexed { n, a ->
                                Box(Modifier.size(40.dp).clip(CircleShape).background(a.second).clickable {
                                    accent = n; getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("accent", n).apply()
                                }, contentAlignment = Alignment.Center) { if (accent == n) Ico("check", 22.dp, Color.White) }
                            }
                        }
                        SetHeader("Фон чата")
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Walls.forEachIndexed { n, w ->
                                val dk = themeMode == 2 || (themeMode == 0 && isSystemInDarkTheme())
                                Box(Modifier.size(40.dp).clip(CircleShape).background(if (dk) w.third else w.second)
                                    .border(2.dp, if (wall == n) colors.primary else colors.outlineVariant, CircleShape).clickable {
                                        wall = n; getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("wall", n).apply()
                                    })
                            }
                        }
                        SetSwitch("Узор на фоне", "Сердечки, звёздочки и надписи", pattern) {
                            pattern = it; getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("pat", it).apply()
                        }
                        SetHeader("Размер текста")
                        Slider(value = textScale, onValueChange = { textScale = (Math.round(it * 20) / 20f) }, onValueChangeFinished = { saveUi() },
                            valueRange = 0.85f..1.3f, modifier = Modifier.padding(horizontal = 20.dp))
                        Text("Так будет выглядеть текст в приложении (" + (textScale * 100).toInt() + "%)", Modifier.padding(horizontal = 20.dp), color = colors.onSurfaceVariant)
                    }
                    "data" -> {
                        SetRow("trash", "Очистить кэш", "Временные файлы и скачанные обновления") {
                            cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            bitmaps.evictAll()
                            android.widget.Toast.makeText(this@MainActivity, "Кэш очищен", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        Text("Фото, файлы и голосовые хранятся на сервере, на телефон они загружаются при просмотре.", Modifier.padding(20.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                    "about" -> {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null, Modifier.size(88.dp).clip(RoundedCornerShape(20.dp)))
                            Spacer(Modifier.height(10.dp))
                            Text("StyleConnect", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Сборка № " + currentVersion(), color = colors.onSurfaceVariant)
                        }
                        SetRow("download", "Проверить обновления") {
                            updateChecked = 0L; checkUpdate()
                            android.widget.Toast.makeText(this@MainActivity, "Проверяю обновления…", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        Text("Сообщения хранятся на сервере проекта в открытом виде, и владелец проекта технически может их прочитать.", Modifier.padding(20.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                    else -> {
                        SetRow("bell", "Уведомления и звук", "Push, системные настройки") { page = "notif" }
                        SetRow("lock", "Конфиденциальность", "Был(а) в сети, фото, прочтение, блокировки") { page = "privacy" }
                        SetRow("chat", "Настройки чатов", "Тема, размер текста") { page = "chat" }
                        SetRow("download", "Данные и память", "Кэш") { page = "data" }
                        SetRow("info", "О приложении", "Сборка № " + currentVersion()) { page = "about" }
                        Text("Поддержать автора проекта", Modifier.fillMaxWidth().clickable {
                            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.donationalerts.com/r/zyphera_styleconnect"))) } catch (_: Exception) { }
                        }.padding(horizontal = 20.dp, vertical = 14.dp), color = Color(0xFF0A84FF), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        SetRow("logout", "Выйти", danger = true) {
                            tab = 0; open = null; profile = null; contacts = null; registered.clear(); Repo.signOut()
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ProfileTab() {
        val me = Repo.me ?: return
        var name by remember(me) { mutableStateOf(me.name) }
        var handle by remember(me) { mutableStateOf(me.handle) }
        var bio by remember(me) { mutableStateOf(me.bio) }
        var bday by remember(me) { mutableStateOf(me.bday) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                if (!Cloud.ready) Repo.info = "Загрузка фото пока не настроена"
                else {
                    Repo.info = "Загружаю…"
                    Cloud.upload(this@MainActivity, uri) { r, err ->
                        if (r == null || !r.image) Repo.info = err ?: "Выберите фото"
                        else Repo.setAvatar(r.url)
                    }
                }
            }
        }
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary)
                .statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.clip(CircleShape).clickable { picker.launch("image/*") }) { Avatar(me.name, 96, url = me.avatar) }
                Spacer(Modifier.height(12.dp))
                Text(me.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("@" + me.handle, color = Color.White.copy(alpha = 0.8f))
                TextButton(onClick = { picker.launch("image/*") }) { Text("Сменить фото", color = Color.White) }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("О вас", Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Field(name, { name = it.take(60) }, "Имя")
                Field(handle, { handle = it.take(21) }, "@имя")
                Field(bio, { bio = it.take(140) }, "О себе")
                Field(bday, { bday = it.take(10) }, "Дата рождения (ДД.ММ.ГГГГ)")
                Main("Сохранить", name.isNotBlank() && handle.isNotBlank()) { Repo.updateProfile(name, handle, bio, bday) }
                if (Repo.info.isNotEmpty()) Text(Repo.info, textAlign = TextAlign.Center)
            }
        }
    }

    @Composable
    private fun rememberBitmap(url: String): android.graphics.Bitmap? {
        val bitmap by produceState<android.graphics.Bitmap?>(if (url.isEmpty()) null else bitmaps.get(url), url) {
            if (value == null && url.isNotEmpty()) value = withContext(Dispatchers.IO) {
                try {
                    URL(url).openStream().use { BitmapFactory.decodeStream(it) }?.also { bitmaps.put(url, it) }
                } catch (_: Exception) { null }
            }
        }
        return bitmap
    }

    @Composable
    private fun Avatar(name: String, size: Int, color: Color = Color(AvatarColors[(name.hashCode() and 0x7fffffff) % AvatarColors.size]),
                       url: String = "") {
        val bmp = rememberBitmap(if (url.isEmpty()) "" else square(url, size * 3))
        Box(Modifier.size(size.dp).clip(CircleShape).background(color), Alignment.Center) {
            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(name.take(1).uppercase(), color = Color.White,
                fontSize = (size / 2.3f).sp, fontWeight = FontWeight.Bold)
        }
    }

    @Composable
    private fun Bar(content: @Composable RowScope.() -> Unit) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 60.dp).padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }

    private fun addStory(uri: Uri) {
        if (!Cloud.ready) { Repo.info = "Загрузка файлов пока не настроена"; return }
        Repo.info = "Загружаю историю…"
        Cloud.upload(this, uri) { r, err ->
            if (r == null) Repo.info = err ?: "Не удалось загрузить"
            else { Repo.info = ""; Stories.post(r.url, !r.image) }
        }
    }

    @Composable
    private fun StoriesBar() {
        val me = Repo.me ?: return
        val colors = MaterialTheme.colorScheme
        var chooser by remember { mutableStateOf(false) }
        val pickImg = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) addStory(uri) }
        val pickVid = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) addStory(uri) }
        val mine = Stories.active(me.uid)
        val others = Stories.items.keys.filter { it != me.uid && Stories.active(it).isNotEmpty() }
            .sortedWith(compareByDescending<String> { u -> Stories.active(u).any { me.uid !in it.views } }
                .thenByDescending { u -> Stories.active(u).last().time })
        LazyRow(Modifier.padding(bottom = 4.dp), contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "my-story") {
                Column(Modifier.width(64.dp).clickable { if (mine.isEmpty()) chooser = true else storyView = me.uid }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        Box(Modifier.size(58.dp).border(2.dp, if (mine.isEmpty()) colors.outlineVariant else colors.primary, CircleShape).padding(3.dp)) {
                            Avatar(me.name, 52, url = me.avatar)
                        }
                        Box(Modifier.align(Alignment.BottomEnd).size(22.dp).background(colors.primary, CircleShape)
                            .clickable { chooser = true }, Alignment.Center) { Ico("plus", 14.dp, colors.onPrimary) }
                    }
                    Text("Моя", fontSize = 12.sp, maxLines = 1, color = colors.onSurfaceVariant)
                }
            }
            items(others, key = { "st-$it" }) { u ->
                val p = Repo.person(u)
                val unseen = Stories.active(u).any { me.uid !in it.views }
                Column(Modifier.width(64.dp).clickable { storyView = u }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).border(2.dp, if (unseen) colors.primary else colors.outlineVariant, CircleShape).padding(3.dp)) {
                        Avatar(p?.name ?: "?", 52, url = p?.avatar ?: "")
                    }
                    Text(p?.name ?: "…", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
                }
            }
        }
        if (chooser) AlertDialog(onDismissRequest = { chooser = false },
            title = { Text("Новая история") },
            text = { Text("История видна всем в приложении 24 часа. Файл до 10 МБ.") },
            confirmButton = { TextButton(onClick = { chooser = false; pickImg.launch("image/*") }) { Text("Фото") } },
            dismissButton = { TextButton(onClick = { chooser = false; pickVid.launch("video/*") }) { Text("Видео") } })
    }

    @Composable
    private fun StoryViewer(uid: String) {
        val me = Repo.me ?: return
        val list = Stories.active(uid)
        if (list.isEmpty()) { LaunchedEffect(Unit) { storyView = null }; return }
        BackHandler { storyView = null }
        var idx by remember(uid) { mutableIntStateOf(list.indexOfFirst { me.uid !in it.views }.coerceAtLeast(0)) }
        if (idx >= list.size) idx = list.size - 1
        val s = list[idx]
        val mineStory = uid == me.uid
        var progress by remember(s.id) { mutableFloatStateOf(0f) }
        var paused by remember { mutableStateOf(false) }
        var showViews by remember { mutableStateOf(false) }
        var typing by remember { mutableStateOf(false) }
        var reply by remember(s.id) { mutableStateOf("") }
        val videoRef = remember(s.id) { arrayOfNulls<android.widget.VideoView>(1) }
        fun next() { if (idx < list.size - 1) idx++ else storyView = null }
        fun prev() { if (idx > 0) idx-- }
        LaunchedEffect(s.id) {
            Stories.view(s)
            progress = 0f
            if (!s.video) {
                while (progress < 1f) { delay(50); if (!paused && !showViews && !typing) progress += 50f / 5000f }
                next()
            } else {
                while (true) {
                    delay(100)
                    val v = videoRef[0]
                    if (v != null && v.duration > 0) progress = v.currentPosition / v.duration.toFloat()
                }
            }
        }
        LaunchedEffect(paused, showViews, typing) { videoRef[0]?.let { if (paused || showViews || typing) it.pause() else it.start() } }
        val p = if (mineStory) me else Repo.person(uid)
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (s.video) {
                androidx.compose.ui.viewinterop.AndroidView(factory = { ctx ->
                    android.widget.VideoView(ctx).apply {
                        setVideoURI(Uri.parse(s.url))
                        setOnPreparedListener { start() }
                        setOnCompletionListener { next() }
                        videoRef[0] = this
                    }
                }, modifier = Modifier.fillMaxSize())
            } else {
                val b = rememberBitmap(s.url.replace("/upload/", "/upload/w_1080,q_auto/"))
                if (b == null) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
                else Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
            Box(Modifier.fillMaxSize().pointerInput(s.id) {
                detectTapGestures(
                    onPress = { paused = true; tryAwaitRelease(); paused = false },
                    onTap = { o -> if (o.x < size.width / 3f) prev() else next() })
            })
            Column(Modifier.align(Alignment.TopStart).fillMaxWidth().statusBarsPadding().padding(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    list.forEachIndexed { i, _ ->
                        Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color(0x55FFFFFF))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(if (i < idx) 1f else if (i == idx) progress.coerceIn(0f, 1f) else 0f).background(Color.White))
                        }
                    }
                }
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p?.name ?: "?", 36, url = p?.avatar ?: "")
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(if (mineStory) "Моя история" else p?.name ?: "…", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(clock(s.time), color = Color(0xCCFFFFFF), fontSize = 12.sp)
                    }
                    TextButton(onClick = { storyView = null }) { Ico("close", 26.dp, Color.White) }
                }
            }
            if (mineStory) Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showViews = true }, modifier = Modifier.weight(1f)) {
                    Ico("eye", 20.dp, Color.White); Spacer(Modifier.width(6.dp)); Text("Просмотры: " + s.views.size + "  ♥ " + s.likes.size, color = Color.White)
                }
                TextButton(onClick = { Stories.delete(s) }) { Ico("trash", 22.dp, Color.White) }
            } else Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().navigationBarsPadding().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0x66000000)).padding(horizontal = 14.dp, vertical = 4.dp)) {
                    Input(reply, { reply = it }, "Ответить на историю…", Modifier.fillMaxWidth().onFocusChanged { typing = it.isFocused }, 1)
                }
                if (reply.isNotBlank()) TextButton(onClick = {
                    Repo.sendStoryReply(uid, reply.trim(), s.video); reply = ""; typing = false; Repo.info = ""; next()
                }) { Ico("send", 26.dp, Color.White) }
                val liked = me.uid in s.likes
                TextButton(onClick = { Stories.like(s, !liked) }) {
                    Text("♥", color = if (liked) Color(0xFFFF4D6D) else Color(0x99FFFFFF), fontSize = 30.sp)
                }
            }
        }
        if (showViews) AlertDialog(onDismissRequest = { showViews = false },
            title = { Text("Просмотры") },
            text = { Column { if (s.views.isEmpty()) Text("Пока никто не смотрел") else s.views.forEach { u -> Repo.peek(u); Text((Repo.person(u)?.name ?: "…") + (if (u in s.likes) "  ♥" else ""), Modifier.padding(vertical = 4.dp)) } } },
            confirmButton = { TextButton(onClick = { showViews = false }) { Text("Закрыть") } })
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun Chats() {
        var search by remember { mutableStateOf("") }
        var folder by remember { mutableIntStateOf(0) }
        var creating by remember { mutableStateOf(false) }
        var joining by remember { mutableStateOf(false) }
        var joinText by remember { mutableStateOf("") }
        val me = Repo.me ?: return
        val colors = MaterialTheme.colorScheme
        LaunchedEffect(Unit) { checkUpdate() }
        val q = search.trim().lowercase().removePrefix("@")
        val list = Repo.people.values
            .filter { p -> q.isEmpty() || p.name.lowercase().contains(q) || p.real.lowercase().contains(q) || p.handle.contains(q) }
            .filter { p -> q.isNotEmpty() || when (folder) {
                1 -> !p.group
                2 -> p.group && !p.channel
                3 -> p.channel
                4 -> (if (p.group) Repo.groupUnread(p.uid) else Repo.messages[p.uid].orEmpty().count { !it.mine && it.status != "read" }) > 0
                else -> true
            } }
            .sortedWith(compareByDescending<Person> { it.uid in Repo.pins }
                .thenByDescending { Repo.messages[it.uid]?.lastOrNull()?.time ?: 0L })
        val hits = if (q.length < 2) emptyList() else Repo.people.values.flatMap { p ->
            Repo.messages[p.uid].orEmpty().filter { it.text.lowercase().contains(q) }.map { p to it }
        }.sortedByDescending { it.second.time }.take(40)
        Column(Modifier.fillMaxSize().imePadding()) {
            Bar {
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text("StyleConnect", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("@" + me.handle, fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
                TextButton(onClick = { joining = true }) { Ico("link", 24.dp, colors.primary) }
                TextButton(onClick = { creating = true }) { Ico("users", 26.dp, colors.primary) }
            }
            updateUrl?.let { u ->
                Row(Modifier.fillMaxWidth().background(colors.primary).clickable { openUpdate(u) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Ico("download", 20.dp, colors.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Доступна новая версия", Modifier.weight(1f), color = colors.onPrimary, fontWeight = FontWeight.SemiBold)
                    Text(updateStatus.ifEmpty { "Обновить" }, color = colors.onPrimary)
                }
            }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Input(search, { search = it }, "Поиск", Modifier.weight(1f), 1)
                if (search.isNotBlank()) TextButton(onClick = {
                    Repo.find(search) { search = ""; open = it }
                }) { Text("Найти") }
            }
            StoriesBar()
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Все", "Личные", "Группы", "Каналы", "Новые").forEachIndexed { i, t ->
                    Text(t, Modifier.clip(CircleShape).background(if (folder == i) colors.primary else colors.surfaceVariant)
                        .clickable { folder = i }.padding(horizontal = 14.dp, vertical = 6.dp),
                        color = if (folder == i) colors.onPrimary else colors.onSurfaceVariant, fontSize = 14.sp)
                }
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, Modifier.padding(horizontal = 16.dp), color = colors.onSurfaceVariant)
            if (q.isEmpty() && list.all { it.uid == me.uid }) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp)) {
                    Box(Modifier.size(120.dp).background(colors.surfaceVariant, CircleShape), Alignment.Center) {
                        Ico("chat", 56.dp, colors.onSurfaceVariant)
                    }
                    Text("Тут пока ничего нет", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Найдите друга по @имени", color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            } else LazyColumn(Modifier.weight(1f)) {
                if (q.isNotEmpty()) item(key = "h-chats") {
                    Text("Чаты и контакты", Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp), color = colors.primary,
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (list.isEmpty()) Text("Среди ваших чатов нет совпадений", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = colors.onSurfaceVariant)
                }
                items(list, key = { it.uid }) { p ->
                    val history = Repo.messages[p.uid].orEmpty()
                    val last = history.lastOrNull()
                    val unread = if (p.group) Repo.groupUnread(p.uid) else history.count { !it.mine && it.status != "read" }
                    Row(Modifier.fillMaxWidth().combinedClickable(onClick = { Repo.info = ""; open = p.uid }, onLongClick = { Repo.togglePin(p.uid) })
                        .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name, 54, url = p.avatar)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (p.uid in Repo.pins) { Ico("pin", 14.dp, colors.primary); Spacer(Modifier.width(4.dp)) }
                                if (p.uid in Repo.muted) { Ico("bellOff", 14.dp, colors.onSurfaceVariant); Spacer(Modifier.width(4.dp)) }
                                if (last != null) Text(clock(last.time), fontSize = 12.sp, color = colors.onSurfaceVariant)
                            }
                            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(last?.let { (if (p.group) (if (it.mine) "Вы" else Repo.person(it.from)?.name.orEmpty()) + ": " else "") + preview(it) }
                                    ?: (if (p.channel) "Канал" else if (p.group) "Группа" else "@" + p.handle), Modifier.weight(1f), fontSize = 15.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
                                if (p.group && Repo.groupMentions(p.uid) > 0) Text("@", color = colors.onPrimary, fontSize = 12.sp,
                                    modifier = Modifier.padding(end = 4.dp).background(colors.primary, CircleShape)
                                        .padding(horizontal = 7.dp, vertical = 2.dp))
                                if (unread > 0) Text(unread.toString(), color = colors.onPrimary, fontSize = 12.sp,
                                    modifier = Modifier.background(colors.primary, CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(start = 78.dp), color = colors.outlineVariant)
                }
                if (q.matches(Regex("[a-z0-9_]{3,20}"))) {
                    item(key = "h-global") {
                        Text("Глобальный поиск", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp), color = colors.primary,
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().clickable { Repo.find(q) { search = ""; open = it } }
                            .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).background(colors.surfaceVariant, CircleShape), Alignment.Center) { Ico("search", 22.dp, colors.onSurfaceVariant) }
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("@" + q, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Text("Найти человека по имени пользователя", color = colors.onSurfaceVariant, fontSize = 14.sp)
                            }
                        }
                    }
                }
                if (hits.isNotEmpty()) {
                    item(key = "h-msgs") {
                        Text("Сообщения", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp), color = colors.primary,
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    items(hits.size, key = { "hit-" + hits[it].first.uid + hits[it].second.id }) { i ->
                        val (p, m) = hits[i]
                        val flat = m.text.replace("\n", " ")
                        val at = (flat.lowercase().indexOf(q) - 18).coerceAtLeast(0)
                        val snip = (if (at > 0) "…" else "") + flat.substring(at).take(90)
                        val from = snip.lowercase().indexOf(q)
                        val ann = androidx.compose.ui.text.buildAnnotatedString {
                            append(snip)
                            if (from >= 0) addStyle(androidx.compose.ui.text.SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold), from, from + q.length)
                        }
                        Row(Modifier.fillMaxWidth().clickable { Repo.info = ""; open = p.uid }
                            .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(p.name, 46, url = p.avatar)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Row {
                                    Text(p.name, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(clock(m.time), fontSize = 12.sp, color = colors.onSurfaceVariant)
                                }
                                Text(ann, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 70.dp), color = colors.outlineVariant)
                    }
                }
            }
        }
        val newUrl = updateUrl
        if (updateAsk && newUrl != null) AlertDialog(
            onDismissRequest = { updateAsk = false },
            title = { Text("Доступна новая версия") },
            text = { Text("Приложение скачает обновление и предложит установить его. Подтвердите установку, затем откройте StyleConnect. Чаты сохранятся.") },
            confirmButton = { TextButton(onClick = { openUpdate(newUrl); updateAsk = false }) { Text("Обновить") } },
            dismissButton = { TextButton(onClick = { updateAsk = false }) { Text("Позже") } }
        )
        if (joining) AlertDialog(
            onDismissRequest = { joining = false },
            title = { Text("Вступить в группу") },
            text = { Column {
                Text("Вставьте ссылку-приглашение, которую прислал админ группы.", color = colors.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Field(joinText, { joinText = it }, "sc-join:…")
            } },
            confirmButton = { TextButton(enabled = joinText.isNotBlank(), onClick = {
                Repo.joinByCode(joinText) { open = it }; joining = false; joinText = ""
            }) { Text("Вступить") } },
            dismissButton = { TextButton(onClick = { joining = false }) { Text("Отмена") } }
        )
        if (creating) {
            var title by remember { mutableStateOf("") }
            var chosen by remember { mutableStateOf(setOf<String>()) }
            var isChannel by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { creating = false },
                title = { Text(if (isChannel) "Новый канал" else "Новая группа") },
                text = {
                    Column {
                        Field(title, { title = it.take(60) }, "Название")
                        Row(Modifier.fillMaxWidth().clickable { isChannel = !isChannel }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isChannel, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Канал (пишут только админы)")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(if (isChannel) "Подписчики" else "Участники", color = colors.onSurfaceVariant)
                        LazyColumn(Modifier.heightIn(max = 240.dp)) {
                            items(Repo.people.values.filter { !it.group && it.uid != me.uid }.toList(), key = { it.uid }) { p ->
                                Row(Modifier.fillMaxWidth().clickable {
                                    chosen = if (p.uid in chosen) chosen - p.uid else chosen + p.uid
                                }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = p.uid in chosen, onCheckedChange = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(p.name)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = title.isNotBlank(), onClick = {
                        Repo.createGroup(title, chosen.toList(), isChannel) { open = it }
                        creating = false
                    }) { Text("Создать") }
                },
                dismissButton = { TextButton(onClick = { creating = false }) { Text("Отмена") } }
            )
        }
    }

    @Composable
    private fun Chat(other: String) {
        var draft by remember(other) { mutableStateOf("") }
        var selected by remember(other) { mutableStateOf<Message?>(null) }
        var replying by remember(other) { mutableStateOf<Message?>(null) }
        var editing by remember(other) { mutableStateOf<Message?>(null) }
        var emojiPanel by remember(other) { mutableStateOf(false) }
        var stickerTab by remember(other) { mutableStateOf(false) }
        var searching by remember(other) { mutableStateOf(false) }
        var needle by remember(other) { mutableStateOf("") }
        var menuOpen by remember(other) { mutableStateOf(false) }
        var forwarding by remember(other) { mutableStateOf<Message?>(null) }
        var confirmClear by remember(other) { mutableStateOf(false) }
        var pollDialog by remember { mutableStateOf(false) }
        val circleCam = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            val u = r.data?.data
            if (r.resultCode == RESULT_OK && u != null) {
                var secs = 0
                try {
                    val mr = android.media.MediaMetadataRetriever(); mr.setDataSource(this@MainActivity, u)
                    secs = ((mr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000).toInt()
                    mr.release()
                } catch (_: Exception) { }
                Repo.info = "Отправляю кружок…"
                Cloud.upload(this@MainActivity, u, "circle.mp4", "video/mp4") { res, err ->
                    if (res == null) Repo.info = err ?: "Не удалось отправить"
                    else { Repo.info = ""; Repo.sendCircle(other, res.url, secs) }
                }
            }
        }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                if (!Cloud.ready) Repo.info = "Загрузка файлов пока не настроена"
                else {
                    Repo.info = "Загружаю…"
                    Cloud.upload(this@MainActivity, uri) { r, err ->
                        if (r == null) Repo.info = err ?: "Не удалось загрузить"
                        else { Repo.info = ""; Repo.sendFile(other, r.url, r.name, r.image, "") }
                    }
                }
            }
        }
        val clipboard = LocalClipboardManager.current
        val person = Repo.people[other]
        val myId = Repo.me?.uid
        val iBlocked = Repo.me?.blocked?.contains(other) == true
        val blockedMe = myId != null && person?.blocked?.contains(myId) == true
        val now by produceState(System.currentTimeMillis()) { while (true) { delay(1000); value = System.currentTimeMillis() } }
        val history = Repo.messages[other].orEmpty()
            .filter { !searching || needle.isBlank() || it.text.contains(needle.trim(), ignoreCase = true) }.asReversed()
        val mutedHere = other in Repo.muted
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        val colors = MaterialTheme.colorScheme
        val wallpaper = Walls[wall.coerceIn(0, Walls.lastIndex)].let { if (themeMode == 2 || (themeMode == 0 && isSystemInDarkTheme())) it.third else it.second }
        if (pollDialog) {
            var pq by remember { mutableStateOf("") }
            val po = remember { mutableStateListOf("", "", "", "") }
            AlertDialog(
                onDismissRequest = { pollDialog = false },
                title = { Text("Новый опрос") },
                text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                    Field(pq, { pq = it.take(200) }, "Вопрос")
                    Spacer(Modifier.height(6.dp))
                    po.forEachIndexed { i, v -> Field(v, { po[i] = it.take(80) }, "Вариант " + (i + 1)); Spacer(Modifier.height(4.dp)) }
                    if (po.size < 8) TextButton(onClick = { po.add("") }) { Text("+ Добавить вариант") }
                } },
                confirmButton = { TextButton(enabled = pq.isNotBlank() && po.count { it.isNotBlank() } >= 2, onClick = {
                    Repo.sendPoll(other, pq.trim(), po.map { it.trim() }.filter { it.isNotEmpty() }); pollDialog = false
                }) { Text("Отправить") } },
                dismissButton = { TextButton(onClick = { pollDialog = false }) { Text("Отмена") } }
            )
        }
        BackHandler { open = null }
        val darkWall = themeMode == 2 || (themeMode == 0 && isSystemInDarkTheme())
        Column(Modifier.fillMaxSize().background(wallpaper).drawBehind { if (pattern) drawChatPattern(darkWall) }.imePadding()) {
            Bar {
                TextButton(onClick = { open = null }) { Text("←", fontSize = 24.sp) }
                Row(Modifier.weight(1f).clickable(enabled = person != null) { profile = other },
                    verticalAlignment = Alignment.CenterVertically) {
                Avatar(person?.name ?: "?", 42, url = person?.avatar.orEmpty())
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(person?.name ?: "Загрузка…", fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (person != null) {
                        val typingNow = now - (Repo.typing[other] ?: 0L) < 5000
                        val status = when {
                            person.group -> person.members.size.toString() + (if (person.channel) " подписчиков" else " участников")
                            other == myId -> "Ваши заметки"
                            typingNow -> "печатает…"
                            person.hid -> "был(а) недавно"
                            person.seen > 0 && now - person.seen < 120000 -> "в сети"
                            person.seen > 0 -> "был(а) " + (if (day(person.seen) == day(now)) "в " + clock(person.seen) else day(person.seen))
                            else -> "@" + person.handle
                        }
                        Text(status, fontSize = 13.sp, color = if (typingNow || status == "в сети") colors.primary else colors.onSurfaceVariant)
                    }
                }
                }
                if (person != null && other != myId && !person.group && !iBlocked && !blockedMe) {
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { withCallPerms(false) { Calls.place(other, false) } }, Alignment.Center) { Ico("phone", 22.dp, colors.primary) }
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { withCallPerms(true) { Calls.place(other, true) } }, Alignment.Center) { Ico("video", 24.dp, colors.primary) }
                }
                Box {
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { menuOpen = true }, Alignment.Center) { Text("⋮", fontSize = 22.sp) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (person != null && other != myId && !person.group) DropdownMenuItem(
                            text = { Text(if (iBlocked) "Разблокировать" else "Заблокировать", color = if (iBlocked) colors.primary else colors.error) },
                            leadingIcon = { Ico("block", 20.dp, if (iBlocked) colors.primary else colors.error) },
                            onClick = { menuOpen = false; Repo.block(other, !iBlocked) })
                        if (person?.group != true || Repo.can(other, "poll")) DropdownMenuItem(text = { Text("Создать опрос") }, leadingIcon = { Ico("star", 20.dp) },
                            onClick = { menuOpen = false; pollDialog = true })
                        DropdownMenuItem(text = { Text("Поиск по сообщениям") }, leadingIcon = { Ico("search", 20.dp) },
                            onClick = { menuOpen = false; searching = true })
                        DropdownMenuItem(text = { Text(if (mutedHere) "Включить звук" else "Отключить звук") },
                            leadingIcon = { Ico(if (mutedHere) "bell" else "bellOff", 20.dp) },
                            onClick = { menuOpen = false; Repo.toggleMute(other) })
                        if (person?.group == true && Repo.canInvite(other)) {
                            DropdownMenuItem(text = { Text("Ссылка-приглашение") }, leadingIcon = { Ico("link", 20.dp) }, onClick = {
                                menuOpen = false
                                Repo.makeInvite(other) {
                                    clipboard.setText(AnnotatedString(it))
                                    android.widget.Toast.makeText(this@MainActivity, "Ссылка скопирована — отправьте её другу", android.widget.Toast.LENGTH_LONG).show()
                                }
                            })
                            DropdownMenuItem(text = { Text("Сбросить ссылку") }, onClick = {
                                menuOpen = false
                                Repo.resetInvite(other) {
                                    clipboard.setText(AnnotatedString(it))
                                    android.widget.Toast.makeText(this@MainActivity, "Новая ссылка скопирована, старая не работает", android.widget.Toast.LENGTH_LONG).show()
                                }
                            })
                        }
                        DropdownMenuItem(text = { Text("Очистить историю", color = colors.error) },
                            onClick = { menuOpen = false; confirmClear = true })
                    }
                }
            }
            if (searching) Row(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Input(needle, { needle = it }, "Поиск по сообщениям", Modifier.weight(1f), 1)
                TextButton(onClick = { searching = false; needle = "" }) { Ico("close", 20.dp) }
            }
            Repo.pinned[other]?.let { pin ->
                Row(Modifier.fillMaxWidth().background(colors.surface).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico("pin", 16.dp, colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(pin.second, Modifier.weight(1f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { Repo.pinMessage(other, null) }) { Ico("close", 20.dp) }
                }
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 16.dp))
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            LaunchedEffect(history.firstOrNull()?.id) {
                val f = history.firstOrNull()
                if (f != null && (f.mine || listState.firstVisibleItemIndex <= 2)) listState.animateScrollToItem(0)
            }
            var jumpReq by remember { mutableStateOf<String?>(null) }
            var flashId by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(jumpReq) {
                val rid = jumpReq ?: return@LaunchedEffect
                val src = history.firstOrNull { it.id == rid }
                val idx = history.indexOfFirst { it.id == rid }.takeIf { it >= 0 }
                    ?: src?.let { s -> history.indexOfFirst { it.replyId.isEmpty() && it.id != s.id && it.text.isNotEmpty() && s.replyText.removeSuffix("…").startsWith(it.text.take(40)) } }?.takeIf { it >= 0 }
                if (idx == null) {
                    android.widget.Toast.makeText(this@MainActivity, "Сообщение не найдено", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) listState.animateScrollToItem(idx)
                    flashId = history[idx].id
                    kotlinx.coroutines.delay(1400)
                    flashId = null
                }
                jumpReq = null
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 8.dp), state = listState, reverseLayout = true) {
                items(history.size, key = { history[it].id }) { i ->
                    val m = history[i]
                    val older = history.getOrNull(i + 1)
                    val flashBg by androidx.compose.animation.animateColorAsState(
                        if (flashId == m.id) colors.primary.copy(alpha = 0.28f) else Color.Transparent, label = "flash")
                    Column(Modifier.fillMaxWidth().background(flashBg)) {
                        if (older == null || day(older.time) != day(m.time))
                            Text(day(m.time), Modifier.align(Alignment.CenterHorizontally).padding(8.dp)
                                .background(colors.surface, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
                                fontSize = 12.sp, color = colors.onSurfaceVariant)
                        val swipe = remember(m.id) { mutableFloatStateOf(0f) }
                        var dragging by remember(m.id) { mutableStateOf(false) }
                        val thr = with(androidx.compose.ui.platform.LocalDensity.current) { 64.dp.toPx() }
                        val shownDx by androidx.compose.animation.core.animateFloatAsState(swipe.floatValue,
                            if (dragging) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(), label = "swipe")
                        Box(Modifier.fillMaxWidth().pointerInput(m.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragging = true },
                                onDragEnd = {
                                    dragging = false
                                    if (swipe.floatValue <= -thr) {
                                        replying = m; editing = null
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    }
                                    swipe.floatValue = 0f
                                },
                                onDragCancel = { dragging = false; swipe.floatValue = 0f }
                            ) { _, amount ->
                                swipe.floatValue = (swipe.floatValue + amount).coerceIn(-thr * 1.4f, 0f)
                            }
                        }) {
                            Box(Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).graphicsLayer(alpha = (-shownDx / thr).coerceIn(0f, 1f))) {
                                Box(Modifier.size(32.dp).background(colors.primary.copy(alpha = 0.2f), CircleShape), Alignment.Center) { Ico("reply", 18.dp, colors.primary) }
                            }
                            Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(shownDx.toInt(), 0) }) {
                                Bubble(m, if (person?.group == true && !m.mine) (Repo.person(m.from)?.name ?: "…") else null,
                                    onReact = { e -> Repo.react(other, m.id, e) },
                                    onReply = { jumpReq = if (m.replyId.isNotEmpty()) m.replyId else m.id }) { selected = m }
                            }
                        }
                    }
                }
                if (Repo.canMore(other)) item(key = "load-more") {
                    LaunchedEffect(Unit) { Repo.loadMore(other) }
                    Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
                }
            }
            if (person?.group == true) {
                val w = draft.substringAfterLast(' ').substringAfterLast('\n')
                if (w.startsWith("@")) {
                    val q = w.drop(1).lowercase()
                    val cands = person.members.mapNotNull { Repo.person(it) }
                        .filter { it.uid != myId && it.handle.isNotEmpty() && it.handle.startsWith(q) }.take(4)
                    if (cands.isNotEmpty()) Row(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 8.dp)) {
                        cands.forEach { c -> TextButton(onClick = { draft = draft.dropLast(w.length) + "@" + c.handle + " " }) { Text("@" + c.handle) } }
                    }
                }
            }
            if (iBlocked || blockedMe) Text(
                if (iBlocked) "Вы заблокировали этого пользователя" else "Пользователь ограничил сообщения",
                Modifier.fillMaxWidth().background(colors.surface).padding(8.dp),
                textAlign = TextAlign.Center, color = colors.onSurfaceVariant)
            val context = editing ?: replying
            if (context != null) Surface(color = colors.surface) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico(if (editing != null) "edit" else "reply", 18.dp, colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(Repo.previewText(context), Modifier.weight(1f), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, color = colors.primary)
                    TextButton(onClick = {
                        if (editing != null) draft = ""
                        editing = null; replying = null
                    }) { Ico("close", 20.dp) }
                }
            }
            val readOnly = person?.group == true && !Repo.can(other, "send")
            if (readOnly) Text(if (person?.channel == true) "Писать в канал могут только админы" else "Администратор ограничил отправку сообщений", Modifier.fillMaxWidth().background(colors.surface)
                .navigationBarsPadding().padding(16.dp), textAlign = TextAlign.Center, color = colors.onSurfaceVariant)
            else Surface(color = colors.surface) {
                Row(Modifier.fillMaxWidth().then(if (emojiPanel) Modifier else Modifier.navigationBarsPadding()).padding(8.dp),
                    verticalAlignment = Alignment.Bottom) {
                    if (recording) RecBar(Modifier.weight(1f).align(Alignment.CenterVertically)) else {
                    TextButton(onClick = { picker.launch("*/*") }, enabled = !iBlocked && !blockedMe && (person?.group != true || Repo.can(other, "media"))) { Ico("attach", 24.dp, colors.onSurfaceVariant) }
                    TextButton(onClick = { emojiPanel = !emojiPanel }) { Ico(if (emojiPanel) "close" else "smile", 24.dp, colors.onSurfaceVariant) }
                    Input(draft, { draft = it.take(4000); if (it.isNotEmpty()) Repo.typing(other) }, "Сообщение", Modifier.weight(1f), 5)
                    }
                    Spacer(Modifier.width(8.dp))
                    val ready = person != null && draft.isNotBlank() && !iBlocked && !blockedMe
                    val canRecord = person != null && draft.isBlank() && editing == null && !iBlocked && !blockedMe && (person.group != true || Repo.can(other, "media"))
                    val active = ready || canRecord || recording
                    if (canRecord) TextButton(onClick = {
                        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) askCam.launch(android.Manifest.permission.CAMERA)
                        else circleCam.launch(Intent(android.provider.MediaStore.ACTION_VIDEO_CAPTURE)
                            .putExtra(android.provider.MediaStore.EXTRA_DURATION_LIMIT, 30)
                            .putExtra(android.provider.MediaStore.EXTRA_VIDEO_QUALITY, 0))
                    }) { Ico("camera", 24.dp, colors.onSurfaceVariant) }
                    val cancelPx = with(androidx.compose.ui.platform.LocalDensity.current) { 110.dp.toPx() }
                    Box(Modifier.graphicsLayer { val k = if (recording) 1.4f else 1f; scaleX = k; scaleY = k }
                        .size(52.dp).clip(CircleShape)
                        .background(if (active) colors.primary else colors.surfaceVariant)
                        .pointerInput(canRecord, ready, other, draft, editing, replying) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                if (canRecord) {
                                    startRecording()
                                    val t0 = System.currentTimeMillis()
                                    var cancelled = false
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        recDx = (ch.position.x - down.position.x).coerceAtMost(0f)
                                        if (recDx < -cancelPx) { cancelled = true; break }
                                    }
                                    recDx = 0f
                                    val held = System.currentTimeMillis() - t0
                                    if (cancelled) stopRecording(null)
                                    else if (held < 500) {
                                        stopRecording(null)
                                        android.widget.Toast.makeText(this@MainActivity, "Удерживайте кнопку, чтобы записать голосовое", android.widget.Toast.LENGTH_SHORT).show()
                                    } else stopRecording(other)
                                } else if (ready) {
                                    val up = waitForUpOrCancellation()
                                    if (up != null) {
                                        val edit = editing
                                        val done = if (edit != null) Repo.edit(other, edit.id, draft.trim())
                                            else Repo.send(other, draft.trim(), replying)
                                        if (done) { draft = ""; editing = null; replying = null }
                                    }
                                }
                            }
                        },
                        contentAlignment = Alignment.Center) {
                        Ico(if (draft.isBlank() && editing == null) "mic" else "send", 24.dp,
                            if (active) colors.onPrimary else colors.onSurfaceVariant)
                    }
                }
            }
            if (emojiPanel && !readOnly) Surface(color = colors.surface) {
                Column(Modifier.navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { stickerTab = false }, Modifier.weight(1f)) {
                        Text("Эмодзи", fontWeight = if (!stickerTab) FontWeight.Bold else FontWeight.Normal) }
                    TextButton(onClick = { stickerTab = true }, Modifier.weight(1f)) {
                        Text("Стикеры", fontWeight = if (stickerTab) FontWeight.Bold else FontWeight.Normal) }
                }
                if (stickerTab) LazyColumn(Modifier.fillMaxWidth().height(200.dp)) {
                    items(Stickers.chunked(4)) { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            line.forEach { st ->
                                Text(st, Modifier.clickable { Repo.send(other, st, null); emojiPanel = false }.padding(10.dp),
                                    fontSize = 44.sp)
                            }
                        }
                    }
                } else LazyColumn(Modifier.fillMaxWidth().height(180.dp)) {
                    items(Emojis.chunked(8)) { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            line.forEach { emoji ->
                                Text(emoji, Modifier.clickable { draft = (draft + emoji).take(4000) }.padding(7.dp),
                                    fontSize = 24.sp)
                            }
                        }
                    }
                }
                }
            }
        }
        if (confirmClear) AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Очистить историю?") },
            text = { Text("Сообщения исчезнут только у вас. У собеседника всё останется.") },
            confirmButton = { TextButton(onClick = { Repo.clearHistory(other); confirmClear = false }) {
                Text("Очистить", color = colors.error) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Отмена") } }
        )
        forwarding?.let { fm ->
            AlertDialog(
                onDismissRequest = { forwarding = null },
                title = { Text("Переслать в…") },
                text = {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(Repo.people.values.filter { it.uid == myId || it.uid != other || it.group }.sortedBy { it.name.lowercase() }.toList(),
                            key = { it.uid }) { p ->
                            Row(Modifier.fillMaxWidth().clickable {
                                Repo.forward(p.uid, fm, other); Repo.info = "Переслано: " + p.name; forwarding = null
                            }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(p.name, 36, url = p.avatar)
                                Spacer(Modifier.width(10.dp))
                                Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { forwarding = null }) { Text("Отмена") } }
            )
        }
        selected?.let { m ->
            var shown by remember(m.id) { mutableStateOf(false) }
            var more by remember(m.id) { mutableStateOf(false) }
            LaunchedEffect(m.id) { shown = true }
            val none = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            androidx.compose.ui.window.Dialog(onDismissRequest = { selected = null },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
                Box(Modifier.fillMaxSize().clickable(interactionSource = none, indication = null) { selected = null }, contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(visible = shown,
                        enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
                            androidx.compose.animation.scaleIn(initialScale = 0.88f, animationSpec = androidx.compose.animation.core.spring(0.7f, 500f)) +
                            androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(220)) { it / 14 }) {
                        Column(Modifier.padding(16.dp).clickable(interactionSource = none, indication = null) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                            Column(Modifier.shadow(8.dp, RoundedCornerShape(26.dp)).background(colors.surface, RoundedCornerShape(26.dp)).padding(horizontal = 8.dp, vertical = 6.dp)) {
                                (if (more) Reactions.chunked(6) else listOf(Reactions.take(6))).forEachIndexed { n, line ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        line.forEach { e ->
                                            Text(e, Modifier.clip(CircleShape)
                                                .background(if (m.myReact == e) colors.primary.copy(alpha = 0.25f) else Color.Transparent)
                                                .clickable { Repo.react(other, m.id, e); selected = null }.padding(6.dp), fontSize = 26.sp)
                                        }
                                        if (n == 0) Box(Modifier.clip(CircleShape).clickable { more = !more }.padding(6.dp)) {
                                            Ico(if (more) "close" else "plus", 22.dp, colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Bubble(m, null) {}
                            Spacer(Modifier.height(10.dp))
                            Column(Modifier.width(250.dp).shadow(8.dp, RoundedCornerShape(18.dp)).background(colors.surface, RoundedCornerShape(18.dp)).padding(vertical = 4.dp)) {
                                MenuAction("reply", "Ответить") { replying = m; editing = null; selected = null }
                                MenuAction("forward", "Переслать") { forwarding = m; selected = null }
                                if (person?.group != true || Repo.canPin(other)) MenuAction("pin", "Закрепить") { Repo.pinMessage(other, m); selected = null }
                                if (m.text.isNotEmpty()) MenuAction("copy", "Копировать") { clipboard.setText(AnnotatedString(m.text)); selected = null }
                                if (m.mine && m.text.isNotEmpty() && m.url.isEmpty()) MenuAction("edit", "Изменить") { editing = m; replying = null; draft = m.text; selected = null }
                                MenuAction("eyeOff", "Удалить у меня") { Repo.deleteForMe(other, m.id); selected = null }
                                if (m.mine || (person != null && person.group && Repo.hasRight(other, "delete")))
                                    MenuAction("trash", "Удалить у всех", true) { Repo.delete(other, m.id); selected = null }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MenuAction(icon: String, label: String, danger: Boolean = false, onClick: () -> Unit) {
        val c = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(icon, 20.dp, c)
            Spacer(Modifier.width(14.dp))
            Text(label, color = c, fontSize = 16.sp)
        }
    }

    @Composable
    private fun PinScreen() {
        val pin = getSharedPreferences("ui", MODE_PRIVATE).getString("pin", "").orEmpty()
        var entered by remember { mutableStateOf("") }
        var bad by remember { mutableStateOf(false) }
        LaunchedEffect(entered) {
            if (entered.length == 4) {
                if (sha(entered) == pin) locked = false else { bad = true; entered = "" }
            }
        }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF0A5CE6), Color(0xFF1BA0FF)))),
            contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.safeDrawingPadding().padding(24.dp)) {
                Image(androidx.compose.ui.res.painterResource(R.drawable.logo), null, Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)))
                Spacer(Modifier.height(16.dp))
                Text(if (bad) "Неверный код" else "Введите код-пароль", color = Color.White, fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { n -> Box(Modifier.size(14.dp).background(if (n < entered.length) Color.White else Color.White.copy(alpha = 0.3f), CircleShape)) }
                }
                Spacer(Modifier.height(24.dp))
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<")).forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        line.forEach { k ->
                            Box(Modifier.size(68.dp).clip(CircleShape).background(if (k.isEmpty()) Color.Transparent else Color.White.copy(alpha = 0.18f))
                                .clickable(enabled = k.isNotEmpty()) {
                                    bad = false
                                    if (k == "<") entered = entered.dropLast(1) else if (entered.length < 4) entered += k
                                }, contentAlignment = Alignment.Center) {
                                if (k == "<") Ico("back", 26.dp, Color.White) else Text(k, color = Color.White, fontSize = 26.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun mentionText(t: String, c: Color): AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
        var last = 0
        for (r in Regex("@[A-Za-z0-9_]{3,20}").findAll(t)) {
            append(t.substring(last, r.range.first))
            pushStyle(androidx.compose.ui.text.SpanStyle(color = c, fontWeight = FontWeight.SemiBold))
            append(r.value)
            pop()
            last = r.range.last + 1
        }
        append(t.substring(last))
    }

    @Composable
    private fun AttachedImage(url: String) {
        val b = rememberBitmap(thumb(url))
        if (b == null) Box(Modifier.size(200.dp, 140.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)))
        else Image(b.asImageBitmap(), null,
            Modifier.widthIn(max = 260.dp).clip(RoundedCornerShape(12.dp))
                .clickable { viewer = url },
            contentScale = ContentScale.FillWidth)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun Bubble(m: Message, sender: String?, onReact: (String) -> Unit = {}, onReply: () -> Unit = {}, menu: () -> Unit) {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp,
            bottomStart = if (m.mine) 18.dp else 4.dp, bottomEnd = if (m.mine) 4.dp else 18.dp)
        val textColor = if (m.mine) colors.onPrimaryContainer else colors.onSurface
        val big = isBigEmoji(m.text) && m.url.isEmpty() && m.replyText.isEmpty() && m.fwd.isEmpty()
        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp),
            contentAlignment = if (m.mine) Alignment.CenterEnd else Alignment.CenterStart) {
            Column(Modifier.widthIn(max = 300.dp)
                .background(if (big) Color.Transparent else if (m.mine) colors.primaryContainer else colors.surface, shape)
                .combinedClickable(onClick = menu, onLongClick = menu)
                .padding(horizontal = 12.dp, vertical = 7.dp)) {
                if (sender != null) Text(sender, color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (m.fwd.isNotEmpty()) Row(Modifier.clickable(enabled = m.fwdUid.isNotEmpty()) {
                    val fu = m.fwdUid
                    val hidden = if (fu == Repo.me?.uid) false else (Repo.person(fu)?.hidFwd ?: false)
                    if (fu == Repo.me?.uid) { /* свой профиль открывается во вкладке «Профиль» */ }
                    else if (hidden) android.widget.Toast.makeText(this@MainActivity, "Пользователь скрыл ссылку на свой профиль", android.widget.Toast.LENGTH_SHORT).show()
                    else { Repo.peek(fu); profile = fu }
                }, verticalAlignment = Alignment.CenterVertically) {
                    Ico("forward", 14.dp, colors.primary)
                    Spacer(Modifier.width(4.dp))
                    Text("Переслано от " + m.fwd, color = colors.primary, fontSize = 12.sp)
                }
                if (m.replyText.isNotEmpty()) Column(Modifier.padding(vertical = 3.dp)
                    .background(colors.primary.copy(alpha = 0.12f), RoundedCornerShape(6.dp)).clickable { onReply() }.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(m.replyName, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(m.replyText, color = textColor.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (m.opts.isNotEmpty()) PollView(m) else if (m.circle) CircleVideo(m.url) else if (m.voice) Row(Modifier.clickable { togglePlay(m.url) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(colors.primary, CircleShape), Alignment.Center) {
                        Ico(if (playingUrl == m.url) "pause" else "play", 20.dp, colors.onPrimary)
                    }
                    Spacer(Modifier.width(10.dp))
                    val playing = playingUrl == m.url
                    var prog by remember(m.id) { mutableFloatStateOf(0f) }
                    var shown by remember(m.id) { mutableIntStateOf(0) }
                    LaunchedEffect(playing) {
                        if (!playing) { prog = 0f; shown = 0 } else while (true) {
                            val p = player
                            if (p != null) try { val d = p.duration; if (d > 0) prog = p.currentPosition / d.toFloat(); shown = p.currentPosition / 1000 } catch (_: Exception) { }
                            kotlinx.coroutines.delay(100)
                        }
                    }
                    Column {
                        val on = colors.primary; val off = textColor.copy(alpha = 0.35f)
                        Canvas(Modifier.width(140.dp).height(28.dp)) {
                            val n = 28; val gap = size.width / n; val rnd = java.util.Random(m.id.hashCode().toLong())
                            for (i in 0 until n) {
                                val hh = (0.25f + rnd.nextFloat() * 0.75f) * size.height
                                val x = gap * i + gap / 2
                                drawLine(if (i.toFloat() / n < prog) on else off, Offset(x, size.height / 2 - hh / 2),
                                    Offset(x, size.height / 2 + hh / 2), 2.6.dp.toPx(), StrokeCap.Round)
                            }
                        }
                        val sec = if (playing) shown else m.dur
                        Text("%d:%02d".format(sec / 60, sec % 60), color = textColor.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                } else if (m.url.isNotEmpty()) {
                    if (m.image) AttachedImage(m.url) else Row(Modifier.clickable { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(m.url))) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Ico("file", 22.dp, colors.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(m.fname, color = colors.primary)
                    }
                }
                if (big) Text(m.text, fontSize = 64.sp)
                else if (m.text.isNotEmpty() && m.opts.isEmpty()) Text(mentionText(m.text, colors.primary), color = textColor, fontSize = 16.sp)
                if (m.reactMap.isNotEmpty()) Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    m.reactMap.forEach { (e, n) ->
                        val mineR = m.myReact == e
                        Row(Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (mineR) colors.primary else colors.primary.copy(alpha = 0.14f))
                            .clickable { onReact(e) }.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(e, fontSize = 14.sp)
                            if (n > 1) { Spacer(Modifier.width(4.dp)); Text(n.toString(), fontSize = 12.sp, color = if (mineR) colors.onPrimary else textColor) }
                        }
                    }
                }
                val markColor = if (m.mine && m.status == "read") Color(0xFF39A83B) else textColor.copy(alpha = 0.55f)
                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    Text((if (m.edited) "изменено " else "") + clock(m.time), fontSize = 11.sp, color = markColor)
                    if (m.mine) {
                        Spacer(Modifier.width(3.dp))
                        Ico(when (m.status) { "pending" -> "clock"; "sent" -> "check"; else -> "check2" }, 14.dp, markColor)
                    }
                }
            }
        }
    }
}
