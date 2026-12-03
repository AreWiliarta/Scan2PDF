package com.wiliarta.scan2pdf.domain

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.wiliarta.scan2pdf.model.MarginMode
import com.wiliarta.scan2pdf.model.PaperFormat
import com.wiliarta.scan2pdf.model.PdfExportConfig
import com.wiliarta.scan2pdf.model.ScannedPage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Modul Engine PDF Mandiri (PdfStreamWriter)
 * Membuat berkas biner PDF 1.4 standar (ISO 32000-1) secara streaming halaman demi halaman
 * menggunakan kompresi JPEG (/DCTDecode) sehingga hemat memori (RAM < 128 MB) hingga 80 halaman.
 */
object PdfStreamWriter {

    private const val A4_WIDTH_PT = 595f
    private const val A4_HEIGHT_PT = 842f

    /**
     * Menulis daftar halaman ke OutputStream dalam format biner PDF 1.4.
     */
    fun writePdfStream(
        pages: List<ScannedPage>,
        config: PdfExportConfig,
        outputStream: OutputStream
    ) {
        require(pages.isNotEmpty()) { "Dokumen tidak boleh kosong." }

        val countingOut = CountingOutputStream(outputStream)
        val offsets = mutableMapOf<Int, Long>()

        fun writeAscii(text: String) {
            countingOut.write(text.toByteArray(StandardCharsets.US_ASCII))
        }

        // Header PDF 1.4 + komentar biner
        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

        // Objek 1: Catalog
        // Objek 2: Pages Tree
        // Untuk setiap halaman i (0 .. n-1):
        //   pageObjId  = 3 + i * 3
        //   contentId  = 4 + i * 3
        //   imageObjId = 5 + i * 3
        val pageObjectIds = mutableListOf<Int>()
        val reusableJpegBuffer = ByteArrayOutputStream(256 * 1024)

        for ((index, page) in pages.withIndex()) {
            val pageObjId = 3 + index * 3
            val contentObjId = 4 + index * 3
            val imageObjId = 5 + index * 3
            pageObjectIds.add(pageObjId)

            val encodedDims = encodePageJpeg(
                page = page,
                maxDimPx = config.qualityTier.maxDimensionPx,
                jpegQuality = config.qualityTier.jpegQuality,
                outputBuffer = reusableJpegBuffer
            )

            // Hitung dimensi halaman PDF (poin) dan kotak gambar
            val (pageW, pageH) = when (config.paperFormat) {
                PaperFormat.A4 -> {
                    if (encodedDims.width > encodedDims.height) {
                        A4_HEIGHT_PT to A4_WIDTH_PT
                    } else {
                        A4_WIDTH_PT to A4_HEIGHT_PT
                    }
                }
                PaperFormat.PHOTO -> {
                    val scale = A4_WIDTH_PT / max(1, encodedDims.width).toFloat()
                    val w = A4_WIDTH_PT
                    val h = (encodedDims.height * scale).coerceIn(200f, 1400f)
                    w to h
                }
            }

            val marginFrac = config.marginMode.marginFraction
            val marginX = pageW * marginFrac
            val marginY = pageH * marginFrac
            val availW = pageW - 2f * marginX
            val availH = pageH - 2f * marginY

            val imgAspect = encodedDims.width.toFloat() / max(1, encodedDims.height).toFloat()
            val boxAspect = availW / max(1f, availH)

            val (drawW, drawH) = if (imgAspect > boxAspect) {
                availW to (availW / imgAspect)
            } else {
                (availH * imgAspect) to availH
            }

            val drawX = marginX + (availW - drawW) / 2f
            val drawY = marginY + (availH - drawH) / 2f

            // Tulis Objek Image XObject (/DCTDecode) langsung dari buffer terpakai ulang tanpa salinan array ganda
            offsets[imageObjId] = countingOut.bytesWritten
            writeAscii(
                "$imageObjId 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image " +
                    "/Width ${encodedDims.width} /Height ${encodedDims.height} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 " +
                    "/Filter /DCTDecode /Length ${reusableJpegBuffer.size()} >>\n" +
                    "stream\n"
            )
            reusableJpegBuffer.writeTo(countingOut)
            writeAscii("\nendstream\nendobj\n")

            // Tulis Objek Content Stream untuk merender gambar ke kanvas halaman
            val contentCommand = String.format(
                Locale.US,
                "q\n%.2f 0 0 %.2f %.2f %.2f cm\n/Im0 Do\nQ\n",
                drawW, drawH, drawX, drawY
            )
            val contentBytes = contentCommand.toByteArray(StandardCharsets.US_ASCII)

            offsets[contentObjId] = countingOut.bytesWritten
            writeAscii(
                "$contentObjId 0 obj\n" +
                    "<< /Length ${contentBytes.size} >>\n" +
                    "stream\n"
            )
            countingOut.write(contentBytes)
            writeAscii("endstream\nendobj\n")

            // Tulis Objek Page
            offsets[pageObjId] = countingOut.bytesWritten
            val mediaBox = String.format(Locale.US, "[0 0 %.2f %.2f]", pageW, pageH)
            writeAscii(
                "$pageObjId 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox $mediaBox " +
                    "/Resources << /XObject << /Im0 $imageObjId 0 R >> >> " +
                    "/Contents $contentObjId 0 R >>\n" +
                    "endobj\n"
            )
        }

        // Tulis Objek 1: Catalog
        offsets[1] = countingOut.bytesWritten
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Tulis Objek 2: Pages
        offsets[2] = countingOut.bytesWritten
        val kidsRefs = pageObjectIds.joinToString(" ") { "$it 0 R" }
        writeAscii(
            "2 0 obj\n" +
                "<< /Type /Pages /Kids [ $kidsRefs ] /Count ${pageObjectIds.size} >>\n" +
                "endobj\n"
        )

        // Tulis Tabel XRef
        val totalObjects = 2 + pages.size * 3 + 1
        val xrefOffset = countingOut.bytesWritten
        writeAscii("xref\n0 $totalObjects\n")
        writeAscii("0000000000 65535 f \n")
        for (objId in 1 until totalObjects) {
            val pos = offsets[objId] ?: 0L
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", pos))
        }

        // Tulis Trailer
        writeAscii(
            "trailer\n" +
                "<< /Size $totalObjects /Root 1 0 R >>\n" +
                "startxref\n" +
                "$xrefOffset\n" +
                "%%EOF\n"
        )
        countingOut.flush()
    }

    private data class EncodedPageDims(
        val width: Int,
        val height: Int
    )

    private fun encodePageJpeg(
        page: ScannedPage,
        maxDimPx: Int,
        jpegQuality: Int,
        outputBuffer: ByteArrayOutputStream
    ): EncodedPageDims {
        val file = File(page.processedPath).takeIf { it.exists() } ?: File(page.sourcePath)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)

        var sampleSize = 1
        val srcLargest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        if (srcLargest > maxDimPx) {
            val half = srcLargest / 2
            while ((half / sampleSize) >= maxDimPx) {
                sampleSize *= 2
            }
        }

        var decoded: Bitmap? = null
        for (attempt in 0..2) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
                if (decoded != null) break
            } catch (_: OutOfMemoryError) {
                sampleSize *= 2
            }
        }

        val raw = decoded ?: Bitmap.createBitmap(800, 1130, Bitmap.Config.RGB_565)

        val largest = max(raw.width, raw.height)
        val scaled = if (largest > maxDimPx) {
            val ratio = maxDimPx.toFloat() / largest.toFloat()
            val targetW = max(1, (raw.width * ratio).roundToInt())
            val targetH = max(1, (raw.height * ratio).roundToInt())
            val resized = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
            if (resized !== raw) raw.recycle()
            resized
        } else {
            raw
        }

        outputBuffer.reset()
        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(30, 98), outputBuffer)
        val width = scaled.width
        val height = scaled.height
        scaled.recycle() // Segera bebaskan memori bitmap halaman

        return EncodedPageDims(
            width = width,
            height = height
        )
    }

    private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var bytesWritten: Long = 0L
            private set

        override fun write(b: Int) {
            delegate.write(b)
            bytesWritten += 1
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            delegate.write(b, off, len)
            bytesWritten += len
        }

        override fun flush() {
            delegate.flush()
        }
    }
}
