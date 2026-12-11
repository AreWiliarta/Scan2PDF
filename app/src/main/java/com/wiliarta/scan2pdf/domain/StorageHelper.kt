package com.wiliarta.scan2pdf.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.wiliarta.scan2pdf.model.ExportResult
import com.wiliarta.scan2pdf.model.PdfExportConfig
import com.wiliarta.scan2pdf.model.ScannedPage
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExternalRenameResult(
    val success: Boolean,
    val updatedUriString: String? = null
)

/**
 * Modul Penyimpanan & Integrasi Sistem (StorageHelper)
 * Menangani sanitasi nama berkas, penomoran nama berkas kembar otomatis (SKPL-F-013),
 * ekspor ke folder pilihan SAF maupun folder publik Documents/Scan2PDF, serta Intent buka/bagikan PDF.
 */
object StorageHelper {

    /**
     * Menghasilkan nama berkas default berbasis tanggal hari ini
     */
    fun defaultDocumentName(): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return "Dokumen_$dateStr.pdf"
    }

    /**
     * Membersihkan karakter terlarang/kontrol pada nama file dan memastikan ekstensi .pdf
     */
    fun sanitizeFileName(rawName: String): String {
        val controlAndBidiRegex = Regex("[\\u0000-\\u001F\\u007F\\u202A-\\u202E\\u2066-\\u2069]")
        val cleaned = rawName
            .replace(controlAndBidiRegex, "")
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .trim { it == '.' || it.isWhitespace() }
            .replace(Regex("\\.{2,}"), "_")
            .trim { it == '.' || it.isWhitespace() }
            .take(100)
            .trimEnd('.', ' ')

        val base = cleaned.ifEmpty {
            val dateStr = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.getDefault()).format(Date())
            "Scan2PDF_$dateStr"
        }
        return "$base.pdf"
    }

    /**
     * Menambahkan nomor urut otomatis seperti "Dokumen (2).pdf" jika berkas sudah ada di folder lokal (SKPL-F-013)
     */
    fun resolveUniqueLocalFile(directory: File, desiredFileName: String): File {
        val sanitized = sanitizeFileName(desiredFileName)
        val baseName = sanitized.removeSuffix(".pdf")
        var candidate = File(directory, sanitized)
        var counter = 2
        while (candidate.exists()) {
            candidate = File(directory, "$baseName ($counter).pdf")
            counter++
        }
        return candidate
    }

    /**
     * Menambahkan nomor urut otomatis pada folder SAF jika nama sudah ada (SKPL-F-013)
     */
    private fun resolveUniqueSafFileName(treeDir: DocumentFile, desiredFileName: String): String {
        val sanitized = sanitizeFileName(desiredFileName)
        val baseName = sanitized.removeSuffix(".pdf")
        var candidateName = sanitized
        var counter = 2
        while (treeDir.findFile(candidateName) != null) {
            candidateName = "$baseName ($counter).pdf"
            counter++
        }
        return candidateName
    }

    /**
     * Mengubah nama berkas PDF lokal dengan tetap menjaga keunikan nama
     */
    fun renameLocalPdfFile(oldPath: String, desiredNewName: String): File? {
        val oldFile = File(oldPath)
        if (!oldFile.exists()) return null
        val parentDir = oldFile.parentFile ?: return null
        val sanitized = sanitizeFileName(desiredNewName)
        if (oldFile.name.equals(sanitized, ignoreCase = false)) return oldFile

        val targetFile = resolveUniqueLocalFile(parentDir, sanitized)
        return if (oldFile.renameTo(targetFile)) targetFile else null
    }

    /**
     * Membuat file sementara di cache terisolasi dan URI FileProvider untuk tangkapan kamera sistem
     */
    fun createTempCameraImageUri(context: Context): Pair<File, Uri> {
        val cameraDir = File(context.cacheDir, "camera_tmp").apply { mkdirs() }
        val photoFile = File(cameraDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        return photoFile to uri
    }

    /**
     * Mengubah nama salinan file PDF eksternal (SAF / MediaStore) secara terpisah dan aman
     */
    fun renameExternalPdf(
        context: Context,
        contentUriString: String?,
        newFileName: String
    ): ExternalRenameResult {
        if (contentUriString.isNullOrBlank()) return ExternalRenameResult(false, null)
        val uri = Uri.parse(contentUriString)

        if (DocumentsContract.isDocumentUri(context, uri)) {
            try {
                val renamedUri = DocumentsContract.renameDocument(
                    context.contentResolver,
                    uri,
                    newFileName
                )
                if (renamedUri != null) {
                    return ExternalRenameResult(true, renamedUri.toString())
                }
            } catch (_: Exception) {
            }

            try {
                val docFile = DocumentFile.fromSingleUri(context, uri)
                if (docFile != null && docFile.renameTo(newFileName)) {
                    return ExternalRenameResult(true, docFile.uri.toString())
                }
            } catch (_: Exception) {
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, newFileName)
                }
                val rows = context.contentResolver.update(uri, values, null, null)
                if (rows > 0) {
                    return ExternalRenameResult(true, uri.toString())
                }
            } catch (_: Exception) {
            }
        }

        return ExternalRenameResult(false, null)
    }

    /**
     * Menghapus salinan file PDF eksternal (SAF / MediaStore) secara best-effort
     */
    fun deleteExternalPdf(context: Context, contentUriString: String?) {
        if (contentUriString.isNullOrBlank()) return
        val uri = Uri.parse(contentUriString)

        if (DocumentsContract.isDocumentUri(context, uri)) {
            try {
                val docFile = DocumentFile.fromSingleUri(context, uri)
                if (docFile != null && docFile.delete()) {
                    return
                }
            } catch (_: Exception) {
            }
        }

        try {
            context.contentResolver.delete(uri, null, null)
        } catch (_: Exception) {
        }
    }

    /**
     * Mengekspor dokumen PDF ke direktori internal aplikasi, menyalin ke folder publik Documents/Scan2PDF,
     * dan (jika dipilih) ke folder SAF pengguna.
     */
    fun exportPdfDocument(
        context: Context,
        pages: List<ScannedPage>,
        config: PdfExportConfig
    ): ExportResult {
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val targetLocalFile = resolveUniqueLocalFile(exportsDir, config.fileName)

        // 1. Tulis biner PDF 1.4 secara streaming ke berkas lokal
        FileOutputStream(targetLocalFile).use { fileOut ->
            PdfStreamWriter.writePdfStream(pages, config, fileOut)
        }

        var finalFileName = targetLocalFile.name
        var safUriString: String? = null
        var displayFolder = config.customFolderDisplayPath
        var externalSaveFailed = false

        // 2. Jika pengguna telah memilih folder SAF melalui OpenDocumentTree, salin ke folder SAF tersebut
        if (!config.customFolderUri.isNullOrBlank()) {
            try {
                val treeUri = Uri.parse(config.customFolderUri)
                val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
                if (treeDoc != null && treeDoc.canWrite()) {
                    val uniqueSafName = resolveUniqueSafFileName(treeDoc, config.fileName)
                    val targetSafDoc = treeDoc.createFile("application/pdf", uniqueSafName)
                    if (targetSafDoc != null) {
                        val outStream = context.contentResolver.openOutputStream(targetSafDoc.uri)
                        if (outStream != null) {
                            outStream.use { safOut ->
                                FileInputStream(targetLocalFile).use { input ->
                                    input.copyTo(safOut)
                                }
                            }
                            finalFileName = targetSafDoc.name ?: uniqueSafName
                            safUriString = targetSafDoc.uri.toString()
                            displayFolder = treeDoc.name ?: config.customFolderDisplayPath
                        } else {
                            externalSaveFailed = true
                            displayFolder = "Penyimpanan internal"
                        }
                    } else {
                        externalSaveFailed = true
                        displayFolder = "Penyimpanan internal"
                    }
                } else {
                    externalSaveFailed = true
                    displayFolder = "Penyimpanan internal"
                }
            } catch (_: Exception) {
                externalSaveFailed = true
                displayFolder = "Penyimpanan internal"
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Salin otomatis ke folder publik Documents/Scan2PDF via MediaStore agar langsung muncul di File Manager HP
            try {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, finalFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOCUMENTS + "/Scan2PDF"
                    )
                }
                val publicUri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                if (publicUri != null) {
                    val outStream = resolver.openOutputStream(publicUri)
                    if (outStream != null) {
                        outStream.use { out ->
                            FileInputStream(targetLocalFile).use { input ->
                                input.copyTo(out)
                            }
                        }
                        safUriString = publicUri.toString()
                        displayFolder = "Documents / Scan2PDF"
                    } else {
                        externalSaveFailed = true
                        displayFolder = "Penyimpanan internal"
                    }
                } else {
                    externalSaveFailed = true
                    displayFolder = "Penyimpanan internal"
                }
            } catch (_: Exception) {
                externalSaveFailed = true
                displayFolder = "Penyimpanan internal"
            }
        }

        val paperStr = config.paperFormat.label
        val marginStr = config.marginMode.label

        return ExportResult(
            fileName = finalFileName,
            localFilePath = targetLocalFile.absolutePath,
            safUriString = safUriString,
            displayFolderPath = displayFolder,
            fileSizeBytes = targetLocalFile.length(),
            pageCount = pages.size,
            formatSummary = "$paperStr • $marginStr",
            externalSaveFailed = externalSaveFailed
        )
    }

    /**
     * Membuka file PDF menggunakan aplikasi pembaca PDF eksternal (Intent.ACTION_VIEW)
     */
    fun openPdfExternal(context: Context, localPath: String) {
        try {
            val file = File(localPath)
            if (!file.exists()) {
                Toast.makeText(context, "File PDF tidak ditemukan.", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Buka PDF dengan"))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Tidak ada aplikasi untuk membuka PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Membagikan file PDF ke aplikasi lain (WhatsApp, Email, Drive) via Intent.ACTION_SEND
     */
    fun sharePdfExternal(context: Context, localPath: String, title: String) {
        try {
            val file = File(localPath)
            if (!file.exists()) {
                Toast.makeText(context, "File PDF tidak ditemukan.", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(sendIntent, "Bagikan $title melalui").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membagikan PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Format ukuran byte menjadi teks KB / MB yang mudah dibaca
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.US, "%.0f KB", kb)
        } else {
            val mb = kb / 1024.0
            String.format(Locale.US, "%.1f MB", mb)
        }
    }
}
