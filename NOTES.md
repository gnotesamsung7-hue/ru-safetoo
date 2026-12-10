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
2. **Signing keystore — already generated for you.** Since this laptop has no local Java/
   `keytool`, I generated the keystore in this sandbox on your behalf and sent it to you
   once as a file (alias `ru-safetoo`, RSA 2048, 10000-day validity). Save it at
   `Documents\Secrets\ru-safetoo\ru-safetoo.jks` on your **personal** laptop (not the XP
   laptop, not OneDrive/cloud-synced), along with a `secrets.txt` in that same folder holding
   the store/key password I gave you. Add a line to `Documents\Secrets\README.txt` noting
   it's there, and copy the folder to your USB backup. **If you lose this file or its
   password, you cannot update the app in place** — everyone would have to uninstall and
   reinstall it, and any future app reusing this signing identity would need the same file.
   I've deleted my own copies of the keystore and password from this sandbox after sending
   them to you, per your secrets-handling convention — they only exist in what I sent you.
3. **Add these GitHub Secrets** (repo → Settings → Secrets and variables → Actions → New
   repository secret) using the values from the file I sent you:
   - `KEYSTORE_BASE64` — the base64 text I included
   - `KEYSTORE_PASSWORD` — the shared store/key password I included
   - `KEY_ALIAS` — `ru-safetoo`
   - `KEY_PASSWORD` — same value as `KEYSTORE_PASSWORD` (PKCS12 keystores use one password
     for both)
   - (`GITHUB_TOKEN` is automatic, nothing to add)
4. **Push to `main`** (or run the workflow manually from the Actions tab) — this triggers
   the build. Once it goes green, the release and the QR link both become live.
5. Print `www/qr-card.html` (open it in a browser, Print → Save as PDF / A5) for a physical
   handout, or open `www/qr-download.png` directly to share digitally.

### CI fix log

- **Build #1 failed** at "Set up Android SDK" (`android-actions/setup-android@v3`) with
  `Warning: Failed to find package 'tools'` / `Error: The process '.../sdkmanager' failed
  with exit code 1`. Root cause: Google retired the legacy standalone `tools` SDK package
  years ago, but that action's bundled installer still hardcodes a request for it, so the
  step now always fails on a fresh runner, regardless of retries.
  **Fix applied:** removed that action from `build.yml` entirely. `ubuntu-latest` runners
  already ship a working Android SDK at `/usr/local/lib/android/sdk` (visible in the failed
  log's own path) — the workflow now just accepts licenses and installs the three specific
  packages the build actually needs (`platform-tools`, `platforms;android-34`,
  `build-tools;34.0.0`) directly via the `sdkmanager` already on that runner's `PATH`. No
  other step changed.

- **Build #2 failed** at the new step with `sdkmanager: command not found` — the
  preinstalled `sdkmanager` on `ubuntu-latest` turned out not to be on `PATH` after all (the
  first failed run's own log showed it being invoked by full path, not by name, which should
  have been the tell). **Fix applied:** the step now locates `sdkmanager` itself by searching
  under `$ANDROID_SDK_ROOT/cmdline-tools` (falling back to `$ANDROID_HOME`, then the known
  default `/usr/local/lib/android/sdk`) and calls it by its full path, instead of assuming
  it's on `PATH`. If this location ever changes on GitHub's runner image, the step prints
  what it found under the SDK root before failing, so a future fix is a quick log read.

- **Build #3 failed** with "Could not find sdkmanager" — but the diagnostic listing it
  printed showed exactly where it is: `/usr/local/lib/android/sdk/cmdline-tools/latest/bin/`.
  My search only looked 2 folders deep, and `sdkmanager` sits 3 deep
  (`latest` → `bin` → `sdkmanager`). **Fix applied:** the step now uses that known path
  `cmdline-tools/latest/bin/sdkmanager` directly, and only falls back to a (now 3-deep,
  file-or-symlink) search if it isn't there.

- **Build #4 got past SDK setup** and failed in "Build signed release APK" with
  `Build was configured to prefer settings repositories over project repositories but
  repository 'Google' was added by build file 'build.gradle'`. Cause: repositories were
  declared twice — once in `android/settings.gradle` (with `FAIL_ON_PROJECT_REPOS`, which
  forbids any other declaration) and again in an `allprojects { repositories {...} }` block
  in `android/build.gradle`. **Fix applied:** removed the `allprojects` block from
  `android/build.gradle`; `settings.gradle` is now the only place repositories are declared.
  (The `buildscript { repositories }` block stays — that one is for loading the Android/
  Kotlin plugins and is allowed.) This change is in `android/build.gradle`, not the
  workflow file.

- **Build #5 compiled the whole app** and failed only at the signing check:
  `Keystore file '.../android/app/app/release.keystore' not found`. Cause: the workflow
  passed `KEYSTORE_PATH=app/release.keystore` (relative), but `app/build.gradle` resolves
  relative paths from the `android/app/` folder, doubling the `app/`. **Fix applied:**
  `build.yml` now passes the absolute path
  `${{ github.workspace }}/android/app/release.keystore`. Only `build.yml` changed.

- **Build #6 built and signed the APK** (2.25 MB, kept as the run's artifact) and failed
  only at the last step, "Publish to latest GitHub Release": `Resource not accessible by
  integration`. Cause: the repo's default `GITHUB_TOKEN` is read-only, so it can't create a
  release. **Fix applied:** both workflows now declare `permissions: contents: write`.

## Desktop CI fix log

- **Windows build #1 failed** in "Build Windows installer". Cause (reproduced locally):
  electron-builder rejects `desktop/build/icon.ico` with `image ... must be at least
  256x256` — the original `.ico` only contained a 16×16 image. **Fix applied:**
  regenerated `icon.ico` from `icon-master-1024.png` with 16–256px sizes; the same local
  electron-builder run then gets past icon checks. Plus the same
  `permissions: contents: write` fix as Android.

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
