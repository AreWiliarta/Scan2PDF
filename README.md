# Scan2PDF — Aplikasi Pemindai Dokumen & Konversi Citra ke PDF (Android Native)

**Pengembang**: I Komang Are Wiliarta (NIM: 240030070 • Kelas: BA243)  
**Arsitektur**: MVVM (*Model-View-ViewModel*) • Kotlin + Jetpack Compose (Material Design 3) • *100% Local-First (Offline)*

---

## Fitur Utama (Sesuai Spesifikasi SKPL-F-001 s.d. SKPL-F-015)

1. **Pemindaian Kamera Cerdas & Galeri (`SKPL-F-001` – `SKPL-F-003`)**
   - Integrasi **Google ML Kit Document Scanner API** untuk deteksi tepi kertas otomatis dan koreksi perspektif.
   - Impor multi-gambar dari galeri (`PhotoPicker`) dengan koreksi rotasi EXIF otomatis dan batas kuota **80 halaman**.
   - Dilengkapi *fallback* pembuat lembar contoh otomatis saat diuji pada emulator tanpa kamera fisik.

2. **Editor & Penataan Halaman (`SKPL-F-004` – `SKPL-F-008`)**
   - Kisi halaman 2 kolom dengan penataan urutan halaman disertai umpan balik getaran (*Haptic Feedback*).
   - **Rapikan Sudut 4-Titik** (`CropCornerDialog`) dengan validasi poligon konveks dan transformasi perspektif `Matrix.setPolyToPoly`.
   - **Putar 90°** searah jarum jam dan **4 Filter Keterbacaan Cepat** (*Warna Cerah*, *Skala Abu-abu*, *Hitam & Putih*, dan *Asli*).
   - Fitur **Urungkan (Undo)** hingga 10 aksi terakhir.

3. **Kompilasi PDF 1.4 Mandiri & Pengaturan Mutu (`SKPL-F-010` – `SKPL-F-012`)**
   - Mesin penulis biner PDF 1.4 streaming per halaman (`PdfStreamWriter`) hemat RAM (< 128 MB).
   - 3 pilihan kualitas berkas: **Hemat (Kecil)**, **Seimbang (Optimal - Rekomendasi)**, dan **Tinggi (Cetak)**.
   - Pilihan ukuran kertas (**A4** / **Ukuran Foto Asli**) dan margin (**Dengan Margin 4%** / **Tanpa Margin Full-Bleed**).

4. **Persistensi Draf Atomik, Penyimpanan SAF, & Pratinjau (`SKPL-F-009`, `SKPL-F-013` – `SKPL-F-015`)**
   - Penyimpanan draf aktif otomatis secara atomik dengan kartu **Draf Aktif** (3 thumbnail halaman pertama) di Beranda.
   - Pemilihan folder penyimpanan via *Storage Access Framework* (SAF) dan penomoran nama berkas kembar otomatis `(2)`, `(3)`, dst.
   - Pratinjau PDF interaktif dengan *Pinch-to-Zoom* hingga 4x (`PdfRenderer`) serta fitur Buka & Bagikan berkas (`FileProvider`).

---

## Cara Membuka dan Menjalankan Proyek

### Opsi 1: Menggunakan Android Studio (Lokal)
1. Buka **Android Studio** (Ladybug / Koala atau versi terbaru).
2. Pilih **Open** lalu arahkan ke folder:
   `d:\Project\apps pdf scaner\Scan2PDF`
3. Tunggu proses *Gradle Sync* selesai mengunduh dependensi.
4. Klik tombol **Run 'app' (▶)** untuk menjalankan aplikasi di emulator atau ponsel Android fisik.

### Opsi 2: Build APK Otomatis via GitHub Actions (Tanpa Instal Android Studio)
Proyek ini sudah dilengkapi workflow `.github/workflows/build-apk.yml`.
1. Unggah (*push*) folder `Scan2PDF` ke repositori GitHub Anda.
2. Buka tab **Actions** di GitHub, pilih workflow **Build Scan2PDF APK**, lalu unduh file `Scan2PDF-Debug-APK.zip` yang siap dipasang di ponsel Android.
