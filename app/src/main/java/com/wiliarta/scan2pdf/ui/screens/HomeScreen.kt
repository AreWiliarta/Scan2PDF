package com.wiliarta.scan2pdf.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wiliarta.scan2pdf.R
import com.wiliarta.scan2pdf.domain.StorageHelper
import com.wiliarta.scan2pdf.model.AppPreferences
import com.wiliarta.scan2pdf.model.DocCategory
import com.wiliarta.scan2pdf.model.DocTimeFilter
import com.wiliarta.scan2pdf.model.FilterMode
import com.wiliarta.scan2pdf.model.MarginMode
import com.wiliarta.scan2pdf.model.PaperFormat
import com.wiliarta.scan2pdf.model.QualityTier
import com.wiliarta.scan2pdf.model.RecentDocument
import com.wiliarta.scan2pdf.model.ScannedPage
import com.wiliarta.scan2pdf.ui.components.IosActionSheetDialog
import com.wiliarta.scan2pdf.ui.components.IosActionSheetOption
import com.wiliarta.scan2pdf.ui.components.IosConfirmAlertDialog
import com.wiliarta.scan2pdf.ui.components.IosRenameDialog
import com.wiliarta.scan2pdf.ui.components.MonoText
import com.wiliarta.scan2pdf.ui.components.PageMiniature
import com.wiliarta.scan2pdf.ui.components.PageThumbnail
import com.wiliarta.scan2pdf.ui.components.PaperButton
import com.wiliarta.scan2pdf.ui.components.PaperButtonStyle
import com.wiliarta.scan2pdf.ui.components.PaperEmptyArt
import com.wiliarta.scan2pdf.ui.components.PaperGroupHeader
import com.wiliarta.scan2pdf.ui.components.PaperPanel
import com.wiliarta.scan2pdf.ui.components.PaperSegmentedControl
import com.wiliarta.scan2pdf.ui.components.PaperSwitch
import com.wiliarta.scan2pdf.ui.components.PaperTabBar
import com.wiliarta.scan2pdf.ui.components.PaperTextAction
import com.wiliarta.scan2pdf.ui.components.StatusBarAppearance
import com.wiliarta.scan2pdf.ui.theme.Crimson
import com.wiliarta.scan2pdf.ui.theme.CrimsonSoft
import com.wiliarta.scan2pdf.ui.theme.Hairline
import com.wiliarta.scan2pdf.ui.theme.HairlineStrong
import com.wiliarta.scan2pdf.ui.theme.IbmPlexMono
import com.wiliarta.scan2pdf.ui.theme.Ink
import com.wiliarta.scan2pdf.ui.theme.InkSecondary
import com.wiliarta.scan2pdf.ui.theme.MutedInk
import com.wiliarta.scan2pdf.ui.theme.PaperBackground
import com.wiliarta.scan2pdf.ui.theme.PaperSurface
import com.wiliarta.scan2pdf.ui.theme.PlusJakartaSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val APP_VERSION = "1.9.7"

/**
 * Layar 1 & 2: Beranda dan Pengaturan dengan arah visual "Meja Kerja Dokumen".
 * Hero crimson menjadi panggung utama, draf aktif tampil sebagai benda,
 * dan preferensi default disusun dalam grup bernomor.
 */
@Composable
fun HomeScreen(
    draftTitle: String,
    draftPages: List<ScannedPage>,
    recentDocuments: List<RecentDocument>,
    searchQuery: String,
    selectedCategory: DocCategory,
    selectedTimeFilter: DocTimeFilter,
    preferences: AppPreferences,
    cacheSizeBytes: Long,
    customFolderDisplayPath: String = "Internal Storage / Documents / Scan2PDF",
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (DocCategory) -> Unit,
    onSelectTimeFilter: (DocTimeFilter) -> Unit,
    onChangeSafFolderClick: () -> Unit = {},
    onScanCameraClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onContinueDraftClick: () -> Unit,
    onDiscardDraftClick: () -> Unit,
    onPreviewRecentClick: (RecentDocument) -> Unit,
    onOpenRecentClick: (RecentDocument) -> Unit,
    onShareRecentClick: (RecentDocument) -> Unit,
    onDeleteRecentClick: (RecentDocument) -> Unit = {},
    onRenameRecentClick: (RecentDocument, String) -> Unit = { _, _ -> },
    onToggleImportantClick: (RecentDocument) -> Unit = {},
    onUpdatePreferences: (AppPreferences) -> Unit = {},
    onClearCacheAndDrafts: () -> Unit = {},
    onClearAllRecentHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val filteredDocs = remember(recentDocuments, searchQuery, selectedCategory, selectedTimeFilter) {
        val now = System.currentTimeMillis()
        val dayMillis = 24L * 3600_000L
        val weekMillis = 7L * dayMillis
        val monthMillis = 30L * dayMillis

        recentDocuments.filter { doc ->
            val matchesQuery = searchQuery.isBlank() ||
                doc.fileName.contains(searchQuery.trim(), ignoreCase = true)

            val matchesCat = when (selectedCategory) {
                DocCategory.ALL -> true
                DocCategory.IMPORTANT -> doc.isImportant
            }

            val matchesTime = when (selectedTimeFilter) {
                DocTimeFilter.ALL_TIME -> true
                DocTimeFilter.TODAY -> (now - doc.createdAtMillis) <= dayMillis
                DocTimeFilter.THIS_WEEK -> (now - doc.createdAtMillis) <= weekMillis
                DocTimeFilter.THIS_MONTH -> (now - doc.createdAtMillis) <= monthMillis
            }

            matchesQuery && matchesCat && matchesTime
        }
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var showDiscardDraftConfirm by remember { mutableStateOf(false) }
    var actionSheetDoc by remember { mutableStateOf<RecentDocument?>(null) }
    var docToDelete by remember { mutableStateOf<RecentDocument?>(null) }
    var docToRename by remember { mutableStateOf<RecentDocument?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    StatusBarAppearance(lightIcons = activeTab == 0)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperBackground)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (activeTab == 0) {
                    HomeDocumentTab(
                        draftTitle = draftTitle,
                        draftPages = draftPages,
                        recentDocuments = recentDocuments,
                        filteredDocs = filteredDocs,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        selectedTimeFilter = selectedTimeFilter,
                        onSearchQueryChange = onSearchQueryChange,
                        onSelectCategory = onSelectCategory,
                        onSelectTimeFilter = onSelectTimeFilter,
                        onScanCameraClick = onScanCameraClick,
                        onPickGalleryClick = onPickGalleryClick,
                        onContinueDraftClick = onContinueDraftClick,
                        onDiscardDraftClick = { showDiscardDraftConfirm = true },
                        onPreviewRecentClick = onPreviewRecentClick,
                        onToggleImportantClick = onToggleImportantClick,
                        onMoreClick = { actionSheetDoc = it }
                    )
                } else {
                    SettingsTab(
                        preferences = preferences,
                        cacheSizeBytes = cacheSizeBytes,
                        recentCount = recentDocuments.size,
                        customFolderDisplayPath = customFolderDisplayPath,
                        onChangeSafFolderClick = onChangeSafFolderClick,
                        onUpdatePreferences = onUpdatePreferences,
                        onRequestClearCache = { showClearCacheConfirm = true },
                        onRequestClearHistory = { showClearHistoryConfirm = true }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .background(PaperSurface)
                    .navigationBarsPadding()
            ) {
                PaperTabBar(
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it }
                )
            }
        }

        // Dialog Konfirmasi Hapus Draf Aktif
        if (showDiscardDraftConfirm) {
            IosConfirmAlertDialog(
                title = "Hapus draf ini?",
                message = "${draftPages.size} halaman di '$draftTitle' akan dihapus permanen.",
                confirmText = "Hapus draf",
                isDestructive = true,
                onConfirm = onDiscardDraftClick,
                onDismiss = { showDiscardDraftConfirm = false }
            )
        }

        // Action Sheet Menu Dokumen Terbaru
        val selectedDoc = actionSheetDoc
        if (selectedDoc != null) {
            val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                .format(Date(selectedDoc.createdAtMillis))
            val sizeStr = StorageHelper.formatFileSize(selectedDoc.fileSizeBytes)

            IosActionSheetDialog(
                title = selectedDoc.fileName,
                subtitle = "$dateStr • $sizeStr • ${selectedDoc.pageCount} halaman",
                options = listOf(
                    IosActionSheetOption(
                        label = "Buka di aplikasi lain",
                        icon = Icons.Outlined.FolderOpen,
                        onClick = { onOpenRecentClick(selectedDoc) }
                    ),
                    IosActionSheetOption(
                        label = "Bagikan",
                        icon = Icons.Outlined.Share,
                        onClick = { onShareRecentClick(selectedDoc) }
                    ),
                    IosActionSheetOption(
                        label = if (selectedDoc.isImportant) "Hapus dari Penting" else "Tandai penting",
                        icon = if (selectedDoc.isImportant) Icons.Default.Star else Icons.Default.StarBorder,
                        onClick = { onToggleImportantClick(selectedDoc) }
                    ),
                    IosActionSheetOption(
                        label = "Ubah nama",
                        icon = Icons.Outlined.Edit,
                        onClick = {
                            renameText = selectedDoc.fileName.removeSuffix(".pdf")
                            docToRename = selectedDoc
                        }
                    ),
                    IosActionSheetOption(
                        label = "Hapus",
                        icon = Icons.Outlined.Delete,
                        isDestructive = true,
                        onClick = { docToDelete = selectedDoc }
                    )
                ),
                onDismiss = { actionSheetDoc = null }
            )
        }

        // Dialog Konfirmasi Hapus Dokumen Riwayat
        val targetDeleteDoc = docToDelete
        if (targetDeleteDoc != null) {
            IosConfirmAlertDialog(
                title = "Hapus file ini?",
                message = "'${targetDeleteDoc.fileName}' akan dihapus dari riwayat dan penyimpanan.",
                confirmText = "Hapus",
                isDestructive = true,
                onConfirm = {
                    onDeleteRecentClick(targetDeleteDoc)
                    docToDelete = null
                },
                onDismiss = { docToDelete = null }
            )
        }

        // Dialog Ubah Nama Dokumen Riwayat
        val targetRenameDoc = docToRename
        if (targetRenameDoc != null) {
            IosRenameDialog(
                title = "Ubah nama",
                currentValue = renameText,
                onValueChange = { renameText = it },
                onConfirm = {
                    val trimmed = renameText.trim()
                    if (trimmed.isNotBlank()) {
                        onRenameRecentClick(targetRenameDoc, trimmed)
                    }
                    docToRename = null
                },
                onDismiss = { docToRename = null }
            )
        }

        // Dialog Konfirmasi Bersihkan Cache & Draf
        if (showClearCacheConfirm) {
            IosConfirmAlertDialog(
                title = "Bersihkan cache dan draf?",
                message = "Pratinjau sementara dan draf yang belum diekspor akan dihapus. File PDF yang sudah disimpan tidak terpengaruh.",
                confirmText = "Bersihkan",
                isDestructive = true,
                onConfirm = {
                    onClearCacheAndDrafts()
                    Toast.makeText(context, "Cache dan draf dibersihkan.", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showClearCacheConfirm = false }
            )
        }

        // Dialog Konfirmasi Hapus Semua Riwayat
        if (showClearHistoryConfirm) {
            IosConfirmAlertDialog(
                title = "Hapus semua riwayat?",
                message = "${recentDocuments.size} item di daftar riwayat akan dihapus.",
                confirmText = "Hapus semua",
                isDestructive = true,
                onConfirm = {
                    onClearAllRecentHistory()
                    Toast.makeText(context, "Semua riwayat dihapus.", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showClearHistoryConfirm = false }
            )
        }
    }
}

// ============================================================================
// Beranda
// ============================================================================

@Composable
private fun HomeDocumentTab(
    draftTitle: String,
    draftPages: List<ScannedPage>,
    recentDocuments: List<RecentDocument>,
    filteredDocs: List<RecentDocument>,
    searchQuery: String,
    selectedCategory: DocCategory,
    selectedTimeFilter: DocTimeFilter,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (DocCategory) -> Unit,
    onSelectTimeFilter: (DocTimeFilter) -> Unit,
    onScanCameraClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onContinueDraftClick: () -> Unit,
    onDiscardDraftClick: () -> Unit,
    onPreviewRecentClick: (RecentDocument) -> Unit,
    onToggleImportantClick: (RecentDocument) -> Unit,
    onMoreClick: (RecentDocument) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        item {
            HomeHero(
                onScanCameraClick = onScanCameraClick,
                onPickGalleryClick = onPickGalleryClick
            )
        }

        if (draftPages.isNotEmpty()) {
            item {
                ActiveDraftCard(
                    draftTitle = draftTitle,
                    pages = draftPages,
                    onContinueClick = onContinueDraftClick,
                    onDiscardClick = onDiscardDraftClick
                )
            }
        }

        item {
            DocumentSearchBar(
                value = searchQuery,
                onValueChange = onSearchQueryChange
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dokumen terbaru",
                    fontFamily = PlusJakartaSans,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    letterSpacing = (-0.2).sp
                )
            }
        }

        item {
            DocumentFilterTabs(
                totalCount = recentDocuments.size,
                importantCount = recentDocuments.count { it.isImportant },
                selectedCategory = selectedCategory,
                selectedTimeFilter = selectedTimeFilter,
                onSelectCategory = onSelectCategory,
                onSelectTimeFilter = onSelectTimeFilter
            )
        }

        if (filteredDocs.isEmpty()) {
            item {
                DocumentEmptyState(
                    isFiltered = recentDocuments.isNotEmpty(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        } else {
            itemsIndexed(
                items = filteredDocs,
                key = { _, doc -> doc.id }
            ) { index, doc ->
                RecentDocumentRow(
                    doc = doc,
                    showPhoto = index % 3 == 0,
                    onRowClick = { onPreviewRecentClick(doc) },
                    onToggleImportantClick = { onToggleImportantClick(doc) },
                    onMoreClick = { onMoreClick(doc) }
                )
            }
        }
    }
}

@Composable
private fun HomeHero(
    onScanCameraClick: () -> Unit,
    onPickGalleryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Crimson)
            .statusBarsPadding()
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.17f),
                radius = 100.dp.toPx(),
                center = Offset(size.width + 48.dp.toPx(), -78.dp.toPx()),
                style = Stroke(1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.11f),
                radius = 84.dp.toPx(),
                center = Offset(size.width - 20.dp.toPx(), size.height + 104.dp.toPx()),
                style = Stroke(1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_scan2pdf_badge),
                    contentDescription = "Scan2PDF",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
                Text(
                    text = "Scan2PDF",
                    fontFamily = PlusJakartaSans,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = (-0.3).sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Pindai ke PDF",
                fontFamily = PlusJakartaSans,
                fontSize = 27.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.8).sp,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Foto dokumen atau pilih gambar dari galeri.",
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.85f),
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaperButton(
                    text = "Pindai dokumen",
                    onClick = onScanCameraClick,
                    icon = Icons.Outlined.CameraAlt,
                    style = PaperButtonStyle.Paper,
                    modifier = Modifier.weight(1.35f),
                    fillWidth = true
                )
                PaperButton(
                    text = "Galeri",
                    onClick = onPickGalleryClick,
                    icon = Icons.Outlined.PhotoLibrary,
                    style = PaperButtonStyle.OutlineLight,
                    modifier = Modifier.weight(0.85f),
                    fillWidth = true
                )
            }
        }
    }
}

@Composable
private fun ActiveDraftCard(
    draftTitle: String,
    pages: List<ScannedPage>,
    onContinueClick: () -> Unit,
    onDiscardClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(PaperSurface)
            .border(1.dp, Hairline, RoundedCornerShape(6.dp))
            .drawBehind {
                drawRect(Crimson, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height))
            }
    ) {
        Column(
            modifier = Modifier.padding(start = 13.dp, end = 12.dp, top = 10.dp, bottom = 9.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoText(
                        text = "DRAF AKTIF",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp
                    )
                    MonoText(
                        text = "${pages.size} halaman",
                        color = InkSecondary,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = draftTitle.removeSuffix(".pdf"),
                            fontFamily = PlusJakartaSans,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Belum diekspor · tersimpan otomatis",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            color = MutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                        pages.take(3).forEach { page ->
                            PageThumbnail(
                                filePath = page.processedPath,
                                modifier = Modifier.size(width = 25.dp, height = 33.dp),
                                inSampleSize = 8
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalDivider(color = Hairline, thickness = 0.8.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaperTextAction(
                        text = "Lanjutkan",
                        onClick = onContinueClick,
                        icon = Icons.AutoMirrored.Outlined.ArrowForward
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onDiscardClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Hapus draf",
                            tint = MutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
}

@Composable
private fun DocumentSearchBar(
    value: String,
    onValueChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .heightIn(min = 46.dp),
        shape = RoundedCornerShape(8.dp),
        color = PaperSurface,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Cari",
                tint = MutedInk,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = "Cari dokumen…",
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.sp,
                        color = MutedInk
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.sp,
                        color = Ink
                    ),
                    cursorBrush = SolidColor(Crimson),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Bersihkan pencarian",
                    tint = MutedInk,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onValueChange("") }
                )
            }
        }
    }
}

@Composable
private fun DocumentFilterTabs(
    totalCount: Int,
    importantCount: Int,
    selectedCategory: DocCategory,
    selectedTimeFilter: DocTimeFilter,
    onSelectCategory: (DocCategory) -> Unit,
    onSelectTimeFilter: (DocTimeFilter) -> Unit
) {
    var timeMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            DocumentTabItem(
                text = "Semua ($totalCount)",
                active = selectedCategory == DocCategory.ALL,
                onClick = { onSelectCategory(DocCategory.ALL) }
            )
            Spacer(modifier = Modifier.width(15.dp))
            DocumentTabItem(
                text = "Penting ($importantCount)",
                active = selectedCategory == DocCategory.IMPORTANT,
                onClick = { onSelectCategory(DocCategory.IMPORTANT) }
            )
            Spacer(modifier = Modifier.weight(1f))
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { timeMenuExpanded = true }
                        .padding(start = 6.dp, end = 2.dp, bottom = 7.dp, top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MonoText(
                        text = selectedTimeFilter.label,
                        fontSize = 11.5.sp,
                        color = MutedInk,
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = "⌄",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedInk
                    )
                }
                DropdownMenu(
                    expanded = timeMenuExpanded,
                    onDismissRequest = { timeMenuExpanded = false }
                ) {
                    DocTimeFilter.entries.forEach { filter ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = filter.label,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (filter == selectedTimeFilter) FontWeight.Bold else FontWeight.Medium,
                                    color = if (filter == selectedTimeFilter) Crimson else Ink
                                )
                            },
                            onClick = {
                                onSelectTimeFilter(filter)
                                timeMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = Hairline, thickness = 1.dp)
    }
}

@Composable
private fun DocumentTabItem(
    text: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .clickable { onClick() }
            .drawBehind {
                if (active) {
                    val stroke = 2.dp.toPx()
                    drawLine(
                        color = Crimson,
                        start = Offset(0f, size.height - stroke / 2f),
                        end = Offset(size.width, size.height - stroke / 2f),
                        strokeWidth = stroke
                    )
                }
            }
            .padding(bottom = 7.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSans,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Ink else MutedInk,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun RecentDocumentRow(
    doc: RecentDocument,
    showPhoto: Boolean,
    onRowClick: () -> Unit,
    onToggleImportantClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val dateText = remember(doc.createdAtMillis) {
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
            .format(Date(doc.createdAtMillis))
            .uppercase(Locale("id", "ID"))
    }
    val sizeText = remember(doc.fileSizeBytes) {
        StorageHelper.formatFileSize(doc.fileSizeBytes)
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onRowClick() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            PageMiniature(
                modifier = Modifier.size(width = 34.dp, height = 44.dp),
                showPhoto = showPhoto
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.fileName,
                    fontFamily = PlusJakartaSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                MonoText(
                    text = "$dateText · $sizeText · ${doc.pageCount} HAL",
                    fontSize = 11.sp,
                    color = MutedInk,
                    letterSpacing = 0.1.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { onToggleImportantClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (doc.isImportant) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (doc.isImportant) "Lepas tanda penting" else "Tandai penting",
                    tint = if (doc.isImportant) Color(0xFFA9761C) else MutedInk,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { onMoreClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "Menu dokumen",
                    tint = MutedInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(
            color = Hairline,
            thickness = 0.8.dp,
            modifier = Modifier.padding(start = 61.dp, end = 16.dp)
        )
    }
}

@Composable
private fun DocumentEmptyState(
    isFiltered: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 330.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(PaperSurface.copy(alpha = 0.55f))
            .border(1.dp, HairlineStrong, RoundedCornerShape(8.dp))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PaperEmptyArt(modifier = Modifier.size(104.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isFiltered) "Tidak ada hasil" else "Belum ada dokumen",
                fontFamily = PlusJakartaSans,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.3).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isFiltered) {
                    "Coba kata kunci atau filter lain."
                } else {
                    "Dokumen hasil pindai akan muncul di sini."
                },
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MutedInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 270.dp)
            )
            if (!isFiltered) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Foto di tempat terang agar tepi kertas terbaca rapi.",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MutedInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 250.dp)
                )
            }
        }
    }
}

// ============================================================================
// Pengaturan
// ============================================================================

@Composable
private fun SettingsTab(
    preferences: AppPreferences,
    cacheSizeBytes: Long,
    recentCount: Int,
    customFolderDisplayPath: String,
    onChangeSafFolderClick: () -> Unit,
    onUpdatePreferences: (AppPreferences) -> Unit,
    onRequestClearCache: () -> Unit,
    onRequestClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Text(
                text = "Pengaturan",
                fontFamily = PlusJakartaSans,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.8).sp
            )
        }

        item {
            SettingsGroup(title = "Pindai") {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Filter warna",
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = "Otomatis diterapkan ke halaman baru",
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MutedInk
                    )
                }
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterTile(
                            mode = FilterMode.ORIGINAL,
                            selected = preferences.defaultFilterMode == FilterMode.ORIGINAL,
                            onClick = {
                                onUpdatePreferences(preferences.copy(defaultFilterMode = FilterMode.ORIGINAL))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterTile(
                            mode = FilterMode.MAGIC_COLOR,
                            selected = preferences.defaultFilterMode == FilterMode.MAGIC_COLOR,
                            onClick = {
                                onUpdatePreferences(preferences.copy(defaultFilterMode = FilterMode.MAGIC_COLOR))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterTile(
                            mode = FilterMode.GRAYSCALE,
                            selected = preferences.defaultFilterMode == FilterMode.GRAYSCALE,
                            onClick = {
                                onUpdatePreferences(preferences.copy(defaultFilterMode = FilterMode.GRAYSCALE))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterTile(
                            mode = FilterMode.BLACK_WHITE,
                            selected = preferences.defaultFilterMode == FilterMode.BLACK_WHITE,
                            onClick = {
                                onUpdatePreferences(preferences.copy(defaultFilterMode = FilterMode.BLACK_WHITE))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsDivider()

                SettingsSegmentedRow(
                    label = "Kertas default",
                    control = {
                        PaperSegmentedControl(
                            items = PaperFormat.entries,
                            selected = preferences.defaultPaperFormat,
                            label = { it.label },
                            onSelect = { paper ->
                                onUpdatePreferences(preferences.copy(defaultPaperFormat = paper))
                            },
                            fontSize = 12.5.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                SettingsDivider()

                SettingsSegmentedRow(
                    label = "Margin default",
                    control = {
                        PaperSegmentedControl(
                            items = MarginMode.entries,
                            selected = preferences.defaultMarginMode,
                            label = { if (it == MarginMode.WITH_MARGIN) "Dengan" else "Tanpa" },
                            onSelect = { margin ->
                                onUpdatePreferences(preferences.copy(defaultMarginMode = margin))
                            },
                            fontSize = 12.5.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }
        }

        item {
            SettingsGroup(title = "Ekspor PDF") {
                SettingsSegmentedRow(
                    label = "Kualitas default",
                    control = {
                        PaperSegmentedControl(
                            items = QualityTier.entries,
                            selected = preferences.defaultQualityTier,
                            label = { it.title },
                            onSelect = { tier ->
                                onUpdatePreferences(preferences.copy(defaultQualityTier = tier))
                            },
                            fontSize = 12.5.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                SettingsDivider()

                SettingsRow(
                    label = "Kosongkan draf otomatis",
                    subtitle = "Setelah PDF berhasil disimpan",
                    trailing = {
                        PaperSwitch(
                            checked = preferences.autoClearDraftAfterExport,
                            onCheckedChange = { checked ->
                                onUpdatePreferences(preferences.copy(autoClearDraftAfterExport = checked))
                            }
                        )
                    }
                )

                SettingsDivider()

                SettingsRow(
                    label = "Lindungi pratinjau aplikasi",
                    subtitle = "Sembunyikan dokumen di layar aplikasi terbaru",
                    trailing = {
                        PaperSwitch(
                            checked = preferences.protectRecentAppsPreview,
                            onCheckedChange = { checked ->
                                onUpdatePreferences(preferences.copy(protectRecentAppsPreview = checked))
                            }
                        )
                    }
                )
            }
        }

        item {
            SettingsGroup(title = "Penyimpanan") {
                SettingsRow(
                    label = "Folder simpan default",
                    subtitle = customFolderDisplayPath,
                    trailing = {
                        SmallRowButton(text = "Ubah", onClick = onChangeSafFolderClick)
                    }
                )

                SettingsDivider()

                SettingsRow(
                    label = "Cache sementara",
                    subtitle = "${StorageHelper.formatFileSize(cacheSizeBytes)} · pratinjau & draf",
                    trailing = {
                        SmallRowButton(text = "Bersihkan", onClick = onRequestClearCache)
                    }
                )

                if (recentCount > 0) {
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRequestClearHistory() }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hapus riwayat ($recentCount)",
                            fontFamily = PlusJakartaSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Crimson
                        )
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = Crimson,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup(title = "Tentang") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_scan2pdf_badge),
                        contentDescription = "Logo Scan2PDF",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column {
                        Text(
                            text = "Scan2PDF",
                            fontFamily = PlusJakartaSans,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pemindai dokumen ke PDF. Semua file diproses dan disimpan lokal di perangkat.",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MutedInk
                        )
                    }
                }

                SettingsDivider()

                SettingsRow(
                    label = "Versi aplikasi",
                    trailing = {
                        MonoText(
                            text = APP_VERSION,
                            fontSize = 12.sp,
                            color = MutedInk,
                            letterSpacing = 0.2.sp
                        )
                    }
                )

                SettingsDivider()

                SettingsRow(
                    label = "Batas halaman",
                    trailing = {
                        MonoText(
                            text = "Maks. 80 / PDF",
                            fontSize = 12.sp,
                            color = MutedInk,
                            letterSpacing = 0.2.sp
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PaperGroupHeader(title = title)
        PaperPanel(content = content)
    }
}

@Composable
private fun SettingsSegmentedRow(
    label: String,
    subtitle: String? = null,
    control: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                fontFamily = PlusJakartaSans,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                letterSpacing = (-0.1).sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MutedInk
                )
            }
        }
        control()
    }
}

@Composable
private fun SettingsRow(
    label: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontFamily = PlusJakartaSans,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                letterSpacing = (-0.1).sp
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        trailing()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = Hairline, thickness = 1.dp)
}

@Composable
private fun SmallRowButton(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, HairlineStrong)
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSans,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = InkSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun FilterTile(
    mode: FilterMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when (mode) {
        FilterMode.ORIGINAL -> Color(0xFF9C9490)
        FilterMode.MAGIC_COLOR -> Crimson
        FilterMode.GRAYSCALE -> Color(0xFF57534E)
        FilterMode.BLACK_WHITE -> Color(0xFF1C1917)
    }
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(6.dp),
        color = if (selected) CrimsonSoft else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) Crimson else Hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = mode.label,
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) CrimsonDeepColor else InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val CrimsonDeepColor = Color(0xFF8A0F14)
