---
name: scan2pdf-release
description: >-
  Use this skill when bumping the Scan2PDF app version, running Gradle unit tests and debug APK builds, delivering Scan2PDF.apk, or preparing a clean Git commit/push.
---

# Scan2PDF Build, Test, & Release Runbook

## Steps

1. **Sinkronkan Versi Aplikasi**
   - Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`.
   - Samakan konstanta `APP_VERSION` di `app/src/main/java/com/wiliarta/scan2pdf/ui/screens/HomeScreen.kt`.

2. **Jalankan Unit Test & Build Debug APK**
   - Jalankan dari direktori `Scan2PDF/`:
     ```powershell
     .\gradlew.bat testDebugUnitTest assembleDebug --console=plain
     ```
   - Pastikan status **`BUILD SUCCESSFUL`** dan seluruh unit test di `app/build/test-results/testDebugUnitTest/TEST-com.wiliarta.scan2pdf.Scan2PdfCoreTest.xml` lulus (`failures="0"`, `errors="0"`, `skipped="0"`).

3. **Salin APK Terbaru ke Root Workspace**
   - Salin `app\build\outputs\apk\debug\app-debug.apk` ke `..\Scan2PDF.apk` (`d:\Project\apps pdf scaner\Scan2PDF.apk`) dan verifikasi ukuran serta timestamp-nya.

4. **Verifikasi Git Sebelum Push**
   - Jalankan `git status -s` di dalam `Scan2PDF/` dan pastikan tidak ada file cache/build (`.kotlin/`, `.gradle/`, `app/build/`, `.apk`) yang ikut ter-track oleh Git.
