# DL Manager

ADM style download manager (Kotlin, Jetpack Compose).

## Parts
1. [x] Project, CI, theme, Home screen (sample data)
2. [x] Download engine: multi-thread, pause/resume, Room, foreground service, Add sheet
3. [x] Details screen, delete confirm
4. [x] Built-in browser, video grab
5. [x] Settings, scheduler

## Push from Termux
    cd DLManager
    git init -b main
    git add .
    git commit -m "feat: project setup and home screen"
    git remote add origin https://github.com/tharindu899/DLManager.git
    git push -u origin main

## CI
- **Android CI** (`android.yml`): debug APK on app/Gradle changes. Find it under Actions > Android CI > Artifacts.
- **Release** (`release.yml`): run manually. Signs the APK and publishes it to `tharindu899/DLManager-showcase`.
- **In-app update**: release builds read the latest release of the showcase repo.

Secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `RELEASES_TOKEN`
(fine-grained PAT, Contents: Read and write on the releases repo).
