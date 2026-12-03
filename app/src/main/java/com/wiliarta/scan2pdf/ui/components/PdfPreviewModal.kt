package com.wiliarta.scan2pdf.ui.components

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.wiliarta.scan2pdf.model.FilterMode
import com.wiliarta.scan2pdf.model.ScannedPage
import com.wiliarta.scan2pdf.ui.theme.IosDarkCanvas
import com.wiliarta.scan2pdf.ui.theme.IosDarkSurface
import com.wiliarta.scan2pdf.ui.theme.PureWhiteSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Modal 02: Pratinjau Dokumen & Zoom 4x Terpadu (1 Modal untuk Editor, Ekspor, Beranda, & Sukses)
 * - Mode PDF: merender berkas PDF via PdfRenderer dan menampilkan tombol [↗] Buka di Aplikasi Lain
 * - Mode Draf: menampilkan gambar halaman draf langsung dengan navigasi halaman
 * - Dilengkapi tombol cepat 1.0x | 2.5x | 4.0x dan cubit/geser layar (pinch-to-zoom)
 */
@Composable
fun PdfPreviewModal(
    pdfFilePath: String? = null,
    draftPages: List<ScannedPage>? = null,
    initialPageIndex: Int = 0,
    onOpenExternalClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isDraftMode = !draftPages.isNullOrEmpty()
    val safeInitial = if (isDraftMode) {
        initialPageIndex.coerceIn(0, (draftPages?.size ?: 1) - 1)
    } else {
        0
    }

    var currentPageIndex by remember(pdfFilePath, draftPages, safeInitial) {
        mutableIntStateOf(safeInitial)
    }
    var pdfTotalPages by remember(pdfFilePath) { mutableIntStateOf(1) }
    var pdfRenderedBitmap by remember(pdfFilePath) { mutableStateOf<Bitmap?>(null) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    if (!isDraftMode && !pdfFilePath.isNullOrBlank()) {
        LaunchedEffect(pdfFilePath, currentPageIndex) {
            val result = withContext(Dispatchers.IO) {
                val file = File(pdfFilePath)
                if (!file.exists()) return@withContext null
                var descriptor: ParcelFileDescriptor? = null
                var renderer: PdfRenderer? = null
                try {
                    descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    renderer = PdfRenderer(descriptor)
                    val count = renderer.pageCount.coerceAtLeast(1)
                    val safeIndex = currentPageIndex.coerceIn(0, count - 1)
                    val bmp = renderer.openPage(safeIndex).use { page ->
                        val renderW = (page.width * 2).coerceIn(600, 1400)
                        val renderH = (page.height * 2).coerceIn(800, 1980)
                        val targetBitmap = try {
                            Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                        } catch (_: OutOfMemoryError) {
                            BitmapMemoryCache.clear()
                            Bitmap.createBitmap(
                                page.width.coerceAtLeast(300),
                                page.height.coerceAtLeast(400),
                                Bitmap.Config.ARGB_8888
                            )
                        }
                        targetBitmap.apply {
                            eraseColor(AndroidColor.WHITE)
                            page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                    count to bmp
                } catch (_: Exception) {
                    null
                } finally {
                    try {
                        renderer?.close()
                        descriptor?.close()
                    } catch (_: Exception) {
                    }
                }
            }
            if (result != null) {
                pdfTotalPages = result.first
                pdfRenderedBitmap = result.second
            }
        }
    }

    val totalPages = if (isDraftMode) draftPages!!.size else pdfTotalPages
    val activeDraftPage = if (isDraftMode) draftPages!!.getOrNull(currentPageIndex.coerceIn(0, draftPages.lastIndex)) else null

    val draftBitmap = if (isDraftMode) {
        rememberAsyncImageBitmap(
            filePath = activeDraftPage?.processedPath,
            inSampleSize = 1,
            maxDimensionPx = 1600
        )
    } else null

    val displayImageBitmap = if (isDraftMode) draftBitmap else pdfRenderedBitmap?.asImageBitmap()
    val draftColorFilter = remember(activeDraftPage?.processedPath, activeDraftPage?.filterMode) {
        if (!isDraftMode || activeDraftPage == null) {
            null
        } else {
            val baked = activeDraftPage.processedPath.contains("_${activeDraftPage.filterMode.name}_")
            if (baked) null else previewColorFilter(activeDraftPage.filterMode)
        }
    }

    BackHandler(onBack = onDismiss)

    DisposableEffect(pdfRenderedBitmap) {
        val currentBitmap = pdfRenderedBitmap
        onDispose {
            currentBitmap?.let {
                if (!it.isRecycled) it.recycle()
            }
        }
    }

    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: true
        val prevLightNav = controller?.isAppearanceLightNavigationBars ?: true
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLightStatus
            controller?.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f)
            .background(IosDarkCanvas)
            .pointerInput(Unit) {}
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Gelap Bersih & Simetris
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = IosDarkSurface,
                    border = BorderStroke(1.dp, Color(0xFF3F3A38)),
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = PureWhiteSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = if (totalPages > 1) "${currentPageIndex + 1} / $totalPages" else "Pratinjau",
                    color = PureWhiteSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                )

                if (!isDraftMode && onOpenExternalClick != null) {
                    Surface(
                        shape = CircleShape,
                        color = IosDarkSurface,
                        border = BorderStroke(1.dp, Color(0xFF3F3A38)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = onOpenExternalClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Buka di aplikasi lain",
                                tint = PureWhiteSurface,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(38.dp))
                }
            }

            // Kanvas Tengah Pinch-to-Zoom (1x - 4x) & Double-Tap (1.0x <-> 2.5x)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoomScale > 1.2f) {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    zoomScale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (zoomScale * zoom).coerceIn(1f, 4f)
                            zoomScale = newScale
                            panOffset = if (newScale > 1.02f) {
                                Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-1200f * newScale, 1200f * newScale),
                                    y = (panOffset.y + pan.y).coerceIn(-1600f * newScale, 1600f * newScale)
                                )
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (displayImageBitmap != null) {
                    Image(
                        bitmap = displayImageBitmap,
                        contentDescription = "Halaman ${currentPageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = draftColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            )
                    )
                } else {
                    Text(
                        text = "Memuat...",
                        color = Color(0xFFA8A29E),
                        fontSize = 13.sp
                    )
                }
            }

            // Footer Navigasi Kapsul (Hanya tampil jika lebih dari 1 halaman)
            if (totalPages > 1) {
                val hasPrev = currentPageIndex > 0
                val hasNext = currentPageIndex < totalPages - 1

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IosDarkSurface,
                        border = BorderStroke(1.dp, Color(0xFF3F3A38)),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    currentPageIndex--
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                },
                                enabled = hasPrev,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = "Sebelumnya",
                                    tint = if (hasPrev) PureWhiteSurface else Color(0xFF57534E),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Text(
                                text = "Halaman ${currentPageIndex + 1} dari $totalPages",
                                color = PureWhiteSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            IconButton(
                                onClick = {
                                    currentPageIndex++
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                },
                                enabled = hasNext,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Berikutnya",
                                    tint = if (hasNext) PureWhiteSurface else Color(0xFF57534E),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(12.dp)
                )
            }
        }
    }
}

private fun previewColorFilter(filterMode: FilterMode?): ColorFilter? {
    return when (filterMode) {
        FilterMode.GRAYSCALE -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        FilterMode.MAGIC_COLOR -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.35f) })
        FilterMode.BLACK_WHITE -> {
            val cm = ColorMatrix().apply { setToSaturation(0f) }
            val contrast = ColorMatrix(
                floatArrayOf(
                    2.2f, 0f, 0f, 0f, -140f,
                    0f, 2.2f, 0f, 0f, -140f,
                    0f, 0f, 2.2f, 0f, -140f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.timesAssign(contrast)
            ColorFilter.colorMatrix(cm)
        }
        else -> null
    }
}
