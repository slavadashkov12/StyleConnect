const http = require("http");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");

const TYPES = { ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".css": "text/css", ".png": "image/png", ".svg": "image/svg+xml", ".json": "application/json" };

// Вход через Google делается в обычном браузере, а токен передаётся приложению через этот локальный сервер.
function createServer(ROOT, port) {
  const pending = new Map(); // nonce -> { token, at }
  const json = (res, code, obj) => { res.writeHead(code, { "Content-Type": "application/json", "Cache-Control": "no-store" }); res.end(JSON.stringify(obj)); };
  const okHost = (req) => {
    const hostOk = req.headers.host === `localhost:${port}` || req.headers.host === `127.0.0.1:${port}`;
    const o = req.headers.origin;
    return hostOk && (!o || o === `http://localhost:${port}` || o === `http://127.0.0.1:${port}`);
  };

  return http.createServer((req, res) => {
    const url = new URL(req.url, `http://localhost:${port}`);
    const p = url.pathname;
    if (p.startsWith("/auth/")) {
      if (!okHost(req)) return json(res, 403, { error: "forbidden" });
      for (const [k, v] of pending) if (Date.now() - v.at > 10 * 60 * 1000) pending.delete(k);
      const n = url.searchParams.get("n") || "";
      if (p === "/auth/start") {
        const nonce = crypto.randomBytes(16).toString("hex");
        pending.set(nonce, { token: null, at: Date.now() });
        return json(res, 200, { n: nonce });
      }
      const entry = pending.get(n);
      if (!entry) return json(res, 404, { error: "unknown" });
      if (p === "/auth/poll") {
        if (!entry.token) return json(res, 200, { token: null });
        pending.delete(n);
        return json(res, 200, { token: entry.token });
      }
      if (p === "/auth/done" && req.method === "POST") {
        let body = "";
        req.on("data", (c) => { body += c; if (body.length > 20000) req.destroy(); });
        req.on("end", () => {
          try { const t = JSON.parse(body); if (!t.idToken && !t.accessToken) throw 0; entry.token = { idToken: t.idToken || null, accessToken: t.accessToken || null }; json(res, 200, { ok: true }); }
          catch (e) { json(res, 400, { error: "bad" }); }
        });
        return;
      }
      return json(res, 404, { error: "unknown" });
    }
    if (p === "/version") { // версия установленного приложения (её ставит сборка)
      try { return json(res, 200, { version: JSON.parse(fs.readFileSync(path.join(ROOT, "..", "package.json"), "utf8")).version }); }
      catch (e) { return json(res, 404, { error: "none" }); }
    }
    let rel = decodeURIComponent(p);
    if (rel === "/") rel = "/index.html";
    const file = path.join(ROOT, path.normalize(rel));
    if (!file.startsWith(ROOT)) { res.writeHead(403); return res.end(); }
    fs.readFile(file, (err, data) => {
      if (err) { res.writeHead(404); return res.end("404"); }
      res.writeHead(200, { "Content-Type": TYPES[path.extname(file)] || "application/octet-stream" });
      res.end(data);
    });
  });
}
module.exports = { createServer };
