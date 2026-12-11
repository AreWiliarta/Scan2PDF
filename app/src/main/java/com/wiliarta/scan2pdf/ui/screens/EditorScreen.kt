package com.wiliarta.scan2pdf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CropOriginal
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.wiliarta.scan2pdf.model.FilterMode
import com.wiliarta.scan2pdf.model.MarginMode
import com.wiliarta.scan2pdf.model.PaperFormat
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
import com.wiliarta.scan2pdf.ui.components.PaperSegmentedControl
import com.wiliarta.scan2pdf.ui.components.StatusBarAppearance
import com.wiliarta.scan2pdf.ui.components.rememberAsyncImageBitmap
import com.wiliarta.scan2pdf.ui.theme.CanvasPaper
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
import kotlinx.coroutines.delay

/**
 * Layar 3: Editor dokumen dengan kanvas fokus, filmstrip, dan mode kisi.
 * Satu aksi merah di header: Lanjut PDF.
 */
@Composable
fun EditorScreen(
    draftTitle: String,
    pages: List<ScannedPage>,
    selectedPageId: String?,
    canUndo: Boolean,
    statusMessage: String?,
    isStatusUndoable: Boolean = false,
    statusEventId: Long = 0L,
    paperFormat: PaperFormat = PaperFormat.A4,
    marginMode: MarginMode = MarginMode.WITH_MARGIN,
    onDismissStatusMessage: () -> Unit = {},
    onPaperFormatChange: (PaperFormat) -> Unit = {},
    onMarginModeChange: (MarginMode) -> Unit = {},
    onBackClick: () -> Unit,
    onProceedExportClick: () -> Unit,
    onSelectPage: (String) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onDeletePage: (String) -> Unit,
    onUndoClick: () -> Unit,
    onOpenCropClick: () -> Unit,
    onRotate90Click: () -> Unit,
    onApplyFilter: (FilterMode) -> Unit,
    onApplyFilterToAll: (FilterMode) -> Unit = {},
    onAddPageCameraClick: () -> Unit,
    onAddPageGalleryClick: () -> Unit = {},
    onRenameDraftTitle: (String) -> Unit = {},
    onOpenZoomPreviewClick: (Int) -> Unit = {}
) {
    val selectedPage = remember(pages, selectedPageId) {
        pages.find { it.id == selectedPageId } ?: pages.firstOrNull()
    }
    val selectedPageIndex = remember(pages, selectedPage) {
        pages.indexOfFirst { it.id == selectedPage?.id }.coerceAtLeast(0)
    }

    var isFocusedViewMode by remember { mutableStateOf(true) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var editingTitleText by remember { mutableStateOf("") }
    var showAddSourceSheet by remember { mutableStateOf(false) }
    var showLayoutSheet by remember { mutableStateOf(false) }
    var deleteConfirmTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }

    fun requestDeletePage(pageId: String, pageNumber: Int) {
        if (pages.size <= 1) {
            deleteConfirmTarget = pageId to pageNumber
        } else {
            onDeletePage(pageId)
        }
    }

    LaunchedEffect(statusMessage, statusEventId) {
        if (!statusMessage.isNullOrBlank()) {
            delay(5000L)
            onDismissStatusMessage()
        }
    }

    StatusBarAppearance(lightIcons = false)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperBackground)
                .statusBarsPadding()
        ) {
            EditorTopBar(
                draftTitle = draftTitle,
                pageCount = pages.size,
                isFocusedViewMode = isFocusedViewMode,
                canUndo = canUndo,
                onBackClick = onBackClick,
                onToggleViewMode = { isFocusedViewMode = !isFocusedViewMode },
                onUndoClick = onUndoClick,
                onProceedExportClick = onProceedExportClick,
                onTitleClick = {
                    editingTitleText = draftTitle.removeSuffix(".pdf")
                    showRenameDialog = true
                }
            )

            FilterChipRow(
                activeFilter = selectedPage?.filterMode ?: FilterMode.ORIGINAL,
                onApplyFilter = onApplyFilter
            )

            EditorMetaRow(
                pageNumber = selectedPageIndex + 1,
                pageCount = pages.size,
                paperFormat = paperFormat,
                marginMode = marginMode,
                showPageCounter = isFocusedViewMode,
                onApplyFilterToAll = {
                    onApplyFilterToAll(selectedPage?.filterMode ?: FilterMode.ORIGINAL)
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isFocusedViewMode) {
                    FocusCanvas(
                        page = selectedPage,
                        paperFormat = paperFormat,
                        marginMode = marginMode,
                        onOpenZoomPreviewClick = { onOpenZoomPreviewClick(selectedPageIndex) }
                    )
                } else {
                    PageGrid(
                        pages = pages,
                        selectedPageId = selectedPage?.id,
                        onSelectPage = { page ->
                            onSelectPage(page.id)
                            isFocusedViewMode = true
                        },
                        onMovePage = onMovePage,
                        onAddPageClick = { showAddSourceSheet = true }
                    )
                }

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Ink,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                horizontal = 16.dp,
                                vertical = if (isFocusedViewMode) 12.dp else 12.dp
                            )
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusMessage,
                                fontFamily = PlusJakartaSans,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (canUndo && isStatusUndoable) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Urungkan",
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFCA5A5),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onUndoClick() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isFocusedViewMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperSurface)
                        .navigationBarsPadding()
                ) {
                    FilmStrip(
                        pages = pages,
                        selectedPageId = selectedPage?.id,
                        selectedPageIndex = selectedPageIndex,
                        onSelectPage = onSelectPage,
                        onMovePage = onMovePage,
                        onAddPageClick = { showAddSourceSheet = true }
                    )
                    EditorToolbar(
                        showCrop = selectedPage?.isPreCroppedByAi != true,
                        showReorder = pages.size > 1,
                        onOpenCropClick = onOpenCropClick,
                        onRotate90Click = onRotate90Click,
                        onOpenLayoutClick = { showLayoutSheet = true },
                        onToggleReorderClick = { isFocusedViewMode = false },
                        onDeleteClick = {
                            if (selectedPage != null) {
                                requestDeletePage(selectedPage.id, selectedPageIndex + 1)
                            }
                        }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperSurface)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = Hairline, thickness = 1.dp)
                    Text(
                        text = "Tahan & geser atau pakai panah untuk ubah urutan.",
                        fontFamily = IbmPlexMono,
                        fontSize = 11.sp,
                        color = MutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (showLayoutSheet) {
            LayoutSheet(
                paperFormat = paperFormat,
                marginMode = marginMode,
                onPaperFormatChange = onPaperFormatChange,
                onMarginModeChange = onMarginModeChange,
                onDismiss = { showLayoutSheet = false }
            )
        }

        if (showAddSourceSheet) {
            IosActionSheetDialog(
                title = "Tambah halaman",
                subtitle = null,
                options = listOf(
                    IosActionSheetOption(
                        label = "Kamera",
                        icon = Icons.Outlined.CameraAlt,
                        onClick = {
                            showAddSourceSheet = false
                            onAddPageCameraClick()
                        }
                    ),
                    IosActionSheetOption(
                        label = "Pilih dari galeri",
                        icon = Icons.Outlined.PhotoLibrary,
                        onClick = {
                            showAddSourceSheet = false
                            onAddPageGalleryClick()
                        }
                    )
                ),
                onDismiss = { showAddSourceSheet = false }
            )
        }

        if (showRenameDialog) {
            IosRenameDialog(
                title = "Ubah nama dokumen",
                currentValue = editingTitleText,
                onValueChange = { editingTitleText = it },
                onConfirm = {
                    val trimmed = editingTitleText.trim()
                    if (trimmed.isNotBlank()) {
                        onRenameDraftTitle(trimmed)
                    }
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false }
            )
        }

        val confirmTarget = deleteConfirmTarget
        if (confirmTarget != null) {
            IosConfirmAlertDialog(
                title = "Hapus halaman terakhir?",
                message = "Draf akan dihapus dan tampilan kembali ke Beranda.",
                confirmText = "Hapus",
                cancelText = "Batal",
                isDestructive = true,
                onConfirm = {
                    onDeletePage(confirmTarget.first)
                    deleteConfirmTarget = null
                },
                onDismiss = { deleteConfirmTarget = null }
            )
        }
    }
}

// ============================================================================
// Header, filter, metadata
// ============================================================================

@Composable
private fun EditorTopBar(
    draftTitle: String,
    pageCount: Int,
    isFocusedViewMode: Boolean,
    canUndo: Boolean,
    onBackClick: () -> Unit,
    onToggleViewMode: () -> Unit,
    onUndoClick: () -> Unit,
    onProceedExportClick: () -> Unit,
    onTitleClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onBackClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = "Kembali ke Beranda",
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onTitleClick() }
                    .padding(horizontal = 2.dp, vertical = 1.dp)
            ) {
                Text(
                    text = draftTitle.removeSuffix(".pdf"),
                    fontFamily = PlusJakartaSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                MonoText(
                    text = "$pageCount halaman · tersimpan otomatis",
                    fontSize = 11.sp,
                    letterSpacing = 0.1.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onToggleViewMode() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFocusedViewMode) Icons.Outlined.GridView else Icons.Outlined.CropOriginal,
                    contentDescription = if (isFocusedViewMode) "Tampilan kisi" else "Tampilan fokus",
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = canUndo) { onUndoClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Urungkan",
                    tint = if (canUndo) InkSecondary else MutedInk.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }

            PaperButton(
                text = "Ekspor",
                onClick = onProceedExportClick,
                style = PaperButtonStyle.Red,
                small = true
            )
        }
        HorizontalDivider(color = Hairline, thickness = 1.dp)
    }
}

@Composable
private fun FilterChipRow(
    activeFilter: FilterMode,
    onApplyFilter: (FilterMode) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentPadding = PaddingValues(horizontal = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(FilterMode.entries) { mode ->
            val isSelected = mode == activeFilter
            val dotColor = when (mode) {
                FilterMode.ORIGINAL -> Color(0xFF9C9490)
                FilterMode.MAGIC_COLOR -> Crimson
                FilterMode.GRAYSCALE -> Color(0xFF57534E)
                FilterMode.BLACK_WHITE -> Color(0xFF1C1917)
            }
            Surface(
                onClick = { onApplyFilter(mode) },
                shape = CircleShape,
                color = if (isSelected) Ink else PaperSurface,
                border = BorderStroke(1.dp, if (isSelected) Ink else Hairline),
                modifier = Modifier.heightIn(min = 34.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color.White else dotColor)
                    )
                    Text(
                        text = mode.label,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else InkSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorMetaRow(
    pageNumber: Int,
    pageCount: Int,
    paperFormat: PaperFormat,
    marginMode: MarginMode,
    showPageCounter: Boolean,
    onApplyFilterToAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showPageCounter) {
                MonoText(
                    text = "HAL $pageNumber / $pageCount",
                    fontSize = 11.sp,
                    letterSpacing = 0.2.sp
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFFEDE5D9)
            ) {
                Text(
                    text = "${paperFormat.label} · ${marginMode.label}",
                    fontFamily = IbmPlexMono,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "Terapkan ke semua",
            fontFamily = PlusJakartaSans,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Crimson,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable { onApplyFilterToAll() }
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )
    }
}

// ============================================================================
// Kanvas fokus
// ============================================================================

@Composable
private fun FocusCanvas(
    page: ScannedPage?,
    paperFormat: PaperFormat,
    marginMode: MarginMode,
    onOpenZoomPreviewClick: () -> Unit
) {
    val bitmap = rememberAsyncImageBitmap(
        filePath = page?.processedPath,
        inSampleSize = 2,
        maxDimensionPx = 1280
    )
    val aspect = if (paperFormat == PaperFormat.A4) {
        210f / 297f
    } else if (bitmap != null && bitmap.height > 0) {
        bitmap.width.toFloat() / bitmap.height.toFloat()
    } else {
        0.75f
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 11.dp, end = 11.dp, top = 7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(CanvasPaper)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 22.dp.toPx()
            val stroke = 1.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = Ink.copy(alpha = 0.035f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = stroke
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Ink.copy(alpha = 0.035f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = stroke
                )
                y += step
            }
        }

        val maxPaperWidth = maxWidth * 0.82f
        val maxPaperHeight = maxHeight * 0.92f
        val paperWidth = minOf(maxPaperWidth, maxPaperHeight * aspect)
        val paperHeight = paperWidth / aspect

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(paperWidth, paperHeight)
                .shadow(14.dp)
                .background(Color(0xFFFFFDF7))
                .clickable { onOpenZoomPreviewClick() }
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Pratinjau halaman",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (marginMode == MarginMode.WITH_MARGIN) 10.dp else 0.dp)
                )
            } else {
                PageMiniature(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

// ============================================================================
// Mode kisi
// ============================================================================

@Composable
private fun PageGrid(
    pages: List<ScannedPage>,
    selectedPageId: String?,
    onSelectPage: (ScannedPage) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onAddPageClick: () -> Unit
) {
    val gridState = rememberLazyGridState()
    var draggingPageId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val currentPages by rememberUpdatedState(pages)
    val currentOnMovePage by rememberUpdatedState(onMovePage)
    val haptics = LocalHapticFeedback.current

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 11.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        itemsIndexed(
            items = pages,
            key = { _, page -> page.id }
        ) { index, page ->
            val isSelected = page.id == selectedPageId
            val isDragging = draggingPageId == page.id
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer {
                        if (isDragging) {
                            translationX = dragOffset.x
                            translationY = dragOffset.y
                            scaleX = 1.04f
                            scaleY = 1.04f
                        }
                    }
                    .clip(RoundedCornerShape(4.dp))
                    .background(PaperSurface)
                    .border(
                        width = if (isSelected || isDragging) 1.5.dp else 1.dp,
                        color = if (isSelected || isDragging) Crimson else Hairline,
                        shape = RoundedCornerShape(4.dp)
                    )
                    .pointerInput(page.id) {
                        var virtualIndex = -1
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                val idx = currentPages.indexOfFirst { it.id == page.id }
                                if (idx >= 0) {
                                    virtualIndex = idx
                                    draggingPageId = page.id
                                    dragOffset = Offset.Zero
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (virtualIndex !in currentPages.indices) return@detectDragGesturesAfterLongPress
                                dragOffset += dragAmount
                                val draggedInfo = gridState.layoutInfo.visibleItemsInfo
                                    .find { it.index == virtualIndex } ?: return@detectDragGesturesAfterLongPress
                                val centerX = draggedInfo.offset.x + draggedInfo.size.width / 2f + dragOffset.x
                                val centerY = draggedInfo.offset.y + draggedInfo.size.height / 2f + dragOffset.y
                                val targetInfo = gridState.layoutInfo.visibleItemsInfo.find { info ->
                                    info.index in currentPages.indices &&
                                        info.index != virtualIndex &&
                                        centerX in info.offset.x.toFloat()..(info.offset.x + info.size.width).toFloat() &&
                                        centerY in info.offset.y.toFloat()..(info.offset.y + info.size.height).toFloat()
                                }
                                if (targetInfo != null) {
                                    val dx = (targetInfo.offset.x - draggedInfo.offset.x).toFloat()
                                    val dy = (targetInfo.offset.y - draggedInfo.offset.y).toFloat()
                                    currentOnMovePage(virtualIndex, targetInfo.index)
                                    virtualIndex = targetInfo.index
                                    dragOffset = Offset(dragOffset.x - dx, dragOffset.y - dy)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                draggingPageId = null
                                dragOffset = Offset.Zero
                                virtualIndex = -1
                            },
                            onDragCancel = {
                                draggingPageId = null
                                dragOffset = Offset.Zero
                                virtualIndex = -1
                            }
                        )
                    }
                    .clickable { onSelectPage(page) }
                    .padding(5.dp)
            ) {
                PageThumbnail(
                    filePath = page.processedPath,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f),
                    inSampleSize = 8,
                    showPhoto = index % 3 == 0
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isSelected) Crimson else Ink)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${index + 1}",
                        fontFamily = IbmPlexMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MoveArrow(
                        text = "‹",
                        enabled = index > 0,
                        onClick = { onMovePage(index, index - 1) }
                    )
                    MoveArrow(
                        text = "›",
                        enabled = index < pages.lastIndex,
                        onClick = { onMovePage(index, index + 1) }
                    )
                }
            }
        }

        item(key = "add_page") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(PaperSurface.copy(alpha = 0.4f))
                    .drawBehind {
                        drawRoundRect(
                            color = HairlineStrong,
                            cornerRadius = CornerRadius(2.dp.toPx()),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 3.dp.toPx())
                                )
                            )
                        )
                    }
                    .clickable { onAddPageClick() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tambah halaman",
                        tint = MutedInk,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Tambah halaman",
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun MoveArrow(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    widthDp: Dp = 30.dp,
    heightDp: Dp = 30.dp
) {
    Box(
        modifier = Modifier
            .size(width = widthDp, height = heightDp)
            .clip(RoundedCornerShape(4.dp))
            .background(PaperSurface.copy(alpha = if (enabled) 0.92f else 0.5f))
            .border(1.dp, Hairline, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSans,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) InkSecondary else MutedInk.copy(alpha = 0.35f),
            modifier = Modifier.padding(bottom = 1.dp)
        )
    }
}

// ============================================================================
// Filmstrip & toolbar
// ============================================================================

@Composable
private fun FilmStrip(
    pages: List<ScannedPage>,
    selectedPageId: String?,
    selectedPageIndex: Int,
    onSelectPage: (String) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onAddPageClick: () -> Unit
) {
    var draggingPageId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val currentPages by rememberUpdatedState(pages)
    val currentOnMovePage by rememberUpdatedState(onMovePage)
    val haptics = LocalHapticFeedback.current
    val stepThresholdPx = with(LocalDensity.current) { 45.dp.toPx() }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = Hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperSurface),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 7.dp),
                contentPadding = PaddingValues(horizontal = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(
                    items = pages,
                    key = { _, page -> page.id }
                ) { index, page ->
                    val isSelected = page.id == selectedPageId
                    val isDragging = draggingPageId == page.id
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 48.dp)
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                if (isDragging) {
                                    translationX = dragOffsetX
                                    scaleX = 1.08f
                                    scaleY = 1.08f
                                }
                            }
                            .clip(RoundedCornerShape(3.dp))
                            .border(
                                width = if (isSelected || isDragging) 1.5.dp else 1.dp,
                                color = if (isSelected || isDragging) Crimson else Hairline,
                                shape = RoundedCornerShape(3.dp)
                            )
                            .padding(1.dp)
                            .pointerInput(page.id) {
                                var virtualIndex = -1
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        val idx = currentPages.indexOfFirst { it.id == page.id }
                                        if (idx >= 0) {
                                            virtualIndex = idx
                                            draggingPageId = page.id
                                            dragOffsetX = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (virtualIndex !in currentPages.indices) return@detectDragGesturesAfterLongPress
                                        dragOffsetX += dragAmount.x
                                        if (dragOffsetX > stepThresholdPx && virtualIndex < currentPages.lastIndex) {
                                            currentOnMovePage(virtualIndex, virtualIndex + 1)
                                            virtualIndex++
                                            dragOffsetX -= stepThresholdPx
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } else if (dragOffsetX < -stepThresholdPx && virtualIndex > 0) {
                                            currentOnMovePage(virtualIndex, virtualIndex - 1)
                                            virtualIndex--
                                            dragOffsetX += stepThresholdPx
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDragEnd = {
                                        draggingPageId = null
                                        dragOffsetX = 0f
                                        virtualIndex = -1
                                    },
                                    onDragCancel = {
                                        draggingPageId = null
                                        dragOffsetX = 0f
                                        virtualIndex = -1
                                    }
                                )
                            }
                            .clickable { onSelectPage(page.id) }
                    ) {
                        PageThumbnail(
                            filePath = page.processedPath,
                            modifier = Modifier.fillMaxSize(),
                            inSampleSize = 8
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSelected) Crimson else Ink.copy(alpha = 0.85f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "${index + 1}",
                                fontFamily = IbmPlexMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                item(key = "add_page_strip") {
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .drawBehind {
                                drawRoundRect(
                                    color = HairlineStrong,
                                    cornerRadius = CornerRadius(3.dp.toPx()),
                                    style = Stroke(
                                        width = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(4.dp.toPx(), 3.dp.toPx())
                                        )
                                    )
                                )
                            }
                            .clickable { onAddPageClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah halaman",
                            tint = MutedInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (pages.size > 1) {
                Row(
                    modifier = Modifier.padding(end = 11.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MoveArrow(
                        text = "‹",
                        enabled = selectedPageIndex > 0,
                        onClick = { onMovePage(selectedPageIndex, selectedPageIndex - 1) },
                        widthDp = 30.dp,
                        heightDp = 36.dp
                    )
                    MoveArrow(
                        text = "›",
                        enabled = selectedPageIndex < pages.lastIndex,
                        onClick = { onMovePage(selectedPageIndex, selectedPageIndex + 1) },
                        widthDp = 30.dp,
                        heightDp = 36.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorToolbar(
    showCrop: Boolean,
    showReorder: Boolean,
    onOpenCropClick: () -> Unit,
    onRotate90Click: () -> Unit,
    onOpenLayoutClick: () -> Unit,
    onToggleReorderClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = Hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .background(PaperSurface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCrop) {
                EditorTool(
                    label = "Potong",
                    icon = Icons.Default.Crop,
                    onClick = onOpenCropClick,
                    modifier = Modifier.weight(1f)
                )
            }
            EditorTool(
                label = "Putar",
                icon = Icons.AutoMirrored.Filled.RotateRight,
                onClick = onRotate90Click,
                modifier = Modifier.weight(1f)
            )
            if (showReorder) {
                EditorTool(
                    label = "Urutkan",
                    icon = Icons.Outlined.SwapHoriz,
                    onClick = onToggleReorderClick,
                    modifier = Modifier.weight(1f)
                )
            }
            EditorTool(
                label = "Tata letak",
                icon = Icons.Outlined.Tune,
                onClick = onOpenLayoutClick,
                modifier = Modifier.weight(1f)
            )
            EditorTool(
                label = "Hapus",
                icon = Icons.Outlined.Delete,
                onClick = onDeleteClick,
                tint = Crimson,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EditorTool(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = InkSecondary
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ============================================================================
// Sheet Tata Letak
// ============================================================================

@Composable
private fun LayoutSheet(
    paperFormat: PaperFormat,
    marginMode: MarginMode,
    onPaperFormatChange: (PaperFormat) -> Unit,
    onMarginModeChange: (MarginMode) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(15f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF17120E).copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            color = PaperSurface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(HairlineStrong)
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = Crimson,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tata letak",
                            fontFamily = PlusJakartaSans,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            letterSpacing = (-0.2).sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        MonoText(
                            text = "Berlaku untuk semua halaman",
                            fontSize = 11.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Hairline, thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))

                MonoText(
                    text = "UKURAN KERTAS",
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaperOptionCard(
                        title = "A4",
                        subtitle = "210 × 297 mm",
                        selected = paperFormat == PaperFormat.A4,
                        landscape = false,
                        onClick = { onPaperFormatChange(PaperFormat.A4) },
                        modifier = Modifier.weight(1f)
                    )
                    PaperOptionCard(
                        title = "Sesuai foto",
                        subtitle = "Ikut rasio foto",
                        selected = paperFormat == PaperFormat.PHOTO,
                        landscape = true,
                        onClick = { onPaperFormatChange(PaperFormat.PHOTO) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Margin",
                            fontFamily = PlusJakartaSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                        Text(
                            text = "Ruang putih di tepi halaman",
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.5.sp,
                            color = MutedInk
                        )
                    }
                    PaperSegmentedControl(
                        items = MarginMode.entries,
                        selected = marginMode,
                        label = { if (it == MarginMode.WITH_MARGIN) "Dengan" else "Tanpa" },
                        onSelect = onMarginModeChange,
                        fontSize = 12.5.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                PaperButton(
                    text = "Terapkan",
                    onClick = onDismiss,
                    style = PaperButtonStyle.Red,
                    fillWidth = true
                )
            }
        }
    }
}

@Composable
private fun PaperOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    landscape: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = if (selected) CrimsonSoft else PaperSurface,
        border = BorderStroke(1.dp, if (selected) Crimson else Hairline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(
                            width = if (landscape) 34.dp else 24.dp,
                            height = if (landscape) 24.dp else 34.dp
                        )
                        .background(Color.White)
                        .border(1.dp, HairlineStrong)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = IbmPlexMono,
                fontSize = 11.sp,
                color = MutedInk,
                maxLines = 1
            )
        }
    }
}
