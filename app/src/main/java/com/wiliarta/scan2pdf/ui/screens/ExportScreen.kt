package com.wiliarta.scan2pdf.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wiliarta.scan2pdf.domain.StorageHelper
import com.wiliarta.scan2pdf.model.MarginMode
import com.wiliarta.scan2pdf.model.PaperFormat
import com.wiliarta.scan2pdf.model.PdfExportConfig
import com.wiliarta.scan2pdf.model.QualityTier
import com.wiliarta.scan2pdf.model.ScannedPage
import com.wiliarta.scan2pdf.ui.components.MonoText
import com.wiliarta.scan2pdf.ui.components.PageMiniature
import com.wiliarta.scan2pdf.ui.components.PageThumbnail
import com.wiliarta.scan2pdf.ui.components.PaperButton
import com.wiliarta.scan2pdf.ui.components.PaperButtonStyle
import com.wiliarta.scan2pdf.ui.components.PaperSwitch
import com.wiliarta.scan2pdf.ui.components.PdfBadge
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
import com.wiliarta.scan2pdf.ui.theme.SegmentTrack
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Layar 04A: Simpan PDF.
 * Satu layar untuk nama, kualitas, dan lokasi. Ukuran kertas & margin
 * hanya ditampilkan sebagai baris informasi karena sudah diatur di Editor.
 */
@Composable
fun ExportScreen(
    pageCount: Int,
    config: PdfExportConfig,
    isProcessing: Boolean,
    pages: List<ScannedPage> = emptyList(),
    statusMessage: String? = null,
    onDismissStatusMessage: () -> Unit = {},
    onBackClick: () -> Unit,
    onFileNameChange: (String) -> Unit,
    onSelectQuality: (QualityTier) -> Unit,
    onChangeSafFolderClick: () -> Unit,
    onOpenPreviewClick: () -> Unit,
    onToggleImportantChange: (Boolean) -> Unit = {},
    onSavePdfClick: () -> Unit
) {
    StatusBarAppearance(lightIcons = false)

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            delay(4000L)
            onDismissStatusMessage()
        }
    }

    val estimatedBytes = pageCount.coerceAtLeast(1) * config.qualityTier.avgKbPerPage * 1024L
    val estimatedSizeText = remember(estimatedBytes) {
        "~" + StorageHelper.formatFileSize(estimatedBytes)
    }
    val todayText = remember {
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
            .format(Date())
            .uppercase(Locale("id", "ID"))
    }
    val defaultName = remember { StorageHelper.defaultDocumentName().removeSuffix(".pdf") }
    val fullFileName = remember(config.fileName, defaultName) {
        val raw = config.fileName.ifBlank { defaultName }
        if (raw.endsWith(".pdf", ignoreCase = true)) raw else "$raw.pdf"
    }
    val editableName = config.fileName.removeSuffix(".pdf")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBackground)
            .statusBarsPadding()
            .imePadding()
    ) {
        ExportTopBar(
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 14.dp)
        ) {
            // Ringkasan berkas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PaperSurface)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                PdfBadge(width = 40.dp, height = 52.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fullFileName,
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
                        text = "$pageCount HALAMAN · $todayText",
                        fontSize = 11.sp,
                        color = MutedInk,
                        letterSpacing = 0.2.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CrimsonSoft)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = estimatedSizeText,
                        fontFamily = IbmPlexMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Crimson,
                        maxLines = 1
                    )
                }
            }

            // Pratinjau halaman
            ExportLabel(title = "Pratinjau halaman", trailing = "Urutan dari editor")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val previewPages = pages.take(3)
                if (previewPages.isEmpty()) {
                    repeat(3) { index ->
                        if (index > 0) Spacer(modifier = Modifier.width(10.dp))
                        PageMiniature(
                            modifier = Modifier
                                .size(width = 52.dp, height = 74.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            showPhoto = index == 1
                        )
                    }
                } else {
                    previewPages.forEachIndexed { index, page ->
                        if (index > 0) Spacer(modifier = Modifier.width(10.dp))
                        PageThumbnail(
                            filePath = page.processedPath,
                            modifier = Modifier
                                .size(width = 52.dp, height = 74.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            inSampleSize = 8
                        )
                    }
                }
            }

            HorizontalDivider(
                color = Hairline,
                thickness = 1.dp,
                modifier = Modifier.padding(top = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SegmentTrack.copy(alpha = 0.55f))
                    .clickable { }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MutedInk,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${if (config.paperFormat == PaperFormat.A4) "A4" else "Sesuai foto"} · ${if (config.marginMode == MarginMode.WITH_MARGIN) "Dengan margin" else "Tanpa margin"}",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        letterSpacing = (-0.1).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tata letak dari Editor",
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.5.sp,
                        color = MutedInk
                    )
                }
            }

            // Nama file
            ExportLabel(title = "Nama file")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(PaperSurface)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Nama",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = MutedInk,
                    maxLines = 1
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (editableName.isEmpty()) {
                        Text(
                            text = defaultName,
                            fontFamily = PlusJakartaSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = editableName,
                        onValueChange = onFileNameChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        ),
                        cursorBrush = SolidColor(Crimson),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(SegmentTrack)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = ".pdf",
                        fontFamily = IbmPlexMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkSecondary
                    )
                }
                if (config.fileName.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Bersihkan nama",
                        tint = MutedInk,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onFileNameChange("") }
                    )
                }
            }

            // Tandai penting
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PaperSurface)
                    .clickable { onToggleImportantChange(!config.isImportant) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(SegmentTrack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (config.isImportant) Color(0xFFA9761C) else MutedInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tandai penting",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tampilkan di tab Penting",
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.5.sp,
                        color = MutedInk
                    )
                }
                PaperSwitch(
                    checked = config.isImportant,
                    onCheckedChange = onToggleImportantChange
                )
            }

            // Kualitas
            ExportLabel(title = "Kualitas", trailing = "Perkiraan ukuran")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QualityTier.entries.forEach { tier ->
                    QualityCard(
                        tier = tier,
                        estimatedSizeText = "~" + StorageHelper.formatFileSize(
                            pageCount.coerceAtLeast(1) * tier.avgKbPerPage * 1024L
                        ),
                        isSelected = config.qualityTier == tier,
                        onClick = { onSelectQuality(tier) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // Folder simpan
            ExportLabel(title = "Folder simpan")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(PaperSurface)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.customFolderDisplayPath,
                        fontFamily = IbmPlexMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Nama ganda otomatis diberi nomor",
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.sp,
                        color = MutedInk
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.dp, HairlineStrong, RoundedCornerShape(5.dp))
                        .clickable { onChangeSafFolderClick() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ubah",
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSecondary
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CrimsonSoft,
                    border = BorderStroke(1.dp, Crimson),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Crimson,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = Hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperSurface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaperButton(
                text = "Pratinjau",
                onClick = onOpenPreviewClick,
                style = PaperButtonStyle.Tinted,
                icon = Icons.Outlined.Visibility,
                enabled = !isProcessing && pageCount > 0,
                modifier = Modifier.weight(0.85f),
                fillWidth = true
            )
            PaperButton(
                text = if (isProcessing) "Menyimpan…" else "Simpan PDF",
                onClick = onSavePdfClick,
                style = PaperButtonStyle.Red,
                icon = Icons.Outlined.TaskAlt,
                enabled = !isProcessing && pageCount > 0,
                modifier = Modifier.weight(1.35f),
                fillWidth = true
            )
        }
    }
}

@Composable
private fun ExportTopBar(
    onBackClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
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
                    contentDescription = "Kembali ke Editor",
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Ekspor PDF",
                fontFamily = PlusJakartaSans,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(color = Hairline, thickness = 1.dp)
    }
}

@Composable
private fun ExportLabel(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 14.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale("id", "ID")),
            fontFamily = IbmPlexMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MutedInk,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontFamily = IbmPlexMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QualityCard(
    tier: QualityTier,
    estimatedSizeText: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dpiLabel = when (tier) {
        QualityTier.LOW -> "100 DPI"
        QualityTier.BALANCED -> "150 DPI"
        QualityTier.HIGH -> "300 DPI"
    }
    val description = when (tier) {
        QualityTier.LOW -> "Ukuran paling kecil"
        QualityTier.BALANCED -> "Seimbang untuk arsip"
        QualityTier.HIGH -> "Tajam untuk cetak"
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) CrimsonSoft else PaperSurface)
            .border(
                width = 1.dp,
                color = if (isSelected) Crimson else Hairline,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() }
            .padding(start = 9.dp, end = 9.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tier.title,
                fontFamily = PlusJakartaSans,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.1).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Crimson),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = estimatedSizeText,
            fontFamily = IbmPlexMono,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = Crimson,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = dpiLabel,
            fontFamily = IbmPlexMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = MutedInk,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = description,
            fontFamily = PlusJakartaSans,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            color = MutedInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
