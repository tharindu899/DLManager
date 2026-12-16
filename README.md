# Paper Downloader

Native Kotlin + Jetpack Compose download manager (ADM-style) with the "Paper" design:
light / dark / system theme and four accent colors (Green, Blue, Violet, Rose).

## Features
- Multi-connection downloads (1–16 per file) with resume, retries and redirects
- Queue, "start right away", global speed limit, Wi-Fi-only rule, night scheduler
- Foreground service + notifications
- Built-in browser that spots downloadable files and videos
- Share a link to the app to start a download
- Files screen (open / share / delete), details screen with live speed + chunk map
- In-app updater (GitHub Releases)

## Build
- Every push to `main` builds a debug APK (**Actions → Build debug APK → Artifacts**).
- To publish a release: `git tag v0.3.1 && git push origin v0.3.1` → the **Release APK** workflow builds a signed APK and attaches it to a GitHub Release.

### One-time signing setup (needed for in-app updates)
Android only installs an update if it is signed with the same key as the installed app.
```bash
keytool -genkeypair -v -keystore release.jks -alias paperdl -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks     # copy the output
```
Add these repository secrets (Settings → Secrets and variables → Actions):
`KEYSTORE_BASE64` (the base64 text), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (paperdl), `KEY_PASSWORD`.
Keep `release.jks` safe – if you lose it you can no longer update installed apps.

## Notes
- Files are saved in the app's own folder (`Android/data/com.example.paperdl/files/Download`), no storage permission needed. Use Files → Open / Share to use them elsewhere.
- Scheduled / Wi-Fi-waiting downloads continue only while the app process is alive.
