const { app, BrowserWindow, shell, session, Menu } = require("electron");
const { createServer } = require("./server");
const path = require("path");

const PORT = 47831; // «localhost» уже разрешён в Firebase для входа через Google
const ROOT = path.join(__dirname, "app");

// Google не пускает вход во встроенных браузерах, поэтому убираем слово Electron из User-Agent.
app.userAgentFallback = app.userAgentFallback.replace(/\s*Electron\/\S+/, "").replace(/\s*styleconnect-desktop\/\S+/i, "").replace(/\s*StyleConnect\/\S+/i, "");
app.setAppUserModelId("com.styleconnect.desktop");

function serve() {
  return new Promise((resolve) => {
    const server = createServer(ROOT, PORT, () => app.quit());
    server.on("error", () => resolve(false));
    server.listen(PORT, "127.0.0.1", () => resolve(true));
  });
}

let win;
function create() {
  win = new BrowserWindow({
    width: 1180, height: 780, minWidth: 420, minHeight: 500, title: "StyleConnect",
    icon: path.join(__dirname, "icon.png"), autoHideMenuBar: true,
    webPreferences: { contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  Menu.setApplicationMenu(null);
  win.setTitle("StyleConnect");
  win.on("page-title-updated", (e, t) => { e.preventDefault(); win.setTitle(t); });
  win.webContents.setWindowOpenHandler(({ url }) => {
    let host = "";
    try { host = new URL(url).hostname; } catch (e) {}
    // окно входа Google открываем внутри приложения, всё остальное (файлы, ссылки) — в обычном браузере
    if (/(^|\.)(google\.com|googleapis\.com|firebaseapp\.com|gstatic\.com)$/.test(host))
      return { action: "allow", overrideBrowserWindowOptions: { width: 520, height: 680, autoHideMenuBar: true, title: "Вход" } };
    if (/^https?:/.test(url)) shell.openExternal(url);
    return { action: "deny" };
  });
  win.loadURL(`http://localhost:${PORT}/`);
}

const lock = app.requestSingleInstanceLock();
if (!lock) app.quit();
else {
  app.on("second-instance", () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });
  app.whenReady().then(async () => {
    session.defaultSession.setPermissionRequestHandler((wc, permission, cb) => cb(["media", "notifications", "clipboard-sanitized-write", "clipboard-read"].includes(permission)));
    await serve();
    create();
  });
  app.on("window-all-closed", () => app.quit());
}
