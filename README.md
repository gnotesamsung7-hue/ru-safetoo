# RU-SAFETOO (Android)

Native Android wrapper around the [RU-SAFETOO safety console](https://claude.ai/artifact/A2zUKdFSri4xnsFRXQ8Bzt)
for XP Power Philippines Safety Champions.

See **[NOTES.md](NOTES.md)** first — it has the architecture decision, what's done, and the
one-time setup you still need to do (create the repo, generate a signing keystore, add
GitHub Secrets) before the Actions build will produce a working APK.

```
ru-safetoo/
  android/               Kotlin WebView wrapper app
  www/qr-card.html       Printable A5 download card
  www/qr-download.png    The QR image (also embedded in the Android app)
  .github/workflows/     CI: builds + signs the APK, publishes it to a GitHub Release
  NOTES.md               Read this first
```
