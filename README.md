# Scan2PDF

Aplikasi Android *document scanner* dan konverter gambar ke PDF yang berjalan **100% *on-device* (*offline-first*)**, dibangun dengan Kotlin, Jetpack Compose, dan *streaming* PDF 1.4 *engine* buatan sendiri.

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026--35)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Version](https://img.shields.io/badge/Version-1.9.6-BC151D?style=flat-square)
![Privacy](https://img.shields.io/badge/Network-No%20Internet%20Permission-0F8A5F?style=flat-square)

---

## Tentang Proyek

**Scan2PDF** adalah aplikasi Android *native* untuk memindai dokumen fisik atau mengimpor foto dari galeri menjadi file PDF yang rapi dan ringan. Seluruh proses (deteksi tepi, *perspective crop*, filter gambar, hingga kompilasi PDF) dikerjakan langsung di perangkat tanpa izin `INTERNET` dan tanpa *cloud upload*.

Aplikasi ini memakai arsitektur **MVVM** dengan **`StateFlow`**, memisahkan layer UI Jetpack Compose dari *image processing*, *PDF streaming*, dan *local persistence*.

---

## Highlight Teknis

- **Custom PDF 1.4 Streaming Engine (`PdfStreamWriter`):** Menulis file PDF sesuai standar ISO 32000-1 halaman demi halaman memakai `/DCTDecode` JPEG stream dan satu buffer `ByteArrayOutputStream` yang dipakai ulang. Pendekatan ini menghindari duplikasi alokasi *byte array* saat mengekspor hingga 80 halaman.
- **Hybrid Edge Detection (`ImageOps` + ML Kit):** Memakai Google ML Kit Document Scanner pada perangkat yang mendukung GMS (dengan flag `isPreCroppedByAi` agar tidak terjadi *double-crop*). Untuk impor galeri atau kamera sistem, aplikasi memakai detektor tepi *Outside-In* berbasis Kotlin murni, *perspective warp* (`Matrix.setPolyToPoly`), dan *pixel loupe* 2.8x.
- **Optimasi RAM & Bitmap Pipeline (`BitmapMemoryCache`):** Menggunakan `LruCache` (maks. 24 MB), dekode `RGB_565` dengan *subsampling*, deteksi sudut beresolusi 240px (~0,1 MB dibanding ~17 MB resolusi penuh), *fallback retry* jika terjadi `OutOfMemoryError`, serta pembersihan cache otomatis lewat `ComponentCallbacks2.onTrimMemory()`.
- **Security & Storage Hardening:** Tidak meminta izin `INTERNET`, menyetel `android:allowBackup="false"`, memakai AndroidX `AtomicFile` untuk penulisan JSON yang aman dari *crash*, opsi `FLAG_SECURE` untuk menyembunyikan pratinjau di *Recent Apps*, sanitasi nama file yang ketat, serta R8 *minification* dan *resource shrinking* pada *release build*.
- **Edge-to-Edge & Cutout-Safe UI:** Memakai *in-window overlay* penuh (`BackHandler`, `statusBarsPadding`, `navigationBarsPadding`, `imePadding`), dukungan *display cutout* (`shortEdges`), dan batas `fontScale` (`0.95f..1.05f`) agar layout tetap konsisten di berbagai HP Android.

---

## Fitur Utama

| Modul | Fitur |
| :--- | :--- |
| **Scan & Import** | Google ML Kit Document Scanner, *multi-image* Photo Picker (maks. 80 halaman/PDF), koreksi orientasi EXIF otomatis, dan *fallback* Kamera Sistem untuk perangkat non-GMS. |
| **Page Editor** | Tampilan Fokus dan Grid 2 kolom, 4 filter (*Asli*, *Warna*, *Abu-abu*, *Hitam putih*) + *Terapkan ke semua*, putar 90°, *4-corner crop* dengan kaca pembesar, atur urutan halaman, dan *Undo* 10 langkah yang *thread-safe*. |
| **Export & Layout** | 3 preset kualitas (*Hemat*, *Seimbang*, *Tinggi*), format kertas (*A4* / *Sesuai foto*), pengaturan margin (*Dengan margin* / *Tanpa margin*), pemilihan folder SAF yang persisten, serta penomoran otomatis untuk nama ganda (`(2)`, `(3)`). |
| **Library & Preview** | *Interactive PDF preview* berbasis `PdfRenderer` (*pinch/double-tap zoom* hingga 4x), pencarian file, penanda *Penting*, filter waktu, ubah nama/hapus/bagikan lewat `FileProvider`, dan pembersih cache serta file sementara. |

---

## Arsitektur & Struktur Proyek

```text
Scan2PDF/
├── .github/workflows/
│   └── build-apk.yml                # GitHub Actions CI untuk build APK otomatis
└── app/src/
    ├── main/java/com/wiliarta/scan2pdf/
    │   ├── MainActivity.kt          # Edge-to-edge host, launcher ML Kit/SAF, FLAG_SECURE, onTrimMemory
    │   ├── model/
    │   │   └── ScanModels.kt        # Data model immutable untuk UI, export config, & preferences
    │   ├── data/
    │   │   └── DraftRepository.kt   # AtomicFile persistence untuk draft, preferences, & history
    │   ├── domain/
    │   │   ├── ImageOps.kt          # Subsampled decode, EXIF, Outside-In edge detect, warp, & filter
    │   │   ├── PdfStreamWriter.kt   # Streaming PDF 1.4 writer (/DCTDecode + XRef)
    │   │   └── StorageHelper.kt     # Sanitasi nama file, export SAF/MediaStore, & FileProvider
    │   ├── viewmodel/
    │   │   └── ScannerViewModel.kt  # StateFlow orchestration, serialized edit job, & orphan cleanup
    │   └── ui/
    │       ├── components/          # AsyncBitmapLoader (LruCache), CropCornerDialog, PdfPreviewModal, dll.
    │       ├── screens/             # HomeScreen (Dokumen + Pengaturan), EditorScreen, ExportScreen, SuccessScreen
    │       └── theme/               # Color, Shape, Typography, & clamped Density theme
    └── test/java/com/wiliarta/scan2pdf/
        └── Scan2PdfCoreTest.kt      # 26 unit test JUnit 4 (sanitasi, geometri 4-sudut, edge detect, invarian)
```

---

## Tech Stack

- **Language & Concurrency:** Kotlin, Kotlin Coroutines, `StateFlow`
- **UI:** Jetpack Compose, Material 3
- **Scanning & Imaging:** Google ML Kit Document Scanner API, Android `BitmapFactory` (`RGB_565`), `Matrix.setPolyToPoly`, `ColorMatrix`, AndroidX `ExifInterface`
- **PDF & Storage:** Custom `PdfStreamWriter` (PDF 1.4), Android `PdfRenderer`, Storage Access Framework (`DocumentFile`), `MediaStore`, `FileProvider`, AndroidX `AtomicFile`
- **Testing & CI:** JUnit 4 (`Scan2PdfCoreTest`), Gradle 8.9, GitHub Actions

---

## Cara Build & Menjalankan

### Build Lokal
1. Clone repository ini:
   ```bash
   git clone https://github.com/AreWiliarta/Scan2PDF.git
   cd Scan2PDF
   ```
2. Buka di **Android Studio** (JDK 17, Android SDK 35) atau jalankan lewat terminal:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. Hasil APK tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

### CI Build (GitHub Actions)
Setiap push ke branch `main` akan menjalankan workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) dan menghasilkan artifact `Scan2PDF-Debug-APK` di tab **Actions**.

---

## Developer

**I Komang Are Wiliarta**  
GitHub: [@AreWiliarta](https://github.com/AreWiliarta)
