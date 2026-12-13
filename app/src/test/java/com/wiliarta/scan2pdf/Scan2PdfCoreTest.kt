package com.wiliarta.scan2pdf

import com.wiliarta.scan2pdf.domain.ImageOps
import com.wiliarta.scan2pdf.domain.StorageHelper
import com.wiliarta.scan2pdf.model.AppPreferences
import com.wiliarta.scan2pdf.model.AppScreen
import com.wiliarta.scan2pdf.model.DocCategory
import com.wiliarta.scan2pdf.model.DocTimeFilter
import com.wiliarta.scan2pdf.model.ExportResult
import com.wiliarta.scan2pdf.model.FilterMode
import com.wiliarta.scan2pdf.model.MarginMode
import com.wiliarta.scan2pdf.model.PaperFormat
import com.wiliarta.scan2pdf.model.PdfExportConfig
import com.wiliarta.scan2pdf.model.PointNorm
import com.wiliarta.scan2pdf.model.QualityTier
import com.wiliarta.scan2pdf.model.ScannedPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit Test Inti Scan2PDF:
 * 1. Sanitasi nama berkas (StorageHelper.sanitizeFileName)
 * 2. Penomoran duplikasi berkas otomatis (StorageHelper.resolveUniqueLocalFile)
 * 3. Validasi poligon segi empat konveks (ImageOps.isValidConvexQuad)
 * 4. Invarian spesifikasi QualityTier & MarginMode (SKPL-F-010, SKPL-F-011)
 */
class Scan2PdfCoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    // =========================================================================
    // 1. FILENAME SANITIZATION TESTS
    // =========================================================================

    @Test
    fun testSanitizeFileName_removesIllegalCharacters() {
        val rawInput = "Scan/2026:11*07?v1<2>3|draft.pdf"
        val sanitized = StorageHelper.sanitizeFileName(rawInput)
        assertEquals("Scan_2026_11_07_v1_2_3_draft.pdf", sanitized)

        // All 9 illegal file system characters: \ / : * ? " < > |
        val allIllegalChars = "doc\\/:*?\"<>|test"
        val sanitizedAll = StorageHelper.sanitizeFileName(allIllegalChars)
        assertEquals("doc_________test.pdf", sanitizedAll)
    }

    @Test
    fun testSanitizeFileName_appendsPdfExtensionWhenMissing() {
        val input = "Dokumen_Penting"
        val result = StorageHelper.sanitizeFileName(input)
        assertEquals("Dokumen_Penting.pdf", result)
    }

    @Test
    fun testSanitizeFileName_handlesExistingPdfExtensionCaseInsensitive() {
        val lowerCasePdf = "Laporan_Keuangan.pdf"
        assertEquals("Laporan_Keuangan.pdf", StorageHelper.sanitizeFileName(lowerCasePdf))

        val upperCasePdf = "SURAT_PERJANJIAN.PDF"
        assertEquals("SURAT_PERJANJIAN.pdf", StorageHelper.sanitizeFileName(upperCasePdf))
    }

    @Test
    fun testSanitizeFileName_trimsWhitespace() {
        val spacedInput = "   Invoice Resmi Kantor   "
        val result = StorageHelper.sanitizeFileName(spacedInput)
        assertEquals("Invoice Resmi Kantor.pdf", result)

        val spacedWithPdf = "   Laporan Akhir.pdf   "
        val resultWithPdf = StorageHelper.sanitizeFileName(spacedWithPdf)
        assertEquals("Laporan Akhir.pdf", resultWithPdf)
    }

    @Test
    fun testSanitizeFileName_fallbackWhenEmptyOrAllIllegal() {
        val emptyInput = ""
        val emptyResult = StorageHelper.sanitizeFileName(emptyInput)
        assertTrue(emptyResult.startsWith("Scan2PDF_"))
        assertTrue(emptyResult.endsWith(".pdf"))

        val spacesInput = "     "
        val spacesResult = StorageHelper.sanitizeFileName(spacesInput)
        assertTrue(spacesResult.startsWith("Scan2PDF_"))
        assertTrue(spacesResult.endsWith(".pdf"))

        val justExtension = "   .pdf   "
        val justExtResult = StorageHelper.sanitizeFileName(justExtension)
        assertTrue(justExtResult.startsWith("Scan2PDF_"))
        assertTrue(justExtResult.endsWith(".pdf"))
    }

    // =========================================================================
    // 2. DUPLICATE FILE RESOLUTION TESTS (SKPL-F-013)
    // =========================================================================

    @Test
    fun testResolveUniqueLocalFile_singleFileNoConflict() {
        val rootDir = tempFolder.root
        val target = StorageHelper.resolveUniqueLocalFile(rootDir, "Dokumen")

        assertEquals(File(rootDir, "Dokumen.pdf").absolutePath, target.absolutePath)
        assertFalse("Target file should not exist yet", target.exists())
    }

    @Test
    fun testResolveUniqueLocalFile_duplicateIncrementsSuffix() {
        val rootDir = tempFolder.root

        // 1. Base file exists -> next is (2)
        val file1 = File(rootDir, "Dokumen.pdf")
        assertTrue(file1.createNewFile())

        val resolved2 = StorageHelper.resolveUniqueLocalFile(rootDir, "Dokumen.pdf")
        assertEquals("Dokumen (2).pdf", resolved2.name)

        // 2. (2) exists -> next is (3)
        assertTrue(resolved2.createNewFile())
        val resolved3 = StorageHelper.resolveUniqueLocalFile(rootDir, "Dokumen")
        assertEquals("Dokumen (3).pdf", resolved3.name)

        // 3. (3) exists -> next is (4)
        assertTrue(resolved3.createNewFile())
        val resolved4 = StorageHelper.resolveUniqueLocalFile(rootDir, "Dokumen.pdf")
        assertEquals("Dokumen (4).pdf", resolved4.name)
    }

    @Test
    fun testResolveUniqueLocalFile_sanitizesDesiredFileNameFirst() {
        val rootDir = tempFolder.root
        val resolved = StorageHelper.resolveUniqueLocalFile(rootDir, "Nota:Beli/2026")
        assertEquals("Nota_Beli_2026.pdf", resolved.name)
    }

    // =========================================================================
    // 3. CONVEX QUADRILATERAL GEOMETRY VALIDATION TESTS
    // =========================================================================

    @Test
    fun testIsValidConvexQuad_validCorners_returnsTrue() {
        // Standard default normalized corners (clockwise)
        val defaultCorners = ScannedPage.defaultCorners()
        assertTrue("Default corners should be valid convex quad", ImageOps.isValidConvexQuad(defaultCorners))

        // Normal rectangular corners
        val rectCorners = listOf(
            PointNorm(0.05f, 0.05f),
            PointNorm(0.95f, 0.05f),
            PointNorm(0.95f, 0.95f),
            PointNorm(0.05f, 0.95f)
        )
        assertTrue("Rectangular corners should be valid", ImageOps.isValidConvexQuad(rectCorners))

        // Counter-clockwise corners
        val ccwCorners = listOf(
            PointNorm(0.05f, 0.05f),
            PointNorm(0.05f, 0.95f),
            PointNorm(0.95f, 0.95f),
            PointNorm(0.95f, 0.05f)
        )
        assertTrue("Counter-clockwise quad should be valid", ImageOps.isValidConvexQuad(ccwCorners))

        // Typical angled document perspective corners
        val perspectiveCorners = listOf(
            PointNorm(0.18f, 0.12f),
            PointNorm(0.88f, 0.10f),
            PointNorm(0.94f, 0.92f),
            PointNorm(0.08f, 0.86f)
        )
        assertTrue("Perspective quad should be valid", ImageOps.isValidConvexQuad(perspectiveCorners))
    }

    @Test
    fun testIsValidConvexQuad_invalidCorners_wrongSize_returnsFalse() {
        val emptyList = emptyList<PointNorm>()
        assertFalse(ImageOps.isValidConvexQuad(emptyList))

        val threePoints = listOf(
            PointNorm(0.0f, 0.0f),
            PointNorm(1.0f, 0.0f),
            PointNorm(1.0f, 1.0f)
        )
        assertFalse("Triangle (3 points) should be invalid", ImageOps.isValidConvexQuad(threePoints))

        val fivePoints = listOf(
            PointNorm(0.0f, 0.0f),
            PointNorm(0.5f, 0.0f),
            PointNorm(1.0f, 0.5f),
            PointNorm(0.5f, 1.0f),
            PointNorm(0.0f, 0.5f)
        )
        assertFalse("Pentagon (5 points) should be invalid", ImageOps.isValidConvexQuad(fivePoints))
    }

    @Test
    fun testIsValidConvexQuad_outOfBounds_returnsFalse() {
        // Point with negative X
        val negativeX = listOf(
            PointNorm(-0.01f, 0.05f),
            PointNorm(0.95f, 0.05f),
            PointNorm(0.95f, 0.95f),
            PointNorm(0.05f, 0.95f)
        )
        assertFalse("Negative X coordinate should be rejected", ImageOps.isValidConvexQuad(negativeX))

        // Point with X > 1.0
        val overX = listOf(
            PointNorm(0.05f, 0.05f),
            PointNorm(1.05f, 0.05f),
            PointNorm(0.95f, 0.95f),
            PointNorm(0.05f, 0.95f)
        )
        assertFalse("X > 1.0 should be rejected", ImageOps.isValidConvexQuad(overX))

        // Point with negative Y
        val negativeY = listOf(
            PointNorm(0.05f, -0.05f),
            PointNorm(0.95f, 0.05f),
            PointNorm(0.95f, 0.95f),
            PointNorm(0.05f, 0.95f)
        )
        assertFalse("Negative Y coordinate should be rejected", ImageOps.isValidConvexQuad(negativeY))

        // Point with Y > 1.0
        val overY = listOf(
            PointNorm(0.05f, 0.05f),
            PointNorm(0.95f, 0.05f),
            PointNorm(0.95f, 1.10f),
            PointNorm(0.05f, 0.95f)
        )
        assertFalse("Y > 1.0 should be rejected", ImageOps.isValidConvexQuad(overY))
    }

    @Test
    fun testIsValidConvexQuad_selfIntersectingOrCrossed_returnsFalse() {
        // Self-intersecting / crossed hourglass quadrilateral (bowtie shape)
        val bowtieCorners = listOf(
            PointNorm(0.1f, 0.1f),
            PointNorm(0.9f, 0.9f),
            PointNorm(0.9f, 0.1f),
            PointNorm(0.1f, 0.9f)
        )
        assertFalse("Self-intersecting quadrilateral must be invalid", ImageOps.isValidConvexQuad(bowtieCorners))
    }

    @Test
    fun testIsValidConvexQuad_collinearOrDegenerate_returnsFalse() {
        // 4 points on a straight line
        val collinearLine = listOf(
            PointNorm(0.1f, 0.1f),
            PointNorm(0.3f, 0.3f),
            PointNorm(0.6f, 0.6f),
            PointNorm(0.9f, 0.9f)
        )
        assertFalse("Collinear points must be invalid", ImageOps.isValidConvexQuad(collinearLine))

        // 3 points collinear along top edge
        val degenerateEdge = listOf(
            PointNorm(0.1f, 0.1f),
            PointNorm(0.5f, 0.1f),
            PointNorm(0.9f, 0.1f),
            PointNorm(0.5f, 0.9f)
        )
        assertFalse("Degenerate edge (collinear 3 points) must be invalid", ImageOps.isValidConvexQuad(degenerateEdge))
    }

    // =========================================================================
    // 4. QUALITY TIER & MARGIN MODE SPECIFICATION INVARIANTS
    // =========================================================================

    @Test
    fun testQualityTier_invariants() {
        val tiers = QualityTier.values()
        assertEquals("Must support exactly 3 quality tiers (LOW, BALANCED, HIGH)", 3, tiers.size)

        // Recommended tier invariant
        val recommendedTiers = tiers.filter { it.isRecommended }
        assertEquals("Exactly one tier should be marked as recommended", 1, recommendedTiers.size)
        assertEquals(QualityTier.BALANCED, recommendedTiers.first())
        assertTrue(QualityTier.BALANCED.isRecommended)
        assertFalse(QualityTier.LOW.isRecommended)
        assertFalse(QualityTier.HIGH.isRecommended)

        // Monotonic compression quality (jpegQuality: 1..100)
        assertTrue(
            "JPEG quality must increase monotonically: LOW < BALANCED < HIGH",
            QualityTier.LOW.jpegQuality < QualityTier.BALANCED.jpegQuality &&
                QualityTier.BALANCED.jpegQuality < QualityTier.HIGH.jpegQuality
        )
        tiers.forEach { tier ->
            assertTrue("JPEG quality out of bounds for ${tier.name}", tier.jpegQuality in 1..100)
            assertNotNull(tier.title)
            assertNotNull(tier.tag)
        }
        assertEquals(55, QualityTier.LOW.jpegQuality)
        assertEquals(78, QualityTier.BALANCED.jpegQuality)
        assertEquals(92, QualityTier.HIGH.jpegQuality)

        // Monotonic resolution bounds (maxDimensionPx)
        assertTrue(
            "Max dimension px must increase monotonically: LOW < BALANCED < HIGH",
            QualityTier.LOW.maxDimensionPx < QualityTier.BALANCED.maxDimensionPx &&
                QualityTier.BALANCED.maxDimensionPx < QualityTier.HIGH.maxDimensionPx
        )
        assertEquals(1240, QualityTier.LOW.maxDimensionPx)
        assertEquals(1754, QualityTier.BALANCED.maxDimensionPx)
        assertEquals(2480, QualityTier.HIGH.maxDimensionPx)

        // Monotonic estimated file size (avgKbPerPage)
        assertTrue(
            "Average KB per page must increase monotonically: LOW < BALANCED < HIGH",
            QualityTier.LOW.avgKbPerPage < QualityTier.BALANCED.avgKbPerPage &&
                QualityTier.BALANCED.avgKbPerPage < QualityTier.HIGH.avgKbPerPage
        )
        assertEquals(280, QualityTier.LOW.avgKbPerPage)
        assertEquals(600, QualityTier.BALANCED.avgKbPerPage)
        assertEquals(1400, QualityTier.HIGH.avgKbPerPage)
    }

    @Test
    fun testMarginMode_invariants() {
        val modes = MarginMode.values()
        assertEquals("Must have exactly 2 margin modes (WITH_MARGIN, FULL_BLEED)", 2, modes.size)

        assertEquals(0.04f, MarginMode.WITH_MARGIN.marginFraction, 0.0001f)
        assertEquals(0.0f, MarginMode.FULL_BLEED.marginFraction, 0.0001f)

        modes.forEach { mode ->
            assertTrue("Margin fraction cannot be negative", mode.marginFraction >= 0.0f)
            assertTrue("Margin fraction must be less than 50% of page", mode.marginFraction < 0.5f)
            assertTrue("Label must not be empty", mode.label.isNotBlank())
        }
    }

    @Test
    fun testDocCategoryAndDocTimeFilter_invariants() {
        val categories = DocCategory.entries
        assertEquals("Must support exactly 2 document categories (ALL, IMPORTANT)", 2, categories.size)
        assertEquals(DocCategory.ALL, categories[0])
        assertEquals(DocCategory.IMPORTANT, categories[1])

        val timeFilters = DocTimeFilter.entries
        assertEquals("Must support exactly 4 time filters (ALL_TIME, TODAY, THIS_WEEK, THIS_MONTH)", 4, timeFilters.size)
        assertEquals(DocTimeFilter.ALL_TIME, timeFilters[0])
        assertEquals(DocTimeFilter.TODAY, timeFilters[1])
        assertEquals(DocTimeFilter.THIS_WEEK, timeFilters[2])
        assertEquals(DocTimeFilter.THIS_MONTH, timeFilters[3])
    }

    @Test
    fun testPdfExportConfig_defaults() {
        val config = PdfExportConfig(fileName = "Sample.pdf")
        assertFalse("isImportant should default to false", config.isImportant)
        assertEquals(QualityTier.BALANCED, config.qualityTier)
        assertEquals(PaperFormat.A4, config.paperFormat)
        assertEquals(MarginMode.WITH_MARGIN, config.marginMode)
    }

    @Test
    fun testAppScreen_fourCoreScreens() {
        val screens = AppScreen.entries
        assertEquals(4, screens.size)
        assertTrue(screens.containsAll(listOf(AppScreen.HOME, AppScreen.EDITOR, AppScreen.EXPORT, AppScreen.SUCCESS)))
    }

    @Test
    fun testFullCornersAndUncroppedDetection() {
        val full = ScannedPage.fullCorners()
        assertTrue("fullCorners() must be valid convex quad", ImageOps.isValidConvexQuad(full))
        assertTrue("fullCorners() must count as uncropped", ImageOps.isUncroppedCorners(full))
        assertTrue("defaultCorners() must count as uncropped", ImageOps.isUncroppedCorners(ScannedPage.defaultCorners()))

        val customCropped = listOf(
            PointNorm(0.15f, 0.15f),
            PointNorm(0.85f, 0.15f),
            PointNorm(0.85f, 0.85f),
            PointNorm(0.15f, 0.85f)
        )
        assertFalse("Custom cropped corners must NOT count as uncropped", ImageOps.isUncroppedCorners(customCropped))
    }

    @Test
    fun testPreCroppedByAiVsRawGalleryPageInvariants() {
        val rawGalleryPage = ScannedPage(
            id = "raw001",
            sourcePath = "/tmp/raw.jpg",
            processedPath = "/tmp/raw.jpg"
        )
        assertFalse("RAW gallery page must default isPreCroppedByAi = false", rawGalleryPage.isPreCroppedByAi)

        val aiScannedPage = ScannedPage(
            id = "ai001",
            sourcePath = "/tmp/ai.jpg",
            processedPath = "/tmp/ai.jpg",
            corners = ScannedPage.fullCorners(),
            isPreCroppedByAi = true
        )
        assertTrue("ML Kit page must set isPreCroppedByAi = true", aiScannedPage.isPreCroppedByAi)
        assertTrue("ML Kit page must use uncropped fullCorners()", ImageOps.isUncroppedCorners(aiScannedPage.corners))
    }

    @Test
    fun testComputeEditorSheetAspectRatio_portraitAndLandscape() {
        val a4Portrait = ImageOps.computeEditorSheetAspectRatio(PaperFormat.A4, 800, 1200)
        assertEquals(0.707f, a4Portrait, 0.001f)

        val a4Landscape = ImageOps.computeEditorSheetAspectRatio(PaperFormat.A4, 1200, 800)
        assertEquals(1.414f, a4Landscape, 0.001f)

        val photoLandscape = ImageOps.computeEditorSheetAspectRatio(PaperFormat.PHOTO, 1600, 1000)
        assertEquals(1.6f, photoLandscape, 0.001f)
    }

    @Test
    fun testDetectDocumentCorners_fallbackValidity() {
        val fallback = listOf(
            PointNorm(0.08f, 0.10f),
            PointNorm(0.92f, 0.10f),
            PointNorm(0.92f, 0.90f),
            PointNorm(0.08f, 0.90f)
        )
        assertTrue("Fallback detected corners must be a valid convex quad", ImageOps.isValidConvexQuad(fallback))
    }

    @Test
    fun testDetectCornersOutsideIn_ignoresInnerDarkTextOnWhitePaper() {
        val w = 160
        val h = 160
        val lum = IntArray(w * h) { 30 } // Dark wooden table background

        // White paper inside [24..136, 20..140]
        for (y in 20..140) {
            for (x in 24..136) {
                lum[y * w + x] = 235
            }
        }
        // Dense black text/table grid inside the paper that previously broke inside-out ray tracing
        for (y in 50..110 step 8) {
            for (x in 45..115) {
                lum[y * w + x] = 20
            }
        }

        val result = ImageOps.detectCornersFromLuminanceGrid(lum, w, h)
        assertTrue("Outside-In detector must detect document boundary", result.isDetected)
        assertTrue("Detected quad must be valid convex", ImageOps.isValidConvexQuad(result.corners))
        // Expected outer corners around x=24/160 (0.15) .. 136/160 (0.85), y=20/160 (0.125) .. 140/160 (0.875)
        assertTrue("Top-left X should stay near outer paper edge (~0.15), got ${result.corners[0].x}", result.corners[0].x in 0.10f..0.22f)
        assertTrue("Top-left Y should stay near outer paper edge (~0.125), got ${result.corners[0].y}", result.corners[0].y in 0.08f..0.20f)
        assertTrue("Bottom-right X should stay near outer paper edge (~0.85), got ${result.corners[2].x}", result.corners[2].x in 0.78f..0.92f)
        assertTrue("Bottom-right Y should stay near outer paper edge (~0.875), got ${result.corners[2].y}", result.corners[2].y in 0.80f..0.94f)
    }

    @Test
    fun testDetectCornersOutsideIn_uniformFrameReturnsNotDetected() {
        val w = 160
        val h = 160
        val lum = IntArray(w * h) { 128 }
        val result = ImageOps.detectCornersFromLuminanceGrid(lum, w, h)
        assertFalse("Uniform blank frame should report isDetected = false", result.isDetected)
        assertTrue("Fallback corners must remain a valid convex quad", ImageOps.isValidConvexQuad(result.corners))
    }

    // =========================================================================
    // 5. HARDENED SANITIZATION, UNIFIED LABELS & PREFERENCES INVARIANTS
    // =========================================================================

    @Test
    fun testSanitizeFileName_stripsControlBidiDotDotsAndCapsLength() {
        val dotDot = StorageHelper.sanitizeFileName("../../secret.pdf")
        assertFalse("Should not contain '..'", dotDot.contains(".."))
        assertTrue(dotDot.endsWith(".pdf"))

        val leadingDots = StorageHelper.sanitizeFileName("...hidden_file")
        assertFalse("Should not start with dot", leadingDots.startsWith("."))
        assertEquals("hidden_file.pdf", leadingDots)

        val bidiAndControl = StorageHelper.sanitizeFileName("KTP\u202E\u0000_Warga\u0007")
        assertEquals("KTP_Warga.pdf", bidiAndControl)

        val veryLong = "A".repeat(250)
        val truncated = StorageHelper.sanitizeFileName(veryLong)
        assertTrue("Sanitized base name should be capped <= 104 chars", truncated.length <= 104)
        assertTrue(truncated.endsWith(".pdf"))
    }

    @Test
    fun testUnifiedLabelsAndPreferencesDefaults() {
        assertEquals("Asli", FilterMode.ORIGINAL.label)
        assertEquals("Warna", FilterMode.MAGIC_COLOR.label)
        assertEquals("Abu-abu", FilterMode.GRAYSCALE.label)
        assertEquals("Hitam putih", FilterMode.BLACK_WHITE.label)

        assertEquals("A4", PaperFormat.A4.label)
        assertEquals("Sesuai foto", PaperFormat.PHOTO.label)
        assertEquals("Dengan margin", MarginMode.WITH_MARGIN.label)
        assertEquals("Tanpa margin", MarginMode.FULL_BLEED.label)

        val prefs = AppPreferences()
        assertEquals("Documents / Scan2PDF", prefs.customFolderDisplayPath)
        assertFalse(prefs.protectRecentAppsPreview)

        val exportRes = ExportResult(
            fileName = "Test.pdf",
            localFilePath = "/tmp/Test.pdf",
            safUriString = null,
            displayFolderPath = "Penyimpanan internal",
            fileSizeBytes = 1024L,
            pageCount = 1,
            externalSaveFailed = true
        )
        assertTrue(exportRes.externalSaveFailed)
    }

    @Test
    fun testRenameLocalPdfFile_renamesAndResolvesCollisions() {
        val dir = tempFolder.newFolder("rename_exports")
        val originalFile = File(dir, "dokumen-12-04-2026.pdf").apply {
            writeText("dummy pdf content")
        }

        val renamedFile = StorageHelper.renameLocalPdfFile(
            oldPath = originalFile.absolutePath,
            desiredNewName = "Laporan_Akhir"
        )
        assertNotNull("Renamed file should not be null", renamedFile)
        assertEquals("Laporan_Akhir.pdf", renamedFile?.name)
        assertFalse("Old file path must no longer exist", originalFile.exists())
        assertTrue("New renamed file must exist", renamedFile!!.exists())

        // Siapkan file kedua lalu rename ke nama yang sama -> harus menjadi "Laporan_Akhir (2).pdf"
        val secondFile = File(dir, "dokumen-lain.pdf").apply {
            writeText("another pdf")
        }
        val collisionRenamed = StorageHelper.renameLocalPdfFile(
            oldPath = secondFile.absolutePath,
            desiredNewName = "Laporan_Akhir.pdf"
        )
        assertNotNull("Collision rename should succeed", collisionRenamed)
        assertEquals("Laporan_Akhir (2).pdf", collisionRenamed?.name)
        assertFalse("Second old file must no longer exist", secondFile.exists())
        assertTrue("Collision renamed file must exist", collisionRenamed!!.exists())
    }

    @Test
    fun testFullCorners_areUncroppedAndPreserveOriginalAspect() {
        val full = ScannedPage.fullCorners()
        assertTrue("fullCorners must be treated as uncropped", ImageOps.isUncroppedCorners(full))
        assertTrue("fullCorners must remain a valid convex quad", ImageOps.isValidConvexQuad(full))

        val portraitAspect = ImageOps.computeEditorSheetAspectRatio(PaperFormat.PHOTO, 1080, 1920)
        assertEquals(1080f / 1920f, portraitAspect, 0.001f)

        val landscapeAspect = ImageOps.computeEditorSheetAspectRatio(PaperFormat.PHOTO, 1920, 1080)
        assertEquals(1920f / 1080f, landscapeAspect, 0.001f)
    }
}
