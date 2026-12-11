package com.wiliarta.scan2pdf

import android.Manifest
import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.wiliarta.scan2pdf.data.DraftRepository
import com.wiliarta.scan2pdf.domain.StorageHelper
import com.wiliarta.scan2pdf.model.AppScreen
import com.wiliarta.scan2pdf.ui.components.BitmapMemoryCache
import com.wiliarta.scan2pdf.ui.components.CropCornerDialog
import com.wiliarta.scan2pdf.ui.components.IosActionSheetDialog
import com.wiliarta.scan2pdf.ui.components.IosActionSheetOption
import com.wiliarta.scan2pdf.ui.components.IosConfirmAlertDialog
import com.wiliarta.scan2pdf.ui.components.PdfPreviewModal
import com.wiliarta.scan2pdf.ui.components.ScannerFallbackDialog
import com.wiliarta.scan2pdf.ui.screens.EditorScreen
import com.wiliarta.scan2pdf.ui.screens.ExportScreen
import com.wiliarta.scan2pdf.ui.screens.HomeScreen
import com.wiliarta.scan2pdf.ui.screens.SuccessScreen
import com.wiliarta.scan2pdf.ui.theme.Scan2PDFTheme
import com.wiliarta.scan2pdf.viewmodel.ScannerViewModel
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ) {
            BitmapMemoryCache.clear()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE) {
            BitmapMemoryCache.trimHalf()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            Scan2PDFTheme {
                val scannerViewModel: ScannerViewModel = viewModel()
                val uiState by scannerViewModel.uiState.collectAsState()

                LaunchedEffect(uiState.preferences.protectRecentAppsPreview) {
                    if (uiState.preferences.protectRecentAppsPreview) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
                var pendingCameraFile by remember { mutableStateOf<File?>(null) }
                var showScannerFallbackDialog by remember { mutableStateOf(false) }
                var replaceDraftOnNextAcquire by remember { mutableStateOf(false) }
                var pendingSourceChoice by remember { mutableStateOf<String?>(null) }
                var pendingScanIgnoreDraftCount by remember { mutableStateOf(false) }
                var pendingSystemCameraRetry by remember { mutableStateOf(false) }
                var showCameraPermissionDeniedDialog by remember { mutableStateOf(false) }
                var cameraPermissionPermanentlyDenied by remember { mutableStateOf(false) }

                // 1. Peluncur Google ML Kit Document Scanner AI (On-Device)
                val mlKitScannerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                        val scannedUris = scanResult?.pages?.map { it.imageUri }.orEmpty()
                        if (scannedUris.isNotEmpty()) {
                            val replace = replaceDraftOnNextAcquire
                            replaceDraftOnNextAcquire = false
                            scannerViewModel.onMlKitPagesScanned(scannedUris, replaceExistingDraft = replace)
                        }
                    } else {
                        replaceDraftOnNextAcquire = false
                    }
                }

                // 2. Peluncur Kamera Sistem Standar (Fallback perangkat tanpa Google Play Services)
                val systemCameraLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.TakePicture()
                ) { success ->
                    val capturedFile = pendingCameraFile
                    pendingCameraFile = null
                    val replace = replaceDraftOnNextAcquire
                    replaceDraftOnNextAcquire = false
                    if (success && capturedFile != null && capturedFile.exists()) {
                        scannerViewModel.onCameraFileCaptured(capturedFile, replaceExistingDraft = replace)
                    } else {
                        capturedFile?.takeIf { it.exists() }?.delete()
                    }
                }

                fun launchSystemCameraInternal() {
                    try {
                        val (photoFile, photoUri) = StorageHelper.createTempCameraImageUri(this@MainActivity)
                        pendingCameraFile = photoFile
                        systemCameraLauncher.launch(photoUri)
                    } catch (_: Exception) {
                        Toast.makeText(
                            this@MainActivity,
                            "Kamera sistem tidak dapat dibuka.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                val systemCameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (isGranted) {
                        launchSystemCameraInternal()
                    } else {
                        replaceDraftOnNextAcquire = false
                        pendingSystemCameraRetry = true
                        cameraPermissionPermanentlyDenied =
                            !ActivityCompat.shouldShowRequestPermissionRationale(
                                this@MainActivity,
                                Manifest.permission.CAMERA
                            )
                        showCameraPermissionDeniedDialog = true
                    }
                }

                fun launchSystemCamera() {
                    val hasCamPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCamPermission) {
                        launchSystemCameraInternal()
                    } else {
                        systemCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                // 3. Peluncur Pemilih Gambar Galeri Multi-Halaman (SKPL-F-002)
                val galleryPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(DraftRepository.MAX_PAGES_LIMIT)
                ) { uris ->
                    val replace = replaceDraftOnNextAcquire
                    replaceDraftOnNextAcquire = false
                    if (uris.isNotEmpty()) {
                        scannerViewModel.onImagesAcquired(uris, replaceExistingDraft = replace)
                    }
                }

                // 4. Peluncur Pemilih Folder SAF (Storage Access Framework)
                val safFolderLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { treeUri ->
                    if (treeUri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                treeUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        } catch (_: Exception) {
                        }
                        val folderName = DocumentFile.fromTreeUri(this, treeUri)?.name ?: "Scan2PDF"
                        scannerViewModel.updateSafFolderUri(treeUri, folderName)
                    }
                }

                // Fungsi pemicu pemindai dokumen AI resmi Google ML Kit
                fun launchDocumentScannerInternal(ignoreExistingDraftCount: Boolean = false) {
                    val remainingCapacity = if (ignoreExistingDraftCount) {
                        DraftRepository.MAX_PAGES_LIMIT
                    } else {
                        (DraftRepository.MAX_PAGES_LIMIT - uiState.pages.size).coerceAtLeast(0)
                    }
                    if (remainingCapacity <= 0) {
                        Toast.makeText(
                            this@MainActivity,
                            ScannerViewModel.MAX_PAGES_MESSAGE,
                            Toast.LENGTH_SHORT
                        ).show()
                        replaceDraftOnNextAcquire = false
                        return
                    }

                    try {
                        val options = GmsDocumentScannerOptions.Builder()
                            .setGalleryImportAllowed(false)
                            .setPageLimit(remainingCapacity)
                            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE)
                            .build()

                        GmsDocumentScanning.getClient(options)
                            .getStartScanIntent(this@MainActivity)
                            .addOnSuccessListener { intentSender ->
                                mlKitScannerLauncher.launch(
                                    IntentSenderRequest.Builder(intentSender).build()
                                )
                            }
                            .addOnFailureListener {
                                showScannerFallbackDialog = true
                            }
                    } catch (_: Exception) {
                        showScannerFallbackDialog = true
                    }
                }

                val scannerCameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (isGranted) {
                        launchDocumentScannerInternal(pendingScanIgnoreDraftCount)
                    } else {
                        replaceDraftOnNextAcquire = false
                        pendingSystemCameraRetry = false
                        cameraPermissionPermanentlyDenied =
                            !ActivityCompat.shouldShowRequestPermissionRationale(
                                this@MainActivity,
                                Manifest.permission.CAMERA
                            )
                        showCameraPermissionDeniedDialog = true
                    }
                }

                fun launchDocumentScanner(ignoreExistingDraftCount: Boolean = false) {
                    val remainingCapacity = if (ignoreExistingDraftCount) {
                        DraftRepository.MAX_PAGES_LIMIT
                    } else {
                        (DraftRepository.MAX_PAGES_LIMIT - uiState.pages.size).coerceAtLeast(0)
                    }
                    if (remainingCapacity <= 0) {
                        Toast.makeText(
                            this@MainActivity,
                            ScannerViewModel.MAX_PAGES_MESSAGE,
                            Toast.LENGTH_SHORT
                        ).show()
                        replaceDraftOnNextAcquire = false
                        return
                    }

                    val hasCamPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCamPermission) {
                        launchDocumentScannerInternal(ignoreExistingDraftCount)
                    } else {
                        pendingScanIgnoreDraftCount = ignoreExistingDraftCount
                        scannerCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                fun launchGalleryPicker() {
                    galleryPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }

                fun requestScanFromHome() {
                    if (uiState.pages.isNotEmpty()) {
                        pendingSourceChoice = "SCAN"
                    } else {
                        replaceDraftOnNextAcquire = false
                        launchDocumentScanner(ignoreExistingDraftCount = false)
                    }
                }

                fun requestGalleryFromHome() {
                    if (uiState.pages.isNotEmpty()) {
                        pendingSourceChoice = "GALLERY"
                    } else {
                        replaceDraftOnNextAcquire = false
                        launchGalleryPicker()
                    }
                }

                // Penanganan tombol Back sistem Android
                BackHandler(enabled = uiState.currentScreen != AppScreen.HOME) {
                    when (uiState.currentScreen) {
                        AppScreen.EDITOR -> scannerViewModel.navigateTo(AppScreen.HOME)
                        AppScreen.EXPORT -> scannerViewModel.navigateTo(AppScreen.EDITOR)
                        AppScreen.SUCCESS -> scannerViewModel.navigateTo(AppScreen.HOME)
                        AppScreen.HOME -> Unit
                    }
                }

                // Navigasi 4 Layar Utama & Overlay In-Window
                Box(modifier = Modifier.fillMaxSize()) {
                    when (uiState.currentScreen) {
                    AppScreen.HOME -> {
                        HomeScreen(
                            draftTitle = uiState.draftTitle,
                            draftPages = uiState.pages,
                            recentDocuments = uiState.recentDocuments,
                            searchQuery = uiState.searchQuery,
                            selectedCategory = uiState.selectedCategory,
                            selectedTimeFilter = uiState.selectedTimeFilter,
                            preferences = uiState.preferences,
                            cacheSizeBytes = uiState.cacheSizeBytes,
                            customFolderDisplayPath = uiState.exportConfig.customFolderDisplayPath,
                            onSearchQueryChange = scannerViewModel::updateSearchQuery,
                            onSelectCategory = scannerViewModel::selectDocCategory,
                            onSelectTimeFilter = scannerViewModel::selectDocTimeFilter,
                            onChangeSafFolderClick = { safFolderLauncher.launch(null) },
                            onScanCameraClick = { requestScanFromHome() },
                            onPickGalleryClick = { requestGalleryFromHome() },
                            onContinueDraftClick = { scannerViewModel.navigateTo(AppScreen.EDITOR) },
                            onDiscardDraftClick = { scannerViewModel.discardActiveDraft() },
                            onPreviewRecentClick = { doc ->
                                scannerViewModel.openRecentDocPreview(doc.filePath)
                            },
                            onOpenRecentClick = { doc ->
                                StorageHelper.openPdfExternal(this@MainActivity, doc.filePath)
                            },
                            onShareRecentClick = { doc ->
                                StorageHelper.sharePdfExternal(this@MainActivity, doc.filePath, doc.fileName)
                            },
                            onDeleteRecentClick = { doc ->
                                scannerViewModel.deleteRecentDocument(doc.id)
                            },
                            onRenameRecentClick = { doc, newName ->
                                scannerViewModel.renameRecentDocument(doc, newName)
                            },
                            onToggleImportantClick = { doc ->
                                scannerViewModel.toggleRecentImportant(doc.id)
                            },
                            onUpdatePreferences = scannerViewModel::updatePreferences,
                            onClearCacheAndDrafts = scannerViewModel::clearCacheAndDrafts,
                            onClearAllRecentHistory = scannerViewModel::clearAllRecentHistory
                        )
                    }

                    AppScreen.EDITOR -> {
                        EditorScreen(
                            draftTitle = uiState.draftTitle,
                            pages = uiState.pages,
                            selectedPageId = uiState.selectedPageId,
                            canUndo = uiState.canUndo,
                            statusMessage = uiState.statusMessage,
                            isStatusUndoable = uiState.isStatusUndoable,
                            statusEventId = uiState.statusEventId,
                            paperFormat = uiState.exportConfig.paperFormat,
                            marginMode = uiState.exportConfig.marginMode,
                            onDismissStatusMessage = scannerViewModel::dismissStatusMessage,
                            onPaperFormatChange = scannerViewModel::updatePaperFormat,
                            onMarginModeChange = scannerViewModel::updateMarginMode,
                            onBackClick = { scannerViewModel.navigateTo(AppScreen.HOME) },
                            onProceedExportClick = { scannerViewModel.navigateTo(AppScreen.EXPORT) },
                            onSelectPage = scannerViewModel::selectPage,
                            onMovePage = scannerViewModel::movePage,
                            onDeletePage = scannerViewModel::deletePage,
                            onUndoClick = scannerViewModel::undoLastAction,
                            onOpenCropClick = scannerViewModel::openCropDialogForSelected,
                            onRotate90Click = scannerViewModel::rotateSelectedPage90,
                            onApplyFilter = scannerViewModel::applyFilterToSelectedPage,
                            onApplyFilterToAll = scannerViewModel::applyFilterToAllPages,
                            onAddPageCameraClick = {
                                replaceDraftOnNextAcquire = false
                                launchDocumentScanner(ignoreExistingDraftCount = false)
                            },
                            onAddPageGalleryClick = {
                                replaceDraftOnNextAcquire = false
                                launchGalleryPicker()
                            },
                            onRenameDraftTitle = scannerViewModel::updateDraftTitle,
                            onOpenZoomPreviewClick = scannerViewModel::openDraftPreview
                        )
                    }

                    AppScreen.EXPORT -> {
                        ExportScreen(
                            pageCount = uiState.pages.size,
                            config = uiState.exportConfig,
                            isProcessing = uiState.isProcessing,
                            pages = uiState.pages,
                            statusMessage = uiState.statusMessage,
                            onDismissStatusMessage = scannerViewModel::dismissStatusMessage,
                            onBackClick = { scannerViewModel.navigateTo(AppScreen.EDITOR) },
                            onFileNameChange = scannerViewModel::updateExportFileName,
                            onSelectQuality = scannerViewModel::updateQualityTier,
                            onChangeSafFolderClick = { safFolderLauncher.launch(null) },
                            onOpenPreviewClick = scannerViewModel::openInteractivePdfPreview,
                            onToggleImportantChange = scannerViewModel::updateExportImportant,
                            onSavePdfClick = scannerViewModel::saveFinalPdf
                        )
                    }

                    AppScreen.SUCCESS -> {
                        val exportRes = uiState.lastExportResult
                        if (exportRes != null) {
                            SuccessScreen(
                                result = exportRes,
                                onPreviewPdfClick = {
                                    scannerViewModel.openRecentDocPreview(exportRes.localFilePath)
                                },
                                onSharePdfClick = {
                                    StorageHelper.sharePdfExternal(
                                        this@MainActivity,
                                        exportRes.localFilePath,
                                        exportRes.fileName
                                    )
                                },
                                onBackToHomeClick = {
                                    scannerViewModel.navigateTo(AppScreen.HOME)
                                }
                            )
                        } else {
                            scannerViewModel.navigateTo(AppScreen.HOME)
                        }
                    }
                }

                // Modal Pilihan Draf Aktif vs Buat Dokumen Baru dari Beranda
                val sourceChoice = pendingSourceChoice
                if (sourceChoice != null) {
                    IosActionSheetDialog(
                        title = "Lanjutkan draf aktif?",
                        subtitle = null,
                        options = listOf(
                            IosActionSheetOption(
                                label = "Tambah ke draf (${uiState.pages.size} hal)",
                                icon = Icons.Default.Description,
                                onClick = {
                                    replaceDraftOnNextAcquire = false
                                    if (sourceChoice == "SCAN") {
                                        launchDocumentScanner(ignoreExistingDraftCount = false)
                                    } else {
                                        launchGalleryPicker()
                                    }
                                }
                            ),
                            IosActionSheetOption(
                                label = "Buat baru",
                                icon = Icons.Default.AddCircleOutline,
                                onClick = {
                                    replaceDraftOnNextAcquire = true
                                    if (sourceChoice == "SCAN") {
                                        launchDocumentScanner(ignoreExistingDraftCount = true)
                                    } else {
                                        launchGalleryPicker()
                                    }
                                }
                            )
                        ),
                        onDismiss = { pendingSourceChoice = null }
                    )
                }

                // Modal 04 Varian 4: Dialog Fallback Layanan Pemindai (Non-GMS)
                if (showScannerFallbackDialog) {
                    ScannerFallbackDialog(
                        onPickGalleryClick = { launchGalleryPicker() },
                        onSystemCameraClick = { launchSystemCamera() },
                        onDismiss = { showScannerFallbackDialog = false }
                    )
                }

                // Modal Dialog Arahan Izin Kamera (TC-17)
                if (showCameraPermissionDeniedDialog) {
                    IosConfirmAlertDialog(
                        title = "Izin kamera diperlukan",
                        message = if (cameraPermissionPermanentlyDenied) {
                            "Izin kamera ditolak. Aktifkan izin kamera melalui Pengaturan aplikasi agar pemindaian dokumen dapat digunakan."
                        } else {
                            "Izinkan akses kamera agar Scan2PDF dapat memindai dokumen. Impor dari galeri tetap dapat digunakan."
                        },
                        confirmText = if (cameraPermissionPermanentlyDenied) "Buka pengaturan" else "Izinkan",
                        cancelText = "Tutup",
                        isDestructive = false,
                        onConfirm = {
                            if (cameraPermissionPermanentlyDenied) {
                                try {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", packageName, null)
                                        )
                                    )
                                } catch (_: Exception) {
                                }
                            } else {
                                if (pendingSystemCameraRetry) {
                                    systemCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    scannerCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        },
                        onDismiss = { showCameraPermissionDeniedDialog = false }
                    )
                }

                // Overlay 01: Sesuaikan Sudut 4-Titik + Kaca Pembesar
                val cropPage = uiState.cropDialogPage
                if (cropPage != null) {
                    CropCornerDialog(
                        page = cropPage,
                        onDismiss = scannerViewModel::dismissCropDialog,
                        onApplyCrop = { newCorners ->
                            scannerViewModel.applyFourCornerCrop(cropPage.id, newCorners)
                        }
                    )
                }

                // Overlay 02: Pratinjau Dokumen & Zoom Terpadu
                val previewPath = uiState.previewPdfPath
                val previewDraftIdx = uiState.previewDraftPageIndex
                if (!previewPath.isNullOrBlank()) {
                    val isTempPreview = previewPath.endsWith("preview_temp.pdf")
                    PdfPreviewModal(
                        pdfFilePath = previewPath,
                        onOpenExternalClick = if (isTempPreview) null else {
                            { StorageHelper.openPdfExternal(this@MainActivity, previewPath) }
                        },
                        onDismiss = scannerViewModel::dismissPdfPreview
                    )
                } else if (previewDraftIdx != null && uiState.pages.isNotEmpty()) {
                    PdfPreviewModal(
                        draftPages = uiState.pages,
                        initialPageIndex = previewDraftIdx,
                        onDismiss = scannerViewModel::dismissPdfPreview
                    )
                }
                }
            }
        }
    }
}
