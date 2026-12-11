package com.wiliarta.scan2pdf.data

import android.content.Context
import androidx.core.util.AtomicFile
import com.wiliarta.scan2pdf.domain.StorageHelper
import com.wiliarta.scan2pdf.model.AppPreferences
import com.wiliarta.scan2pdf.model.DraftSummary
import com.wiliarta.scan2pdf.model.FilterMode
import com.wiliarta.scan2pdf.model.MarginMode
import com.wiliarta.scan2pdf.model.PaperFormat
import com.wiliarta.scan2pdf.model.PointNorm
import com.wiliarta.scan2pdf.model.QualityTier
import com.wiliarta.scan2pdf.model.RecentDocument
import com.wiliarta.scan2pdf.model.ScannedPage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Repositori Persistensi Draf Atomik, Preferensi Pengguna, & Riwayat Dokumen (DraftRepository)
 * - Menyimpan draf aktif secara atomik (.tmp -> rename) agar aman dari kehilangan data (SKPL-F-009).
 * - Menyimpan maksimal 30 riwayat dokumen terakhir (SKPL-F-015).
 * - Bebas dari berkas dummy: instalasi baru dimulai bersih (0 berkas), dan sisa data dummy versi lama dibersihkan otomatis.
 */
class DraftRepository(private val context: Context) {

    private val stateDir = File(context.filesDir, "state").apply { mkdirs() }
    private val draftFile = File(stateDir, "active_draft.json")
    private val recentFile = File(stateDir, "recent_documents.json")
    private val prefsFile = File(stateDir, "user_preferences.json")
    private val legacyInitFlagFile = File(stateDir, ".initialized_v1")
    private val cleanPurgeFlagFile = File(stateDir, ".purged_dummy_v2")

    companion object {
        const val MAX_PAGES_LIMIT = 80
        const val MAX_RECENT_DOCS = 30
    }

    /**
     * Membersihkan sisa berkas dummy otomatis jika pengguna memperbarui aplikasi dari build sebelumnya,
     * serta memastikan instalasi baru dimulai dengan 0 berkas tanpa data dummy.
     */
    fun purgeLegacySeedDataIfPresent() {
        if (cleanPurgeFlagFile.exists()) return
        try {
            // Hapus draf dummy lama jika id halamannya "seed_1", "seed_2", atau "seed_3"
            val existingDraft = loadDraft()
            if (existingDraft != null && existingDraft.pages.any { it.id.startsWith("seed_") }) {
                clearDraft()
            }

            // Hapus berkas gambar draf dummy
            val draftsDir = File(context.filesDir, "drafts")
            if (draftsDir.exists()) {
                draftsDir.listFiles()?.forEach { f ->
                    if (f.name.contains("seed_")) {
                        f.delete()
                    }
                }
            }

            // Hapus entri riwayat dummy ("rec_1", "rec_2", "Invoice_PT_Maju.pdf", "KTP_Are_Wiliarta.pdf")
            val currentRecents = loadRecentDocuments()
            val cleanedRecents = currentRecents.filterNot { doc ->
                doc.id == "rec_1" ||
                    doc.id == "rec_2" ||
                    doc.fileName == "Invoice_PT_Maju.pdf" ||
                    doc.fileName == "KTP_Are_Wiliarta.pdf"
            }
            if (cleanedRecents.size != currentRecents.size) {
                saveRecentDocumentsAtomic(cleanedRecents)
            }

            // Hapus berkas PDF dummy dari folder exports
            val exportsDir = File(context.filesDir, "exports")
            File(exportsDir, "Invoice_PT_Maju.pdf").takeIf { it.exists() }?.delete()
            File(exportsDir, "KTP_Are_Wiliarta.pdf").takeIf { it.exists() }?.delete()

            if (legacyInitFlagFile.exists()) {
                legacyInitFlagFile.delete()
            }
            cleanPurgeFlagFile.writeText("clean")
        } catch (_: Exception) {
        }
    }

    /**
     * Menyimpan draf aktif menggunakan penulisan berkas atomik (.tmp lalu rename)
     */
    fun saveDraftAtomic(title: String, pages: List<ScannedPage>) {
        if (pages.isEmpty()) {
            if (draftFile.exists()) draftFile.delete()
            return
        }

        val root = JSONObject().apply {
            put("title", title)
            put("updatedAtMillis", System.currentTimeMillis())
            val arr = JSONArray()
            for (p in pages.take(MAX_PAGES_LIMIT)) {
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("sourcePath", p.sourcePath)
                    put("processedPath", p.processedPath)
                    put("rotationDegrees", p.rotationDegrees)
                    put("filterMode", p.filterMode.name)
                    put("paperBadge", p.paperBadge)
                    put("statusBadge", p.statusBadge)
                    val cornersArr = JSONArray()
                    for (c in p.corners) {
                        cornersArr.put(JSONObject().apply {
                            put("x", c.x.toDouble())
                            put("y", c.y.toDouble())
                        })
                    }
                    put("corners", cornersArr)
                    put("isPreCroppedByAi", p.isPreCroppedByAi)
                }
                arr.put(obj)
            }
            put("pages", arr)
        }

        writeTextAtomically(draftFile, root.toString())
    }

    /**
     * Memuat draf aktif yang tersimpan di penyimpanan internal
     */
    fun loadDraft(): DraftSummary? {
        if (!draftFile.exists()) return null
        return try {
            val root = JSONObject(draftFile.readText())
            val title = root.optString("title", "Dokumen_Scan.pdf")
            val updatedAt = root.optLong("updatedAtMillis", System.currentTimeMillis())
            val arr = root.optJSONArray("pages") ?: return null
            val pages = mutableListOf<ScannedPage>()

            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val cornersArr = obj.optJSONArray("corners")
                val corners = if (cornersArr != null && cornersArr.length() == 4) {
                    List(4) { idx ->
                        val c = cornersArr.getJSONObject(idx)
                        PointNorm(c.optDouble("x", 0.05).toFloat(), c.optDouble("y", 0.05).toFloat())
                    }
                } else {
                    ScannedPage.defaultCorners()
                }

                val filterName = obj.optString("filterMode", FilterMode.ORIGINAL.name)
                val filterMode = FilterMode.entries.find { it.name == filterName } ?: FilterMode.ORIGINAL
                val sourcePath = obj.getString("sourcePath")
                val processedPath = obj.optString("processedPath", sourcePath)

                if (File(sourcePath).exists() || File(processedPath).exists()) {
                    pages.add(
                        ScannedPage(
                            id = obj.getString("id"),
                            sourcePath = sourcePath,
                            processedPath = processedPath,
                            rotationDegrees = obj.optInt("rotationDegrees", 0),
                            filterMode = filterMode,
                            paperBadge = obj.optString("paperBadge", "A4"),
                            statusBadge = obj.optString("statusBadge", "Siap"),
                            corners = corners,
                            isPreCroppedByAi = obj.optBoolean("isPreCroppedByAi", false)
                        )
                    )
                }
            }
            if (pages.isEmpty()) null else DraftSummary(title, pages, updatedAt)
        } catch (_: Exception) {
            null
        }
    }

    fun clearDraft() {
        if (draftFile.exists()) {
            draftFile.delete()
        }
        val draftsDir = File(context.filesDir, "drafts")
        if (draftsDir.exists()) {
            draftsDir.listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * Membaca seluruh daftar dokumen terbaru dari JSON tanpa memfilter keberadaan berkas
     */
    private fun loadRecentDocumentsRaw(): List<RecentDocument> {
        if (!recentFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(recentFile.readText())
            val list = mutableListOf<RecentDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val filePath = obj.getString("filePath")
                val file = File(filePath)
                list.add(
                    RecentDocument(
                        id = obj.getString("id"),
                        fileName = obj.getString("fileName"),
                        filePath = filePath,
                        contentUriString = obj.optString("contentUriString", "").takeIf { it.isNotEmpty() },
                        fileSizeBytes = file.takeIf { it.exists() }?.length()?.takeIf { it > 0L }
                            ?: obj.optLong("fileSizeBytes", 0L),
                        pageCount = obj.optInt("pageCount", 1),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        isImportant = obj.optBoolean("isImportant", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Memuat daftar maksimal 30 dokumen terbaru (hanya dokumen yang berkasnya masih ada)
     */
    fun loadRecentDocuments(): List<RecentDocument> {
        return loadRecentDocumentsRaw()
            .filter { File(it.filePath).exists() }
            .take(MAX_RECENT_DOCS)
    }

    /**
     * Menambahkan dokumen yang baru diekspor ke daftar 30 riwayat terakhir
     */
    fun addRecentDocument(doc: RecentDocument): List<RecentDocument> {
        val updated = (listOf(doc) + loadRecentDocuments().filterNot { it.filePath == doc.filePath })
            .take(MAX_RECENT_DOCS)
        saveRecentDocumentsAtomic(updated)
        return updated
    }

    fun deleteRecentDocument(docId: String): List<RecentDocument> {
        val current = loadRecentDocuments()
        val target = current.find { it.id == docId }
        if (target != null) {
            try {
                File(target.filePath).takeIf { it.exists() }?.delete()
            } catch (_: Exception) {
            }
            StorageHelper.deleteExternalPdf(context, target.contentUriString)
        }
        val updated = current.filterNot { it.id == docId }
        saveRecentDocumentsAtomic(updated)
        return updated
    }

    fun renameRecentDocument(
        docId: String,
        newFileName: String,
        newFilePath: String,
        newContentUriString: String? = null
    ): List<RecentDocument> {
        val updated = loadRecentDocumentsRaw()
            .map { doc ->
                if (doc.id == docId) {
                    doc.copy(
                        fileName = newFileName,
                        filePath = newFilePath,
                        contentUriString = newContentUriString ?: doc.contentUriString
                    )
                } else {
                    doc
                }
            }
            .filter { File(it.filePath).exists() }
            .take(MAX_RECENT_DOCS)
        saveRecentDocumentsAtomic(updated)
        return updated
    }

    fun toggleImportant(docId: String): List<RecentDocument> {
        val updated = loadRecentDocuments().map { doc ->
            if (doc.id == docId) doc.copy(isImportant = !doc.isImportant) else doc
        }
        saveRecentDocumentsAtomic(updated)
        return updated
    }

    fun clearAllRecentDocuments(): List<RecentDocument> {
        val current = loadRecentDocuments()
        current.forEach { doc ->
            try {
                File(doc.filePath).takeIf { it.exists() }?.delete()
            } catch (_: Exception) {
            }
            StorageHelper.deleteExternalPdf(context, doc.contentUriString)
        }
        if (recentFile.exists()) recentFile.delete()
        return emptyList()
    }

    /**
     * Memuat preferensi pengaturan default pengguna
     */
    fun loadPreferences(): AppPreferences {
        if (!prefsFile.exists()) return AppPreferences()
        return try {
            val root = JSONObject(prefsFile.readText())
            val filter = FilterMode.entries.find { it.name == root.optString("defaultFilterMode") }
                ?: FilterMode.ORIGINAL
            val quality = QualityTier.entries.find { it.name == root.optString("defaultQualityTier") }
                ?: QualityTier.BALANCED
            val paper = PaperFormat.entries.find { it.name == root.optString("defaultPaperFormat") }
                ?: PaperFormat.A4
            val margin = MarginMode.entries.find { it.name == root.optString("defaultMarginMode") }
                ?: MarginMode.WITH_MARGIN
            val autoClear = root.optBoolean("autoClearDraftAfterExport", true)
            val customFolderUri = root.optString("customFolderUri", "").takeIf { it.isNotBlank() }
            val customFolderDisplayPath = root.optString("customFolderDisplayPath", "")
                .takeIf { it.isNotBlank() }
                ?.removePrefix("SAF Folder / ")
                ?: "Documents / Scan2PDF"
            val protectPreview = root.optBoolean("protectRecentAppsPreview", false)
            AppPreferences(
                defaultFilterMode = filter,
                defaultQualityTier = quality,
                defaultPaperFormat = paper,
                defaultMarginMode = margin,
                autoClearDraftAfterExport = autoClear,
                customFolderUri = customFolderUri,
                customFolderDisplayPath = customFolderDisplayPath,
                protectRecentAppsPreview = protectPreview
            )
        } catch (_: Exception) {
            AppPreferences()
        }
    }

    /**
     * Menyimpan preferensi pengaturan default pengguna
     */
    fun savePreferences(prefs: AppPreferences) {
        val root = JSONObject().apply {
            put("defaultFilterMode", prefs.defaultFilterMode.name)
            put("defaultQualityTier", prefs.defaultQualityTier.name)
            put("defaultPaperFormat", prefs.defaultPaperFormat.name)
            put("defaultMarginMode", prefs.defaultMarginMode.name)
            put("autoClearDraftAfterExport", prefs.autoClearDraftAfterExport)
            put("customFolderUri", prefs.customFolderUri ?: "")
            put("customFolderDisplayPath", prefs.customFolderDisplayPath)
            put("protectRecentAppsPreview", prefs.protectRecentAppsPreview)
        }
        writeTextAtomically(prefsFile, root.toString())
    }

    /**
     * Menghitung total ukuran cache pratinjau dan berkas draf sementara
     */
    fun calculateCacheAndDraftSizeBytes(): Long {
        var total = 0L
        val draftsDir = File(context.filesDir, "drafts")
        if (draftsDir.exists()) {
            draftsDir.walkTopDown().filter { it.isFile }.forEach { total += it.length() }
        }
        context.cacheDir?.walkTopDown()?.filter { it.isFile }?.forEach { total += it.length() }
        return total
    }

    /**
     * Membersihkan seluruh berkas cache pratinjau dan draf aktif
     */
    fun clearAllCacheAndDrafts() {
        clearDraft()
        context.cacheDir?.listFiles()?.forEach { file ->
            try {
                file.deleteRecursively()
            } catch (_: Exception) {
            }
        }
    }

    private fun saveRecentDocumentsAtomic(docs: List<RecentDocument>) {
        val arr = JSONArray()
        for (doc in docs.take(MAX_RECENT_DOCS)) {
            val obj = JSONObject().apply {
                put("id", doc.id)
                put("fileName", doc.fileName)
                put("filePath", doc.filePath)
                put("contentUriString", doc.contentUriString ?: "")
                put("fileSizeBytes", doc.fileSizeBytes)
                put("pageCount", doc.pageCount)
                put("createdAtMillis", doc.createdAtMillis)
                put("isImportant", doc.isImportant)
            }
            arr.put(obj)
        }
        writeTextAtomically(recentFile, arr.toString())
    }

    private fun writeTextAtomically(target: File, content: String) {
        target.parentFile?.mkdirs()
        val atomicFile = AtomicFile(target)
        val stream = atomicFile.startWrite()
        try {
            stream.write(content.toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(stream)
        } catch (e: Exception) {
            atomicFile.failWrite(stream)
            throw e
        }
    }
}
