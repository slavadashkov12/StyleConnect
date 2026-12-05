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
