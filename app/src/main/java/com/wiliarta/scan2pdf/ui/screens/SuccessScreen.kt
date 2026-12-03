package com.wiliarta.scan2pdf.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wiliarta.scan2pdf.domain.StorageHelper
import com.wiliarta.scan2pdf.model.ExportResult
import com.wiliarta.scan2pdf.ui.components.MonoText
import com.wiliarta.scan2pdf.ui.components.PaperButton
import com.wiliarta.scan2pdf.ui.components.PaperButtonStyle
import com.wiliarta.scan2pdf.ui.components.PdfBadge
import com.wiliarta.scan2pdf.ui.components.StatusBarAppearance
import com.wiliarta.scan2pdf.ui.theme.Hairline
import com.wiliarta.scan2pdf.ui.theme.HairlineStrong
import com.wiliarta.scan2pdf.ui.theme.IbmPlexMono
import com.wiliarta.scan2pdf.ui.theme.Ink
import com.wiliarta.scan2pdf.ui.theme.InkSecondary
import com.wiliarta.scan2pdf.ui.theme.MutedInk
import com.wiliarta.scan2pdf.ui.theme.PaperBackground
import com.wiliarta.scan2pdf.ui.theme.PaperSurface
import com.wiliarta.scan2pdf.ui.theme.PlusJakartaSans
import com.wiliarta.scan2pdf.ui.theme.SaveGreen
import com.wiliarta.scan2pdf.ui.theme.SegmentTrack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Layar 05A: PDF berhasil disimpan.
 * Hasil ekspor ditampilkan sebagai benda: tumpukan halaman, nama file,
 * ukuran, dan lokasi. Tiga aksi dengan satu aksi utama berwarna crimson.
 */
@Composable
fun SuccessScreen(
    result: ExportResult,
    onPreviewPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onBackToHomeClick: () -> Unit
) {
    StatusBarAppearance(lightIcons = false)

    val timestampText = remember(result.fileName) {
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID"))
            .format(Date())
            .uppercase(Locale("id", "ID"))
    }
    val sizeText = remember(result.fileSizeBytes) {
        StorageHelper.formatFileSize(result.fileSizeBytes)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBackground)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SaveGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "PDF tersimpan",
                    fontFamily = PlusJakartaSans,
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    letterSpacing = (-0.8).sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${result.pageCount} halaman berhasil digabung.",
                fontFamily = PlusJakartaSans,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = MutedInk
            )

            if (result.externalSaveFailed) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Folder tujuan tidak dapat ditulis; file disimpan di penyimpanan internal aplikasi.",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = com.wiliarta.scan2pdf.ui.theme.Crimson
                )
            }

            SuccessPaperStack(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 13.dp)
            )

            // Kartu berkas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 15.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PaperSurface)
                    .border(1.dp, Hairline, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PdfBadge(width = 40.dp, height = 52.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.fileName,
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        letterSpacing = (-0.1).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    MonoText(
                        text = timestampText,
                        fontSize = 11.sp,
                        color = MutedInk,
                        letterSpacing = 0.2.sp
                    )
                }
                Text(
                    text = sizeText,
                    fontFamily = IbmPlexMono,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary,
                    maxLines = 1
                )
            }

            // Rincian file
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 13.dp)
                    .border(width = 0.dp, color = Color.Transparent)
            ) {
                HorizontalDivider(color = Hairline, thickness = 1.dp)
                SuccessDetailRow("Format", result.formatSummary)
                SuccessDetailRow("Halaman", "${result.pageCount} halaman")
                SuccessDetailRow("Lokasi", result.displayFolderPath, showDivider = false)
            }
        }

        // Tiga aksi
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            PaperButton(
                text = "Bagikan PDF",
                onClick = onSharePdfClick,
                style = PaperButtonStyle.Red,
                icon = Icons.Default.Share,
                fillWidth = true
            )
            PaperButton(
                text = "Buka PDF",
                onClick = onPreviewPdfClick,
                style = PaperButtonStyle.Outline,
                icon = Icons.Outlined.Visibility,
                fillWidth = true
            )
            PaperButton(
                text = "Kembali ke beranda",
                onClick = onBackToHomeClick,
                style = PaperButtonStyle.Ghost,
                small = true,
                fillWidth = true
            )
        }
    }
}

@Composable
private fun SuccessDetailRow(
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontSize = 12.5.sp,
            color = MutedInk,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = PlusJakartaSans,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(start = 12.dp)
        )
    }
    if (showDivider) {
        HorizontalDivider(color = Hairline, thickness = 1.dp)
    }
}

// ============================================================================
// Tumpukan halaman
// ============================================================================

@Composable
private fun SuccessPaperStack(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.height(224.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset(x = (-11).dp, y = 1.dp)
                .rotate(-5f)
                .shadow(8.dp, RectangleShape)
                .size(width = 148.dp, height = 208.dp)
                .background(Color(0xFFFFFDF7))
                .border(1.dp, HairlineStrong)
        )
        Box(
            modifier = Modifier
                .offset(x = 11.dp, y = 3.dp)
                .rotate(4.5f)
                .shadow(8.dp, RectangleShape)
                .size(width = 148.dp, height = 208.dp)
                .background(Color(0xFFFFFDF7))
                .border(1.dp, HairlineStrong)
        )
        FrontPaperSheet()
    }
}

@Composable
private fun FrontPaperSheet() {
    val headColor = Color(0xFFC9BFB1)
    val titleColor = Color(0xFFA99C8B)
    val barColor = Color(0xFFE3DCCF)
    val photoColor = Color(0xFFDDD6C8)
    val photoBorder = Color(0xFFC9BFB1)

    Column(
        modifier = Modifier
            .shadow(16.dp, RectangleShape)
            .size(width = 148.dp, height = 208.dp)
            .background(Color(0xFFFFFDF7))
            .border(1.dp, HairlineStrong)
            .padding(horizontal = 13.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .height(3.dp)
                .background(headColor)
                .align(Alignment.CenterHorizontally)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.54f)
                .height(5.dp)
                .background(titleColor)
                .align(Alignment.CenterHorizontally)
        )
        PaperBar(barColor)
        PaperBar(barColor)
        PaperBar(barColor, fraction = 0.62f)
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(width = 24.dp, height = 31.dp)
                .background(photoColor)
                .border(1.dp, photoBorder)
                .align(Alignment.End)
        )
        PaperBar(barColor)
        PaperBar(barColor, fraction = 0.62f)
        PaperBar(barColor)
        Spacer(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 10.dp)
                .border(width = 0.dp, color = Color.Transparent)
                .align(Alignment.End)
        ) {
            HorizontalDivider(
                color = photoBorder,
                thickness = 1.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun PaperBar(
    color: Color,
    fraction: Float = 1f
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(2.5.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(color)
    )
}
