package com.wiliarta.scan2pdf.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.wiliarta.scan2pdf.domain.ImageOps
import com.wiliarta.scan2pdf.model.PointNorm
import com.wiliarta.scan2pdf.model.ScannedPage
import com.wiliarta.scan2pdf.ui.theme.EmeraldSuccess
import com.wiliarta.scan2pdf.ui.theme.IbmPlexMono
import com.wiliarta.scan2pdf.ui.theme.PlusJakartaSans
import com.wiliarta.scan2pdf.ui.theme.WarningOrange
import kotlin.math.hypot
import kotlin.math.roundToInt

private val CropBackground = Color(0xFF15110E)
private val CropStageGlow = Color(0xFF2A241E)
private val CropReset = Color(0xFFFFB4B8)

/**
 * Layar 06A: potong sudut dokumen.
 * Kanvas gelap penuh, empat titik sudut yang bisa digeser, kaca pembesar
 * piksel, dan satu aksi terapkan di bawah. Menutup lewat X atau tombol back.
 */
@Composable
fun CropCornerDialog(
    page: ScannedPage,
    onDismiss: () -> Unit,
    onApplyCrop: (List<PointNorm>) -> Unit
) {
    var corners by remember(page.id) { mutableStateOf(page.corners) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var activeCornerIndex by remember { mutableIntStateOf(-1) }

    val isValidQuad = remember(corners) { ImageOps.isValidConvexQuad(corners) }

    val imageBitmap = rememberAsyncImageBitmap(
        filePath = page.sourcePath,
        inSampleSize = 1,
        maxDimensionPx = 1600
    )

    val imageAspectRatio = remember(imageBitmap) {
        if (imageBitmap != null && imageBitmap.height > 0) {
            (imageBitmap.width.toFloat() / imageBitmap.height.toFloat()).coerceIn(0.4f, 1.8f)
        } else {
            0.75f
        }
    }

    CropStatusBarAppearance()
    BackHandler(onBack = onDismiss)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(18f)
            .background(CropBackground)
            .systemBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Potong sudut",
                    fontFamily = PlusJakartaSans,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Geser titik ke tiap sudut kertas",
                    fontFamily = IbmPlexMono,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    letterSpacing = 0.15.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { corners = ScannedPage.fullCorners() }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reset",
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CropReset
                )
            }
        }

        // Panggung gelap dengan lembar dokumen dan bingkai potong.
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(CropStageGlow, CropBackground)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetWidth = minOf(maxWidth, maxHeight * imageAspectRatio)
            val targetHeight = targetWidth / imageAspectRatio

            Box(
                modifier = Modifier
                    .size(width = targetWidth, height = targetHeight)
                    .shadow(18.dp, RectangleShape)
                    .background(Color(0xFFFFFDF7))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { touchOffset ->
                                val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                var bestIdx = -1
                                var minDist = Float.MAX_VALUE
                                corners.forEachIndexed { index, pt ->
                                    val px = pt.x * w
                                    val py = pt.y * h
                                    val d = hypot(touchOffset.x - px, touchOffset.y - py)
                                    if (d < minDist && d < 120f) {
                                        minDist = d
                                        bestIdx = index
                                    }
                                }
                                activeCornerIndex = bestIdx
                            },
                            onDragEnd = { activeCornerIndex = -1 },
                            onDragCancel = { activeCornerIndex = -1 },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val idx = activeCornerIndex
                                if (idx in 0..3) {
                                    val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                    val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                    val current = corners[idx]
                                    val nextX = (current.x + dragAmount.x / w).coerceIn(0.0f, 1.0f)
                                    val nextY = (current.y + dragAmount.y / h).coerceIn(0.0f, 1.0f)
                                    val updated = corners.toMutableList()
                                    updated[idx] = PointNorm(nextX, nextY)
                                    corners = updated
                                }
                            }
                        )
                    }
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Gambar halaman",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                val quadColor = if (isValidQuad) EmeraldSuccess else WarningOrange

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Grid 3×3 tipis khas layar potong kertas.
                    repeat(2) { index ->
                        val fraction = (index + 1) / 3f
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(w * fraction, 0f),
                            end = Offset(w * fraction, h),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(0f, h * fraction),
                            end = Offset(w, h * fraction),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    if (corners.size == 4) {
                        val p0 = Offset(corners[0].x * w, corners[0].y * h)
                        val p1 = Offset(corners[1].x * w, corners[1].y * h)
                        val p2 = Offset(corners[2].x * w, corners[2].y * h)
                        val p3 = Offset(corners[3].x * w, corners[3].y * h)

                        val quadPath = Path().apply {
                            moveTo(p0.x, p0.y)
                            lineTo(p1.x, p1.y)
                            lineTo(p2.x, p2.y)
                            lineTo(p3.x, p3.y)
                            close()
                        }

                        drawPath(
                            path = quadPath,
                            color = quadColor.copy(alpha = 0.14f)
                        )
                        drawPath(
                            path = quadPath,
                            color = quadColor,
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        val padPx = 11.dp.toPx()
                        val minHandleX = padPx.coerceAtMost(w * 0.5f)
                        val maxHandleX = (w - padPx).coerceAtLeast(w * 0.5f)
                        val minHandleY = padPx.coerceAtMost(h * 0.5f)
                        val maxHandleY = (h - padPx).coerceAtLeast(h * 0.5f)

                        listOf(p0, p1, p2, p3).forEachIndexed { idx, pt ->
                            val isDragging = idx == activeCornerIndex
                            val handleCenter = Offset(
                                x = pt.x.coerceIn(minHandleX, maxHandleX),
                                y = pt.y.coerceIn(minHandleY, maxHandleY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = if (isDragging) 13.dp.toPx() else 10.dp.toPx(),
                                center = handleCenter
                            )
                            drawCircle(
                                color = quadColor,
                                radius = if (isDragging) 8.5.dp.toPx() else 6.5.dp.toPx(),
                                center = handleCenter
                            )
                        }

                        // Kaca pembesar 2.8x berisi potongan piksel sudut kertas asli.
                        if (activeCornerIndex in 0..3 && imageBitmap != null) {
                            val activeNorm = corners[activeCornerIndex]
                            val activePx = Offset(activeNorm.x * w, activeNorm.y * h)
                            val loupeRadius = 38.dp.toPx()
                            val margin = 12.dp.toPx()

                            val placeRight = activePx.x < w * 0.5f
                            val loupeCenter = Offset(
                                x = if (placeRight) w - loupeRadius - margin else loupeRadius + margin,
                                y = loupeRadius + margin
                            )

                            val loupePath = Path().apply {
                                addOval(
                                    Rect(
                                        left = loupeCenter.x - loupeRadius,
                                        top = loupeCenter.y - loupeRadius,
                                        right = loupeCenter.x + loupeRadius,
                                        bottom = loupeCenter.y + loupeRadius
                                    )
                                )
                            }

                            clipPath(loupePath) {
                                drawRect(color = CropBackground)

                                val imgW = imageBitmap.width
                                val imgH = imageBitmap.height
                                val sampleHalfW = (imgW / 5.6f).roundToInt().coerceIn(24, imgW / 2)
                                val sampleHalfH = (imgH / 5.6f).roundToInt().coerceIn(24, imgH / 2)
                                val centerSrcX = (activeNorm.x * imgW).roundToInt()
                                val centerSrcY = (activeNorm.y * imgH).roundToInt()

                                val srcLeft = (centerSrcX - sampleHalfW).coerceIn(0, (imgW - sampleHalfW * 2).coerceAtLeast(0))
                                val srcTop = (centerSrcY - sampleHalfH).coerceIn(0, (imgH - sampleHalfH * 2).coerceAtLeast(0))
                                val srcW = (sampleHalfW * 2).coerceAtMost(imgW - srcLeft).coerceAtLeast(1)
                                val srcH = (sampleHalfH * 2).coerceAtMost(imgH - srcTop).coerceAtLeast(1)

                                drawImage(
                                    image = imageBitmap,
                                    srcOffset = IntOffset(srcLeft, srcTop),
                                    srcSize = IntSize(srcW, srcH),
                                    dstOffset = IntOffset(
                                        (loupeCenter.x - loupeRadius).roundToInt(),
                                        (loupeCenter.y - loupeRadius).roundToInt()
                                    ),
                                    dstSize = IntSize(
                                        (loupeRadius * 2f).roundToInt(),
                                        (loupeRadius * 2f).roundToInt()
                                    )
                                )
                            }

                            drawCircle(
                                color = quadColor,
                                radius = loupeRadius,
                                center = loupeCenter,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(loupeCenter.x - 16.dp.toPx(), loupeCenter.y),
                                end = Offset(loupeCenter.x + 16.dp.toPx(), loupeCenter.y),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(loupeCenter.x, loupeCenter.y - 16.dp.toPx()),
                                end = Offset(loupeCenter.x, loupeCenter.y + 16.dp.toPx()),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            drawCircle(
                                color = EmeraldSuccess,
                                radius = 3.5.dp.toPx(),
                                center = loupeCenter
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isValidQuad) {
                    "Pastikan garis sudut tidak menyilang."
                } else {
                    "Garis bersilangan — geser titik agar rapi."
                },
                fontFamily = IbmPlexMono,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = if (isValidQuad) Color.White.copy(alpha = 0.65f) else WarningOrange,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            PaperButton(
                text = "Terapkan",
                onClick = { onApplyCrop(corners) },
                style = PaperButtonStyle.Red,
                icon = Icons.Default.Check,
                enabled = isValidQuad,
                fillWidth = true
            )
        }
    }
}

/**
 * Status bar putih di atas panggung gelap, dikembalikan saat layar ditutup.
 */
@Composable
private fun CropStatusBarAppearance() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = true
            controller?.isAppearanceLightNavigationBars = true
        }
    }
}
