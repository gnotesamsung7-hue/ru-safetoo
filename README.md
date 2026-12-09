# RU-SAFETOO

Native Android and Windows desktop wrappers around the
[RU-SAFETOO safety console](https://claude.ai/artifact/A2zUKdFSri4xnsFRXQ8Bzt) for XP Power
Philippines Safety Champions.

See **[NOTES.md](NOTES.md)** first — it has the architecture decision (why these are thin
wrappers around the live artifact, not offline copies), what's done, and the one-time setup
you still need to do for each platform before the Actions builds will produce working
installers.

```
ru-safetoo/
  android/                        Kotlin WebView wrapper app
  desktop/                        Electron Windows wrapper app
  www/qr-card.html                Printable A5 download card (Android)
  www/qr-download.png             The QR image (also embedded in the Android app)
  .github/workflows/build.yml          CI: builds + signs the APK, publishes it to a GitHub Release
  .github/workflows/build-desktop.yml  CI: builds the Windows installer, publishes it to the same Release
  NOTES.md                        Read this first
```
