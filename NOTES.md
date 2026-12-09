# RU-SAFETOO — app notes

## What this is

Two thin native wrappers — one Android (`android/`), one Windows desktop (`desktop/`) —
around the **live RU-SAFETOO Claude artifact**. Neither bundles an offline copy of the app.

**Why:** RU-SAFETOO's Checklist, Incident Report, and Safety & Sustainability Observation
tabs all share data across every Safety Champion's device through the Claude artifact
platform's `window.claude.use("db")` capability. That capability only exists when the page
is actually served from `claude.ai` — it is not a generic web API. A bundled offline `.html`
copy would still render, but `window.claude` would be `undefined`, so the app would silently
fall back to local-only mode and nothing would sync between devices. This was a deliberate
trade-off discussed with Mark for both wrappers: they need internet access to load and sync,
in exchange for keeping the shared tracking that was the whole point of building the
Checklist/Incident/Observation tabs.

If a real offline-first version is ever wanted, the `db`/`user` calls in the artifact's
`<script>` would need to be replaced with a real backend (e.g. Firebase/Firestore with its
own project and credentials) — that's a separate, bigger piece of work, not done here.

## Android — key facts

| | |
|---|---|
| Repo (proposed) | `gnotesamsung7-hue/ru-safetoo` — **not created yet**, see Setup below |
| Package name | `com.xppower.rusafetoo` |
| Artifact URL loaded by the app | `https://claude.ai/artifact/A2zUKdFSri4xnsFRXQ8Bzt` (owned by Mark's Claude account) |
| Current version | `1.0.0` (versionCode `1`) — single source of truth: `android/app/build.gradle` → `defaultConfig.versionName` / `versionCode` |
| Download link (QR + share) | `https://github.com/gnotesamsung7-hue/ru-safetoo/releases/latest/download/ru-safetoo.apk` |
| Min/target SDK | 24 / 34 |
| Permissions | `INTERNET`, `ACCESS_NETWORK_STATE` only — no camera, mic, or storage access |

## What's done

- Minimal Kotlin WebView wrapper (`android/`) — loads the artifact URL, native splash with
  version number, offline fallback page, overflow menu (Reload / Share app / About+QR).
- Launcher icon (all mipmap densities) derived from the app's own droid-lens mark.
- QR code (`www/qr-download.png`, also embedded as an Android drawable) encoding the
  release-download URL above — **decoded and verified to match exactly** before delivery.
- Printable download card, `www/qr-card.html` (A5), with the same QR.
- GitHub Actions workflow (`.github/workflows/build.yml`) that builds a **signed** release
  APK on every push to `main` and publishes it to a GitHub Release tagged `latest`, as an
  asset literally named `ru-safetoo.apk` — that exact name is what makes the QR link work.

## Android — what's NOT done yet (needs you)

This session has no GitHub access configured (the `gh` CLI token here is invalid, and
there's no GitHub connector available), so none of this could be done automatically:

1. **Create the repo** `gnotesamsung7-hue/ru-safetoo` (public), and push these files to it.
   (One repo holds both the Android and desktop wrappers — see the Desktop section below.)
2. **Generate a signing keystore** (one-time, keep it forever):
   ```
   keytool -genkeypair -v -keystore ru-safetoo-release.jks \
     -alias ru-safetoo -keyalg RSA -keysize 2048 -validity 10000
   ```
   You'll be prompted for a store password and a key password — write both down somewhere
   safe along with the `.jks` file itself. **If you lose this file or its passwords, you
   cannot update the app in place — everyone would have to uninstall and reinstall it, and
   any future app that reuses this signing identity would need the same file.**
3. **Add these GitHub Secrets** (repo → Settings → Secrets and variables → Actions → New
   repository secret):
   - `KEYSTORE_BASE64` — run `base64 -w0 ru-safetoo-release.jks` and paste the output
   - `KEYSTORE_PASSWORD` — the store password you chose above
   - `KEY_ALIAS` — `ru-safetoo` (or whatever alias you used)
   - `KEY_PASSWORD` — the key password you chose above
   - (`GITHUB_TOKEN` is automatic, nothing to add)
4. **Push to `main`** (or run the workflow manually from the Actions tab) — this triggers
   the build. Once it goes green, the release and the QR link both become live.
5. Print `www/qr-card.html` (open it in a browser, Print → Save as PDF / A5) for a physical
   handout, or open `www/qr-download.png` directly to share digitally.

## Android — verified from this session (and what couldn't be)

- All XML resource files are well-formed; the GitHub Actions YAML parses correctly.
- The Kotlin source was reviewed by hand (every `R.id.*` / `R.layout.*` / `R.string.*` /
  `R.menu.*` reference matches something that exists) — there is no Kotlin compiler in this
  sandbox, so it has **not** been compiled.
- The QR code was decoded with `pyzbar` and confirmed to produce exactly
  `https://github.com/gnotesamsung7-hue/ru-safetoo/releases/latest/download/ru-safetoo.apk`.
- **Not tested:** the actual Gradle/Android build (this needs the GitHub Actions run to go
  green — if it fails, send Mark the Actions log and it can be fixed from there), the app
  running on a real phone, and the in-app QR/About dialog on-device.

## Android — bumping the version for a future change

Edit `android/app/build.gradle`:
```
versionCode 2        // always +1
versionName "1.0.1"  // whatever's appropriate
```
That's the only place it needs to change — the splash screen and the About dialog both read
it from `BuildConfig.VERSION_NAME` at runtime.

## Desktop (Windows) — key facts

| | |
|---|---|
| Platform | Windows only (Mac/Linux declined for now — ask if you want them added later) |
| Folder | `desktop/` — an Electron app, same "thin wrapper around the live artifact" architecture as Android |
| Signing | **Unsigned by design** — no Apple/Windows certificate needed or used. Windows SmartScreen will show a "Windows protected your PC" warning on first run; clicking "More info" → "Run anyway" installs it. This is normal and expected for unsigned internal tools. |
| App version | `desktop/package.json` → `"version"` — the *only* place to bump it (Electron reads it automatically for both the installer and the in-app About dialog) |
| Installer download link | `https://github.com/gnotesamsung7-hue/ru-safetoo/releases/latest/download/ru-safetoo-setup.exe` |
| External links (OMS Safety Hub, Observation Form) | Open in the user's real default browser, not a second app window |

## Desktop — what's NOT done yet (needs you)

Much lighter than Android — no signing secrets to generate at all:

1. Same repo as Android (`gnotesamsung7-hue/ru-safetoo`) — nothing extra to create.
2. **Push to `main`** (or run "Build RU-SAFETOO Windows installer" manually from the Actions
   tab) — `.github/workflows/build-desktop.yml` builds the installer on a `windows-latest`
   runner and publishes `ru-safetoo-setup.exe` to the same `latest` release the Android
   workflow uses. The two workflows share a `concurrency` group so they can't race each
   other updating that release at the same time.
3. Once it goes green, share the releases page (Help → Check for latest version in the app
   also opens it): `https://github.com/gnotesamsung7-hue/ru-safetoo/releases/latest`

## Desktop — verified from this session (and what couldn't be)

- `package.json` is valid JSON; `main.js` passed `node --check` (syntax only — Electron
  itself was not installed or run in this sandbox, to avoid a large, pointless download here
  when the real build only matters on the GitHub Actions Windows runner).
- The workflow YAML parses correctly, and shares a `concurrency` group with the Android
  workflow so simultaneous pushes can't corrupt the shared `latest` release.
- External-link handling (`setWindowOpenHandler`, `will-navigate` guard) was reviewed by hand
  against the artifact's actual header links (OMS Safety Hub, Observation Form).
- **Not tested:** the actual `electron-builder` build and the installer on a real Windows
  machine (needs the Actions run to go green — send the log if it fails).
