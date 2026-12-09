// StyleConnect: отправка push-уведомлений через бесплатный Cloudflare Worker.
// Секрет SA_JSON — содержимое файла ключа службы из Firebase (Project settings -> Service accounts).

const enc = new TextEncoder();
const b64u = (buf) => btoa(String.fromCharCode(...new Uint8Array(buf))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const unb64u = (s) => Uint8Array.from(atob(s.replace(/-/g, "+").replace(/_/g, "/")), (c) => c.charCodeAt(0));
const utf8 = (bytes) => new TextDecoder().decode(bytes);
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "Authorization, Content-Type", "Access-Control-Allow-Methods": "POST, OPTIONS" };
const reply = (code, obj) => new Response(JSON.stringify(obj), { status: code, headers: { "Content-Type": "application/json", ...CORS } });

let jwks = null, jwksAt = 0, tokenCache = null;

async function verifyIdToken(idToken, project) {
  const [h, p, s] = idToken.split(".");
  if (!h || !p || !s) throw new Error("bad token");
  const head = JSON.parse(utf8(unb64u(h))), body = JSON.parse(utf8(unb64u(p)));
  if (head.alg !== "RS256") throw new Error("alg");
  if (!jwks || Date.now() - jwksAt > 3600e3) {
    const r = await fetch("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com");
    jwks = (await r.json()).keys; jwksAt = Date.now();
  }
  const jwk = jwks.find((k) => k.kid === head.kid);
  if (!jwk) throw new Error("kid");
  const key = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, unb64u(s), enc.encode(h + "." + p));
  const now = Math.floor(Date.now() / 1000);
  if (!ok || body.aud !== project || body.iss !== "https://securetoken.google.com/" + project || body.exp < now || body.iat > now + 60 || !body.sub)
    throw new Error("invalid");
  return body.sub;
}

async function accessToken(sa) {
  if (tokenCache && tokenCache.exp > Date.now() + 60e3) return tokenCache.value;
  const now = Math.floor(Date.now() / 1000);
  const head = b64u(enc.encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claim = b64u(enc.encode(JSON.stringify({
    iss: sa.client_email, aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600,
    scope: "https://www.googleapis.com/auth/firebase.messaging https://www.googleapis.com/auth/datastore"
  })));
  const der = unb64u(sa.private_key.replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "").replace(/\+/g, "+"));
  const key = await crypto.subtle.importKey("pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = b64u(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, enc.encode(head + "." + claim)));
  const r = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=" + head + "." + claim + "." + sig
  });
  const j = await r.json();
  if (!j.access_token) throw new Error("oauth: " + JSON.stringify(j).slice(0, 200));
  tokenCache = { value: j.access_token, exp: Date.now() + j.expires_in * 1000 };
  return j.access_token;
}

function dec(v) {
  if (!v) return undefined;
  if ("stringValue" in v) return v.stringValue;
  if ("booleanValue" in v) return v.booleanValue;
  if ("integerValue" in v) return Number(v.integerValue);
  if ("arrayValue" in v) return (v.arrayValue.values || []).map(dec);
  if ("mapValue" in v) return Object.fromEntries(Object.entries(v.mapValue.fields || {}).map(([k, x]) => [k, dec(x)]));
  return null;
}

async function getDoc(project, token, path) {
  const r = await fetch(`https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents/${path}`, { headers: { Authorization: "Bearer " + token } });
  if (!r.ok) return null;
  const j = await r.json();
  return Object.fromEntries(Object.entries(j.fields || {}).map(([k, v]) => [k, dec(v)]));
}

function bodyOf(m) {
  if (m.kind === "voice") return "🎤 Голосовое сообщение";
  if (m.kind === "image") return "📷 Фото" + (m.text ? " · " + String(m.text).slice(0, 100) : "");
  if (m.kind === "file") return "📎 " + String(m.fname || "Файл").slice(0, 80);
  return String(m.text || "").slice(0, 200);
}

async function notify(env, req) {
  const sa = JSON.parse(env.SA_JSON || env.SA_json || env.sa_json), project = sa.project_id;
  const auth = req.headers.get("Authorization") || "";
  let uid;
  try { uid = await verifyIdToken(auth.replace(/^Bearer /, ""), project); } catch (e) { return reply(401, { error: "auth" }); }
  let b;
  try { b = await req.json(); } catch (e) { return reply(400, { error: "json" }); }
  const chat = String(b.chat || ""), isGroup = !!b.group;
  if (!/^[A-Za-z0-9_-]{3,80}$/.test(chat)) return reply(400, { error: "chat" });

  const token = await accessToken(sa);
  const sender = (await getDoc(project, token, "users/" + uid)) || {};
  let to = [], title = sender.name || "StyleConnect", prefix = "";
  if (isGroup) {
    const g = await getDoc(project, token, "groups/" + chat);
    if (!g || !(g.members || []).includes(uid)) return reply(403, { error: "member" });
    to = (g.members || []).filter((x) => x !== uid); title = g.name || "Группа"; prefix = sender.name ? sender.name + ": " : "";
  } else {
    const ids = chat.split("_");
    if (ids.length !== 2 || !ids.includes(uid)) return reply(403, { error: "member" });
    to = ids.filter((x) => x !== uid);
  }
  const text = prefix + bodyOf(b);
  let sent = 0, tokens = 0, errs = [];
  for (const rid of to) {
    const u = await getDoc(project, token, "users/" + rid);
    if (!u || (u.blocked || []).includes(uid) || (u.muted || []).includes(isGroup ? chat : uid)) continue;
    const dead = [];
    for (const t of u.fcm || []) {
      tokens++;
      const r = await fetch(`https://fcm.googleapis.com/v1/projects/${project}/messages:send`, {
        method: "POST", headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
        body: JSON.stringify({ message: { token: t, notification: { title, body: text }, data: { open: isGroup ? chat : uid },
          android: { priority: "HIGH", notification: { channel_id: "messages" } } } })
      });
      if (r.ok) sent++;
      else {
        const raw = await r.text(); let msg = raw;
        try { const e = JSON.parse(raw).error; msg = (e.status || "") + ": " + (e.message || ""); } catch (x) {}
        errs.push(r.status + " " + msg.replace(/\s+/g, " ").slice(0, 220));
        if (r.status === 404 || /UNREGISTERED|NOT_FOUND/.test(raw)) dead.push(t);
      }
    }
    if (dead.length) {
      await fetch(`https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents:commit`, {
        method: "POST", headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
        body: JSON.stringify({ writes: [{ transform: { document: `projects/${project}/databases/(default)/documents/users/${rid}`,
          fieldTransforms: [{ fieldPath: "fcm", removeAllFromArray: { values: dead.map((x) => ({ stringValue: x })) } }] } }] })
      });
    }
  }
  console.log("sent", sent, "tokens", tokens, errs.join(" | "));
  return reply(200, { sent, tokens, errs: errs.slice(0, 2) });
}

export default {
  async fetch(req, env) {
    if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
    const url = new URL(req.url);
    if (url.pathname === "/notify" && req.method === "POST") {
      try { const r = await notify(env, req); console.log("notify", r.status); return r; }
      catch (e) { console.log("notify error", String(e.message || e)); return reply(500, { error: String(e.message || e).slice(0, 200) }); }
    }
    return new Response("StyleConnect push OK", { headers: CORS });
  }
};
