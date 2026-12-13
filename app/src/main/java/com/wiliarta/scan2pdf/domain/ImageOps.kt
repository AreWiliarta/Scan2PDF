package com.wiliarta.scan2pdf.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.wiliarta.scan2pdf.model.FilterMode
import com.wiliarta.scan2pdf.model.PaperFormat
import com.wiliarta.scan2pdf.model.PointNorm
import com.wiliarta.scan2pdf.model.ScannedPage
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Modul Pemrosesan Gambar Inti (ImageOps)
 * Menangani pembacaan gambar aman RAM, koreksi EXIF, deteksi sudut kertas Outside-In,
 * validasi & transformasi perspektif 4-sudut, rotasi 90 derajat, serta 4 filter keterbacaan.
 */
object ImageOps {

    data class CornerDetectionResult(
        val corners: List<PointNorm>,
        val isDetected: Boolean
    )

    private data class PixelPoint(val x: Float, val y: Float)

    private const val MAX_WORKING_DIMENSION = 1800

    /**
     * Mengimpor gambar dari Uri ke direktori draf internal dengan koreksi orientasi EXIF
     * dan pembatasan ukuran agar hemat memori (RAM < 128 MB).
     */
    fun importUriToDraftFile(context: Context, uri: Uri, pageId: String): File? {
        val draftsDir = File(context.filesDir, "drafts").apply { mkdirs() }
        val targetFile = File(draftsDir, "src_$pageId.jpg")

        return try {
            val rotation = readExifRotation(context, uri)
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            var sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                MAX_WORKING_DIMENSION
            )

            var decoded: Bitmap? = null
            for (attempt in 0..2) {
                try {
                    val decodeOptions = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOptions)
                    }
                    if (decoded != null) break
                } catch (_: OutOfMemoryError) {
                    sampleSize *= 2
                }
            }
            if (decoded == null) return null

            val oriented = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    decoded, 0, 0, decoded.width, decoded.height, matrix, true
                )
                if (rotated !== decoded) decoded.recycle()
                rotated
            } else {
                decoded
            }

            FileOutputStream(targetFile).use { out ->
                oriented.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            oriented.recycle()
            targetFile
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Memvalidasi bahwa 4 titik sudut membentuk poligon segi empat konveks yang sah
     * (tidak menyilang atau kolinear) demi mencegah crash saat pemotongan sudut.
     */
    fun isValidConvexQuad(corners: List<PointNorm>): Boolean {
        if (corners.size != 4) return false
        for (pt in corners) {
            if (pt.x !in 0f..1f || pt.y !in 0f..1f) return false
        }

        fun crossProductZ(a: PointNorm, b: PointNorm, c: PointNorm): Float {
            val abx = b.x - a.x
            val aby = b.y - a.y
            val bcx = c.x - b.x
            val bcy = c.y - b.y
            return abx * bcy - aby * bcx
        }

        val c0 = crossProductZ(corners[0], corners[1], corners[2])
        val c1 = crossProductZ(corners[1], corners[2], corners[3])
        val c2 = crossProductZ(corners[2], corners[3], corners[0])
        val c3 = crossProductZ(corners[3], corners[0], corners[1])

        val minAreaThreshold = 0.002f
        val allPositive = c0 > minAreaThreshold && c1 > minAreaThreshold && c2 > minAreaThreshold && c3 > minAreaThreshold
        val allNegative = c0 < -minAreaThreshold && c1 < -minAreaThreshold && c2 < -minAreaThreshold && c3 < -minAreaThreshold
        return allPositive || allNegative
    }

    /**
     * Deteksi otomatis 4 titik sudut dokumen menggunakan metode Kotlin murni (Outside-In)
     * langsung dari array kecerahan (luminance 0..255) berukuran kecil (misal 120x160).
     * Mengembalikan CornerDetectionResult berisi 4 titik sudut ternormalisasi & status terdeteksi.
     */
    fun detectCornersFromLuminanceGrid(
        lum: IntArray,
        gridW: Int,
        gridH: Int
    ): CornerDetectionResult {
        val fallback = CornerDetectionResult(ScannedPage.defaultCorners(), isDetected = false)
        if (gridW < 24 || gridH < 24 || lum.size < gridW * gridH) return fallback

        // Langkah 1: Penghalusan Box Blur 3x3 agar serat meja / noise kamera tidak menipu deteksi tepi
        val smooth = IntArray(gridW * gridH)
        for (y in 0 until gridH) {
            for (x in 0 until gridW) {
                if (x == 0 || y == 0 || x == gridW - 1 || y == gridH - 1) {
                    smooth[y * gridW + x] = lum[y * gridW + x]
                } else {
                    val sum =
                        lum[(y - 1) * gridW + (x - 1)] + lum[(y - 1) * gridW + x] + lum[(y - 1) * gridW + (x + 1)] +
                            lum[y * gridW + (x - 1)] + lum[y * gridW + x] + lum[y * gridW + (x + 1)] +
                            lum[(y + 1) * gridW + (x - 1)] + lum[(y + 1) * gridW + x] + lum[(y + 1) * gridW + (x + 1)]
                    smooth[y * gridW + x] = sum / 9
                }
            }
        }

        // Langkah 2: Telusuri tepi kertas dari LUAR layar ke DALAM (Outside-In)
        // Ambang batas selisih kecerahan antara meja dan tepi kertas
        val gradThreshold = 22
        val sampleCount = 20

        val leftHits = mutableListOf<PixelPoint>()
        val rightHits = mutableListOf<PixelPoint>()
        val topHits = mutableListOf<PixelPoint>()
        val bottomHits = mutableListOf<PixelPoint>()

        // Cari tepi Kiri dan Kanan pada 20 baris di area tengah (18% .. 82% tinggi)
        val yStart = (gridH * 0.18f).toInt().coerceIn(3, gridH - 4)
        val yEnd = (gridH * 0.82f).toInt().coerceIn(yStart + 1, gridH - 4)
        val leftMaxX = (gridW * 0.46f).toInt().coerceIn(5, gridW - 5)
        val rightMinX = (gridW * 0.54f).toInt().coerceIn(5, gridW - 5)

        for (i in 0 until sampleCount) {
            val y = yStart + ((yEnd - yStart) * i) / (sampleCount - 1)
            val rowOffset = y * gridW

            // Dari pinggir kiri masuk ke tengah
            for (x in 3..leftMaxX) {
                if (abs(smooth[rowOffset + x + 2] - smooth[rowOffset + x - 2]) >= gradThreshold) {
                    leftHits.add(PixelPoint(x.toFloat(), y.toFloat()))
                    break
                }
            }

            // Dari pinggir kanan masuk ke tengah
            for (x in (gridW - 4) downTo rightMinX) {
                if (abs(smooth[rowOffset + x + 2] - smooth[rowOffset + x - 2]) >= gradThreshold) {
                    rightHits.add(PixelPoint(x.toFloat(), y.toFloat()))
                    break
                }
            }
        }

        // Cari tepi Atas dan Bawah pada 20 kolom di area tengah (18% .. 82% lebar)
        val xStart = (gridW * 0.18f).toInt().coerceIn(3, gridW - 4)
        val xEnd = (gridW * 0.82f).toInt().coerceIn(xStart + 1, gridW - 4)
        val topMaxY = (gridH * 0.46f).toInt().coerceIn(5, gridH - 5)
        val bottomMinY = (gridH * 0.54f).toInt().coerceIn(5, gridH - 5)

        for (i in 0 until sampleCount) {
            val x = xStart + ((xEnd - xStart) * i) / (sampleCount - 1)

            // Dari pinggir atas turun ke tengah
            for (y in 3..topMaxY) {
                if (abs(smooth[(y + 2) * gridW + x] - smooth[(y - 2) * gridW + x]) >= gradThreshold) {
                    topHits.add(PixelPoint(x.toFloat(), y.toFloat()))
                    break
                }
            }

            // Dari pinggir bawah naik ke tengah
            for (y in (gridH - 4) downTo bottomMinY) {
                if (abs(smooth[(y + 2) * gridW + x] - smooth[(y - 2) * gridW + x]) >= gradThreshold) {
                    bottomHits.add(PixelPoint(x.toFloat(), y.toFloat()))
                    break
                }
            }
        }

        // Pastikan keempat sisi punya cukup titik deteksi (minimal 5 per sisi)
        if (leftHits.size < 5 || rightHits.size < 5 || topHits.size < 5 || bottomHits.size < 5) {
            return fallback
        }

        // Langkah 3: Split-Half Median untuk membentuk 4 garis tepi (tahan terhadap jari/bayangan)
        fun medianOf(values: List<Float>): Float {
            val sorted = values.sorted()
            val mid = sorted.size / 2
            return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2f
        }

        fun splitHalfLine(hits: List<PixelPoint>): Pair<PixelPoint, PixelPoint> {
            val mid = hits.size / 2
            val firstHalf = hits.subList(0, mid)
            val secondHalf = hits.subList(mid, hits.size)
            val p1 = PixelPoint(medianOf(firstHalf.map { it.x }), medianOf(firstHalf.map { it.y }))
            val p2 = PixelPoint(medianOf(secondHalf.map { it.x }), medianOf(secondHalf.map { it.y }))
            return p1 to p2
        }

        fun intersectLines(
            a1: PixelPoint, a2: PixelPoint,
            b1: PixelPoint, b2: PixelPoint
        ): PixelPoint? {
            val a1x = a2.y - a1.y
            val b1x = a1.x - a2.x
            val c1x = a1x * a1.x + b1x * a1.y

            val a2x = b2.y - b1.y
            val b2x = b1.x - b2.x
            val c2x = a2x * b1.x + b2x * b1.y

            val det = a1x * b2x - a2x * b1x
            if (abs(det) < 1e-3f) return null
            val x = (b2x * c1x - b1x * c2x) / det
            val y = (a1x * c2x - a2x * c1x) / det
            return PixelPoint(x, y)
        }

        val (leftA, leftB) = splitHalfLine(leftHits)
        val (rightA, rightB) = splitHalfLine(rightHits)
        val (topA, topB) = splitHalfLine(topHits)
        val (botA, botB) = splitHalfLine(bottomHits)

        val pxTL = intersectLines(topA, topB, leftA, leftB) ?: return fallback
        val pxTR = intersectLines(topA, topB, rightA, rightB) ?: return fallback
        val pxBR = intersectLines(botA, botB, rightA, rightB) ?: return fallback
        val pxBL = intersectLines(botA, botB, leftA, leftB) ?: return fallback

        val detected = listOf(pxTL, pxTR, pxBR, pxBL).map { pt ->
            PointNorm(
                x = (pt.x / gridW.toFloat()).coerceIn(0.02f, 0.98f),
                y = (pt.y / gridH.toFloat()).coerceIn(0.02f, 0.98f)
            )
        }

        // Langkah 4: Validasi poligon konveks & luas area wajar (12% .. 95% dari total frame)
        if (!isValidConvexQuad(detected)) {
            return fallback
        }

        val area = 0.5f * abs(
            (detected[0].x * detected[1].y - detected[1].x * detected[0].y) +
                (detected[1].x * detected[2].y - detected[2].x * detected[1].y) +
                (detected[2].x * detected[3].y - detected[3].x * detected[2].y) +
                (detected[3].x * detected[0].y - detected[0].x * detected[3].y)
        )

        if (area !in 0.12f..0.95f) {
            return fallback
        }

        // Tolak poligon trapesium terlalu timpang agar kamera sistem tidak merusak rasio gambar
        val topW = hypot(detected[1].x - detected[0].x, detected[1].y - detected[0].y)
        val botW = hypot(detected[2].x - detected[3].x, detected[2].y - detected[3].y)
        val leftH = hypot(detected[3].x - detected[0].x, detected[3].y - detected[0].y)
        val rightH = hypot(detected[2].x - detected[1].x, detected[2].y - detected[1].y)

        val widthRatio = if (max(topW, botW) > 1e-4f) min(topW, botW) / max(topW, botW) else 0f
        val heightRatio = if (max(leftH, rightH) > 1e-4f) min(leftH, rightH) / max(leftH, rightH) else 0f

        return if (widthRatio >= 0.55f && heightRatio >= 0.55f) {
            CornerDetectionResult(detected, isDetected = true)
        } else {
            fallback
        }
    }

    /**
     * Deteksi otomatis 4 titik sudut dokumen dari Bitmap gambar (On-Device) beserta status kevalidan.
     */
    fun detectDocumentCornersResult(bitmap: Bitmap): CornerDetectionResult {
        val gridW = 120
        val gridH = 160
        val scaled = try {
            Bitmap.createScaledBitmap(bitmap, gridW, gridH, true)
                ?: return CornerDetectionResult(ScannedPage.defaultCorners(), isDetected = false)
        } catch (_: Exception) {
            return CornerDetectionResult(ScannedPage.defaultCorners(), isDetected = false)
        }

        val pixels = IntArray(gridW * gridH)
        scaled.getPixels(pixels, 0, gridW, 0, 0, gridW, gridH)
        if (scaled !== bitmap) {
            scaled.recycle()
        }

        val lum = IntArray(gridW * gridH)
        for (i in pixels.indices) {
            val color = pixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            lum[i] = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
        }

        return detectCornersFromLuminanceGrid(lum, gridW, gridH)
    }

    /**
     * Deteksi otomatis 4 titik sudut dokumen langsung dari file menggunakan subsampling kecil (240px RGB_565)
     * agar hanya memakai ~0.1 MB RAM dibandingkan dekode resolusi penuh (~17 MB).
     */
    fun detectDocumentCornersFromFile(filePath: String): CornerDetectionResult {
        val file = File(filePath)
        if (!file.exists()) {
            return CornerDetectionResult(ScannedPage.defaultCorners(), isDetected = false)
        }
        val bmp = decodeBitmapSafely(file.absolutePath, 240)
            ?: return CornerDetectionResult(ScannedPage.defaultCorners(), isDetected = false)
        return try {
            detectDocumentCornersResult(bmp)
        } finally {
            bmp.recycle()
        }
    }

    /**
     * Deteksi otomatis 4 titik sudut dokumen dari Bitmap gambar (On-Device).
     */
    fun detectDocumentCorners(bitmap: Bitmap): List<PointNorm> {
        return detectDocumentCornersResult(bitmap).corners
    }

    /**
     * Menghitung rasio aspek lembaran kertas di Editor agar selaras dengan orientasi dokumen (Potret / Lanskap)
     * dan tidak terpotong ke luar layar saat diputar 90°/270°.
     */
    fun computeEditorSheetAspectRatio(
        paperFormat: PaperFormat,
        bitmapWidth: Int,
        bitmapHeight: Int
    ): Float {
        if (bitmapWidth <= 0 || bitmapHeight <= 0) return 0.707f
        return when (paperFormat) {
            PaperFormat.A4 -> if (bitmapWidth > bitmapHeight) 1.414f else 0.707f
            PaperFormat.PHOTO -> (bitmapWidth.toFloat() / bitmapHeight.toFloat()).coerceIn(0.45f, 2.2f)
        }
    }

    /**
     * Menerapkan koreksi sudut 4-titik, rotasi 90 derajat, dan filter keterbacaan
     * pada berkas sumber lalu menyimpan hasilnya ke berkas pratinjau halaman.
     */
    fun renderProcessedPage(
        context: Context,
        pageId: String,
        sourcePath: String,
        corners: List<PointNorm>,
        rotationDegrees: Int,
        filterMode: FilterMode
    ): String {
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists()) return sourcePath

        val draftsDir = File(context.filesDir, "drafts").apply { mkdirs() }
        val normalizedRotTag = ((rotationDegrees % 360) + 360) % 360
        val outFile = File(draftsDir, "proc_${pageId}_${filterMode.name}_${normalizedRotTag}_${System.currentTimeMillis()}.jpg")

        val srcBitmap = decodeBitmapSafely(sourceFile.absolutePath, MAX_WORKING_DIMENSION)
            ?: return sourcePath

        // 1. Koreksi Sudut 4-Titik (Perspective Warp via Matrix.setPolyToPoly)
        val croppedBitmap = if (isValidConvexQuad(corners) && !isUncroppedCorners(corners)) {
            warpPerspectiveFourCorners(srcBitmap, corners)
        } else {
            srcBitmap
        }
        if (croppedBitmap !== srcBitmap) {
            srcBitmap.recycle()
        }

        // 2. Rotasi 90 Derajat Searah Jarum Jam
        val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
        val rotatedBitmap = if (normalizedRotation != 0) {
            val matrix = Matrix().apply { postRotate(normalizedRotation.toFloat()) }
            val rotated = Bitmap.createBitmap(
                croppedBitmap, 0, 0, croppedBitmap.width, croppedBitmap.height, matrix, true
            )
            if (rotated !== croppedBitmap) croppedBitmap.recycle()
            rotated
        } else {
            croppedBitmap
        }

        // 3. Penerapan Filter Keterbacaan (Asli, Warna Cerah, Abu-abu, Hitam & Putih)
        val filteredBitmap = applyFilterMode(rotatedBitmap, filterMode)
        if (filteredBitmap !== rotatedBitmap) {
            rotatedBitmap.recycle()
        }

        FileOutputStream(outFile).use { out ->
            filteredBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        filteredBitmap.recycle()

        return outFile.absolutePath
    }

    /**
     * Transformasi perspektif 4 titik sudut ke bidang persegi panjang tegak
     */
    private fun warpPerspectiveFourCorners(src: Bitmap, corners: List<PointNorm>): Bitmap {
        val w = src.width.toFloat()
        val h = src.height.toFloat()

        val tlX = corners[0].x * w
        val tlY = corners[0].y * h
        val trX = corners[1].x * w
        val trY = corners[1].y * h
        val brX = corners[2].x * w
        val brY = corners[2].y * h
        val blX = corners[3].x * w
        val blY = corners[3].y * h

        val topWidth = hypot(trX - tlX, trY - tlY)
        val bottomWidth = hypot(brX - blX, brY - blY)
        val leftHeight = hypot(blX - tlX, blY - tlY)
        val rightHeight = hypot(brX - trX, brY - trY)

        val targetW = max(topWidth, bottomWidth).roundToInt().coerceIn(200, MAX_WORKING_DIMENSION)
        val targetH = max(leftHeight, rightHeight).roundToInt().coerceIn(200, MAX_WORKING_DIMENSION)

        val srcPoints = floatArrayOf(tlX, tlY, trX, trY, brX, brY, blX, blY)
        val dstPoints = floatArrayOf(
            0f, 0f,
            targetW.toFloat(), 0f,
            targetW.toFloat(), targetH.toFloat(),
            0f, targetH.toFloat()
        )

        val warpMatrix = Matrix()
        val success = warpMatrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 4)
        if (!success) return src

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, warpMatrix, paint)
        return output
    }

    /**
     * Penerapan 4 filter warna sesuai SKPL-F-007
     */
    fun applyFilterMode(src: Bitmap, mode: FilterMode): Bitmap {
        if (mode == FilterMode.ORIGINAL) return src

        val output = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.RGB_565)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)

        val colorMatrix = when (mode) {
            FilterMode.ORIGINAL -> ColorMatrix()
            FilterMode.MAGIC_COLOR -> {
                // Mencerahkan latar kertas dan mempertajam saturasi warna
                val saturation = ColorMatrix().apply { setSaturation(1.25f) }
                val contrast = 1.22f
                val brightness = 14f
                val boost = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, brightness,
                        0f, contrast, 0f, 0f, brightness,
                        0f, 0f, contrast, 0f, brightness,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                saturation.postConcat(boost)
                saturation
            }
            FilterMode.GRAYSCALE -> {
                // Skala abu-abu bersih dengan sedikit penguatan kontras teks
                ColorMatrix().apply { setSaturation(0f) }
            }
            FilterMode.BLACK_WHITE -> {
                // Hitam & Putih kontras tinggi untuk ketajaman teks dokumen
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val highContrast = 3.2f
                val thresholdShift = -340f
                val bw = ColorMatrix(
                    floatArrayOf(
                        highContrast, 0f, 0f, 0f, thresholdShift,
                        0f, highContrast, 0f, 0f, thresholdShift,
                        0f, 0f, highContrast, 0f, thresholdShift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                gray.postConcat(bw)
                gray
            }
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return output
    }

    fun isFullCorners(corners: List<PointNorm>): Boolean {
        val full = ScannedPage.fullCorners()
        if (corners.size != 4) return false
        return corners.indices.all { i ->
            abs(corners[i].x - full[i].x) < 0.015f &&
                abs(corners[i].y - full[i].y) < 0.015f
        }
    }

    fun isUncroppedCorners(corners: List<PointNorm>): Boolean {
        return isDefaultCorners(corners) || isFullCorners(corners)
    }

    private fun isDefaultCorners(corners: List<PointNorm>): Boolean {
        val def = ScannedPageDefaultCorners
        if (corners.size != 4) return true
        return corners.indices.all { i ->
            abs(corners[i].x - def[i].x) < 0.015f &&
                abs(corners[i].y - def[i].y) < 0.015f
        }
    }

    private val ScannedPageDefaultCorners = listOf(
        PointNorm(0.05f, 0.05f),
        PointNorm(0.95f, 0.05f),
        PointNorm(0.95f, 0.95f),
        PointNorm(0.05f, 0.95f)
    )

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun decodeBitmapSafely(path: String, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, boundsOpts)
        var sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        repeat(3) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = BitmapFactory.decodeFile(path, opts)
                if (bmp != null) return bmp
            } catch (_: OutOfMemoryError) {
                sample *= 2
            }
        }
        return null
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        if (largest > maxDim) {
            val half = largest / 2
            while ((half / inSampleSize) >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
