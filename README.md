# DL Manager

ADM style download manager (Kotlin, Jetpack Compose).

## Parts
1. [x] Project, CI, theme, Home screen (sample data)
2. [ ] Download engine: multi-thread, pause/resume, Room, foreground service, Add sheet, fixed signing key
3. [ ] Details screen, delete confirm
4. [ ] Built-in browser, video grab
5. [ ] Settings, scheduler, signed release

## Push from Termux
    cd DLManager
    git init -b main
    git add .
    git commit -m "feat: project setup and home screen"
    git remote add origin https://github.com/tharindu899/DLManager.git
    git push -u origin main

The APK is under Actions > Build APK > Artifacts.
