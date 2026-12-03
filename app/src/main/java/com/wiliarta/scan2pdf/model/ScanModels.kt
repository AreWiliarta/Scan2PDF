package com.wiliarta.scan2pdf.model

/**
 * Layar aplikasi sesuai alur navigasi Scan2PDF
 */
enum class AppScreen {
    HOME,
    EDITOR,
    EXPORT,
    SUCCESS
}

/**
 * Empat mode filter keterbacaan sesuai SKPL-F-007
 */
enum class FilterMode(val label: String, val badgeCode: String) {
    ORIGINAL("Asli", "ASLI"),
    MAGIC_COLOR("Warna", "WARNA"),
    GRAYSCALE("Abu-abu", "ABU"),
    BLACK_WHITE("Hitam putih", "B&W")
}

/**
 * Tiga tingkat kualitas kompresi sesuai SKPL-F-010
 */
enum class QualityTier(
    val title: String,
    val tag: String,
    val jpegQuality: Int,
    val maxDimensionPx: Int,
    val avgKbPerPage: Int,
    val isRecommended: Boolean
) {
    LOW(
        title = "Hemat",
        tag = "Kecil",
        jpegQuality = 55,
        maxDimensionPx = 1240,
        avgKbPerPage = 280,
        isRecommended = false
    ),
    BALANCED(
        title = "Seimbang",
        tag = "Optimal",
        jpegQuality = 78,
        maxDimensionPx = 1754,
        avgKbPerPage = 600,
        isRecommended = true
    ),
    HIGH(
        title = "Tinggi",
        tag = "Cetak",
        jpegQuality = 92,
        maxDimensionPx = 2480,
        avgKbPerPage = 1400,
        isRecommended = false
    )
}

/**
 * Ukuran kertas sesuai SKPL-F-011
 */
enum class PaperFormat(val label: String) {
    A4("A4"),
    PHOTO("Sesuai foto")
}

/**
 * Pengaturan margin sesuai SKPL-F-011
 */
enum class MarginMode(val label: String, val marginFraction: Float) {
    WITH_MARGIN("Dengan margin", 0.04f),
    FULL_BLEED("Tanpa margin", 0.0f)
}

/**
 * Filter kategori riwayat dokumen pada Beranda (SKPL-F-015)
 */
enum class DocCategory(val label: String) {
    ALL("Semua"),
    IMPORTANT("Penting")
}

/**
 * Filter rentang waktu riwayat dokumen pada Beranda
 */
enum class DocTimeFilter(val label: String) {
    ALL_TIME("Semua waktu"),
    TODAY("Hari ini"),
    THIS_WEEK("Minggu ini"),
    THIS_MONTH("Bulan ini")
}

/**
 * Koordinat ternormalisasi (0.0f .. 1.0f) untuk pemotongan 4 titik sudut
 */
data class PointNorm(
    val x: Float,
    val y: Float
)

/**
 * Representasi satu lembar halaman dokumen pada kisi editor
 */
data class ScannedPage(
    val id: String,
    val sourcePath: String,
    val processedPath: String,
    val rotationDegrees: Int = 0,
    val filterMode: FilterMode = FilterMode.ORIGINAL,
    val paperBadge: String = "A4",
    val statusBadge: String = "Siap",
    val corners: List<PointNorm> = defaultCorners(),
    val isPreCroppedByAi: Boolean = false
) {
    companion object {
        fun defaultCorners(): List<PointNorm> = listOf(
            PointNorm(0.05f, 0.05f), // Kiri Atas
            PointNorm(0.95f, 0.05f), // Kanan Atas
            PointNorm(0.95f, 0.95f), // Kanan Bawah
            PointNorm(0.05f, 0.95f)  // Kiri Bawah
        )

        fun fullCorners(): List<PointNorm> = listOf(
            PointNorm(0.0f, 0.0f), // Kiri Atas
            PointNorm(1.0f, 0.0f), // Kanan Atas
            PointNorm(1.0f, 1.0f), // Kanan Bawah
            PointNorm(0.0f, 1.0f)  // Kiri Bawah
        )
    }
}

/**
 * Ringkasan Draf Aktif untuk ditampilkan di Beranda (SKPL-F-009)
 */
data class DraftSummary(
    val title: String,
    val pages: List<ScannedPage>,
    val updatedAtMillis: Long
)

/**
 * Konfigurasi ekspor PDF (Layar 3)
 */
data class PdfExportConfig(
    val fileName: String,
    val qualityTier: QualityTier = QualityTier.BALANCED,
    val paperFormat: PaperFormat = PaperFormat.A4,
    val marginMode: MarginMode = MarginMode.WITH_MARGIN,
    val customFolderUri: String? = null,
    val customFolderDisplayPath: String = "Documents / Scan2PDF",
    val isImportant: Boolean = false
)

/**
 * Preferensi Pengaturan Default Pengguna (Disimpan secara persisten)
 */
data class AppPreferences(
    val defaultFilterMode: FilterMode = FilterMode.ORIGINAL,
    val defaultQualityTier: QualityTier = QualityTier.BALANCED,
    val defaultPaperFormat: PaperFormat = PaperFormat.A4,
    val defaultMarginMode: MarginMode = MarginMode.WITH_MARGIN,
    val autoClearDraftAfterExport: Boolean = true,
    val customFolderUri: String? = null,
    val customFolderDisplayPath: String = "Documents / Scan2PDF",
    val protectRecentAppsPreview: Boolean = false
)

/**
 * Data riwayat dokumen PDF yang telah diekspor (maksimal 30 file terakhir - SKPL-F-015)
 */
data class RecentDocument(
    val id: String,
    val fileName: String,
    val filePath: String,
    val contentUriString: String?,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val createdAtMillis: Long,
    val isImportant: Boolean = false
)

/**
 * Hasil kompilasi PDF untuk ditampilkan di Layar 4 (Konfirmasi Sukses)
 */
data class ExportResult(
    val fileName: String,
    val localFilePath: String,
    val safUriString: String?,
    val displayFolderPath: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val formatSummary: String = "A4 • Dengan margin",
    val externalSaveFailed: Boolean = false
)
