const http = require("http");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");
const https = require("https");
const os = require("os");
const { spawn } = require("child_process");

const TYPES = { ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".css": "text/css", ".png": "image/png", ".svg": "image/svg+xml", ".json": "application/json" };

// Вход через Google делается в обычном браузере, а токен передаётся приложению через этот локальный сервер.
function createServer(ROOT, port, quitApp) {
  const upd = { state: "idle", pct: 0 };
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
    if (p === "/update/status") return json(res, 200, upd);
    if (p === "/update/start" && req.method === "POST") {
      if (!okHost(req)) return json(res, 403, { error: "forbidden" });
      let body = "";
      req.on("data", (c) => { body += c; if (body.length > 5000) req.destroy(); });
      req.on("end", () => {
        let u = "";
        try { u = JSON.parse(body).url || ""; } catch (e) {}
        if (!u.startsWith("https://github.com/slavadashkov12/StyleConnect/releases/download/")) return json(res, 400, { error: "bad url" });
        if (upd.state === "downloading") return json(res, 200, upd);
        upd.state = "downloading"; upd.pct = 0; upd.err = "";
        const fail = (why) => { if (upd.state !== "error") { upd.state = "error"; upd.err = String(why || "неизвестная ошибка").slice(0, 200); } };
        const file = path.join(os.tmpdir(), "StyleConnect-Update-" + Date.now() + ".exe");
        const get = (link, hops) => {
          const rq = https.get(link, { headers: { "User-Agent": "StyleConnect-Updater", Accept: "application/octet-stream" } }, (r) => {
            if (r.statusCode >= 300 && r.statusCode < 400 && r.headers.location && hops < 6) { r.resume(); return get(new URL(r.headers.location, link).toString(), hops + 1); }
            if (r.statusCode !== 200) { r.resume(); return fail("сервер ответил " + r.statusCode); }
            const total = Number(r.headers["content-length"] || 0); let got = 0;
            const out = fs.createWriteStream(file);
            out.on("error", (e) => fail("не удалось сохранить файл: " + e.code));
            r.on("error", (e) => fail("обрыв загрузки: " + e.code));
            r.on("data", (d) => { got += d.length; if (total) upd.pct = Math.floor(got * 100 / total); });
            r.pipe(out);
            out.on("close", () => {
              if (upd.state === "error") return;
              if (total && got < total) return fail("файл скачан не полностью");
              upd.state = "installing"; upd.pct = 100;
              // Windows (антивирус) может ещё секунду держать файл занятым: пробуем запустить несколько раз
              const tryRun = (left) => {
                let child;
                try { child = spawn(file, ["/S", "--force-run"], { detached: true, stdio: "ignore" }); }
                catch (e) { return retry(e, left); }
                child.once("error", (e) => retry(e, left));
                child.once("spawn", () => { child.unref(); setTimeout(() => quitApp && quitApp(), 1500); });
              };
              const retry = (e, left) => {
                if (left > 0 && (e.code === "EBUSY" || e.code === "EPERM" || e.code === "EACCES")) return setTimeout(() => tryRun(left - 1), 1500);
                fail("не удалось запустить установщик: " + e.code);
              };
              setTimeout(() => tryRun(12), 800);
            });
          });
          rq.setTimeout(30000, () => rq.destroy(new Error("таймаут")));
          rq.on("error", (e) => fail("нет связи: " + (e.code || e.message)));
        };
        get(u, 0);
        json(res, 200, upd);
      });
      return;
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
