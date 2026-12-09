// RU-SAFETOO desktop wrapper.
//
// Like the Android app, this is intentionally a thin shell around the LIVE RU-SAFETOO
// Claude artifact, not a bundled offline copy. The Checklist / Incident Report /
// Safety & Sustainability Observation tabs all share data across every Safety Champion's
// device through the Claude artifact platform's `window.claude.use("db")` capability,
// which only exists when the page is actually served from claude.ai. See NOTES.md.

const { app, BrowserWindow, shell, Menu, dialog } = require("electron");
const path = require("path");

const ARTIFACT_URL = "https://claude.ai/artifact/A2zUKdFSri4xnsFRXQ8Bzt";
const DOWNLOAD_PAGE = "https://github.com/gnotesamsung7-hue/ru-safetoo/releases/latest";
const APP_VERSION = app.getVersion();

let mainWindow;

function isExternalUrl(url) {
  try {
    const u = new URL(url);
    return u.hostname !== "claude.ai";
  } catch (e) {
    return true;
  }
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 860,
    minWidth: 720,
    minHeight: 560,
    title: "RU-SAFETOO",
    icon: path.join(__dirname, "..", "build", "icon.ico"),
    backgroundColor: "#F2F4F7",
    webPreferences: {
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    },
    show: false
  });

  mainWindow.once("ready-to-show", () => mainWindow.show());

  // Links the page opens with target="_blank" (OMS Safety Hub, Observation Form) go to the
  // user's real default browser instead of a second app window.
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    shell.openExternal(url);
    return { action: "deny" };
  });

  // Guard against the main view itself ever navigating off claude.ai.
  mainWindow.webContents.on("will-navigate", (event, url) => {
    if (isExternalUrl(url)) {
      event.preventDefault();
      shell.openExternal(url);
    }
  });

  mainWindow.webContents.on("did-fail-load", (event, errorCode, errorDescription, validatedURL, isMainFrame) => {
    if (isMainFrame && validatedURL.startsWith(ARTIFACT_URL)) {
      mainWindow.loadFile(path.join(__dirname, "offline.html"));
    }
  });

  mainWindow.loadURL(ARTIFACT_URL);

  buildMenu();
}

function reload() {
  if (mainWindow) mainWindow.loadURL(ARTIFACT_URL);
}

function showAbout() {
  dialog.showMessageBox(mainWindow, {
    type: "info",
    title: "About RU-SAFETOO",
    message: "RU-SAFETOO",
    detail: `Version ${APP_VERSION}\nXP Power Philippines · Safety Console\n\nChecks for a newer installer at:\n${DOWNLOAD_PAGE}`,
    buttons: ["OK"]
  });
}

function buildMenu() {
  const template = [
    {
      label: "File",
      submenu: [
        { label: "Reload", accelerator: "CmdOrCtrl+R", click: reload },
        { type: "separator" },
        { role: "quit" }
      ]
    },
    {
      label: "View",
      submenu: [
        { role: "zoomIn" },
        { role: "zoomOut" },
        { role: "resetZoom" },
        { type: "separator" },
        { role: "togglefullscreen" }
      ]
    },
    {
      label: "Help",
      submenu: [
        {
          label: "Check for latest version",
          click: () => shell.openExternal(DOWNLOAD_PAGE)
        },
        { label: "About RU-SAFETOO", click: showAbout }
      ]
    }
  ];
  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

app.whenReady().then(() => {
  createWindow();

  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
