package com.styleconnect.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
    primary = Color(0xFF00796B), onPrimary = Color.White,
    primaryContainer = Color(0xFFC9F1E9), onPrimaryContainer = Color(0xFF00201B),
    background = Color(0xFFEFF4F3), surface = Color.White,
    surfaceVariant = Color(0xFFDFE8E6), onSurfaceVariant = Color(0xFF52625F)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF5FD9C4), onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0B5348), onPrimaryContainer = Color(0xFFC9F1E9),
    background = Color(0xFF0E1514), surface = Color(0xFF17201F),
    surfaceVariant = Color(0xFF263331), onSurfaceVariant = Color(0xFF9DB1AD)
)

class MainActivity : ComponentActivity() {
    private var open by mutableStateOf<String?>(null)
    private var inForeground by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Repo.start(this)
        link(intent)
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
                        Step.READY -> if (chat == null) Chats() else Chat(chat)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        link(intent)
    }

    private fun link(intent: Intent) { intent.data?.let { Repo.openLink(it.toString()) } }

    override fun onStart() { super.onStart(); inForeground = true }
    override fun onStop() { inForeground = false; super.onStop() }

    @Composable
    private fun Page(title: String, text: String, content: @Composable ColumnScope.() -> Unit) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(40.dp))
            Avatar("S", 88)
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            content()
        }
    }

    @Composable
    private fun Field(value: String, change: (String) -> Unit, label: String, type: KeyboardType = KeyboardType.Text) {
        OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
            shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(keyboardType = type))
    }

    @Composable
    private fun Main(text: String, enabled: Boolean, click: () -> Unit) {
        Button(onClick = click, enabled = enabled && !Repo.busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (Repo.busy) "Подождите…" else text, fontSize = 16.sp)
        }
    }

    @Composable
    private fun Login() {
        var started by remember { mutableStateOf(false) }
        var email by remember { mutableStateOf("") }
        var link by remember { mutableStateOf("") }
        when {
            Repo.waiting.isNotEmpty() -> Page("Проверьте почту",
                "Отправили ссылку на " + Repo.waiting + ". Нажмите её на этом телефоне. Загляните и в «Спам».") {
                Text("Если приложение не открылось: скопируйте ссылку из письма и вставьте сюда",
                    textAlign = TextAlign.Center)
                Field(link, { link = it }, "Ссылка из письма")
                Main("Войти по ссылке", link.isNotBlank()) { Repo.openLink(link) }
                TextButton(onClick = { Repo.changeEmail() }) { Text("Другая почта или отправить снова") }
                Text(Repo.info, textAlign = TextAlign.Center)
            }
            started -> Page("Ваша почта", "Пришлём ссылку для входа. Пароль не нужен") {
                Field(email, { email = it }, "Почта", KeyboardType.Email)
                Main("Получить ссылку", email.contains("@")) { Repo.sendLink(email) }
                Text(Repo.info, textAlign = TextAlign.Center)
            }
            else -> Page("StyleConnect", "Мессенджер для своих.\nСообщения шифруются на вашем телефоне.") {
                Main("Начать", true) { started = true }
            }
        }
    }

    @Composable
    private fun Profile() {
        var invite by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var handle by remember { mutableStateOf("") }
        Page("Ваш профиль", "По @имени вас найдут друзья") {
            Field(invite, { invite = it }, "Код приглашения")
            Field(name, { name = it }, "Имя")
            Field(handle, { handle = it }, "@имя (латиницей)")
            Main("Готово", invite.isNotBlank() && name.isNotBlank() && handle.isNotBlank()) {
                Repo.createProfile(invite, name, handle)
            }
            TextButton(onClick = { Repo.signOut() }) { Text("Выйти") }
            Text(Repo.info, textAlign = TextAlign.Center)
        }
    }

    @Composable
    private fun Avatar(name: String, size: Int) {
        Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.primary, CircleShape), Alignment.Center) {
            Text(name.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimary,
                fontSize = (size / 2.3f).sp, fontWeight = FontWeight.Bold)
        }
    }

    @Composable
    private fun Bar(content: @Composable RowScope.() -> Unit) {
        Surface(shadowElevation = 2.dp) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }

    @Composable
    private fun Chats() {
        var search by remember { mutableStateOf("") }
        val me = Repo.me ?: return
        val list = Repo.people.values.sortedByDescending { Repo.messages[it.uid]?.lastOrNull()?.time ?: 0L }
        Column(Modifier.fillMaxSize().imePadding()) {
            Bar {
                Column(Modifier.weight(1f)) {
                    Text("StyleConnect", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("@" + me.handle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { Repo.signOut() }) { Text("Выйти") }
            }
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(search, { search = it }, Modifier.weight(1f), placeholder = { Text("@имя друга") },
                    singleLine = true, shape = RoundedCornerShape(24.dp))
                TextButton(enabled = search.isNotBlank(), onClick = {
                    Repo.find(search) { search = ""; open = it }
                }) { Text("Найти") }
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, Modifier.padding(horizontal = 16.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(list, key = { it.uid }) { p ->
                    val history = Repo.messages[p.uid].orEmpty()
                    val unread = history.count { !it.mine && it.status != "read" }
                    Row(Modifier.fillMaxWidth().clickable { Repo.info = ""; open = p.uid }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name, 52)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(p.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(history.lastOrNull()?.text ?: "@" + p.handle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (unread > 0) Text(unread.toString(), color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp))
                    }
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
        BackHandler { open = null }
        Column(Modifier.fillMaxSize().imePadding()) {
            Bar {
                TextButton(onClick = { open = null }) { Text("←", fontSize = 22.sp) }
                Avatar(person?.name ?: "?", 40)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(person?.name ?: "Загрузка…", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (person != null) Text("@" + person.handle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(enabled = person != null, onClick = { showCode = true }) { Text("🔒", fontSize = 20.sp) }
            }
            if (person?.keyChanged == true) TextButton(onClick = { showCode = true }, modifier = Modifier.fillMaxWidth()) {
                Text("⚠ Ключ собеседника изменился. Сверьте код", color = MaterialTheme.colorScheme.error)
            }
            if (Repo.info.isNotEmpty()) Text(Repo.info, Modifier.padding(horizontal = 16.dp))
            LazyColumn(Modifier.weight(1f).padding(horizontal = 10.dp), reverseLayout = true) {
                items(history, key = { it.id }) { Bubble(it) }
            }
            Row(Modifier.navigationBarsPadding().padding(8.dp), verticalAlignment = Alignment.Bottom) {
                OutlinedTextField(draft, { draft = it.take(4000) }, Modifier.weight(1f),
                    placeholder = { Text("Сообщение") }, maxLines = 5, shape = RoundedCornerShape(24.dp))
                Spacer(Modifier.width(8.dp))
                Button(enabled = person != null && draft.isNotBlank(), onClick = {
                    if (Repo.send(other, draft.trim())) draft = ""
                }) { Text("➤", fontSize = 20.sp) }
            }
        }
        if (showCode && person != null) AlertDialog(
            onDismissRequest = { showCode = false },
            title = { Text("Код безопасности") },
            text = { Text(E2E.safetyCode(me.key, person.key) +
                "\n\nСравните с кодом на телефоне собеседника лично или по звонку. Коды должны совпадать.") },
            confirmButton = { TextButton(onClick = { Repo.trust(other); showCode = false }) { Text("Коды совпали") } },
            dismissButton = { TextButton(onClick = { showCode = false }) { Text("Закрыть") } }
        )
    }

    @Composable
    private fun Bubble(m: Message) {
        val colors = MaterialTheme.colorScheme
        Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), if (m.mine) Alignment.CenterEnd else Alignment.CenterStart) {
            Column(Modifier.widthIn(max = 300.dp)
                .background(if (m.mine) colors.primaryContainer else colors.surface, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)) {
                Text(m.text, color = if (m.mine) colors.onPrimaryContainer else colors.onSurface, fontSize = 16.sp)
                val mark = if (!m.mine) "" else when (m.status) {
                    "pending" -> " 🕓"
                    "sent" -> " ✓"
                    "delivered" -> " ✓✓"
                    else -> " ✓✓ прочитано"
                }
                Text(SimpleDateFormat("HH:mm", Locale("ru")).format(Date(m.time)) + mark, fontSize = 11.sp,
                    color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}
