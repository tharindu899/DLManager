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

## Build & release (same flow as CashNest)
- **Android CI** (`android.yml`): builds a debug APK when app files change on `main`, or manually with *Run workflow*. Download it from the run's **Artifacts**. The debug app installs side by side with the release app (`.debug` package).
- **Release (signed APK)** (`release.yml`): *Actions → Release (signed APK) → Run workflow*. Leave *version* empty for an automatic version from the latest Android CI run number (run 26 → `1.02.6`), and leave *notes* empty to use `RELEASE_NOTES.md`.

### Setup
Required secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` (the CashNest values work).

Where the release is published (**optional**):
- **Nothing extra** → the release is created in this repo. The repo must be **public**, because the in-app updater reads the releases without logging in.
- **Separate releases repo** (keeps the source private) → create a public repo with a README, then add the repository **variable** `RELEASES_REPO` (`owner/repo`) and the **secret** `RELEASES_TOKEN` (fine-grained PAT, *Contents: Read and write* on that repo). Both are needed; if either is missing the release goes to this repo.

## Notes
- Files are saved in the app's own folder (`Android/data/com.example.paperdl/files/Download`), no storage permission needed. Use Files → Open / Share to use them elsewhere.
- Scheduled / Wi-Fi-waiting downloads continue only while the app process is alive.
