import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import { getAuth, GoogleAuthProvider, signInWithPopup, signInWithCredential, onAuthStateChanged, signOut } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import { getFirestore, doc, getDoc, setDoc, addDoc, updateDoc, deleteDoc, writeBatch, collection, query, where, orderBy, limit, limitToLast, getDocs, onSnapshot, serverTimestamp, arrayUnion, arrayRemove, deleteField } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import { firebaseConfig, PUSH_URL } from "./config.js";

const CLOUD = "ziku1rzi", PRESET = "StyleConnect", SITE = "https://styleconnect-7f91c.web.app";
const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
const $ = (id) => document.getElementById(id);
const colors = ["#e17076", "#7bc862", "#65aadd", "#a695e7", "#ee7aae", "#6ec9cb", "#faa774"];
const STICKERS = "😂😍🥰😘😎🤩😭😡🥳😱🤯😴🤔🙄😇🤗👍👎👏🙏💪🤝🙌👀❤️💔🔥✨🎉🎁🍕🍻☕🎂🌹🐶🐱🦄🚀💯".match(/\p{Extended_Pictographic}️?/gu);
const isBig = (t) => !!t && t.length <= 12 && /^[^\x00-\x7F]+$/.test(t) && !/[\p{L}\p{N}]/u.test(t);
const EMOJI = "😀😁😂🤣😊😍😘😎🤔😢😭😡👍👎👏🙏💪🔥❤️💔🎉✨🌹🍀☕🍕🎂🎁📎📷🎵✅❌⭐👀🤝🙌😴🤗😉🥳😇🤯😱🙈".match(/\p{Extended_Pictographic}️?/gu);
const REACTIONS = ["👍", "❤️", "😂", "😮", "😢", "🙏"];

function h(tag, props = {}, ...kids) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(props)) {
    if (k === "class") e.className = v;
    else if (k === "style") e.style.cssText = v;
    else if (k.startsWith("on")) e[k] = v;
    else if (v !== false && v != null) e.setAttribute(k, v);
  }
  e.append(...kids.flat(Infinity).filter((x) => x != null && x !== false));
  return e;
}

let me = null, users = new Map(), chats = new Map(), current = null;
let stops = [], userStops = new Map(), offMsgs = null, curDocs = [], pinger = null, ticker = null;
let pins = new Set(JSON.parse(localStorage.getItem("pins") || "[]"));
let editing = null, pendingOpen = null, lastTyping = 0, rec = null, notified = new Set();

const ACCENTS = ["#0a6cff", "#1fa35c", "#7c4dff", "#f57c00", "#e91e63"], ACCENT_NAMES = ["Синий", "Зелёный", "Фиолетовый", "Оранжевый", "Розовый"];
const WALLS_L = [null, "#dcebfa", "#d8f0e6", "#f2e8d8", "#e6e0f5", "#ffffff"], WALLS_D = [null, "#0b1a2b", "#0f2420", "#241e14", "#1b1830", "#000000"];
const lsGet = (k, d) => { try { return localStorage.getItem(k) ?? d; } catch (e) { return d; } };
const isDarkNow = () => { const t = lsGet("sc.theme", "auto"); return t === "dark" || (t === "auto" && matchMedia("(prefers-color-scheme: dark)").matches); };
const applyUi = () => {
  try {
    const th = lsGet("sc.theme", "auto"), root = document.documentElement;
    if (th === "auto") root.removeAttribute("data-theme"); else root.dataset.theme = th;
    document.body.style.zoom = lsGet("sc.scale", "1");
    const a = Number(lsGet("sc.accent", "0")), w = Number(lsGet("sc.wall", "0"));
    if (a > 0) { root.style.setProperty("--accent", ACCENTS[a]); root.style.setProperty("--mine", "color-mix(in srgb, " + ACCENTS[a] + " 24%, var(--bg))"); }
    else { root.style.removeProperty("--accent"); root.style.removeProperty("--mine"); }
    const wc = (isDarkNow() ? WALLS_D : WALLS_L)[w];
    if (wc) root.style.setProperty("--wall", wc); else root.style.removeProperty("--wall");
    const mn = document.getElementById("main");
    if (mn) {
      if (lsGet("sc.pat", "1") === "1") {
        const dk = isDarkNow(), c = dk ? "#ffffff" : "#1b3a5c", o = dk ? ".07" : ".09";
        const svg = `<svg xmlns='http://www.w3.org/2000/svg' width='220' height='220' fill='none' stroke='${c}' stroke-opacity='${o}' stroke-width='2' stroke-linecap='round' stroke-linejoin='round' font-family='Arial,sans-serif' font-weight='700' font-size='15' fill-opacity='${o}'>`
          + `<path d='M30 42c-8-8-4-18 4-18 4 0 6 3 6 3s2-3 6-3c8 0 12 10 4 18l-10 10z' transform='rotate(-14 40 40)'/>`
          + `<path d='M150 30l5 11 12 1-9 8 3 12-11-6-11 6 3-12-9-8 12-1z'/>`
          + `<circle cx='105' cy='28' r='9'/><circle cx='190' cy='110' r='5'/>`
          + `<path d='M20 120h16M28 112v16'/><path d='M90 100q8-10 16 0t16 0t16 0'/>`
          + `<text x='60' y='170' fill='${c}' stroke='none' transform='rotate(-12 60 170)'>StyleConnect</text>`
          + `<path d='M170 170l12 12m0-12l-12 12'/><rect x='120' y='150' width='18' height='18' rx='5' transform='rotate(18 129 159)'/>`
          + `<path d='M12 190l8-14 8 14z'/><path d='M180 60q10 6 0 14'/>`
          + `<text x='130' y='215' fill='${c}' stroke='none' font-size='12' transform='rotate(8 130 215)'>привет</text></svg>`;
        mn.style.backgroundImage = "url(\"data:image/svg+xml," + encodeURIComponent(svg) + "\")";
        mn.style.backgroundSize = "220px 220px";
      } else { mn.style.backgroundImage = "none"; }
    }
  } catch (e) {}
};
applyUi();
const show = (id) => ["splash", "login", "profile", "app"].forEach((x) => $(x).classList.toggle("hidden", x !== id));
const ms = (ts) => (ts && ts.toMillis ? ts.toMillis() : 0);
const hhmm = (t) => t ? new Date(t).toLocaleTimeString("ru", { hour: "2-digit", minute: "2-digit" }) : "";
const dayOf = (t) => t ? new Date(t).toLocaleDateString("ru", { day: "numeric", month: "long", year: "numeric" }) : "";
const chatIdOf = (a, b) => [a, b].sort().join("_");
const small = (url, w) => url.replace("/upload/", `/upload/w_${w},q_auto/`);

function paint(el, name, url) {
  el.textContent = url ? "" : (name || "?").slice(0, 1).toUpperCase();
  el.style.background = url
    ? `url(${url.replace("/upload/", "/upload/w_160,h_160,c_fill,g_auto/")}) center/cover`
    : colors[[...String(name || "?")].reduce((a, c) => a + c.charCodeAt(0), 0) % colors.length];
}
function av(name, url, size = 48) {
  const e = h("div", { class: "av", style: `width:${size}px;height:${size}px;font-size:${size / 2.2}px` });
  paint(e, name, url); return e;
}
const note = (t, ms2 = 4000) => { $("note").textContent = t; if (t) setTimeout(() => $("note").textContent === t && ($("note").textContent = ""), ms2); };

/* ---------- вход ---------- */
$("google").onclick = async () => {
  const err = $("loginErr"); err.textContent = "";
  let n = null;
  try { // в приложении для Windows вход идёт через обычный браузер
    const r = await fetch("/auth/start");
    if (r.ok && (r.headers.get("content-type") || "").includes("json")) n = (await r.json()).n;
  } catch (e) {}
  if (!n) {
    try { await signInWithPopup(auth, new GoogleAuthProvider()); }
    catch (e) { err.textContent = "Не удалось войти: " + (e.code || e.message); }
    return;
  }
  window.open("/login.html?n=" + n);
  err.textContent = "Завершите вход в открывшемся окне браузера…";
  const t0 = Date.now();
  const timer = setInterval(async () => {
    if (Date.now() - t0 > 5 * 60 * 1000) { clearInterval(timer); err.textContent = "Время ожидания вышло, попробуйте ещё раз"; return; }
    try {
      const j = await (await fetch("/auth/poll?n=" + n)).json();
      if (!j.token) return;
      clearInterval(timer); err.textContent = "Входим…";
      await signInWithCredential(auth, GoogleAuthProvider.credential(j.token.idToken, j.token.accessToken));
      err.textContent = "";
    } catch (e) { clearInterval(timer); err.textContent = "Не удалось войти: " + (e.code || e.message); }
  }, 1500);
};
$("pOut").onclick = () => signOut(auth);

onAuthStateChanged(auth, async (u) => {
  stopAll();
  if (!u) { me = null; show("login"); return; }
  try {
    const snap = await getDoc(doc(db, "users", u.uid));
    if (!snap.exists()) { me = { uid: u.uid }; show("profile"); return; }
    me = { uid: u.uid, ...snap.data() };
    start();
  } catch (e) { show("login"); $("loginErr").textContent = "Нет доступа к базе: " + (e.code || e.message); }
});

$("pSave").onclick = async () => {
  const name = $("pName").value.trim(), nick = $("pHandle").value.trim().replace(/^@/, "").toLowerCase();
  if (!name) return ($("pErr").textContent = "Введите имя");
  if (!/^[a-z0-9_]{3,20}$/.test(nick)) return ($("pErr").textContent = "@имя: 3–20 латинских букв, цифр или _");
  try {
    const b = writeBatch(db);
    b.set(doc(db, "users", me.uid), { name: name.slice(0, 60), handle: nick, key: "", bio: "" });
    b.set(doc(db, "handles", nick), { uid: me.uid });
    await b.commit();
    me = { uid: me.uid, ...(await getDoc(doc(db, "users", me.uid))).data() };
    start();
  } catch (e) { $("pErr").textContent = "Это @имя занято или нет доступа"; }
};

let appVer = "", appNum = 0, updTimer = null, updAsked = false;
async function doUpdate(url) {
  if (!appNum) return window.open(url);
  const btn = $("upd").querySelector("button"), set = (t) => { if (btn) { btn.textContent = t; btn.disabled = true; } };
  const giveUp = (why) => {
    note("Не удалось обновить автоматически (" + why + "). Скачайте установщик вручную", 12000);
    if (btn) { btn.disabled = false; btn.textContent = "Скачать"; btn.onclick = () => window.open(url); }
  };
  try {
    set("Загрузка…");
    const r = await fetch("/update/start", { method: "POST", body: JSON.stringify({ url }) });
    if (!r.ok) return giveUp("ответ " + r.status + ", установлена старая версия приложения");
    for (;;) {
      await new Promise((x) => setTimeout(x, 600));
      const s = await (await fetch("/update/status")).json();
      if (s.state === "error") return giveUp(s.err || "ошибка");
      if (s.state === "installing") { set("Устанавливаю…"); note("Устанавливаю обновление, приложение перезапустится", 20000); return; }
      set("Загрузка " + s.pct + "%");
    }
  } catch (e) { giveUp("нет связи с приложением"); }
}
function showUpdate(url) {
  const box = $("upd"); box.innerHTML = "";
  box.append(h("span", {}, ico("download", 18), " Доступна новая версия"), h("button", { class: "btn", onclick: () => doUpdate(url) }, "Обновить"));
  box.classList.remove("hidden");
  if (!updAsked) {
    updAsked = true;
    modal("Доступна новая версия", h("div", {}, "Приложение само скачает обновление, установит его и перезапустится. Чаты сохранятся."),
      [["Позже", closeModal], ["Обновить", () => { closeModal(); doUpdate(url); }, true]]);
  }
}
async function checkUpdate() {
  try {
    if (!appNum) { // версия известна только в установленном приложении для Windows
      const r = await fetch("/version");
      if (!r.ok || !(r.headers.get("content-type") || "").includes("json")) return;
      appVer = String((await r.json()).version || ""); appNum = Number(appVer.split(".").pop()) || 1;
    }
    const rs = await (await fetch("https://api.github.com/repos/slavadashkov12/StyleConnect/releases?per_page=30")).json();
    const rel = rs.find((x) => (x.tag_name || "").startsWith("win-"));
    const url = rel && rel.assets && rel.assets[0] && rel.assets[0].browser_download_url;
    if (rel && url && Number(rel.tag_name.slice(4)) > appNum) showUpdate(url);
  } catch (e) {}
}

function stopAll() {
  stopStories(); if (bannedStop) bannedStop(); bannedStop = null; bannedIds = new Set();
  stops.forEach((f) => f()); stops = [];
  userStops.forEach((f) => f()); userStops.clear();
  chats.forEach((c) => c.pv && c.pv());
  if (offMsgs) offMsgs(); offMsgs = null;
  clearInterval(pinger); clearInterval(ticker); clearInterval(updTimer); $("upd").classList.add("hidden");
  users.clear(); chats.clear(); current = null; curDocs = []; closeInfo();
  $("list").innerHTML = ""; ["head", "msgs", "bar", "blockBar"].forEach((x) => $(x).classList.add("hidden"));
  $("empty").classList.remove("hidden"); $("app").classList.remove("inchat");
}

let contacts = {}, contactsStop = null;
function watchContacts() {
  contactsStop = onSnapshot(doc(db, "users", me.uid, "private", "contacts"), (d) => {
    contacts = d.exists() ? (d.data().n || {}) : {};
    users.forEach((u, uid) => { if (uid !== me.uid) u.name = contacts[uid] || u.realName || u.name; });
    Object.keys(contacts).forEach(watchUser);
    renderList(); renderHead(); if (current) renderMsgs();
  }, () => {});
  stops.push(() => contactsStop && contactsStop());
}
const setContact = (uid, alias) => setDoc(doc(db, "users", me.uid, "private", "contacts"), { n: { [uid]: alias === null ? deleteField() : alias } }, { merge: true }).catch((e) => note("Не удалось: " + e.code));
function contactDialog(uid) {
  const u = users.get(uid) || {}, inp = h("input", { class: "f", maxlength: "60", placeholder: u.realName || u.name || "Имя для контакта" });
  modal(contacts[uid] !== undefined ? "Имя в контактах" : "Добавить в контакты", h("div", { class: "col" }, inp, h("div", { class: "mut" }, "Это имя видите только вы." + (contacts[uid] ? " Сейчас: " + u.name + "." : "") + " Настоящее имя: " + (u.realName || u.name || "") + ". Оставьте пустым, чтобы показывать настоящее.")), [["Отмена", closeModal], ["Сохранить", () => {
    const v = inp.value.trim(); closeModal(); setContact(uid, !v || v === u.realName ? "" : v).then(() => showInfo(uid));
  }, true]]);
}
const DEL_NAME = "Удалённый аккаунт";
let bannedIds = new Set(), bannedStop = null;
function watchBanned() {
  if (bannedStop) bannedStop();
  bannedStop = onSnapshot(collection(db, "banned"), (s) => {
    const old = bannedIds; bannedIds = new Set(s.docs.map((d) => d.id));
    new Set([...old, ...bannedIds]).forEach((uid) => {
      if (uid === me.uid || !userStops.has(uid) || old.has(uid) === bannedIds.has(uid)) return;
      userStops.get(uid)(); userStops.delete(uid); users.delete(uid); watchUser(uid);
    });
    renderList(); if (current) { renderHead(); renderMsgs(); }
  }, () => {});
}
function watchUser(uid) {
  if (userStops.has(uid)) return;
  userStops.set(uid, onSnapshot(doc(db, "users", uid), (d) => {
    if (!d.exists()) return;
    const d0 = d.data();
    users.set(uid, uid === me.uid ? d0 : bannedIds.has(uid) ? { ...d0, realName: DEL_NAME, name: DEL_NAME, handle: "", bio: "", avatar: "", birthday: "", seen: null } : { ...d0, realName: d0.name, name: contacts[uid] || d0.name, avatar: d0.hideAvatar ? "" : d0.avatar, birthday: d0.hideBirthday ? "" : d0.birthday });
    if (uid === me.uid) { me = { uid, ...d.data() }; renderMe(); chats.forEach(refreshPreview); if (current) renderMsgs(); }
    renderList(); renderHead(); renderBar();
  }, () => {}));
}

function renderMe() {
  const box = $("me"); box.innerHTML = "";
  box.append(h("b", {}, me.name), h("small", {}, "@" + me.handle));
}

/* ---------- запуск ---------- */
function start() {
  show("app"); renderMe(); watchUser(me.uid); watchCalls(); watchContacts(); watchStories(); watchBanned();
  try { Notification.requestPermission(); } catch (e) {}
  stops.push(onSnapshot(query(collection(db, "chats"), where("members", "array-contains", me.uid)), (s) => {
    s.docs.forEach((d) => {
      const x = d.data(), other = x.members.find((m) => m !== me.uid) || me.uid;
      const prev = chats.get(d.id), tv = x.typing?.[other] || 0;
      const typAt = tv && prev && tv !== (prev.typing?.[other] || 0) ? Date.now() : (prev?.typAt || 0);
      if (typAt && typAt !== prev?.typAt) setTimeout(() => { renderList(); if (current === d.id) renderHead(); }, 5200);
      upsert(d.id, { group: false, other, typAt, pin: x.pin || null, typing: x.typing || {}, order: Math.max(ms(x.updated), chats.get(d.id)?.order || 0), path: `chats/${d.id}/messages` });
      watchUser(other);
    });
    renderList(); renderHead();
  }, (e) => note("Нет доступа к чатам: " + e.code, 10000)));
  stops.push(onSnapshot(query(collection(db, "groups"), where("members", "array-contains", me.uid)), (s) => {
    const ids = new Set(s.docs.map((d) => d.id));
    [...chats.values()].filter((c) => c.group && !ids.has(c.id)).forEach((c) => { c.pv && c.pv(); chats.delete(c.id); if (current === c.id) closeChat(); });
    s.docs.forEach((d) => {
      const g = d.data();
      upsert(d.id, { group: true, avatar: g.avatar || "", channel: !!g.ch, rights: g.rights || {}, perm: g.perm || {}, desc: g.desc || "", pin: g.pin || null, inv: g.inv || "", name: g.name, members: g.members, admins: g.admins || [], owner: g.owner, order: Math.max(ms(g.created), chats.get(d.id)?.order || 0), path: `groups/${d.id}/messages` });
      g.members.forEach(watchUser);
    });
    renderList(); renderHead(); renderBar();
    if (pendingOpen && chats.has(pendingOpen)) { openChat(pendingOpen); pendingOpen = null; }
  }, () => {}));
  const ping = () => mineDoc().hideSeen || updateDoc(doc(db, "users", me.uid), { seen: serverTimestamp() }).catch(() => {});
  ping(); pinger = setInterval(ping, 60000);
  ticker = setInterval(() => { renderHead(); renderList(); }, 3000);
  checkUpdate(); updTimer = setInterval(checkUpdate, 30 * 60 * 1000);
}

function upsert(id, fields) {
  const c = chats.get(id) || { id, unread: 0, last: null };
  Object.assign(c, fields); chats.set(id, c); watchPreview(c); return c;
}

function watchPreview(c) {
  if (c.pv) return;
  let first = true;
  c.pv = onSnapshot(query(collection(db, c.path), orderBy("time"), limitToLast(20)), (s) => {
    const docs = s.docs.filter((d) => d.data().text !== undefined);
    c.pdocs = docs; refreshPreview(c);
    if (!c.group && c.other !== me.uid)
      docs.forEach((d) => { const m = d.data(); if (m.from !== me.uid && m.status === "sent" && !d.metadata.hasPendingWrites) updateDoc(d.ref, { status: "delivered" }).catch(() => {}); });
    if (!first) s.docChanges().forEach((ch) => {
      const m = ch.doc.data();
      if (ch.type === "added" && !ch.doc.metadata.hasPendingWrites && m.from !== me.uid && m.text !== undefined
        && !notified.has(ch.doc.id) && ms(m.time) > Date.now() - 60000 && (current !== c.id || !document.hasFocus())) {
        notified.add(ch.doc.id); notify(c, m);
      }
    });
    first = false; renderList(); updateTitle();
  }, () => {});
}

function refreshPreview(c) {
  const v = (c.pdocs || []).filter((d) => vis(c, d));
  c.last = v.length ? v[v.length - 1].data() : null;
  if (c.last) c.order = Math.max(c.order || 0, ms(c.last.time));
  if (c.group) {
    const gr = (mineDoc().gread || {})[c.id], lastT = c.last ? ms(c.last.time) : 0;
    if (gr === undefined) {
      if (lastT && users.has(me.uid) && c.gbase !== lastT) { c.gbase = lastT; updateDoc(doc(db, "users", me.uid), { ["gread." + c.id]: lastT }).catch(() => {}); }
      c.unread = 0; c.ment = false;
    } else {
      const nw = v.filter((d) => d.data().from !== me.uid && ms(d.data().time) > gr);
      c.unread = nw.length; c.ment = nw.some((d) => mentionsMe(d.data().text));
    }
  } else { c.unread = v.filter((d) => d.data().from !== me.uid && d.data().status !== "read").length; c.ment = false; }
}

function notify(c, m) {
  if (isMuted(c)) return;
  try {
    const who = c.group ? `${nameOf(c)} · ${users.get(m.from)?.name || ""}` : nameOf(c);
    const n = new Notification(who, { body: preview(m), icon: "icon.png", silent: false });
    n.onclick = () => { window.focus(); openChat(c.id); };
  } catch (e) {}
}
function updateTitle() {
  const n = [...chats.values()].reduce((a, c) => a + (c.unread || 0), 0);
  document.title = (n ? `(${n}) ` : "") + "StyleConnect";
}

/* ---------- список чатов ---------- */
const nameOf = (c) => c.group ? c.name : (c.other === me.uid ? "Избранное" : users.get(c.other)?.name || "…");
const avatarOf = (c) => c.group ? (c.avatar || "") : users.get(c.other)?.avatar || "";
const keyOf = (c) => c.group ? c.id : c.other;
const mineDoc = () => users.get(me.uid) || {};
const isMuted = (c) => (mineDoc().muted || []).includes(keyOf(c));
const vis = (c, d) => { // скрытые «у меня» и очищенные сообщения
  const m = d.data();
  if ((m.hidden || []).includes(me.uid)) return false;
  const cl = (mineDoc().cleared || {})[keyOf(c)] || 0, t = ms(m.time);
  return !(cl && t && t <= cl);
};
const authorName = (m, c) => m.from === me.uid ? me.name : (users.get(m.from)?.name || nameOf(c));
const fmtSeen = (u) => {
  if (!u) return "";
  if (u.hideSeen) return "был(а) недавно";
  const seen = ms(u.seen);
  return seen && Date.now() - seen < 120000 ? "в сети" : seen ? "был(а) " + new Date(seen).toLocaleString("ru", { hour: "2-digit", minute: "2-digit", day: "numeric", month: "short" }) : "";
};
const mentionsMe = (t) => !!t && new RegExp("(^|[^A-Za-z0-9_])@" + (me.handle || "").replace(/[^A-Za-z0-9_]/g, "") + "(?![A-Za-z0-9_])", "i").test(t);
const isTyping = (c) => !c.group && c.other !== me.uid && Date.now() - (c.typAt || 0) < 5000;
function preview(m) {
  if (!m) return "";
  if (m.kind === "image") return "Фото" + (m.text ? " · " + m.text : "");
  if (m.kind === "poll") return "Опрос: " + (m.text || "");
  if (m.kind === "circle") return "Видеокружок";
  if (m.kind === "voice") return "Голосовое сообщение";
  if (m.kind === "file") return "Файл: " + (m.fname || "");
  return m.text || "";
}

let folder = 0;
const folderOk = (c) => folder === 1 ? !c.group : folder === 2 ? c.group && !c.channel : folder === 3 ? !!c.channel : folder === 4 ? c.unread > 0 : folder === 5 ? !c.group && contacts[c.other] !== undefined : true;
function renderFolders() {
  const box = $("folders"); box.innerHTML = "";
  ["Все", "Личные", "Группы", "Каналы", "Новые", "Контакты"].forEach((t, i) => box.append(h("button", { class: "fchip" + (folder === i ? " on" : ""), onclick: () => { folder = i; renderFolders(); renderList(); } }, t)));
}
function renderList() {
  if (!$("folders").children.length) renderFolders();
  const q = $("search").value.trim().toLowerCase().replace(/^@/, "");
  const list = [...chats.values()]
    .filter((c) => q || folderOk(c))
    .filter((c) => !q || nameOf(c).toLowerCase().includes(q) || users.get(c.other)?.handle?.includes(q))
    .sort((a, b) => (pins.has(b.id) - pins.has(a.id)) || (b.order - a.order));
  const box = $("list"); box.innerHTML = "";
  if (!list.length && !q) box.append(h("div", { class: "none" }, "Тут пока ничего нет"));
  if (q) box.append(h("div", { class: "shead" }, "Чаты и контакты"));
  if (q && !list.length) box.append(h("div", { class: "none", style: "margin:10px" }, "Среди ваших чатов нет совпадений"));
  list.forEach((c) => {
    const sub = isTyping(c) ? h("small", { class: "typing" }, "печатает…")
      : h("small", {}, c.last ? (c.last.from === me.uid ? "Вы: " : (c.group ? (users.get(c.last.from)?.name || "") + ": " : "")) + preview(c.last)
        : (c.group ? c.members.length + (c.channel ? " подписчиков" : " участников") : "@" + (users.get(c.other)?.handle || "")));
    const row = h("div", { class: "chat" + (current === c.id ? " on" : ""), onclick: () => openChat(c.id),
      oncontextmenu: (e) => { e.preventDefault(); menuAt(e, [[pins.has(c.id) ? "Открепить" : "Закрепить", () => togglePin(c.id)]]); } },
      av(nameOf(c), avatarOf(c)),
      h("div", { class: "t" }, h("b", {}, pins.has(c.id) ? ico("pin", 13) : null, isMuted(c) ? ico("bellOff", 13) : null, nameOf(c)), sub),
      h("div", { class: "r" }, h("small", {}, c.last ? hhmm(ms(c.last.time)) : ""), c.ment ? h("span", { class: "badge", style: "margin-right:4px" }, "@") : null, c.unread ? h("span", { class: "badge" }, String(c.unread)) : null));
    box.append(row);
  });
  if (folder === 5 && !q) Object.keys(contacts).filter((uid) => !chats.has(chatIdOf(me.uid, uid))).forEach((uid) => {
    const u = users.get(uid) || {};
    box.append(h("div", { class: "chat", onclick: () => openWith(uid) }, av(u.name || "…", u.avatar || ""), h("div", { class: "t" }, h("b", {}, u.name || "…"), h("small", {}, "@" + (u.handle || "")))));
  });
  if (q) searchExtra(box, q);
}
const hl = (text, q) => {
  const i = text.toLowerCase().indexOf(q); if (i < 0) return [text];
  return [text.slice(0, i), h("mark", {}, text.slice(i, i + q.length)), text.slice(i + q.length)];
};
function searchExtra(box, q) {
  if (/^[a-z0-9_]{3,20}$/.test(q)) {
    box.append(h("div", { class: "shead" }, "Глобальный поиск"));
    const row = h("div", { class: "chat", onclick: async () => {
      note("Ищу…");
      try { const hd = await getDoc(doc(db, "handles", q)); if (!hd.exists()) return note("Пользователь не найден", 3000); note(""); $("search").value = ""; openWith(hd.data().uid); }
      catch (err) { note("Ошибка поиска: " + err.code); }
    } }, h("div", { class: "avc" }, ico("search", 20)), h("div", { class: "t" }, h("b", {}, "@" + q), h("small", {}, "Найти человека по имени пользователя")));
    box.append(row);
  }
  const c = current && cur();
  if (c && q.length >= 2) {
    const hits = curDocs.filter((d) => vis(c, d) && (d.data().text || "").toLowerCase().includes(q)).slice(-30).reverse();
    if (hits.length) {
      box.append(h("div", { class: "shead" }, "Сообщения в чате «" + nameOf(c) + "»"));
      hits.forEach((d) => {
        const m = d.data(), t = (m.text || "").replace(/\s+/g, " "), i = Math.max(0, t.toLowerCase().indexOf(q) - 20);
        box.append(h("div", { class: "chat hit", onclick: () => {
          const el = document.querySelector(`#msgs [data-id="${d.id}"]`);
          if (el) { el.scrollIntoView({ block: "center", behavior: "smooth" }); el.classList.add("flash"); setTimeout(() => el.classList.remove("flash"), 1600); }
        } }, h("div", { class: "t" }, h("b", {}, m.from === me.uid ? "Вы" : (users.get(m.from)?.name || "…"), h("small", { style: "float:right;font-weight:400" }, hhmm(ms(m.time)))),
          h("small", {}, (i ? "…" : ""), ...hl(t.slice(i, i + 90), q)))));
      });
    }
  }
}
function togglePin(id) {
  pins.has(id) ? pins.delete(id) : pins.add(id);
  localStorage.setItem("pins", JSON.stringify([...pins])); renderList(); showInfo();
}
$("search").oninput = renderList;
$("search").onkeydown = async (e) => {
  if (e.key !== "Enter") return;
  const nick = $("search").value.trim().replace(/^@/, "").toLowerCase();
  if (!/^[a-z0-9_]{3,20}$/.test(nick)) return;
  note("Ищу…");
  try {
    const hd = await getDoc(doc(db, "handles", nick));
    if (!hd.exists()) return note("Пользователь не найден");
    note(""); $("search").value = ""; openWith(hd.data().uid);
  } catch (err) { note("Ошибка поиска: " + err.code); }
};
function openWith(uid) {
  const id = chatIdOf(me.uid, uid); watchUser(uid);
  if (!chats.has(id)) upsert(id, { group: false, other: uid, typing: {}, order: Date.now(), path: `chats/${id}/messages` });
  openChat(id);
}

/* ---------- меню ---------- */
let menuEl = null;
function closeMenu() { menuEl && menuEl.remove(); menuEl = null; document.querySelectorAll(".m.sel").forEach((x) => x.classList.remove("sel")); }
function menuAt(e, items, extra) {
  closeMenu();
  menuEl = h("div", { class: "menu" }, extra || null,
    items.map(([label, fn, danger]) => {
      const t = /^\{(\w+)\}(.*)$/.exec(label);
      return h("div", { class: "mi" + (danger ? " danger" : ""), onclick: () => { closeMenu(); fn(); } }, t ? [ico(t[1], 18), t[2]] : label);
    }));
  document.body.append(menuEl);
  const r = menuEl.getBoundingClientRect();
  menuEl.style.left = Math.max(4, Math.min(e.clientX, innerWidth - r.width - 4)) + "px";
  menuEl.style.top = Math.max(4, Math.min(e.clientY, innerHeight - r.height - 4)) + "px";
}
document.addEventListener("click", (e) => { if (menuEl && !menuEl.contains(e.target)) closeMenu(); }, true);
document.addEventListener("keydown", (e) => { if (e.key === "Escape") { closeStory(); closeMenu(); closeModal(); $("zoom").classList.add("hidden"); } });

$("menuBtn").onclick = (e) => {
  e.stopPropagation(); const r = e.currentTarget.getBoundingClientRect();
  menuAt({ clientX: r.left, clientY: r.bottom + 4 }, [
    ["{user}Мой профиль", editProfile], ["{users}Новая группа", newGroup], ["{link}Вступить по ссылке", joinGroup],
    ["{settings}Настройки", settingsDialog],
    ["{star}Избранное", () => openWith(me.uid)], ["{logout}Выйти", () => signOut(auth), true]]);
};

/* ---------- модальные окна ---------- */
let modalEl = null;
function closeModal() { modalEl && modalEl.remove(); modalEl = null; }
function modal(title, body, buttons) {
  closeModal();
  modalEl = h("div", { class: "veil", onmousedown: (e) => e.target === modalEl && closeModal() },
    h("div", { class: "card" }, h("h3", {}, title), body,
      h("div", { class: "btns" }, buttons.map(([l, f, primary]) => h("button", { class: primary ? "btn" : "btn ghost", onclick: f }, l)))));
  document.body.append(modalEl);
  modalEl.querySelector("input,textarea")?.focus();
}

function settingsDialog(page = "privacy") {
  const body = h("div", { class: "col" });
  const flag = (field, title, sub) => {
    const cb = h("input", { type: "checkbox" }); cb.checked = !!mineDoc()[field];
    cb.onchange = () => updateDoc(doc(db, "users", me.uid), field === "hideSeen"
      ? (cb.checked ? { hideSeen: true, seen: deleteField() } : { hideSeen: false, seen: serverTimestamp() })
      : { [field]: cb.checked }).catch((x) => note("Не удалось: " + x.code));
    return h("label", { class: "sw" }, cb, h("div", {}, title, sub ? h("small", {}, sub) : null));
  };
  const pages = {
    notif: ["Уведомления", () => [
      h("div", {}, ico("bell", 16), " Push на телефон: " + (PUSH_URL.startsWith("http") ? "включён" : "выключен")),
      h("small", { class: "mut" }, "Отключить звук отдельного чата можно в его меню ⋮.")]],
    privacy: ["Конфиденциальность", () => [
      h("div", { class: "sec" }, "Кто видит мои данные"),
      flag("hideSeen", "Скрывать «был(а) в сети»", "Остальные увидят «был(а) недавно»"),
      flag("hideAvatar", "Скрывать фото профиля", "Другие увидят только букву"),
      flag("hideBirthday", "Скрывать дату рождения"),
      h("div", { class: "sec" }, "Сообщения"),
      flag("noRead", "Не отправлять отчёт о прочтении", "Собеседники не увидят, что вы прочитали"),
      flag("noTyping", "Не показывать, что я печатаю"),
      flag("hideFwd", "Скрывать ссылку на профиль", "При пересылке ваших сообщений на имя нельзя будет нажать"),
      h("div", { class: "sec" }, "Заблокированные"),
      ...((mineDoc().blocked || []).length ? (mineDoc().blocked || []).map((uid) => { watchUser(uid); return h("div", { class: "row" }, h("span", { style: "flex:1" }, users.get(uid)?.name || uid.slice(0, 6)),
        h("button", { class: "btn ghost", onclick: () => { block(uid, false); setTimeout(() => settingsDialog("privacy"), 400); } }, "Разблокировать")); })
        : [h("small", { class: "mut" }, "Нет заблокированных")])]],
    chat: ["Чаты", () => {
      const th = localStorage.getItem("sc.theme") || "auto", sc = Number(localStorage.getItem("sc.scale") || 1);
      const sel = h("select", { class: "f" }, [["auto", "Как в системе"], ["light", "Светлая"], ["dark", "Тёмная"]].map(([v, l]) => h("option", { value: v, selected: v === th }, l)));
      sel.onchange = () => { localStorage.setItem("sc.theme", sel.value); applyUi(); };
      const rng = h("input", { type: "range", min: "0.85", max: "1.3", step: "0.05", value: String(sc) });
      const lab = h("small", { class: "mut" }, "Размер: " + Math.round(sc * 100) + "%");
      rng.oninput = () => { localStorage.setItem("sc.scale", rng.value); applyUi(); lab.textContent = "Размер: " + Math.round(rng.value * 100) + "%"; };
      const dot = (bg, on, click) => h("span", { style: `width:34px;height:34px;border-radius:50%;background:${bg};cursor:pointer;display:inline-block;border:3px solid ${on ? "var(--text)" : "transparent"}`, onclick: click });
      const accRow = h("div", { class: "row", style: "gap:10px" }), wallRow = h("div", { class: "row", style: "gap:10px" });
      const fill = () => {
        accRow.innerHTML = ""; wallRow.innerHTML = "";
        const a = Number(lsGet("sc.accent", "0")), w = Number(lsGet("sc.wall", "0"));
        ACCENTS.forEach((c, n) => accRow.append(dot(c, a === n, () => { localStorage.setItem("sc.accent", n); applyUi(); fill(); })));
        (isDarkNow() ? WALLS_D : WALLS_L).forEach((c, n) => wallRow.append(dot(c || "var(--wall)", w === n, () => { localStorage.setItem("sc.wall", n); applyUi(); fill(); })));
      };
      fill();
      sel.onchange = () => { localStorage.setItem("sc.theme", sel.value); applyUi(); fill(); };
      const en = h("input", { type: "checkbox" }); en.checked = lsGet("sc.enter", "1") === "1";
      en.onchange = () => localStorage.setItem("sc.enter", en.checked ? "1" : "0");
      const pt = h("input", { type: "checkbox" }); pt.checked = lsGet("sc.pat", "1") === "1";
      pt.onchange = () => { localStorage.setItem("sc.pat", pt.checked ? "1" : "0"); applyUi(); };
      return [h("div", { class: "sec" }, "Тема"), sel, h("div", { class: "sec" }, "Цвет интерфейса"), accRow, h("div", { class: "sec" }, "Фон чата"), wallRow, h("label", { class: "sw" }, pt, h("div", {}, "Узор на фоне", h("small", {}, "Сердечки, звёздочки и надписи"))),
        h("div", { class: "sec" }, "Размер интерфейса"), rng, lab,
        h("div", { class: "sec" }, "Отправка"), h("label", { class: "sw" }, en, h("div", {}, "Enter отправляет сообщение", h("small", {}, "Выключено: отправка по Ctrl+Enter, Enter переносит строку")))];
    }],
    about: ["О приложении", () => [
      h("div", { style: "text-align:center" }, h("img", { src: "logo.png", style: "width:80px;border-radius:18px" }), h("h3", { style: "margin:6px 0" }, "StyleConnect"),
        h("div", { class: "mut" }, "Сборка № " + (appNum || "(сайт)") + " · версия " + (appVer || "—"))),
      h("button", { class: "btn ghost", onclick: () => { note("Проверяю обновления…"); checkUpdate(); } }, "Проверить обновления"),
      h("small", { class: "mut" }, "Сообщения хранятся на сервере проекта в открытом виде, и владелец проекта технически может их прочитать.")]],
  };
  const render = () => {
    body.innerHTML = "";
    body.append(h("div", { class: "stabs" }, Object.entries(pages).map(([k, [t]]) => h("button", { class: k === page ? "on" : "", onclick: () => { page = k; render(); } }, t))));
    body.append(...pages[page][1]());
    body.append(h("a", { href: "https://www.donationalerts.com/r/zyphera_styleconnect", target: "_blank", rel: "noopener", style: "display:block;margin-top:14px;color:#0a84ff;font-weight:500;text-decoration:none;cursor:pointer" }, "Поддержать автора проекта"));
  };
  render();
  modal("Настройки", body, [["Закрыть", closeModal, true]]);
}
function newGroup() {
  const name = h("input", { class: "f", placeholder: "Название группы", maxlength: "60" });
  const who = h("textarea", { class: "f", placeholder: "@имена участников через запятую", rows: "3" });
  const chk = h("input", { type: "checkbox" });
  const err = h("div", { class: "err" });
  modal("Новая группа или канал", h("div", { class: "col" }, name, h("label", { class: "sw" }, chk, h("div", {}, "Канал", h("small", {}, "Писать смогут только админы"))), who, err), [
    ["Отмена", closeModal],
    ["Создать", async () => {
      const n = name.value.trim(); if (!n) return (err.textContent = "Введите название");
      const ids = [me.uid];
      for (const x of who.value.split(/[,\s]+/).map((s) => s.replace(/^@/, "").toLowerCase()).filter(Boolean)) {
        const hd = await getDoc(doc(db, "handles", x)).catch(() => null);
        if (hd?.exists()) ids.push(hd.data().uid); else return (err.textContent = "Не найден @" + x);
      }
      try {
        const ref = await addDoc(collection(db, "groups"), { name: n.slice(0, 60), owner: me.uid, admins: [me.uid], members: [...new Set(ids)], created: serverTimestamp(), ch: chk.checked });
        pendingOpen = ref.id; closeModal();
      } catch (e) { err.textContent = "Не удалось создать: " + e.code; }
    }, true]]);
}

async function uploadFile(blob, name) {
  const fd = new FormData(); fd.append("file", blob, name); fd.append("upload_preset", PRESET);
  const r = await fetch(`https://api.cloudinary.com/v1_1/${CLOUD}/auto/upload`, { method: "POST", body: fd });
  const j = await r.json(); if (!r.ok) throw new Error(j.error?.message || r.status);
  return j.secure_url;
}

function editProfile() {
  const u = users.get(me.uid) || me;
  const name = h("input", { class: "f", value: u.name, maxlength: "60", placeholder: "Имя" });
  const nick = h("input", { class: "f", value: "@" + u.handle, maxlength: "21", placeholder: "@имя" });
  const bio = h("textarea", { class: "f", rows: "3", maxlength: "200", placeholder: "О себе" }); bio.value = u.bio || "";
  const bday = h("input", { class: "f", value: u.birthday || "", maxlength: "10", placeholder: "Дата рождения (ДД.ММ.ГГГГ)" });
  const pic = av(u.name, u.avatar, 96); pic.classList.add("click");
  const file = h("input", { type: "file", accept: "image/*", class: "hidden" });
  const err = h("div", { class: "err" });
  pic.onclick = () => file.click();
  file.onchange = async () => {
    const f = file.files[0]; if (!f) return; err.textContent = "Загружаю…";
    try { const url = await uploadFile(f, f.name); await updateDoc(doc(db, "users", me.uid), { avatar: url }); paint(pic, u.name, url); err.textContent = ""; }
    catch (e) { err.textContent = "Не удалось: " + (e.code || e.message); }
  };
  modal("Мой профиль", h("div", { class: "col" }, h("div", { style: "align-self:center" }, pic, file), h("small", { class: "mut", style: "text-align:center" }, "Нажмите на фото, чтобы сменить"), name, nick, bio, bday, err), [
    ["Отмена", closeModal],
    ["Сохранить", async () => {
      const n = name.value.trim(), hd = nick.value.trim().replace(/^@/, "").toLowerCase();
      if (!n) return (err.textContent = "Введите имя");
      if (!/^[a-z0-9_]{3,20}$/.test(hd)) return (err.textContent = "@имя: 3–20 латинских букв, цифр или _");
      const bd = bday.value.trim();
      if (bd && !/^(0[1-9]|[12][0-9]|3[01])\.(0[1-9]|1[0-2])\.(19|20)[0-9]{2}$/.test(bd)) return (err.textContent = "Дата рождения: ДД.ММ.ГГГГ");
      try {
        const b = writeBatch(db);
        b.update(doc(db, "users", me.uid), { name: n.slice(0, 60), handle: hd, bio: bio.value.trim().slice(0, 200), birthday: bd });
        if (hd !== u.handle) { b.delete(doc(db, "handles", u.handle)); b.set(doc(db, "handles", hd), { uid: me.uid }); }
        await b.commit(); closeModal();
      } catch (e) { err.textContent = "Это @имя занято или нет доступа"; }
    }, true]]);
}

/* ---------- чат ---------- */
const cur = () => chats.get(current);
const iBlocked = (uid) => (users.get(me.uid)?.blocked || []).includes(uid);
const blockedMe = (uid) => (users.get(uid)?.blocked || []).includes(me.uid);

function closeChat() {
  current = null; if (offMsgs) offMsgs(); offMsgs = null; curDocs = [];
  ["head", "msgs", "bar", "blockBar"].forEach((x) => $(x).classList.add("hidden"));
  $("empty").classList.remove("hidden"); $("app").classList.remove("inchat"); closeInfo(); renderList();
}

function openChat(id) {
  if (!chats.has(id)) return;
  current = id; cancelEdit(); closeInfo(); closeSearch();
  if (offMsgs) offMsgs();
  $("empty").classList.add("hidden"); ["head", "msgs"].forEach((x) => $(x).classList.remove("hidden"));
  $("app").classList.add("inchat"); $("msgs").innerHTML = "";
  renderList(); renderHead(); renderBar();
  msgLimit = 100; subscribe(); $("text").focus();
}
let msgLimit = 100, anchor = null;
function subscribe() {
  const c = cur(); if (!c) return;
  if (offMsgs) offMsgs();
  offMsgs = onSnapshot(query(collection(db, c.path), orderBy("time"), limitToLast(msgLimit)), (s) => {
    if (current !== c.id) return;
    curDocs = s.docs.filter((d) => d.data().text !== undefined);
    c.more = s.docs.length >= msgLimit;
    renderMsgs(); markRead();
  }, (e) => note("Нет доступа к сообщениям: " + e.code, 8000));
}
$("msgs").addEventListener("scroll", () => {
  const box = $("msgs"), c = cur();
  if (box.scrollTop < 60 && c?.more && !anchor) {
    anchor = { h: box.scrollHeight, t: box.scrollTop }; c.more = false;
    msgLimit += 100; subscribe();
  }
});

function renderHead() {
  const c = cur(); if (!c) return;
  const canCall = !c.group && c.other !== me.uid && !iBlocked(c.other) && !blockedMe(c.other);
  $("callA").classList.toggle("hidden", !canCall); $("callV").classList.toggle("hidden", !canCall);
  const a = $("hav"); paint(a, nameOf(c), avatarOf(c));
  $("hname").textContent = nameOf(c);
  let sub = "";
  if (c.group) sub = c.members.length + (c.channel ? " подписчиков" : " участников");
  else if (c.other === me.uid) sub = "Ваши заметки";
  else if (isTyping(c)) sub = "печатает…";
  else {
    sub = fmtSeen(users.get(c.other));
  }
  $("hsub").textContent = sub; $("hsub").classList.toggle("typing", sub === "печатает…");
  renderPin();
}
$("headInfo").onclick = () => $("info").classList.contains("hidden") ? showInfo() : closeInfo();
$("back").onclick = () => { $("app").classList.remove("inchat"); };

function renderBar() {
  const c = cur(); if (!c) return;
  const mine = !c.group && c.other !== me.uid && iBlocked(c.other);
  const theirs = !c.group && c.other !== me.uid && blockedMe(c.other);
  const ro = c.group && !gcan(c, "send");
  const media = gcan(c, "media");
  ["attach", "cam", "mic"].forEach((id) => $(id).classList.toggle("hidden", !media));
  $("bar").classList.toggle("hidden", mine || theirs || ro);
  $("blockBar").classList.toggle("hidden", !(mine || theirs || ro));
  $("blockBar").innerHTML = "";
  if (ro) { $("blockBar").append(c.channel ? "Писать в канал могут только админы" : "Администратор ограничил отправку сообщений"); return; }
  if (mine) $("blockBar").append("Вы заблокировали этого пользователя ", h("button", { class: "btn ghost", onclick: () => block(c.other, false) }, "Разблокировать"));
  else if (theirs) $("blockBar").append("Пользователь ограничил получение сообщений");
}
async function block(uid, on) {
  try { await updateDoc(doc(db, "users", me.uid), { blocked: on ? arrayUnion(uid) : arrayRemove(uid) }); }
  catch (e) { note("Не удалось: " + e.code); }
}

function renderPin() {
  const c = cur(), box = $("pinbar"); if (!c) return;
  box.innerHTML = "";
  box.classList.toggle("hidden", !c.pin);
  if (!c.pin) return;
  box.append(h("div", { class: "pt", onclick: () => { const el = $("msgs").querySelector(`[data-id="${c.pin.id}"]`); el && el.scrollIntoView({ block: "center" }); } }, ico("pin", 15), " " + (c.pin.text || "Сообщение")),
    h("button", { class: "round", title: "Открепить", onclick: () => pinMsg(null) }, ico("close", 18)));
}
async function pinMsg(d) {
  const c = cur(); if (!c) return;
  const value = d ? { id: d.id, text: preview(d.data()).slice(0, 100) } : deleteField();
  try {
    if (c.group) await updateDoc(doc(db, "groups", c.id), { pin: value });
    else await setDoc(doc(db, "chats", c.id), { members: c.id.split("_"), pin: value }, { merge: true });
  } catch (e) { note(c.group ? "Закреплять в группе могут только админы" : "Не удалось: " + e.code); }
}
async function inviteLink(reset) {
  const c = cur(); if (!c || !c.group) return;
  let code = reset ? "" : c.inv;
  try {
    if (!code) { code = crypto.randomUUID().replace(/-/g, "").slice(0, 12); await updateDoc(doc(db, "groups", c.id), { inv: code }); c.inv = code; }
    const link = `sc-join:${c.id}:${code}`;
    await navigator.clipboard?.writeText(link); note("Ссылка-приглашение скопирована — отправьте её другу", 6000);
  } catch (e) { note("Ссылку создают админы группы"); }
}
function joinGroup() {
  const inp = h("input", { class: "f", placeholder: "sc-join:…" }), err = h("div", { class: "err" });
  modal("Вступить в группу", h("div", { class: "col" }, h("div", { class: "mut" }, "Вставьте ссылку-приглашение от админа группы."), inp, err), [
    ["Отмена", closeModal],
    ["Вступить", async () => {
      const m = inp.value.match(/sc-join:([A-Za-z0-9]{10,40}):([A-Za-z0-9]{8,40})/);
      if (!m) return (err.textContent = "Это не ссылка-приглашение");
      try { await updateDoc(doc(db, "groups", m[1]), { members: arrayUnion(me.uid), jc: m[2] }); pendingOpen = m[1]; closeModal(); }
      catch (e) { err.textContent = "Ссылка недействительна или устарела"; }
    }, true]]);
}
function linkify(t) {
  return t.split(/(https?:\/\/[^\s]+|@[A-Za-z0-9_]{3,20})/g).map((p, i) => i % 2 ? (p[0] === "@" ? h("span", { class: "men" }, p) : h("a", { href: p, target: "_blank", rel: "noopener" }, p)) : p);
}
function circleEl(m) {
  const v = h("video", { class: "circ", src: m.url, preload: "metadata", playsinline: "" });
  v.onloadedmetadata = () => { try { v.currentTime = 0.1; } catch (_) {} };
  v.onclick = () => (v.paused ? v.play() : v.pause());
  return v;
}
$("cam").onclick = async () => {
  if (!current) return;
  let stream;
  try { stream = await navigator.mediaDevices.getUserMedia({ video: { width: 480, height: 480, facingMode: "user" }, audio: true }); }
  catch (e) { return note("Нет доступа к камере или микрофону"); }
  const v = h("video", { class: "circ", autoplay: "", playsinline: "", style: "margin:0 auto" }); v.muted = true; v.srcObject = stream;
  const tm = h("div", { class: "mut", style: "text-align:center;margin-top:8px" }, "Нажмите «Записать» (до 30 секунд)");
  let mr = null, parts = [], t0 = 0, cancel = false;
  const stopAll = () => { clearInterval(watch); stream.getTracks().forEach((x) => x.stop()); };
  const watch = setInterval(() => {
    if (!v.isConnected) { cancel = true; if (mr && mr.state !== "inactive") mr.stop(); stopAll(); return; }
    if (mr && mr.state === "recording") {
      const s = Math.floor((Date.now() - t0) / 1000); tm.textContent = "● " + Math.floor(s / 60) + ":" + String(s % 60).padStart(2, "0");
      if (s >= 30) mr.stop();
    }
  }, 250);
  modal("Видеокружок", h("div", {}, v, tm), [
    ["Отмена", () => { cancel = true; if (mr && mr.state !== "inactive") mr.stop(); stopAll(); closeModal(); }],
    ["Записать", () => {
      const b = modalEl.querySelectorAll(".btns button")[1];
      if (!mr) {
        mr = new MediaRecorder(stream, { videoBitsPerSecond: 700000 });
        mr.ondataavailable = (e) => e.data.size && parts.push(e.data);
        mr.onstop = async () => {
          const dur = Math.round((Date.now() - t0) / 1000); stopAll(); closeModal();
          if (cancel || dur < 1) return;
          const blob = new Blob(parts, { type: mr.mimeType || "video/webm" });
          note("Отправляю кружок…", 60000);
          try { const url = await uploadFile(blob, "circle.webm"); await post({ text: "", url, fname: "circle", kind: "circle", dur }); note(""); }
          catch (e) { note("Не удалось отправить: " + (e.message || e.code), 8000); }
        };
        mr.start(); t0 = Date.now(); b.textContent = "Отправить";
      } else if (mr.state === "recording") mr.stop();
    }, true],
  ]);
};
function pollEl(d, m) {
  const votes = m.votes || {}, total = Object.keys(votes).length, mine = votes[me.uid];
  const box = h("div", { class: "poll" }, h("b", {}, m.text || ""), h("small", { class: "mut" }, total ? "Проголосовало: " + total : "Опрос"));
  m.opts.forEach((o, i) => {
    const n = Object.values(votes).filter((x) => x === i).length, pc = total ? Math.round(n * 100 / total) : 0;
    box.append(h("button", { class: "opt" + (mine === i ? " on" : ""), onclick: (e) => {
      e.stopPropagation();
      updateDoc(d.ref, { [`votes.${me.uid}`]: mine === i ? deleteField() : i }).catch((x) => note("Не удалось: " + x.code));
    } }, h("span", { class: "fill", style: `width:${pc}%` }), h("span", { class: "lbl" }, (mine === i ? "✓ " : "") + o), total ? h("span", { class: "pc" }, pc + "%") : null));
  });
  return box;
}
function pollDialog() {
  const q = h("input", { class: "f", maxlength: "200", placeholder: "Вопрос" });
  const opts = [0, 1, 2, 3, 4, 5].map((i) => h("input", { class: "f", type: "text", maxlength: "80", placeholder: "Вариант " + (i + 1), onkeydown: (e) => e.stopPropagation() }));
  q.type = "text";
  const err = h("div", { class: "mut" });
  modal("Новый опрос", h("div", { class: "col" }, q, ...opts, err), [["Отмена", closeModal], ["Отправить", async () => {
    const list = opts.map((x) => x.value.trim()).filter(Boolean);
    if (!q.value.trim()) return (err.textContent = "Введите вопрос");
    if (list.length < 2) return (err.textContent = "Нужно минимум два варианта");
    closeModal(); await post({ text: q.value.trim(), kind: "poll", opts: list }).catch((e) => note("Не удалось: " + e.code));
  }, true]]);
}
/* ---------- истории (24 часа) ---------- */
const DAY = 864e5;
let stories = new Map(), storiesStop = null, storyEl = null, storyTimer = null;
const storiesOf = (uid) => (stories.get(uid) || []).filter((x) => x.t > Date.now() - DAY);
function watchStories() {
  stopStories();
  storiesStop = onSnapshot(query(collection(db, "stories"), where("created", ">", new Date(Date.now() - DAY))), (s) => {
    const m = new Map();
    s.docs.forEach((d) => {
      const x = d.data(); if (!x.uid || !x.url) return;
      const t = x.created?.toMillis ? x.created.toMillis() : Date.now();
      if (!m.has(x.uid)) m.set(x.uid, []);
      m.get(x.uid).push({ id: d.id, ref: d.ref, uid: x.uid, url: x.url, video: !!x.video, t, views: Object.keys(x.views || {}), likes: Object.keys(x.likes || {}) });
      if (x.uid !== me.uid) watchUser(x.uid);
    });
    m.forEach((a) => a.sort((p, q) => p.t - q.t));
    stories = m; renderStories();
  }, () => {});
  getDocs(query(collection(db, "stories"), where("uid", "==", me.uid))).then((s) => s.docs.forEach((d) => {
    const t = d.data().created?.toMillis?.(); if (t && t < Date.now() - DAY) deleteDoc(d.ref).catch(() => {});
  })).catch(() => {});
}
function stopStories() { if (storiesStop) storiesStop(); storiesStop = null; stories = new Map(); closeStory(); const b = $("stories"); if (b) b.innerHTML = ""; }
function renderStories() {
  const box = $("stories"); if (!box || !me) return;
  box.innerHTML = "";
  const mine = storiesOf(me.uid), u0 = users.get(me.uid) || me;
  const bubble = (uid, name, url, unseen, label, extra) => {
    const a = av(name, url, 48);
    const w = h("div", { class: "sbub" + (unseen ? " new" : ""), onclick: () => openStory(uid) }, h("div", { class: "ring" }, a), h("small", {}, label), extra || null);
    return w;
  };
  const file = h("input", { type: "file", accept: "image/*,video/*", class: "hidden", onchange: async () => {
    const f = file.files[0]; file.value = ""; if (!f) return;
    if (f.size > 10 * 1024 * 1024) return note("Файл больше 10 МБ");
    note("Загружаю историю…", 20000);
    try {
      const url = await uploadFile(f, f.name);
      await addDoc(collection(db, "stories"), { uid: me.uid, url, video: f.type.startsWith("video"), created: serverTimestamp() });
      note("");
    } catch (e) { note("Не удалось добавить историю: " + (e.code || e.message)); }
  } });
  const plus = h("span", { class: "splus", title: "Добавить историю", onclick: (e) => { e.stopPropagation(); file.click(); } }, "+");
  const my = bubble(mine.length ? me.uid : "", u0.name, u0.avatar, false, "Моя", plus);
  if (!mine.length) my.onclick = () => file.click();
  box.append(file, my);
  [...stories.keys()].filter((u) => u !== me.uid && storiesOf(u).length)
    .sort((a, b) => {
      const ua = storiesOf(a).some((x) => !x.views.includes(me.uid)), ub = storiesOf(b).some((x) => !x.views.includes(me.uid));
      return ub - ua || storiesOf(b).at(-1).t - storiesOf(a).at(-1).t;
    })
    .forEach((uid) => { const u = users.get(uid) || {}; box.append(bubble(uid, u.name || "?", u.avatar, storiesOf(uid).some((x) => !x.views.includes(me.uid)), u.name || "…")); });
}
function closeStory() { clearTimeout(storyTimer); if (storyEl) { storyEl.remove(); storyEl = null; renderStories(); } }
function openStory(uid) {
  const list = storiesOf(uid); if (!list.length) return;
  closeStory();
  let i = Math.max(0, list.findIndex((x) => !x.views.includes(me.uid)));
  const bars = h("div", { class: "sbars" }), media = h("div", { class: "smedia" });
  const u = users.get(uid) || {}, mineS = uid === me.uid;
  const info = h("div", { class: "shead" }, av(u.name || "?", u.avatar, 36), h("div", {}, h("b", {}, mineS ? "Моя история" : (u.name || "…")), h("small", { class: "when" })),
    h("button", { class: "round", onclick: closeStory }, "✕"));
  const foot = h("div", { class: "sfoot" });
  storyEl = h("div", { class: "story" }, media, h("div", { class: "szl", onclick: () => go(i - 1) }), h("div", { class: "szr", onclick: () => go(i + 1) }), h("div", { class: "stop" }, bars, info), foot);
  document.body.append(storyEl);
  function go(n) {
    clearTimeout(storyTimer);
    if (n < 0) n = 0;
    if (n >= list.length) return closeStory();
    i = n; const s = list[i];
    bars.innerHTML = ""; list.forEach((_, k) => bars.append(h("i", { class: k < i ? "done" : k === i ? "cur" : "" }, h("b", {}))));
    info.querySelector(".when").textContent = hhmm(s.t);
    media.innerHTML = "";
    const dur = (ms2) => { const b = bars.children[i]?.firstChild; if (b) { b.style.transition = "none"; b.style.width = "0"; void b.offsetWidth; b.style.transition = `width ${ms2}ms linear`; b.style.width = "100%"; } };
    if (s.video) {
      const v = h("video", { src: s.url, autoplay: "", playsinline: "" }); v.onended = () => go(i + 1);
      v.onloadedmetadata = () => dur((v.duration || 10) * 1000); media.append(v); v.play().catch(() => {});
    } else { media.append(h("img", { src: small(s.url, 1200) })); dur(5000); storyTimer = setTimeout(() => go(i + 1), 5000); }
    if (!mineS && !s.views.includes(me.uid)) updateDoc(s.ref, { [`views.${me.uid}`]: true }).catch(() => {});
    foot.innerHTML = "";
    if (mineS) {
      foot.append(h("button", { class: "btn ghost", onclick: () => modal("Просмотры", h("div", { class: "col" }, s.views.length ? s.views.map((x) => { watchUser(x); return h("div", {}, (users.get(x)?.name || "…") + (s.likes.includes(x) ? "  ♥" : "")); }) : [h("div", { class: "mut" }, "Пока никто не смотрел")]), [["Закрыть", closeModal, true]]) }, "👁 " + s.views.length + "  ♥ " + s.likes.length),
        h("button", { class: "btn ghost danger", onclick: () => { deleteDoc(s.ref).catch((e) => note("Не удалось: " + e.code)); closeStory(); } }, "Удалить"));
    } else {
      const liked = s.likes.includes(me.uid);
      const inp = h("input", { class: "f", style: "max-width:none;flex:1;background:#0008;color:#fff;border-color:#fff3", maxlength: "500", placeholder: "Ответить на историю…" });
      const pauseNow = () => { clearTimeout(storyTimer); const v = media.querySelector("video"); if (v) v.pause(); const b = bars.children[i]?.firstChild; if (b) { const w = getComputedStyle(b).width; b.style.transition = "none"; b.style.width = w; } };
      inp.onfocus = pauseNow;
      inp.onblur = () => { if (!inp.value.trim() && storyEl) go(i); };
      inp.onkeydown = async (e) => {
        e.stopPropagation();
        if (e.key === "Escape") return closeStory();
        if (e.key !== "Enter" || !inp.value.trim()) return;
        const id = chatIdOf(me.uid, uid); watchUser(uid);
        if (!chats.has(id)) upsert(id, { group: false, other: uid, typing: {}, order: Date.now(), path: `chats/${id}/messages` });
        const txt = inp.value.trim(); inp.value = "";
        try { await post({ text: txt, reply: { name: "История", text: s.video ? "🎬 История" : "📷 История" } }, chats.get(id)); note("Ответ отправлен", 2500); } catch (er) { note("Не удалось отправить: " + (er.code || er.message)); }
        go(i + 1);
      };
      foot.append(inp, h("button", { class: "btn ghost", style: "font-size:22px;padding:6px 14px;color:" + (liked ? "#ff4d6d" : "#fff9"), title: "Нравится", onclick: () => updateDoc(s.ref, { [`likes.${me.uid}`]: liked ? deleteField() : true }).then(() => { s.likes = liked ? s.likes.filter((x) => x !== me.uid) : [...s.likes, me.uid]; go(i); }).catch((e) => note("Не удалось: " + e.code)) }, "♥"));
    }
  }
  go(i);
}

let vAudio = null, vBtn = null;
function voiceEl(m) {
  const seed = [...(m.url || "x")].reduce((a, ch) => (a * 31 + ch.charCodeAt(0)) >>> 0, 7);
  let r = seed; const rnd = () => ((r = (r * 1664525 + 1013904223) >>> 0) / 4294967296);
  const N = 32, bars = [];
  const wave = h("div", { class: "wave" });
  for (let i = 0; i < N; i++) { const b = h("i", { style: `height:${4 + Math.round(rnd() * 20)}px` }); bars.push(b); wave.append(b); }
  const fmt = (x) => `${Math.floor(x / 60)}:${String(Math.floor(x % 60)).padStart(2, "0")}`;
  const time = h("small", { class: "mut" }, fmt(m.dur || 0));
  const btn = h("button", { class: "vplay" }, ico("play", 18));
  const paint = (f) => bars.forEach((b, i) => b.classList.toggle("on", i / N < f));
  const stop = () => { btn.innerHTML = ""; btn.append(ico("play", 18)); };
  btn.onclick = () => {
    if (vAudio && vAudio.src === m.url && !vAudio.paused) { vAudio.pause(); stop(); return; }
    if (vAudio) { vAudio.pause(); vBtn && vBtn(); }
    const a = new Audio(m.url); vAudio = a; vBtn = () => { stop(); paint(0); time.textContent = fmt(m.dur || 0); };
    a.ontimeupdate = () => { const d = a.duration && isFinite(a.duration) ? a.duration : (m.dur || 1); paint(a.currentTime / d); time.textContent = fmt(a.currentTime); };
    a.onended = () => { vBtn(); };
    a.play().then(() => { btn.innerHTML = ""; btn.append(ico("pause", 18)); }).catch(() => note("Не удалось воспроизвести"));
  };
  wave.onclick = (e) => { if (vAudio && vAudio.src === m.url && vAudio.duration) { const rc = wave.getBoundingClientRect(); vAudio.currentTime = vAudio.duration * (e.clientX - rc.left) / rc.width; } };
  return h("div", { class: "voice" }, btn, h("div", { class: "vcol" }, wave, time));
}
const tick = (m) => m.status === "read" ? h("span", { class: "tk read" }, ico("check2", 15)) : m.status === "delivered" ? h("span", { class: "tk" }, ico("check2", 15)) : h("span", { class: "tk" }, ico(m.status === "pending" ? "clock" : "check", 14));

function shownDocs() {
  const c = cur(), q = ($("sq").value || "").trim().toLowerCase();
  return curDocs.filter((d) => vis(c, d) && (!q || (d.data().text || "").toLowerCase().includes(q) || (d.data().fname || "").toLowerCase().includes(q)));
}

function renderMsgs() {
  const c = cur(), box = $("msgs");
  const stick = box.scrollHeight - box.scrollTop - box.clientHeight < 120 || !box.children.length;
  
  box.innerHTML = ""; let last = "";
  shownDocs().forEach((d) => {
    const m = d.data(), t = ms(m.time), mine = m.from === me.uid;
    const dy = dayOf(t);
    if (t && dy !== last) { last = dy; box.append(h("div", { class: "day" }, dy)); }
    const el = h("div", { class: "m" + (mine ? " mine" : "") + (isBig(m.text) && !m.url && !m.reply && !m.fwd ? " big" : ""), "data-id": d.id });
    if (c.group && !mine) el.append(h("div", { class: "who", style: "cursor:pointer", onclick: () => showUser(m.from) }, users.get(m.from)?.name || "…"));
    if (m.fwd) el.append(h("div", { class: "fwd", style: m.fwdUid ? "cursor:pointer" : "", onclick: (e) => {
      e.stopPropagation(); if (!m.fwdUid) return;
      if (m.fwdUid === me.uid) return showUser(me.uid);
      watchUser(m.fwdUid);
      setTimeout(() => { if (users.get(m.fwdUid)?.hideFwd) note("Пользователь скрыл ссылку на свой профиль", 3000); else showUser(m.fwdUid); }, 300);
    } }, ico("forward", 13), " Переслано от " + m.fwd));
    if (m.reply && m.reply.text) el.append(h("div", { class: "quote", style: "cursor:pointer", onclick: (e) => {
      e.stopPropagation();
      let t = m.reply.id ? document.querySelector(`#msgs [data-id="${m.reply.id}"]`) : null;
      if (!t) { const hit = curDocs.find((x) => x.id !== d.id && !x.data().reply && (x.data().text || "") && m.reply.text.replace(/…$/, "").startsWith((x.data().text || "").slice(0, 40))); if (hit) t = document.querySelector(`#msgs [data-id="${hit.id}"]`); }
      if (!t) return note("Сообщение не найдено", 2500);
      t.scrollIntoView({ block: "center", behavior: "smooth" }); t.classList.add("flash"); setTimeout(() => t.classList.remove("flash"), 1600);
    } }, h("b", {}, m.reply.name || ""), h("div", {}, m.reply.text)));
    if (m.url) {
      if (m.kind === "image") el.append(h("img", { src: small(m.url, 700), onclick: () => zoom(m.url) }));
      else if (m.kind === "circle") el.append(circleEl(m));
      else if (m.kind === "voice") el.append(voiceEl(m));
      else el.append(h("a", { class: "file", href: m.url, target: "_blank", rel: "noopener" }, [ico("file", 16), " " + (m.fname || "Файл")]));
    }
    if (m.kind === "poll" && Array.isArray(m.opts)) { try { el.append(pollEl(d, m)); } catch (x) { el.append(h("div", {}, "📊 " + (m.text || "Опрос"))); } }
    else if (m.text) el.append(h("div", {}, linkify(m.text)));
    const rx = Object.values(m.reactions || {});
    if (rx.length) {
      const counts = {}; rx.forEach((e) => (counts[e] = (counts[e] || 0) + 1));
      el.append(h("div", { class: "rx" }, Object.entries(counts).map(([e, n]) =>
        h("span", { class: "chip" + (m.reactions[me.uid] === e ? " me" : ""), onclick: () => react(d, e) }, e + (n > 1 ? " " + n : "")))));
    }
    el.append(h("div", { class: "tm" }, (m.edited ? "изменено " : "") + hhmm(t) + " ", mine && !c.group && c.other !== me.uid ? tick(m) : null));
    el.append(h("span", { class: "dots", onclick: (e) => { e.stopPropagation(); msgMenu(e, d); } }, "⋯"));
    el.oncontextmenu = (e) => { e.preventDefault(); msgMenu(e, d); };
    el.onclick = (e) => {
      if (e.target.closest("a,img,audio,.chip,.dots,button,input") || String(getSelection()).length) return;
      msgMenu(e, d);
    };
    box.append(el);
  });
  if (anchor) { box.scrollTop = box.scrollHeight - anchor.h + anchor.t; anchor = null; }
  else if (stick) box.scrollTop = box.scrollHeight;
}

function msgMenu(e, d) {
  const m = d.data(), c = cur(), mine = m.from === me.uid;

  const row = h("div", { class: "rxrow" }, REACTIONS.map((r) => h("span", { onclick: () => { closeMenu(); react(d, r); } }, r)));
  const items = [];
  items.push(["{reply}Ответить", () => startReply(d)]);
  items.push(["{forward}Переслать", () => forwardDialog(d)]);
  if (gcanPin(c)) items.push(["{pin}Закрепить", () => pinMsg(d)]);
  if (m.text) items.push(["{copy}Копировать", () => navigator.clipboard?.writeText(m.text)]);
  if (mine && m.text && !m.url) items.push(["{edit}Изменить", () => startEdit(d)]);
  items.push(["{eyeOff}Удалить у меня", () => updateDoc(d.ref, { hidden: arrayUnion(me.uid) }).catch((x) => note("Не удалось: " + x.code))]);
  if (mine || gright(c, "delete")) items.push(["{trash}Удалить у всех", () => confirm("Удалить сообщение?") && deleteDoc(d.ref).catch((x) => note("Не удалось: " + x.code)), true]);
  menuAt(e, items, row);
  $("msgs").querySelector(`[data-id="${d.id}"]`)?.classList.add("sel");
}
function react(d, emoji) {
  const old = d.data().reactions?.[me.uid];
  updateDoc(d.ref, { [`reactions.${me.uid}`]: old === emoji ? deleteField() : emoji }).catch((x) => note("Не удалось: " + x.code));
}

function markRead() {
  const c = cur(); if (!c || !document.hasFocus()) return;
  if (c.group) {
    const t = Math.max(0, ...curDocs.map((d) => ms(d.data().time)));
    if (t && c.gset !== t && t > ((mineDoc().gread || {})[c.id] || 0)) { c.gset = t; updateDoc(doc(db, "users", me.uid), { ["gread." + c.id]: t }).catch(() => {}); }
    return;
  }
  curDocs.forEach((d) => { const m = d.data(); if (!mineDoc().noRead && m.from !== me.uid && m.status !== "read" && !d.metadata.hasPendingWrites) updateDoc(d.ref, { status: "read" }).catch(() => {}); });
}
window.addEventListener("focus", markRead);

/* ---------- отправка ---------- */
function startEdit(d) {
  editing = d; $("text").value = d.data().text; $("editBar").classList.remove("hidden");
  $("editTxt").textContent = d.data().text; $("text").focus(); grow();
}
let replying = null;
function startReply(d) {
  replying = d; $("replyTxt").textContent = authorName(d.data(), cur()) + ": " + preview(d.data()).slice(0, 100);
  $("replyBar").classList.remove("hidden"); $("text").focus();
}
function cancelReply() { replying = null; $("replyBar").classList.add("hidden"); }
$("replyX").onclick = cancelReply;
function cancelEdit() { cancelReply(); editing = null; $("editBar").classList.add("hidden"); if (!$("text").disabled) { $("text").value = ""; grow(); } }
$("editX").onclick = cancelEdit;

async function post(fields, to) {
  const c = to || cur(); if (!c) return;
  const data = { ...fields, from: me.uid, time: serverTimestamp(), status: "sent" };
  if (c.group) { const r = await addDoc(collection(db, c.path), data); pushNotify(c, fields); return r; }
  const b = writeBatch(db);
  b.set(doc(db, "chats", c.id), { members: c.id.split("_"), updated: serverTimestamp() }, { merge: true });
  b.set(doc(collection(db, c.path)), data);
  await b.commit(); pushNotify(c, fields);
}
function forwardDialog(d) {
  const m = d.data(), from = cur();
  const list = h("div", { class: "pick" }, [...chats.values()].sort((a, b) => b.order - a.order).map((c) =>
    h("div", { class: "chat", onclick: async () => {
      closeModal();
      const f = { text: m.text || "", fwd: authorName(m, from) };
      { const fu = m.from || (from && !from.group ? from.other : ""); if (fu) f.fwdUid = fu; }
      if (m.kind === "poll" && Array.isArray(m.opts)) { f.kind = "poll"; f.opts = m.opts; if (m.votes && Object.keys(m.votes).length) f.votes = m.votes; }
      if (m.url) { f.url = m.url; f.fname = m.kind === "voice" ? "voice" : (m.fname || ""); f.kind = m.kind || "file"; if (m.dur) f.dur = m.dur; }
      try { await post(f, c); note("Переслано: " + nameOf(c)); } catch (e) { note("Не переслано: " + (e.code || e.message)); }
    } }, av(nameOf(c), avatarOf(c), 36), h("div", { class: "t" }, h("b", {}, nameOf(c))))));
  modal("Переслать в…", list, [["Отмена", closeModal]]);
}

function closeSearch() { $("sbar").classList.add("hidden"); $("sq").value = ""; if (current) renderMsgs(); }
$("sq").oninput = renderMsgs;
$("sx").onclick = closeSearch;
$("hmenu").onclick = (e) => {
  e.stopPropagation(); const c = cur(); if (!c) return;
  const r = e.currentTarget.getBoundingClientRect();
  menuAt({ clientX: r.right - 210, clientY: r.bottom + 4 }, [
    ...(gcan(c, "poll") ? [["{star}Создать опрос", () => setTimeout(pollDialog, 50)]] : []),
    ["{search}Поиск по сообщениям", () => { $("sbar").classList.remove("hidden"); $("sq").focus(); }],
    [isMuted(c) ? "{bell}Включить звук" : "{bellOff}Отключить звук", () =>
      updateDoc(doc(db, "users", me.uid), { muted: isMuted(c) ? arrayRemove(keyOf(c)) : arrayUnion(keyOf(c)) }).catch((x) => note("Не удалось: " + x.code))],
    ...(c.group && gcanInvite(c) ? [["{link}Ссылка-приглашение", () => inviteLink(false)], ["{refresh}Сбросить ссылку", () => inviteLink(true)]] : []),
    ["{clear}Очистить историю", () => {
      if (!confirm("Очистить историю? Сообщения исчезнут только у вас.")) return;
      const last = Math.max(0, ...curDocs.map((d) => ms(d.data().time))) || Date.now();
      updateDoc(doc(db, "users", me.uid), { ["cleared." + keyOf(c)]: last }).catch((x) => note("Не удалось: " + x.code));
    }, true]]);
};

async function pushNotify(c, f) { // просим бесплатный сервер уведомлений отправить push на телефон получателя
  if (!PUSH_URL || PUSH_URL.startsWith("PUSH_")) return;
  try {
    const t = await auth.currentUser.getIdToken();
    const r = await fetch(PUSH_URL.replace(/\/$/, "") + "/notify", { method: "POST", headers: { Authorization: "Bearer " + t, "Content-Type": "application/json" },
      body: JSON.stringify({ chat: c.id, group: c.group, kind: f.kind || "", text: f.text || "", fname: f.fname || "" }) });
    const j = await r.json().catch(() => ({}));
    if (!r.ok) note("Push не отправлен: " + r.status + " " + (j.error || ""), 10000);
    else if (!j.sent && (c.group || c.other !== me.uid)) note(j.tokens ? "Push: Google отклонил отправку. " + (j.errs || []).join(" | ") : "Push: у получателя нет кода уведомлений (телефон не зарегистрирован)", 30000);
  } catch (e) { note("Push: нет связи с сервером (" + (e.message || e) + ")", 10000); }
}
async function sendText() {
  const t = $("text").value.trim(); if (!t) return;
  if (editing) {
    const d = editing; cancelEdit();
    if (t !== d.data().text) await updateDoc(d.ref, { text: t, edited: true, iv: deleteField(), data: deleteField() }).catch((e) => note("Не удалось изменить: " + e.code));
    return;
  }
  $("text").value = ""; grow();
  const f = { text: t };
  if (replying) f.reply = { name: authorName(replying.data(), cur()), text: preview(replying.data()).slice(0, 100), id: replying.id };
  cancelReply();
  try { await post(f); const b = $("msgs"); setTimeout(() => b.scrollTo({ top: b.scrollHeight, behavior: "smooth" }), 60); } catch (e) { note("Не отправлено: " + e.code, 8000); }
}
let wheelAcc = 0, wheelT = 0;
$("msgs").addEventListener("wheel", (e) => {
  if (Math.abs(e.deltaX) <= Math.abs(e.deltaY)) return;
  const el = e.target.closest?.(".m"); if (!el) return;
  const now = Date.now(); if (now - wheelT > 400) wheelAcc = 0; wheelT = now; wheelAcc += e.deltaX;
  el.style.transform = `translateX(${Math.max(-60, Math.min(60, -wheelAcc / 3))}px)`;
  clearTimeout(el._t); el._t = setTimeout(() => (el.style.transform = ""), 250);
  if (Math.abs(wheelAcc) > 160) { wheelAcc = 0; el.style.transform = ""; const d = curDocs.find((x) => x.id === el.dataset.id); if (d) startReply(d); }
}, { passive: true });
$("msgs").addEventListener("pointerdown", (e) => {
  if (e.pointerType === "mouse") return;
  const el = e.target.closest?.(".m"); if (!el) return;
  const x0 = e.clientX, y0 = e.clientY; let dx = 0;
  const mv = (ev) => { dx = ev.clientX - x0; if (Math.abs(ev.clientY - y0) > Math.abs(dx)) return; el.style.transform = `translateX(${Math.max(-70, Math.min(0, dx))}px)`; };
  const up = () => {
    removeEventListener("pointermove", mv); removeEventListener("pointerup", up); removeEventListener("pointercancel", up);
    el.style.transform = "";
    if (dx < -60) { const d = curDocs.find((x) => x.id === el.dataset.id); if (d) startReply(d); }
  };
  addEventListener("pointermove", mv); addEventListener("pointerup", up); addEventListener("pointercancel", up);
});
$("send").onclick = sendText;
$("text").onkeydown = (e) => { if (e.key === "Enter" && (lsGet("sc.enter", "1") === "1" ? !e.shiftKey : e.ctrlKey)) { e.preventDefault(); sendText(); } else if (e.key === "Escape" && editing) cancelEdit(); };
const grow = () => { const t = $("text"); t.style.height = "auto"; t.style.height = Math.min(t.scrollHeight, 140) + "px"; };
$("text").oninput = () => {
  grow(); const c = cur();
  if (!c || c.group || c.other === me.uid || mineDoc().noTyping || Date.now() - lastTyping < 3000) return;
  lastTyping = Date.now();
  setDoc(doc(db, "chats", c.id), { members: c.id.split("_"), typing: { [me.uid]: Date.now() } }, { merge: true }).catch(() => {});
};

async function sendBlob(f, name) {
  if (f.size > 10 * 1024 * 1024) return note("Файл больше 10 МБ");
  note("Загружаю…", 60000);
  try {
    const url = await uploadFile(f, name);
    await post({ text: "", url, fname: name, kind: f.type?.startsWith("image/") ? "image" : "file" }); note("");
  } catch (e) { note("Не удалось загрузить: " + (e.message || e.code), 8000); }
}
$("attach").onclick = () => $("file").click();
$("file").onchange = () => { const f = $("file").files[0]; $("file").value = ""; f && sendBlob(f, f.name); };
$("text").addEventListener("paste", (e) => {
  const f = [...(e.clipboardData?.files || [])][0];
  if (f) { e.preventDefault(); sendBlob(f, f.name || "image.png"); }
});
$("main").addEventListener("dragover", (e) => e.preventDefault());
$("main").addEventListener("drop", (e) => { e.preventDefault(); const f = e.dataTransfer.files[0]; if (f && current && !$("bar").classList.contains("hidden")) sendBlob(f, f.name); });

$("stick").onclick = (e) => {
  e.stopPropagation(); const r = e.currentTarget.getBoundingClientRect(); closeMenu();
  menuEl = h("div", { class: "menu emojis stick" }, STICKERS.map((x) => h("span", { onclick: () => { closeMenu(); const c = cur(); c && post({ text: x }, c).catch((er) => note("Не отправлено: " + er.code)); } }, x)));
  document.body.append(menuEl);
  menuEl.style.left = Math.max(4, r.left - 20) + "px"; menuEl.style.top = Math.max(4, r.top - menuEl.offsetHeight - 6) + "px";
};
$("emoji").onclick = (e) => {
  e.stopPropagation(); const r = e.currentTarget.getBoundingClientRect();
  closeMenu();
  menuEl = h("div", { class: "menu emojis" }, EMOJI.map((x) => h("span", { onclick: () => { $("text").value += x; $("text").focus(); grow(); } }, x)));
  document.body.append(menuEl);
  const b = menuEl.getBoundingClientRect();
  menuEl.style.left = Math.max(4, r.left) + "px"; menuEl.style.top = Math.max(4, r.top - b.height - 6) + "px";
};

/* ---------- голосовые ---------- */
let micDown = null;
async function startRec() {
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    const mr = new MediaRecorder(stream), parts = [], t0 = Date.now();
    rec = { mr, stream, cancel: false };
    mr.ondataavailable = (e) => e.data.size && parts.push(e.data);
    mr.onstop = async () => {
      stream.getTracks().forEach((t) => t.stop()); clearInterval(rec?.timer);
      $("recBar").classList.add("hidden"); $("inputs").classList.remove("hidden");
      const dur = Math.round((Date.now() - t0) / 1000), cancelled = rec?.cancel; rec = null; micDown = null;
      if (cancelled || dur < 1) return;
      const blob = new Blob(parts, { type: mr.mimeType || "audio/webm" });
      note("Отправляю голосовое…", 60000);
      try { const url = await uploadFile(blob, "voice.webm"); await post({ text: "", url, fname: "voice", kind: "voice", dur }); note(""); }
      catch (e) { note("Не удалось отправить: " + (e.message || e.code), 8000); }
    };
    mr.start();
    $("inputs").classList.add("hidden"); $("recBar").classList.remove("hidden");
    $("recHint").style.opacity = 1; $("recHint").style.transform = "";
    const tick2 = () => { const s = Math.round((Date.now() - t0) / 100) / 10; const w = Math.floor(s); $("recTime").textContent = `${Math.floor(w / 60)}:${String(w % 60).padStart(2, "0")},${Math.floor((s - w) * 10)}`; };
    tick2(); rec.timer = setInterval(tick2, 100);
    if (!micDown) { $("recHint").textContent = "Нажмите ➤, чтобы отправить"; }
  } catch (e) { micDown = null; note("Нет доступа к микрофону"); }
}
$("mic").onpointerdown = (e) => {
  if (rec || micDown) return;
  micDown = { x: e.clientX, t: Date.now() };
  try { $("mic").setPointerCapture(e.pointerId); } catch (_) {}
  $("recHint").textContent = "‹ Влево — отмена";
  startRec();
};
$("mic").onpointermove = (e) => {
  if (!micDown || !rec) return;
  const dx = Math.min(0, e.clientX - micDown.x);
  $("recHint").style.transform = `translateX(${dx / 2}px)`; $("recHint").style.opacity = String(Math.max(0.2, 1 + dx / 160));
  if (dx < -110) { micDown = null; rec.cancel = true; rec.mr.stop(); }
};
$("mic").onpointerup = () => {
  if (!micDown) return;
  const held = Date.now() - micDown.t; micDown = null;
  if (!rec) return;
  if (held < 450) { $("recHint").textContent = "Нажмите ➤, чтобы отправить"; $("recHint").style.opacity = 1; $("recHint").style.transform = ""; }
  else rec.mr.stop();
};
$("mic").onpointercancel = () => { micDown = null; };
$("recX").onclick = () => { if (rec) { rec.cancel = true; rec.mr.stop(); } };
$("recSend").onclick = () => rec && rec.mr.stop();

/* ---------- звонки ---------- */
let call = null, ringEl = null;
const callRef = (id) => doc(db, "calls", id);
function callUi(name, video) {
  const rv = h("video", { class: "rv", autoplay: "", playsinline: "" }), lv = h("video", { class: "lv", autoplay: "", playsinline: "", muted: "" });
  lv.muted = true; if (!video) lv.classList.add("hidden");
  const st = h("small", {}, ""), nm = h("b", {}, name);
  const mute = h("button", { class: "cbtn", title: "Микрофон" }, ico("mic", 26));
  const cam = video ? h("button", { class: "cbtn", title: "Камера" }, ico("video", 26)) : null;
  const end = h("button", { class: "cbtn red", title: "Завершить" }, ico("phone", 30));
  const el = h("div", { id: "callUi" }, rv, lv, h("div", { class: "info" }, nm, st), h("div", { class: "ctl" }, mute, cam, end));
  document.body.append(el);
  return { el, rv, lv, st, mute, cam, end };
}
function stopRing() { if (ringEl) { ringEl.remove(); ringEl = null; } try { ringAudio?.pause(); } catch (_) {} ringAudio = null; }
let ringAudio = null;
function beep(on) {
  try { ringAudio?.pause(); } catch (_) {} ringAudio = null; if (!on) return;
  const ctx = new (window.AudioContext || window.webkitAudioContext)(); let live = true;
  const tick = () => { if (!live) return; const o = ctx.createOscillator(), g = ctx.createGain(); o.frequency.value = 480; g.gain.value = 0.08; o.connect(g); g.connect(ctx.destination); o.start(); o.stop(ctx.currentTime + 0.4); setTimeout(tick, 1600); };
  tick(); ringAudio = { pause: () => { live = false; try { ctx.close(); } catch (_) {} } };
}
async function fetchIce() {
  try {
    const t = await auth.currentUser.getIdToken();
    const r = await fetch(PUSH_URL.replace(/\/$/, "") + "/turn", { method: "POST", headers: { Authorization: "Bearer " + t } });
    if (!r.ok) throw new Error("no turn");
    const j = await r.json(); return j.iceServers || window.SC_ICE;
  } catch (e) { return window.SC_ICE; }
}
async function runCall(role, id, other, video, offer) {
  const ref = callRef(id), ui = callUi(users.get(other)?.name || "…", video);
  const ice = await fetchIce();
  call = { id, role, other, video, ui, unsubs: [], t0: 0, ended: false };
  const c = call; let answered = role === "callee";
  const rtc = createRtc({ video, ice,
    onCandidate: (x) => addDoc(collection(ref, role === "caller" ? "callerCand" : "calleeCand"), { candidate: x.candidate, sdpMid: x.sdpMid || "", sdpMLineIndex: x.sdpMLineIndex ?? 0 }).catch(() => {}),
    onRemote: (s) => { ui.rv.srcObject = s; ui.rv.muted = false; ui.rv.volume = 1; ui.rv.play().catch(() => {}); },
    onState: (s) => { if (s === "connected") { c.t0 = c.t0 || Date.now(); } if (s === "failed") finishCall("Связь прервана"); } });
  c.rtc = rtc;
  const timer = setInterval(() => { if (c.t0 && !c.ended) { const s = Math.floor((Date.now() - c.t0) / 1000); ui.st.textContent = Math.floor(s / 60) + ":" + String(s % 60).padStart(2, "0"); } }, 500); c.unsubs.push(() => clearInterval(timer));
  let muted = false, camOn = true;
  ui.mute.onclick = () => { muted = !muted; rtc.mute(muted); ui.mute.classList.toggle("on", muted); };
  if (ui.cam) ui.cam.onclick = () => { camOn = !camOn; rtc.camera(camOn); ui.cam.classList.toggle("on", !camOn); };
  ui.end.onclick = () => finishCall("", true);
  let local;
  try { local = await rtc.start(); } catch (e) { note("Нет доступа к микрофону или камере"); finishCall("", true); return; }
  if (video) ui.lv.srcObject = local;
  const listen = () => {
  c.unsubs.push(onSnapshot(callRef(id), (s) => {
    const d = s.data(); if (!d) return;
    if (role === "caller" && d.answer && !answered) { answered = true; ui.st.textContent = "Соединение…"; rtc.setAnswer(d.answer); }
    if (d.state === "ended" || d.state === "declined") finishCall(d.state === "declined" ? "Звонок отклонён" : "");
  }));
  c.unsubs.push(onSnapshot(collection(ref, role === "caller" ? "calleeCand" : "callerCand"), (s) =>
    s.docChanges().forEach((ch) => ch.type === "added" && rtc.addCand(ch.doc.data()))));
  };
  if (role === "callee") listen();
  if (role === "caller") {
    ui.st.textContent = "Вызов…";
    const off = await rtc.offer();
    await setDoc(ref, { caller: me.uid, callee: other, video, state: "ringing", offer: off, created: serverTimestamp() });
    listen();
    const ch = chats.get(chatIdOf(me.uid, other)); if (ch) pushNotify(ch, { text: video ? "📹 Входящий видеозвонок" : "📞 Входящий звонок" });
    const to = setTimeout(() => { if (!c.t0) { updateDoc(ref, { state: "ended", missed: true }).catch(() => {}); finishCall("Нет ответа"); } }, 45000);
    c.unsubs.push(() => clearTimeout(to));
  } else {
    ui.st.textContent = "Соединение…";
    const ans = await rtc.answer(offer);
    await updateDoc(ref, { answer: ans, state: "active" });
  }
}
async function finishCall(msg, byMe) {
  const c = call; if (!c || c.ended) return; c.ended = true;
  if (byMe) updateDoc(callRef(c.id), { state: "ended" }).catch(() => {});
  const dur = c.t0 ? Math.round((Date.now() - c.t0) / 1000) : 0;
  c.unsubs.forEach((f) => { try { f(); } catch (_) {} }); c.rtc?.close();
  if (msg) note(msg, 3000);
  if (c.role === "caller") {
    const ch = chats.get(chatIdOf(me.uid, c.other));
    const txt = dur ? (c.video ? "📹 Видеозвонок, " : "📞 Звонок, ") + Math.floor(dur / 60) + ":" + String(dur % 60).padStart(2, "0") : "📞 Пропущенный звонок";
    if (ch) post({ text: txt }, ch).catch(() => {});
  }
  setTimeout(() => { c.ui.el.remove(); }, msg ? 700 : 0); call = null;
}
function placeCall(video) {
  const c = cur(); if (!c || c.group || c.other === me.uid || call) return;
  runCall("caller", doc(collection(db, "calls")).id, c.other, video);
}
$("callA").onclick = () => placeCall(false);
$("callV").onclick = () => placeCall(true);
function watchCalls() {
  stops.push(onSnapshot(query(collection(db, "calls"), where("callee", "==", me.uid), where("state", "==", "ringing")), (s) => {
    s.docChanges().forEach((ch) => {
      const d = ch.doc.data();
      if (ch.type === "removed") { if (ringEl?.dataset.id === ch.doc.id) { stopRing(); beep(false); } return; }
      if (ch.type !== "added" || call || ringEl || !d.created || Date.now() - ms(d.created) > 60000) return;
      watchUser(d.caller);
      beep(true);
      ringEl = h("div", { class: "veil", "data-id": ch.doc.id }, h("div", { class: "card", style: "text-align:center" },
        h("h3", {}, users.get(d.caller)?.name || "Входящий звонок"), h("div", { class: "mut" }, d.video ? "Видеозвонок" : "Голосовой звонок"),
        h("div", { class: "btns", style: "justify-content:center;gap:18px;margin-top:14px" },
          h("button", { class: "cbtn red", onclick: () => { stopRing(); beep(false); updateDoc(ch.doc.ref, { state: "declined" }).catch(() => {}); } }, ico("phone", 28)),
          h("button", { class: "cbtn green", onclick: () => { stopRing(); beep(false); runCall("callee", ch.doc.id, d.caller, !!d.video, d.offer); } }, ico(d.video ? "video" : "phone", 28)))));
      document.body.append(ringEl);
    });
  }));
}

/* ---------- профиль / информация ---------- */
function closeInfo() { $("info").classList.add("hidden"); $("app").classList.remove("withInfo"); }
function showUser(uid) { if (uid === me.uid) return editProfile(); showInfo(uid); }
function showInfo(uid) {
  const c = cur(); const box = $("info");
  if (!uid && !c) return closeInfo();
  const target = uid || (c.group ? null : c.other);
  box.innerHTML = ""; box.classList.remove("hidden"); $("app").classList.add("withInfo");
  box.append(h("div", { class: "ihead" }, h("b", {}, target ? "Профиль" : "Группа"), h("button", { class: "round", onclick: closeInfo }, ico("close", 18))));
  const media = h("div", {});
  const mediaDocs = (c && (!target || chatIdOf(me.uid, target) === c.id)) ? curDocs.filter((d) => d.data().url && vis(c, d)) : [];
  if (mediaDocs.length) {
    const imgs = mediaDocs.filter((d) => d.data().kind === "image"), files = mediaDocs.filter((d) => d.data().kind === "file");
    if (imgs.length) media.append(h("div", { class: "sec" }, "Фото"), h("div", { class: "grid" }, imgs.slice(-12).reverse().map((d) => h("img", { src: small(d.data().url, 200), onclick: () => zoom(d.data().url) }))));
    if (files.length) media.append(h("div", { class: "sec" }, "Файлы"), files.slice(-8).reverse().map((d) => h("a", { class: "frow", href: d.data().url, target: "_blank", rel: "noopener" }, [ico("file", 16), " " + (d.data().fname || "Файл")])));
  }
  if (target) {
    const u = users.get(target) || {}; watchUser(target);
    const big = av(u.name, u.avatar, 120); if (u.avatar) { big.classList.add("click"); big.onclick = () => zoom(u.avatar); }
    const id = chatIdOf(me.uid, target);
    const common = [...chats.values()].filter((g) => g.group && g.members.includes(target) && target !== me.uid);
    box.append(h("div", { class: "pbody" }, big, h("h2", {}, u.name || "…"),
      h("small", { class: "mut" }, fmtSeen(u)),
      target !== me.uid && u.realName && u.realName !== u.name ? h("div", { class: "kv" }, h("small", {}, "Настоящее имя"), h("div", {}, u.realName)) : null,
      h("div", { class: "kv" }, h("small", {}, "Имя пользователя"), h("div", {}, "@" + (u.handle || ""))),
      u.bio ? h("div", { class: "kv" }, h("small", {}, "О себе"), h("div", {}, u.bio)) : null,
      u.birthday ? h("div", { class: "kv" }, h("small", {}, "День рождения"), h("div", {}, u.birthday)) : null,
      h("div", { class: "actions" },
        h("button", { class: "btn", onclick: () => openWith(target) }, "Написать"),
        target !== me.uid ? h("button", { class: "btn ghost", onclick: () => contactDialog(target) }, contacts[target] !== undefined ? "Имя в контактах" : "В контакты") : null,
        target !== me.uid && contacts[target] !== undefined ? h("button", { class: "btn ghost", onclick: () => setContact(target, null).then(() => showInfo(uid)) }, "Убрать из контактов") : null,
        h("button", { class: "btn ghost", onclick: () => togglePin(id) }, pins.has(id) ? "Открепить" : "Закрепить"),
        h("button", { class: "btn ghost", onclick: () => { navigator.clipboard?.writeText(`${u.name} — @${u.handle} в StyleConnect: ${SITE}`); note("Скопировано"); } }, "Поделиться"),
        target !== me.uid ? h("button", { class: "btn ghost danger", onclick: () => block(target, !iBlocked(target)).then(() => showInfo(uid)) }, iBlocked(target) ? "Разблокировать" : "Заблокировать") : null),
      common.length ? [h("div", { class: "sec" }, "Общие группы"), common.map((g) => h("div", { class: "frow click", onclick: () => openChat(g.id) }, [ico("users", 16), " " + g.name]))] : null,
      media));
  } else {
    groupInfo(box, c, media);
  }
}

const RIGHTS = { info: "Менять название, описание и разрешения", delete: "Удалять сообщения других", ban: "Исключать участников", pin: "Закреплять сообщения", invite: "Приглашать и управлять ссылкой", admins: "Назначать администраторов" };
const DEF_RIGHTS = ["info", "delete", "ban", "pin", "invite"];
const rightsOf = (c, uid) => uid === c.owner ? Object.keys(RIGHTS) : (c.admins || []).includes(uid) ? (c.rights?.[uid] || DEF_RIGHTS) : [];
const gright = (c, r) => !!c.group && rightsOf(c, me.uid).includes(r);
const isAdm = (c) => !!c.group && (c.admins || []).includes(me.uid);
/** Что может обычный участник; админы могут всё */
const gcan = (c, k) => {
  if (!c.group) return true; if (isAdm(c)) return true;
  if (k === "send" || k === "media" || k === "poll") return !c.channel && (c.perm?.[k] ?? true);
  return c.perm?.[k] === true;
};
const gcanPin = (c) => !c.group || gright(c, "pin") || c.perm?.pin === true;
const gcanInvite = (c) => gright(c, "invite") || c.perm?.invite === true;
const upGroup = (c, data) => updateDoc(doc(db, "groups", c.id), data).catch((e) => note("Не удалось: " + (e.code === "permission-denied" ? "нет прав" : e.code), 4000));

function rightsDialog(c, uid) {
  const sel = new Set((c.admins || []).includes(uid) ? rightsOf(c, uid) : DEF_RIGHTS);
  const rows = Object.entries(RIGHTS).filter(([k]) => k !== "admins" || c.owner === me.uid).map(([k, label]) => {
    const cb = h("input", { type: "checkbox" }); cb.checked = sel.has(k); cb.onchange = () => (cb.checked ? sel.add(k) : sel.delete(k));
    return h("label", { class: "sw" }, cb, h("div", {}, label));
  });
  modal("Права: " + (users.get(uid)?.name || "…"), h("div", { class: "col" }, ...rows), [["Отмена", closeModal], ["Сохранить", () => {
    closeModal(); upGroup(c, { admins: arrayUnion(uid), [`rights.${uid}`]: [...sel] });
  }, true]]);
}
function permDialog(c) {
  const defs = c.channel ? [["invite", "Приглашать новых", false], ["pin", "Закреплять сообщения", false]]
    : [["send", "Отправлять сообщения", true], ["media", "Отправлять фото, файлы, голосовые и кружки", true], ["poll", "Создавать опросы", true], ["invite", "Приглашать новых", false], ["pin", "Закреплять сообщения", false]];
  const rows = defs.map(([k, label, d]) => {
    const cb = h("input", { type: "checkbox" }); cb.checked = c.perm?.[k] ?? d; cb.onchange = () => upGroup(c, { [`perm.${k}`]: cb.checked });
    return h("label", { class: "sw" }, cb, h("div", {}, label));
  });
  modal(c.channel ? "Разрешения подписчиков" : "Разрешения участников", h("div", { class: "col" }, c.channel ? h("div", { class: "mut" }, "В канале писать могут только администраторы.") : null, ...rows), [["Готово", closeModal, true]]);
}
function editGroupDialog(c) {
  const nm = h("input", { class: "f", maxlength: "60", value: c.name }), ds = h("textarea", { class: "f", rows: "3", maxlength: "300", placeholder: "Описание" }, c.desc || "");
  modal("Название и описание", h("div", { class: "col" }, nm, ds), [["Отмена", closeModal], ["Сохранить", () => {
    if (!nm.value.trim()) return; closeModal(); upGroup(c, { name: nm.value.trim().slice(0, 60), desc: ds.value.trim().slice(0, 300) });
  }, true]]);
}
function memberMenu(e, c, uid) {
  const adm = (c.admins || []).includes(uid), isOwn = uid === c.owner, owner = c.owner === me.uid, items = [["{user}Открыть профиль", () => showUser(uid)]];
  if (gright(c, "admins") && !isOwn) {
    items.push([adm ? "{edit}Изменить права администратора" : "{star}Назначить администратором", () => rightsDialog(c, uid)]);
    if (adm) items.push(["{close}Снять с должности админа", () => upGroup(c, { admins: arrayRemove(uid), [`rights.${uid}`]: deleteField() })]);
  }
  if (owner && !isOwn) items.push(["{forward}Передать владение", () => confirm((users.get(uid)?.name || "Участник") + " станет владельцем. Вы останетесь администратором со всеми правами. Передать?") &&
    upGroup(c, { owner: uid, admins: arrayUnion(uid), [`rights.${uid}`]: deleteField(), [`rights.${me.uid}`]: Object.keys(RIGHTS) })]);
  if (gright(c, "ban") && !isOwn && (!adm || owner)) items.push(["{trash}Исключить", () => confirm("Исключить участника?") && upGroup(c, { members: arrayRemove(uid), admins: arrayRemove(uid) }), true]);
  menuAt(e, items);
}
function groupInfo(box, c, media) {
  const owner = c.owner === me.uid, who = c.channel ? "подписчиков" : "участников";
  const add = h("input", { class: "f", placeholder: "@имя нового" });
  const pic = av(c.name, c.avatar || "", 120);
  if (gright(c, "info")) {
    const file = h("input", { type: "file", accept: "image/*", class: "hidden" });
    pic.classList.add("click"); pic.title = "Сменить фото";
    pic.onclick = () => file.click();
    file.onchange = async () => {
      const f = file.files[0]; if (!f) return; note("Загружаю…", 20000);
      try { const url = await uploadFile(f, f.name); await upGroup(c, { avatar: url }); note(""); } catch (e) { note("Не удалось: " + (e.message || e.code)); }
    };
    pic.append(file);
  }
  box.append(h("div", { class: "pbody" }, pic, h("h2", {}, c.name), h("small", { class: "mut" }, c.members.length + " " + who),
    gright(c, "info") ? h("small", { class: "mut" }, "Нажмите на фото, чтобы сменить") : null,
    c.desc ? h("div", { class: "mut", style: "text-align:center;margin:6px 0" }, c.desc) : null,
    gright(c, "info") ? h("div", { class: "row" }, h("button", { class: "btn ghost", onclick: () => editGroupDialog(c) }, "Название и описание"), h("button", { class: "btn ghost", onclick: () => permDialog(c) }, "Разрешения")) : null,
    gcanInvite(c) ? h("div", { class: "row" }, add, h("button", { class: "btn", onclick: async () => {
      const n = add.value.trim().replace(/^@/, "").toLowerCase(); if (!n) return;
      try {
        const hd = await getDoc(doc(db, "handles", n)); if (!hd.exists()) return note("Не найден @" + n);
        await updateDoc(doc(db, "groups", c.id), { members: arrayUnion(hd.data().uid) }); add.value = "";
      } catch (e) { note("Не удалось: " + e.code); }
    } }, "+")) : null,
    h("div", { class: "sec" }, c.channel ? "Подписчики" : "Участники"),
    [...c.members].sort((x, y) => (x === c.owner ? 0 : (c.admins || []).includes(x) ? 1 : 2) - (y === c.owner ? 0 : (c.admins || []).includes(y) ? 1 : 2)).map((m) => {
      const u = users.get(m) || {}, manage = m !== me.uid && (gright(c, "admins") || gright(c, "ban") || owner);
      return h("div", { class: "member" }, h("div", { class: "row click", style: "flex:1", onclick: () => showUser(m) }, av(u.name, u.avatar, 38),
        h("div", {}, h("b", {}, (u.name || "…") + (m === me.uid ? " (вы)" : "")), h("small", { class: "mut" }, "@" + (u.handle || "") + (m === c.owner ? " · владелец" : (c.admins || []).includes(m) ? " · админ" : "")))),
        manage ? h("button", { class: "round", title: "Действия", onclick: (e) => { e.stopPropagation(); memberMenu(e, c, m); } }, "⋮") : null);
    }),
    media,
    owner ? h("div", {}, h("button", { class: "btn ghost danger", style: "margin-top:12px", onclick: async () => {
        if (!confirm("Удалить " + (c.channel ? "канал" : "группу") + " «" + c.name + "» и всю переписку у всех? Это нельзя отменить.")) return;
        try {
          const ms2 = await getDocs(query(collection(db, "groups", c.id, "messages"), limit(500)));
          let mErr = ""; try { const b = writeBatch(db); ms2.forEach((x) => b.delete(x.ref)); await b.commit(); } catch (e) { mErr = " (сообщения: " + (e.code || e.message) + ")"; }
          try { await deleteDoc(doc(db, "groups", c.id)); } catch (e) { return note("Не удалось удалить группу: " + (e.code || e.message) + mErr, 9000); } closeInfo(); if (current === c.id) { current = null; $("app").classList.remove("inchat"); } chats.delete(c.id); renderList();
        } catch (e) { note("Не удалось: " + (e.code || e.message)); }
      } }, c.channel ? "Удалить канал" : "Удалить группу"),
      h("div", { class: "mut", style: "margin-top:8px;font-size:13px" }, "Вы владелец. Чтобы просто выйти, передайте владение: ⋮ рядом с участником → «Передать владение»."))
      : h("button", { class: "btn ghost danger", style: "margin-top:12px", onclick: () => confirm(c.channel ? "Отписаться?" : "Покинуть группу?") && upGroup(c, { members: arrayRemove(me.uid), admins: arrayRemove(me.uid) }) }, c.channel ? "Отписаться" : "Покинуть группу")));
}

/* ---------- просмотр фото ---------- */
let zs = 1;
function zoom(url) {
  zs = 1; const i = $("zoom").querySelector("img"); i.style.transform = ""; i.src = small(url, 1800); $("zoom").classList.remove("hidden");
}
$("zoom").onclick = (e) => { if (e.target.id === "zoom") $("zoom").classList.add("hidden"); };
$("zoomX").onclick = () => $("zoom").classList.add("hidden");
$("zoom").addEventListener("wheel", (e) => { e.preventDefault(); zs = Math.min(6, Math.max(1, zs * (e.deltaY < 0 ? 1.15 : 0.87))); $("zoom").querySelector("img").style.transform = `scale(${zs})`; }, { passive: false });
