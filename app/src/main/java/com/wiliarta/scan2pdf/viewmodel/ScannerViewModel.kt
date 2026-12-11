package com.wiliarta.scan2pdf.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wiliarta.scan2pdf.data.DraftRepository
import com.wiliarta.scan2pdf.domain.ImageOps
import com.wiliarta.scan2pdf.domain.PdfStreamWriter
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
import com.wiliarta.scan2pdf.model.RecentDocument
import com.wiliarta.scan2pdf.model.ScannedPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ScannerUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val draftTitle: String = StorageHelper.defaultDocumentName(),
    val pages: List<ScannedPage> = emptyList(),
    val selectedPageId: String? = null,
    val canUndo: Boolean = false,
    val recentDocuments: List<RecentDocument> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: DocCategory = DocCategory.ALL,
    val selectedTimeFilter: DocTimeFilter = DocTimeFilter.ALL_TIME,
    val exportConfig: PdfExportConfig = PdfExportConfig(fileName = StorageHelper.defaultDocumentName()),
    val preferences: AppPreferences = AppPreferences(),
    val cacheSizeBytes: Long = 0L,
    val lastExportResult: ExportResult? = null,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
    val isStatusUndoable: Boolean = false,
    val statusEventId: Long = 0L,
    val cropDialogPage: ScannedPage? = null,
    val previewPdfPath: String? = null,
    val previewDraftPageIndex: Int? = null
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val MAX_PAGES_MESSAGE = "Maksimal 80 halaman per PDF."
    }

    private val repository = DraftRepository(application.applicationContext)
    private val undoStack = ArrayDeque<List<ScannedPage>>()
    private var pageEditJob: Job? = null

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // Pastikan tidak ada data dummy dan bersihkan sisa file dummy dari versi sebelumnya
            repository.purgeLegacySeedDataIfPresent()
            val prefs = repository.loadPreferences()
            val savedDraft = repository.loadDraft()
            val recents = repository.loadRecentDocuments()
            val cacheBytes = repository.calculateCacheAndDraftSizeBytes()

            _uiState.update { state ->
                val loadedPages = savedDraft?.pages ?: emptyList()
                val loadedTitle = savedDraft?.title ?: StorageHelper.defaultDocumentName()
                state.copy(
                    draftTitle = loadedTitle,
                    pages = loadedPages,
                    selectedPageId = loadedPages.firstOrNull()?.id,
                    recentDocuments = recents,
                    preferences = prefs,
                    cacheSizeBytes = cacheBytes,
                    exportConfig = state.exportConfig.copy(
                        fileName = loadedTitle,
                        qualityTier = prefs.defaultQualityTier,
                        paperFormat = prefs.defaultPaperFormat,
                        marginMode = prefs.defaultMarginMode,
                        customFolderUri = prefs.customFolderUri,
                        customFolderDisplayPath = prefs.customFolderDisplayPath
                    )
                )
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { state ->
            val syncedExportConfig = if (screen == AppScreen.EXPORT) {
                state.exportConfig.copy(fileName = state.draftTitle)
            } else {
                state.exportConfig
            }
            state.copy(
                currentScreen = screen,
                exportConfig = syncedExportConfig,
                statusMessage = null
            )
        }
        refreshCacheSizeInBackground()
    }

    fun updateDraftTitle(newTitle: String) {
        val sanitized = StorageHelper.sanitizeFileName(newTitle)
        _uiState.update { state ->
            state.copy(
                draftTitle = sanitized,
                exportConfig = state.exportConfig.copy(fileName = sanitized)
            )
        }
        persistDraftInBackground()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectDocCategory(category: DocCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectDocTimeFilter(timeFilter: DocTimeFilter) {
        _uiState.update { it.copy(selectedTimeFilter = timeFilter) }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null, isStatusUndoable = false) }
    }

    fun selectPage(pageId: String) {
        _uiState.update { state ->
            val updatedPages = state.pages.map { page ->
                if (page.id == pageId) {
                    page.copy(statusBadge = "Dipilih")
                } else if (page.statusBadge == "Dipilih") {
                    page.copy(statusBadge = page.filterMode.badgeCode)
                } else {
                    page
                }
            }
            state.copy(selectedPageId = pageId, pages = updatedPages)
        }
    }

    /**
     * Memproses citra hasil pemindaian kamera ML Kit, kamera sistem, atau pilihan dari galeri (SKPL-F-001, SKPL-F-002, SKPL-F-003)
     */
    fun onImagesAcquired(uris: List<Uri>, replaceExistingDraft: Boolean = false) {
        if (uris.isEmpty()) return
        val context = getApplication<Application>().applicationContext

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    statusMessage = "Memproses halaman...",
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }

            val currentPages = _uiState.value.pages
            val defaultFilter = _uiState.value.preferences.defaultFilterMode
            val defaultPaperBadge = if (_uiState.value.preferences.defaultPaperFormat == PaperFormat.A4) "A4" else "Foto"
            val remainingQuota = if (replaceExistingDraft) {
                DraftRepository.MAX_PAGES_LIMIT
            } else {
                (DraftRepository.MAX_PAGES_LIMIT - currentPages.size).coerceAtLeast(0)
            }

            if (remainingQuota == 0) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = MAX_PAGES_MESSAGE,
                        isStatusUndoable = false,
                        statusEventId = System.currentTimeMillis()
                    )
                }
                return@launch
            }

            if (!replaceExistingDraft && currentPages.isNotEmpty()) {
                pushUndoSnapshot(currentPages)
            }

            val newPages = withContext(Dispatchers.IO) {
                val added = mutableListOf<ScannedPage>()
                for (uri in uris.take(remainingQuota)) {
                    val pageId = UUID.randomUUID().toString().take(8)
                    val importedFile = ImageOps.importUriToDraftFile(context, uri, pageId)
                    if (importedFile != null) {
                        val detResult = ImageOps.detectDocumentCornersFromFile(importedFile.absolutePath)
                        val initialCorners = if (
                            detResult.isDetected &&
                            ImageOps.isValidConvexQuad(detResult.corners)
                        ) {
                            detResult.corners
                        } else {
                            ScannedPage.fullCorners()
                        }

                        val needsRender = !ImageOps.isUncroppedCorners(initialCorners) ||
                            defaultFilter != FilterMode.ORIGINAL
                        val processedPath = if (needsRender) {
                            ImageOps.renderProcessedPage(
                                context = context,
                                pageId = pageId,
                                sourcePath = importedFile.absolutePath,
                                corners = initialCorners,
                                rotationDegrees = 0,
                                filterMode = defaultFilter
                            )
                        } else {
                            importedFile.absolutePath
                        }
                        added.add(
                            ScannedPage(
                                id = pageId,
                                sourcePath = importedFile.absolutePath,
                                processedPath = processedPath,
                                filterMode = defaultFilter,
                                paperBadge = defaultPaperBadge,
                                statusBadge = defaultFilter.badgeCode,
                                corners = initialCorners,
                                isPreCroppedByAi = false
                            )
                        )
                    }
                }
                added
            }

            if (newPages.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = "Gagal memuat gambar. Pastikan file gambar valid.",
                        isStatusUndoable = false,
                        statusEventId = System.currentTimeMillis()
                    )
                }
                return@launch
            }

            if (replaceExistingDraft) {
                clearUndoStack()
                deletePageFilesInBackground(currentPages)
            }

            val quotaWarning = if (uris.size > remainingQuota) MAX_PAGES_MESSAGE else null

            _uiState.update { state ->
                val basePages = if (replaceExistingDraft) emptyList() else state.pages
                val freshTitle = if (replaceExistingDraft || state.pages.isEmpty()) {
                    StorageHelper.defaultDocumentName()
                } else {
                    state.draftTitle
                }
                val combined = basePages + newPages
                state.copy(
                    draftTitle = freshTitle,
                    pages = combined,
                    selectedPageId = newPages.firstOrNull()?.id ?: state.selectedPageId,
                    canUndo = hasUndo(),
                    currentScreen = AppScreen.EDITOR,
                    exportConfig = state.exportConfig.copy(fileName = freshTitle),
                    isProcessing = false,
                    statusMessage = quotaWarning,
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }
            persistDraftInBackground()
        }
    }

    /**
     * Memproses citra hasil pemindaian AI Google ML Kit (SCANNER_MODE_BASE + RESULT_FORMAT_JPEG).
     * Karena sudut sudah dipotong oleh ML Kit di atas foto RAW bawaannya, isPreCroppedByAi diset true
     * agar tidak dipotong ulang di Editor, namun Filter Warna tetap diterapkan secara konsisten.
     */
    fun onMlKitPagesScanned(uris: List<Uri>, replaceExistingDraft: Boolean = false) {
        if (uris.isEmpty()) return
        val context = getApplication<Application>().applicationContext

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    statusMessage = "Memproses halaman...",
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }

            val currentPages = _uiState.value.pages
            val defaultFilter = _uiState.value.preferences.defaultFilterMode
            val defaultPaperBadge = if (_uiState.value.preferences.defaultPaperFormat == PaperFormat.A4) "A4" else "Foto"
            val remainingQuota = if (replaceExistingDraft) {
                DraftRepository.MAX_PAGES_LIMIT
            } else {
                (DraftRepository.MAX_PAGES_LIMIT - currentPages.size).coerceAtLeast(0)
            }

            if (remainingQuota == 0) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = MAX_PAGES_MESSAGE,
                        isStatusUndoable = false,
                        statusEventId = System.currentTimeMillis()
                    )
                }
                return@launch
            }

            if (!replaceExistingDraft && currentPages.isNotEmpty()) {
                pushUndoSnapshot(currentPages)
            }

            val newPages = withContext(Dispatchers.IO) {
                val added = mutableListOf<ScannedPage>()
                for (uri in uris.take(remainingQuota)) {
                    val pageId = UUID.randomUUID().toString().take(8)
                    val importedFile = ImageOps.importUriToDraftFile(context, uri, pageId)
                    if (importedFile != null) {
                        val processedPath = if (defaultFilter != FilterMode.ORIGINAL) {
                            ImageOps.renderProcessedPage(
                                context = context,
                                pageId = pageId,
                                sourcePath = importedFile.absolutePath,
                                corners = ScannedPage.fullCorners(),
                                rotationDegrees = 0,
                                filterMode = defaultFilter
                            )
                        } else {
                            importedFile.absolutePath
                        }
                        added.add(
                            ScannedPage(
                                id = pageId,
                                sourcePath = importedFile.absolutePath,
                                processedPath = processedPath,
                                filterMode = defaultFilter,
                                paperBadge = defaultPaperBadge,
                                statusBadge = defaultFilter.badgeCode,
                                corners = ScannedPage.fullCorners(),
                                isPreCroppedByAi = true
                            )
                        )
                    }
                }
                added
            }

            if (newPages.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = "Gagal memuat halaman.",
                        isStatusUndoable = false,
                        statusEventId = System.currentTimeMillis()
                    )
                }
                return@launch
            }

            if (replaceExistingDraft) {
                clearUndoStack()
                deletePageFilesInBackground(currentPages)
            }

            val message = if (uris.size > remainingQuota) MAX_PAGES_MESSAGE else null

            _uiState.update { state ->
                val basePages = if (replaceExistingDraft) emptyList() else state.pages
                val freshTitle = if (replaceExistingDraft || state.pages.isEmpty()) {
                    StorageHelper.defaultDocumentName()
                } else {
                    state.draftTitle
                }
                val combined = basePages + newPages
                state.copy(
                    draftTitle = freshTitle,
                    pages = combined,
                    selectedPageId = newPages.firstOrNull()?.id ?: state.selectedPageId,
                    canUndo = hasUndo(),
                    currentScreen = AppScreen.EDITOR,
                    exportConfig = state.exportConfig.copy(fileName = freshTitle),
                    isProcessing = false,
                    statusMessage = message,
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }
            persistDraftInBackground()
        }
    }

    /**
     * Memproses berkas foto hasil tangkapan kamera sistem standar (fallback perangkat tanpa Google Play Services)
     */
    fun onCameraFileCaptured(photoFile: File, replaceExistingDraft: Boolean = false) {
        if (!photoFile.exists() || photoFile.length() == 0L) return
        val currentPages = _uiState.value.pages
        val remainingQuota = if (replaceExistingDraft) {
            DraftRepository.MAX_PAGES_LIMIT
        } else {
            DraftRepository.MAX_PAGES_LIMIT - currentPages.size
        }
        if (remainingQuota <= 0) {
            _uiState.update {
                it.copy(
                    statusMessage = MAX_PAGES_MESSAGE,
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }
            return
        }

        viewModelScope.launch {
            if (!replaceExistingDraft && currentPages.isNotEmpty()) {
                pushUndoSnapshot(currentPages)
            }
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    statusMessage = "Memproses halaman...",
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }
            val context = getApplication<Application>().applicationContext
            val defaultFilter = _uiState.value.preferences.defaultFilterMode
            val defaultPaperBadge = if (_uiState.value.preferences.defaultPaperFormat == PaperFormat.A4) "A4" else "Foto"

            val newPage = withContext(Dispatchers.IO) {
                val pageId = UUID.randomUUID().toString().take(8)
                val photoUri = Uri.fromFile(photoFile)
                val importedFile = ImageOps.importUriToDraftFile(context, photoUri, pageId)
                if (importedFile != null) {
                    val detResult = ImageOps.detectDocumentCornersFromFile(importedFile.absolutePath)
                    val finalCorners = if (
                        detResult.isDetected &&
                        ImageOps.isValidConvexQuad(detResult.corners)
                    ) {
                        detResult.corners
                    } else {
                        ScannedPage.fullCorners()
                    }

                    val needsRender = !ImageOps.isUncroppedCorners(finalCorners) ||
                        defaultFilter != FilterMode.ORIGINAL
                    val processedPath = if (needsRender) {
                        ImageOps.renderProcessedPage(
                            context = context,
                            pageId = pageId,
                            sourcePath = importedFile.absolutePath,
                            corners = finalCorners,
                            rotationDegrees = 0,
                            filterMode = defaultFilter
                        )
                    } else {
                        importedFile.absolutePath
                    }

                    ScannedPage(
                        id = pageId,
                        sourcePath = importedFile.absolutePath,
                        processedPath = processedPath,
                        corners = finalCorners,
                        filterMode = defaultFilter,
                        paperBadge = defaultPaperBadge,
                        statusBadge = if (defaultFilter == FilterMode.ORIGINAL) "Siap" else defaultFilter.badgeCode,
                        isPreCroppedByAi = false
                    )
                } else null
            }

            try {
                photoFile.delete()
            } catch (_: Exception) {}

            if (newPage == null) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = "Gagal memproses foto kamera.",
                        isStatusUndoable = false,
                        statusEventId = System.currentTimeMillis()
                    )
                }
                return@launch
            }

            if (replaceExistingDraft) {
                clearUndoStack()
                deletePageFilesInBackground(currentPages)
            }

            _uiState.update { state ->
                val basePages = if (replaceExistingDraft) emptyList() else state.pages
                val freshTitle = if (replaceExistingDraft || state.pages.isEmpty()) {
                    StorageHelper.defaultDocumentName()
                } else {
                    state.draftTitle
                }
                val combined = basePages + newPage
                state.copy(
                    draftTitle = freshTitle,
                    pages = combined,
                    selectedPageId = newPage.id,
                    canUndo = hasUndo(),
                    currentScreen = AppScreen.EDITOR,
                    exportConfig = state.exportConfig.copy(fileName = freshTitle),
                    isProcessing = false,
                    statusMessage = null,
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }
            persistDraftInBackground()
        }
    }

    private fun deletePageFilesInBackground(pages: List<ScannedPage>) {
        if (pages.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            for (page in pages) {
                try { File(page.sourcePath).takeIf { it.exists() }?.delete() } catch (_: Exception) {}
                try { File(page.processedPath).takeIf { it.exists() }?.delete() } catch (_: Exception) {}
            }
        }
    }

    /**
     * Mengubah urutan posisi halaman pada kisi editor (SKPL-F-004)
     */
    fun movePage(fromIndex: Int, toIndex: Int) {
        val current = _uiState.value.pages
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return

        pushUndoSnapshot(current)
        val mutable = current.toMutableList()
        val movedItem = mutable.removeAt(fromIndex)
        mutable.add(toIndex, movedItem)

        _uiState.update {
            it.copy(
                pages = mutable,
                canUndo = hasUndo(),
                statusMessage = null,
                isStatusUndoable = false
            )
        }
        persistDraftInBackground()
    }

    /**
     * Menghapus satu lembar halaman dari kisi editor
     */
    fun deletePage(pageId: String) {
        val current = _uiState.value.pages
        val deletedIndex = current.indexOfFirst { it.id == pageId }
        if (deletedIndex < 0) return

        val pageNum = deletedIndex + 1
        val updated = current.filterNot { it.id == pageId }
        if (updated.isEmpty()) {
            clearUndoStack()
            deletePageFilesInBackground(current)
            _uiState.update { state ->
                state.copy(
                    pages = emptyList(),
                    selectedPageId = null,
                    canUndo = false,
                    currentScreen = AppScreen.HOME,
                    statusMessage = "Draf dikosongkan",
                    isStatusUndoable = false,
                    statusEventId = System.currentTimeMillis()
                )
            }
        } else {
            pushUndoSnapshot(current)
            _uiState.update { state ->
                val nextSelected = if (state.selectedPageId == pageId) {
                    updated.getOrNull(deletedIndex.coerceAtMost(updated.lastIndex))?.id
                } else {
                    state.selectedPageId
                }
                state.copy(
                    pages = updated,
                    selectedPageId = nextSelected,
                    canUndo = hasUndo(),
                    statusMessage = "Halaman $pageNum dihapus",
                    isStatusUndoable = true,
                    statusEventId = System.currentTimeMillis()
                )
            }
        }
        persistDraftInBackground()
    }

    /**
     * Memutar halaman terpilih sebesar 90° searah jarum jam (SKPL-F-006)
     */
    fun rotateSelectedPage90() {
        val target = getSelectedOrFirstPage() ?: return
        val context = getApplication<Application>().applicationContext

        pageEditJob?.cancel()
        pageEditJob = viewModelScope.launch {
            pushUndoSnapshot(_uiState.value.pages)
            _uiState.update { it.copy(isProcessing = true) }

            val newRot = (target.rotationDegrees + 90) % 360
            val newProcessedPath = withContext(Dispatchers.IO) {
                ImageOps.renderProcessedPage(
                    context = context,
                    pageId = target.id,
                    sourcePath = target.sourcePath,
                    corners = target.corners,
                    rotationDegrees = newRot,
                    filterMode = target.filterMode
                )
            }

            _uiState.update { state ->
                val updated = state.pages.map { p ->
                    if (p.id == target.id) {
                        p.copy(
                            rotationDegrees = newRot,
                            processedPath = newProcessedPath,
                            statusBadge = "${newRot}°"
                        )
                    } else p
                }
                state.copy(
                    pages = updated,
                    canUndo = hasUndo(),
                    isProcessing = false,
                    statusMessage = null
                )
            }
            persistDraftInBackground()
        }
    }

    /**
     * Menerapkan salah satu dari 4 filter keterbacaan pada halaman terpilih (SKPL-F-007)
     */
    fun applyFilterToSelectedPage(filterMode: FilterMode) {
        val target = getSelectedOrFirstPage() ?: return
        val oldPages = _uiState.value.pages
        val context = getApplication<Application>().applicationContext

        // Respons instan (0ms) di layar dengan memperbarui filterMode di memori terlebih dahulu
        _uiState.update { state ->
            val immediate = state.pages.map { p ->
                if (p.id == target.id) p.copy(filterMode = filterMode, statusBadge = filterMode.badgeCode) else p
            }
            state.copy(pages = immediate, isProcessing = true)
        }

        pageEditJob?.cancel()
        pageEditJob = viewModelScope.launch {
            pushUndoSnapshot(oldPages)

            val newProcessedPath = withContext(Dispatchers.IO) {
                ImageOps.renderProcessedPage(
                    context = context,
                    pageId = target.id,
                    sourcePath = target.sourcePath,
                    corners = target.corners,
                    rotationDegrees = target.rotationDegrees,
                    filterMode = filterMode
                )
            }

            _uiState.update { state ->
                val updated = state.pages.map { p ->
                    if (p.id == target.id) {
                        p.copy(
                            filterMode = filterMode,
                            processedPath = newProcessedPath,
                            statusBadge = filterMode.badgeCode
                        )
                    } else p
                }
                state.copy(
                    pages = updated,
                    canUndo = hasUndo(),
                    isProcessing = false,
                    statusMessage = "Filter ${filterMode.label} diterapkan"
                )
            }
            persistDraftInBackground()
        }
    }

    /**
     * Menerapkan filter keterbacaan aktif ke seluruh halaman dalam draf sekaligus
     */
    fun applyFilterToAllPages(filterMode: FilterMode) {
        val currentPages = _uiState.value.pages
        if (currentPages.isEmpty()) return
        val context = getApplication<Application>().applicationContext

        // Respons instan (0ms) ke semua halaman di memori
        _uiState.update { state ->
            val immediate = state.pages.map { p ->
                p.copy(filterMode = filterMode, statusBadge = filterMode.badgeCode)
            }
            state.copy(pages = immediate, isProcessing = true, statusMessage = "Menerapkan filter ke semua halaman...")
        }

        pageEditJob?.cancel()
        pageEditJob = viewModelScope.launch {
            pushUndoSnapshot(currentPages)

            val updatedPages = withContext(Dispatchers.IO) {
                currentPages.map { page ->
                    val newPath = ImageOps.renderProcessedPage(
                        context = context,
                        pageId = page.id,
                        sourcePath = page.sourcePath,
                        corners = page.corners,
                        rotationDegrees = page.rotationDegrees,
                        filterMode = filterMode
                    )
                    page.copy(
                        filterMode = filterMode,
                        processedPath = newPath,
                        statusBadge = filterMode.badgeCode
                    )
                }
            }

            _uiState.update { state ->
                state.copy(
                    pages = updatedPages,
                    canUndo = hasUndo(),
                    isProcessing = false,
                    statusMessage = "Filter ${filterMode.label} diterapkan ke ${updatedPages.size} halaman"
                )
            }
            persistDraftInBackground()
        }
    }

    /**
     * Membuka dialog pemotongan 4 titik sudut untuk halaman foto RAW terpilih (SKPL-F-005).
     * Halaman yang sudah dipotong oleh pemindai bawaan tidak di-crop ulang untuk mencegah double-crop.
     */
    fun openCropDialogForSelected() {
        val target = getSelectedOrFirstPage() ?: return
        if (target.isPreCroppedByAi) {
            _uiState.update { it.copy(statusMessage = "Sudut halaman sudah dirapikan otomatis.") }
            return
        }
        _uiState.update { it.copy(cropDialogPage = target) }
    }

    fun dismissCropDialog() {
        _uiState.update { it.copy(cropDialogPage = null) }
    }

    /**
     * Menyimpan hasil koreksi perspektif 4 titik sudut pada foto RAW asli (SKPL-F-005)
     */
    fun applyFourCornerCrop(pageId: String, newCorners: List<PointNorm>) {
        if (!ImageOps.isValidConvexQuad(newCorners)) {
            _uiState.update {
                it.copy(statusMessage = "Titik sudut tidak valid (garis tidak boleh menyilang).")
            }
            return
        }

        val target = _uiState.value.pages.find { it.id == pageId } ?: return
        if (target.isPreCroppedByAi) return
        val context = getApplication<Application>().applicationContext

        pageEditJob?.cancel()
        pageEditJob = viewModelScope.launch {
            pushUndoSnapshot(_uiState.value.pages)
            _uiState.update { it.copy(isProcessing = true, cropDialogPage = null) }

            val newProcessedPath = withContext(Dispatchers.IO) {
                ImageOps.renderProcessedPage(
                    context = context,
                    pageId = target.id,
                    sourcePath = target.sourcePath,
                    corners = newCorners,
                    rotationDegrees = target.rotationDegrees,
                    filterMode = target.filterMode
                )
            }

            _uiState.update { state ->
                val updated = state.pages.map { p ->
                    if (p.id == pageId) {
                        p.copy(
                            corners = newCorners,
                            processedPath = newProcessedPath,
                            statusBadge = "Crop 4-Titik"
                        )
                    } else p
                }
                state.copy(
                    pages = updated,
                    canUndo = hasUndo(),
                    isProcessing = false,
                    statusMessage = "Sudut dirapikan"
                )
            }
            persistDraftInBackground()
        }
    }

    /**
     * Mengembalikan kondisi halaman sebelum perubahan terakhir (SKPL-F-008)
     */
    fun undoLastAction() {
        val previousPages = synchronized(undoStack) {
            if (undoStack.isEmpty()) return
            undoStack.removeLast()
        }
        _uiState.update { state ->
            state.copy(
                pages = previousPages,
                selectedPageId = previousPages.firstOrNull()?.id,
                canUndo = hasUndo(),
                statusMessage = "Dibatalkan",
                isStatusUndoable = false,
                statusEventId = System.currentTimeMillis()
            )
        }
        persistDraftInBackground()
    }

    /**
     * Menghapus draf aktif dari kartu Beranda
     */
    fun discardActiveDraft() {
        clearUndoStack()
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearDraft()
            val cacheBytes = repository.calculateCacheAndDraftSizeBytes()
            _uiState.update {
                it.copy(
                    pages = emptyList(),
                    selectedPageId = null,
                    canUndo = false,
                    cacheSizeBytes = cacheBytes,
                    statusMessage = "Draf dihapus"
                )
            }
        }
    }

    // --- Manajemen Riwayat Dokumen Terbaru (Beranda) ---

    fun deleteRecentDocument(docId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repository.deleteRecentDocument(docId)
            _uiState.update { it.copy(recentDocuments = updated) }
        }
    }

    fun renameRecentDocument(doc: RecentDocument, desiredNewName: String) {
        val context = getApplication<Application>().applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val renamedFile = StorageHelper.renameLocalPdfFile(doc.filePath, desiredNewName)
            if (renamedFile != null) {
                val externalResult = StorageHelper.renameExternalPdf(
                    context = context,
                    contentUriString = doc.contentUriString,
                    newFileName = renamedFile.name
                )
                val updated = repository.renameRecentDocument(
                    docId = doc.id,
                    newFileName = renamedFile.name,
                    newFilePath = renamedFile.absolutePath,
                    newContentUriString = externalResult.updatedUriString
                )
                _uiState.update { state ->
                    state.copy(
                        recentDocuments = updated,
                        lastExportResult = state.lastExportResult?.let { last ->
                            if (last.localFilePath == doc.filePath) {
                                last.copy(
                                    fileName = renamedFile.name,
                                    localFilePath = renamedFile.absolutePath,
                                    safUriString = externalResult.updatedUriString ?: last.safUriString
                                )
                            } else {
                                last
                            }
                        }
                    )
                }
            }
        }
    }

    fun toggleRecentImportant(docId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repository.toggleImportant(docId)
            _uiState.update { it.copy(recentDocuments = updated) }
        }
    }

    fun clearAllRecentHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repository.clearAllRecentDocuments()
            _uiState.update { it.copy(recentDocuments = updated) }
        }
    }

    // --- Manajemen Preferensi Pengaturan ---

    fun updatePreferences(newPrefs: AppPreferences) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePreferences(newPrefs)
            _uiState.update { state ->
                state.copy(
                    preferences = newPrefs,
                    exportConfig = state.exportConfig.copy(
                        qualityTier = newPrefs.defaultQualityTier,
                        paperFormat = newPrefs.defaultPaperFormat,
                        marginMode = newPrefs.defaultMarginMode,
                        customFolderUri = newPrefs.customFolderUri,
                        customFolderDisplayPath = newPrefs.customFolderDisplayPath
                    )
                )
            }
        }
    }

    fun clearCacheAndDrafts() {
        clearUndoStack()
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllCacheAndDrafts()
            val cacheBytes = repository.calculateCacheAndDraftSizeBytes()
            _uiState.update { state ->
                state.copy(
                    pages = emptyList(),
                    selectedPageId = null,
                    canUndo = false,
                    cacheSizeBytes = cacheBytes
                )
            }
        }
    }

    // --- Pengaturan Ekspor PDF (Layar 3) ---

    fun updateExportFileName(fileName: String) {
        _uiState.update { state ->
            state.copy(exportConfig = state.exportConfig.copy(fileName = fileName))
        }
    }

    fun updateQualityTier(tier: QualityTier) {
        _uiState.update { state ->
            state.copy(exportConfig = state.exportConfig.copy(qualityTier = tier))
        }
    }

    fun updatePaperFormat(format: PaperFormat) {
        val badge = if (format == PaperFormat.A4) "A4" else "Foto"
        _uiState.update { state ->
            state.copy(
                exportConfig = state.exportConfig.copy(paperFormat = format),
                pages = state.pages.map { it.copy(paperBadge = badge) },
                statusMessage = "Format kertas: ${format.label}"
            )
        }
        persistDraftInBackground()
    }

    fun updateMarginMode(mode: MarginMode) {
        _uiState.update { state ->
            state.copy(
                exportConfig = state.exportConfig.copy(marginMode = mode),
                statusMessage = "Margin halaman: ${mode.label}"
            )
        }
    }

    fun updateExportImportant(isImportant: Boolean) {
        _uiState.update { state ->
            state.copy(exportConfig = state.exportConfig.copy(isImportant = isImportant))
        }
    }

    fun updateSafFolderUri(uri: Uri, folderName: String) {
        val updatedPrefs = _uiState.value.preferences.copy(
            customFolderUri = uri.toString(),
            customFolderDisplayPath = folderName
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePreferences(updatedPrefs)
        }
        _uiState.update { state ->
            state.copy(
                preferences = updatedPrefs,
                exportConfig = state.exportConfig.copy(
                    customFolderUri = uri.toString(),
                    customFolderDisplayPath = folderName
                ),
                statusMessage = "Folder simpan diubah ke $folderName"
            )
        }
    }

    /**
     * Merender file PDF sementara untuk ditinjau pada dialog Pratinjau Zoom 4x (SKPL-F-014)
     */
    fun openInteractivePdfPreview() {
        val pages = _uiState.value.pages
        if (pages.isEmpty()) return
        val config = _uiState.value.exportConfig
        val context = getApplication<Application>().applicationContext

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, statusMessage = "Menyiapkan pratinjau PDF...") }
            val previewPath = withContext(Dispatchers.IO) {
                try {
                    val previewFile = File(context.cacheDir, "preview_temp.pdf")
                    FileOutputStream(previewFile).use { out ->
                        PdfStreamWriter.writePdfStream(pages, config, out)
                    }
                    previewFile.absolutePath
                } catch (_: Throwable) {
                    null
                }
            }
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    previewPdfPath = previewPath,
                    statusMessage = if (previewPath == null) "Gagal menyiapkan pratinjau PDF." else null
                )
            }
            refreshCacheSizeInBackground()
        }
    }

    fun openRecentDocPreview(filePath: String) {
        if (File(filePath).exists()) {
            _uiState.update { it.copy(previewPdfPath = filePath, previewDraftPageIndex = null) }
        }
    }

    fun openDraftPreview(pageIndex: Int) {
        if (_uiState.value.pages.isNotEmpty()) {
            _uiState.update { it.copy(previewDraftPageIndex = pageIndex, previewPdfPath = null) }
        }
    }

    fun dismissPdfPreview() {
        _uiState.update { it.copy(previewPdfPath = null, previewDraftPageIndex = null) }
    }

    /**
     * Menyimpan dokumen menjadi file PDF 1.4 final dan mencatat ke riwayat 30 dokumen (SKPL-F-012, SKPL-F-013, SKPL-F-015)
     */
    fun saveFinalPdf() {
        val state = _uiState.value
        if (state.pages.isEmpty() || state.isProcessing) return
        val context = getApplication<Application>().applicationContext

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, statusMessage = "Menyimpan file PDF...") }

            val result = withContext(Dispatchers.IO) {
                try {
                    StorageHelper.exportPdfDocument(
                        context = context,
                        pages = state.pages,
                        config = state.exportConfig
                    )
                } catch (_: Throwable) {
                    null
                }
            }

            if (result == null) {
                _uiState.update { current ->
                    current.copy(
                        isProcessing = false,
                        statusMessage = "Gagal menyimpan PDF. Periksa ruang penyimpanan.",
                        isStatusUndoable = false,
                        statusEventId = System.currentTimeMillis()
                    )
                }
                return@launch
            }

            val newRecent = RecentDocument(
                id = UUID.randomUUID().toString().take(8),
                fileName = result.fileName,
                filePath = result.localFilePath,
                contentUriString = result.safUriString,
                fileSizeBytes = result.fileSizeBytes,
                pageCount = result.pageCount,
                createdAtMillis = System.currentTimeMillis(),
                isImportant = state.exportConfig.isImportant
            )

            val shouldClearDraft = state.preferences.autoClearDraftAfterExport
            val updatedRecents = withContext(Dispatchers.IO) {
                if (shouldClearDraft) {
                    repository.clearDraft()
                }
                repository.addRecentDocument(newRecent)
            }
            val cacheBytes = withContext(Dispatchers.IO) {
                repository.calculateCacheAndDraftSizeBytes()
            }

            if (shouldClearDraft) {
                clearUndoStack()
            }

            _uiState.update { current ->
                current.copy(
                    isProcessing = false,
                    pages = if (shouldClearDraft) emptyList() else current.pages,
                    selectedPageId = if (shouldClearDraft) null else current.selectedPageId,
                    canUndo = if (shouldClearDraft) false else current.canUndo,
                    lastExportResult = result,
                    recentDocuments = updatedRecents,
                    cacheSizeBytes = cacheBytes,
                    currentScreen = AppScreen.SUCCESS,
                    exportConfig = current.exportConfig.copy(isImportant = false),
                    statusMessage = null
                )
            }
        }
    }

    private fun getSelectedOrFirstPage(): ScannedPage? {
        val state = _uiState.value
        return state.pages.find { it.id == state.selectedPageId } ?: state.pages.firstOrNull()
    }

    private fun pushUndoSnapshot(snapshot: List<ScannedPage>) {
        synchronized(undoStack) {
            if (undoStack.size >= 10) {
                undoStack.removeFirst()
            }
            undoStack.addLast(snapshot.map { it.copy() })
        }
    }

    private fun hasUndo(): Boolean = synchronized(undoStack) { undoStack.isNotEmpty() }

    private fun clearUndoStack() {
        synchronized(undoStack) {
            undoStack.clear()
        }
    }

    private fun persistDraftInBackground() {
        val snapshotPages = _uiState.value.pages
        val snapshotTitle = _uiState.value.draftTitle
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDraftAtomic(snapshotTitle, snapshotPages)
            cleanupOrphanedDraftFiles(snapshotPages)
            val cacheBytes = repository.calculateCacheAndDraftSizeBytes()
            _uiState.update { it.copy(cacheSizeBytes = cacheBytes) }
        }
    }

    private fun cleanupOrphanedDraftFiles(activePages: List<ScannedPage>) {
        val context = getApplication<Application>().applicationContext
        val draftsDir = File(context.filesDir, "drafts")
        if (!draftsDir.exists()) return

        val referencedPaths = HashSet<String>(activePages.size * 2 + 16)
        activePages.forEach { page ->
            referencedPaths.add(page.sourcePath)
            referencedPaths.add(page.processedPath)
        }
        synchronized(undoStack) {
            undoStack.forEach { snapshot ->
                snapshot.forEach { page ->
                    referencedPaths.add(page.sourcePath)
                    referencedPaths.add(page.processedPath)
                }
            }
        }

        draftsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath !in referencedPaths) {
                try {
                    file.delete()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun refreshCacheSizeInBackground() {
        viewModelScope.launch(Dispatchers.IO) {
            val cacheBytes = repository.calculateCacheAndDraftSizeBytes()
            _uiState.update { it.copy(cacheSizeBytes = cacheBytes) }
        }
    }
}
