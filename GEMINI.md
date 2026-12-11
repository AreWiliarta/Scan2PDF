---
description: Standar pengembangan, UI/UX layar penuh, keamanan, RAM, dan copywriting anti-AI-slop untuk aplikasi Android Scan2PDF.
---

# Scan2PDF Project Rules

## 1. Android Edge-to-Edge, Overlay, & Typography
- **No Separate `Dialog()` Windows for Full-Screen/Sheet UI:** Jangan memakai Compose `Dialog(...)` untuk modal, action sheet, confirm alert, rename dialog, atau bottom sheet (di beberapa OEM Android navigasi gestur, jendela `Dialog` memotong bagian bawah layar). Render semuanya sebagai **in-window overlay** di dalam root `Box(Modifier.fillMaxSize())` lengkap dengan `BackHandler`, `statusBarsPadding()`, `navigationBarsPadding()`, `imePadding()` (jika ada input teks), dan `verticalScroll`.
- **Display Cutout:** Pertahankan `android:windowLayoutInDisplayCutoutMode = shortEdges` di `res/values-v28/themes.xml`.
- **Readable & Consistent Typography:** Pertahankan clamp `fontScale` (`0.95f..1.05f`) di `Theme.kt`. Jangan gunakan ukuran teks di bawah `11.sp` untuk label UI yang dibaca pengguna. Untuk `PaperSegmentedControl` dengan label panjang, tumpuk kontrol di bawah label (`SettingsSegmentedRow`) agar tidak terpotong di layar sempit.

## 2. UI Copy & Anti-AI-Slop Standards
- **Kamus Istilah Tunggal:** Gunakan **file** untuk berkas PDF fisik (bukan *berkas*), **dokumen** untuk isi/kumpulan halaman, **sentence case** untuk tombol/judul dialog/menu, serta nada netral tanpa sapaan *kamu/-mu*.
- **Single Source of Truth:** Gunakan label enum dari `ScanModels.kt` (`FilterMode`, `PaperFormat`, `MarginMode`, `DocTimeFilter`) dan konstanta `ScannerViewModel.MAX_PAGES_MESSAGE` (`"Maksimal 80 halaman per PDF."`). Jangan duplikasi helper label di layar UI.
- **Tanpa AI Slop:** Hindari pengulangan klaim privasi di banyak layar (cukup sekali di *Tentang*), hindari subtitle filler, hindari kebocoran jargon (`SAF Folder /`, `AI Scanner`, `Full-Bleed`), hindari toast redundan untuk aksi visual langsung (putar/geser halaman), dan **jangan gunakan tanda `—` atau `–`** pada teks UI maupun `README.md`.

## 3. Core Architecture, RAM, & Security Guardrails
- **ML Kit vs RAW Crop Lock:** Pertahankan flag `isPreCroppedByAi` agar halaman hasil ML Kit menyembunyikan tombol `Potong` (mencegah *double-crop*), sedangkan halaman galeri/kamera sistem menyimpan `sourcePath` RAW untuk *4-corner crop*.
- **Memory & Storage Safety:** Gunakan `RGB_565` + subsampling (`BitmapMemoryCache`, `ImageOps.detectDocumentCornersFromFile`) untuk dekode gambar, gunakan `AtomicFile` untuk persistensi state, bersihkan file `proc_*.jpg` yatim di `drafts/`, dan bungkus `saveFinalPdf()` dengan `try-catch`.
- **Security Invariants:** Pertahankan zero izin `INTERNET`, `android:allowBackup="false"`, path `FileProvider` terbatas (`exports/` dan `camera_tmp/`), sanitasi ketat nama file, opsi `FLAG_SECURE`, serta tanpa `e.printStackTrace()` di kode produksi.
- **Test Invariants:** Jangan mengubah properti/kontrak enum yang diuji di `Scan2PdfCoreTest.kt` tanpa memperbarui pengujiannya.
