package com.styleconnect.app

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    primary = Color(0xFF3390EC), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3FDD1), onPrimaryContainer = Color(0xFF101810),
    background = Color.White, surface = Color.White, onSurface = Color(0xFF111418),
    surfaceVariant = Color(0xFFF1F3F5), onSurfaceVariant = Color(0xFF7B858F),
    outlineVariant = Color(0xFFE8EAED)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF5EA8F2), onPrimary = Color.White,
    primaryContainer = Color(0xFF2F5C8F), onPrimaryContainer = Color.White,
    background = Color(0xFF17212B), surface = Color(0xFF1F2C38), onSurface = Color(0xFFF2F5F7),
    surfaceVariant = Color(0xFF2A3947), onSurfaceVariant = Color(0xFF8C9DAD),
    outlineVariant = Color(0xFF2A3947)
)

private val AvatarColors = listOf(0xFFE17076, 0xFF7BC862, 0xFF65AADD, 0xFFA695E7, 0xFFEE7AAE, 0xFF6EC9CB, 0xFFFAA774)

private fun clock(time: Long) = SimpleDateFormat("HH:mm", Locale("ru")).format(Date(time))

class MainActivity : ComponentActivity() {
    private var open by mutableStateOf<String?>(null)
    private var tab by mutableStateOf(0)
    private var inForeground by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Repo.start(this)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val chat = open
                    LaunchedEffect(chat, inForeground, Repo.step) { Repo.view(if (inForeground) chat else null) }
                    when (Repo.step) {
                        Step.LOADING -> Page("StyleConnect", Repo.info.ifEmpty { "Подключаюсь…" }) {
                            if (Repo.info.isNotEmpty()) {
                                Button(onClick = { Repo.retry() }) { Text("Повторить") }
                                TextButton(onClick = { Repo.signOut() }) { Text("Выйти") }
                            }
                        }
                        Step.SIGNED_OUT -> Login()
                        Step.PROFILE -> Profile()
                        Step.READY -> Home(chat)
                    }
                }
            }
        }
    }

    override fun onStart() { super.onStart(); inForeground = true }
    override fun onStop() { inForeground = false; super.onStop() }

    @Composable
    private fun Page(title: String, text: String, content: @Composable ColumnScope.() -> Unit) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(48.dp))
            Avatar("S", 104, MaterialTheme.colorScheme.primary)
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
        }
    }

    @Composable
    private fun Tabs() {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { if (tab == 0) Chats() else Settings() }
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0; Repo.info = "" },
                    icon = { Text("💬", fontSize = 20.sp) }, label = { Text("Чаты") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1; Repo.info = "" },
                    icon = { Text("👤", fontSize = 20.sp) }, label = { Text("Профиль") })
            }
        }
    }

    @Composable
    private fun Settings() {
        val me = Repo.me ?: return
        var name by remember(me) { mutableStateOf(me.name) }
        var handle by remember(me) { mutableStateOf(me.handle) }
        var bio by remember(me) { mutableStateOf(me.bio) }
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary)
                .statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(me.name, 96)
                Spacer(Modifier.height(12.dp))
                Text(me.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("@" + me.handle, color = Color.White.copy(alpha = 0.8f))
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Field(name, { name = it.take(60) }, "Имя")
                Field(handle, { handle = it.take(21) }, "@имя")
                Field(bio, { bio = it.take(140) }, "О себе")
                Main("Сохранить", name.isNotBlank() && handle.isNotBlank()) { Repo.updateProfile(name, handle, bio) }
                if (Repo.info.isNotEmpty()) Text(Repo.info, textAlign = TextAlign.Center)
                TextButton(onClick = { tab = 0; open = null; Repo.signOut() }) {
                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    @Composable
    private fun Avatar(name: String, size: Int, color: Color = Color(AvatarColors[(name.hashCode() and 0x7fffffff) % AvatarColors.size])) {
        Box(Modifier.size(size.dp).background(color, CircleShape), Alignment.Center) {
            Text(name.take(1).uppercase(), color = Color.White,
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

    @Composable
    private fun Chats() {
        var search by remember { mutableStateOf("") }
        val me = Repo.me ?: return
        val colors = MaterialTheme.colorScheme
        val list = Repo.people.values.sortedByDescending { Repo.messages[it.uid]?.lastOrNull()?.time ?: 0L }
        Column(Modifier.fillMaxSize().imePadding()) {
            Bar {
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text("StyleConnect", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("@" + me.handle, fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
            }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Input(search, { search = it }, "Поиск по @имени", Modifier.weight(1f), 1)
                if (search.isNotBlank()) TextButton(onClick = {
                    Repo.find(search) { search = ""; open = it }
                }) { Text("Найти") }
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, Modifier.padding(horizontal = 16.dp), color = colors.onSurfaceVariant)
            if (list.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp)) {
                    Box(Modifier.size(120.dp).background(colors.surfaceVariant, CircleShape), Alignment.Center) {
                        Text("💬", fontSize = 52.sp)
                    }
                    Text("Тут пока ничего нет", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Найдите друга по @имени", color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            } else LazyColumn(Modifier.weight(1f)) {
                items(list, key = { it.uid }) { p ->
                    val history = Repo.messages[p.uid].orEmpty()
                    val last = history.lastOrNull()
                    val unread = history.count { !it.mine && it.status != "read" }
                    Row(Modifier.fillMaxWidth().clickable { Repo.info = ""; open = p.uid }
                        .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name, 54)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (last != null) Text(clock(last.time), fontSize = 12.sp, color = colors.onSurfaceVariant)
                            }
                            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(last?.text ?: ("@" + p.handle), Modifier.weight(1f), fontSize = 15.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
                                if (unread > 0) Text(unread.toString(), color = colors.onPrimary, fontSize = 12.sp,
                                    modifier = Modifier.background(colors.primary, CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(start = 78.dp), color = colors.outlineVariant)
                }
            }
        }
    }

    @Composable
    private fun Chat(other: String) {
        var draft by remember(other) { mutableStateOf("") }
        var showCode by remember(other) { mutableStateOf(false) }
        val person = Repo.people[other]
        val me = Repo.me ?: return
        val history = Repo.messages[other].orEmpty().asReversed()
        val colors = MaterialTheme.colorScheme
        val wallpaper = if (isSystemInDarkTheme()) Color(0xFF0E1621) else Color(0xFFD6E4C9)
        BackHandler { open = null }
        Column(Modifier.fillMaxSize().background(wallpaper).imePadding()) {
            Bar {
                TextButton(onClick = { open = null }) { Text("←", fontSize = 24.sp) }
                Avatar(person?.name ?: "?", 42)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(person?.name ?: "Загрузка…", fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (person != null) Text("@" + person.handle, fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
                TextButton(enabled = person != null, onClick = { showCode = true }) { Text("🔒", fontSize = 18.sp) }
            }
            if (person?.keyChanged == true) Surface(color = colors.surface) {
                TextButton(onClick = { showCode = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("⚠ Ключ собеседника изменился. Сверьте код", color = colors.error)
                }
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 16.dp))
            LazyColumn(Modifier.weight(1f).padding(horizontal = 8.dp), reverseLayout = true) {
                items(history, key = { it.id }) { Bubble(it) }
            }
            Surface(color = colors.surface) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp), verticalAlignment = Alignment.Bottom) {
                    Input(draft, { draft = it.take(4000) }, "Сообщение", Modifier.weight(1f), 5)
                    Spacer(Modifier.width(8.dp))
                    val ready = person != null && draft.isNotBlank()
                    Box(Modifier.size(52.dp).clip(CircleShape)
                        .background(if (ready) colors.primary else colors.surfaceVariant)
                        .clickable(enabled = ready) { if (Repo.send(other, draft.trim())) draft = "" },
                        contentAlignment = Alignment.Center) {
                        Text("➤", fontSize = 22.sp, color = if (ready) colors.onPrimary else colors.onSurfaceVariant)
                    }
                }
            }
        }
        if (showCode && person != null) AlertDialog(
            onDismissRequest = { showCode = false },
            title = { Text("Код безопасности") },
            text = { Text(E2E.safetyCode(me.key, person.key) + "\n\nСравните с кодом собеседника.") },
            confirmButton = { TextButton(onClick = { Repo.trust(other); showCode = false }) { Text("Коды совпали") } },
            dismissButton = { TextButton(onClick = { showCode = false }) { Text("Закрыть") } }
        )
    }

    @Composable
    private fun Bubble(m: Message) {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp,
            bottomStart = if (m.mine) 18.dp else 4.dp, bottomEnd = if (m.mine) 4.dp else 18.dp)
        val textColor = if (m.mine) colors.onPrimaryContainer else colors.onSurface
        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp),
            contentAlignment = if (m.mine) Alignment.CenterEnd else Alignment.CenterStart) {
            Column(Modifier.widthIn(max = 300.dp)
                .background(if (m.mine) colors.primaryContainer else colors.surface, shape)
                .padding(horizontal = 12.dp, vertical = 7.dp)) {
                Text(m.text, color = textColor, fontSize = 16.sp)
                val mark = if (!m.mine) "" else when (m.status) {
                    "pending" -> " 🕓"
                    "sent" -> " ✓"
                    "delivered" -> " ✓✓"
                    else -> " ✓✓"
                }
                val markColor = if (m.mine && m.status == "read") Color(0xFF39A83B) else textColor.copy(alpha = 0.55f)
                Text(clock(m.time) + mark, fontSize = 11.sp, color = markColor,
                    modifier = Modifier.align(Alignment.End))
            }
        }
    }
}
