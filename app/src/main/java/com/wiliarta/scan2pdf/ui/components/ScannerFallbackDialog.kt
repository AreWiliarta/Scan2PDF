package com.wiliarta.scan2pdf.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.wiliarta.scan2pdf.ui.theme.Crimson
import com.wiliarta.scan2pdf.ui.theme.CrimsonSoft
import com.wiliarta.scan2pdf.ui.theme.Ink
import com.wiliarta.scan2pdf.ui.theme.InkSecondary
import com.wiliarta.scan2pdf.ui.theme.MutedInk
import com.wiliarta.scan2pdf.ui.theme.PaperSurface
import com.wiliarta.scan2pdf.ui.theme.PlusJakartaSans

/**
 * Modal fallback pemindai sesuai layar 06F mockup.
 * Menjelaskan masalah tanpa kode error, lalu menawarkan galeri sebagai
 * jalan keluar utama. Kamera sistem tetap tersedia sebagai opsi tambahan.
 */
@Composable
fun ScannerFallbackDialog(
    onPickGalleryClick: () -> Unit,
    onSystemCameraClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val scrimColor = Color(0xFF17120E).copy(alpha = 0.56f)

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(16f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            shape = RoundedCornerShape(12.dp),
            color = PaperSurface,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CrimsonSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = Crimson,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Pemindai tidak tersedia",
                    fontFamily = PlusJakartaSans,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    letterSpacing = (-0.3).sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Pemindai bawaan tidak didukung di perangkat ini. Gunakan kamera sistem atau pilih foto dari galeri.",
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.5.sp,
                    lineHeight = 19.5.sp,
                    color = MutedInk
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaperButton(
                        text = "Batal",
                        onClick = onDismiss,
                        style = PaperButtonStyle.Tinted,
                        small = true,
                        heightDp = 42.dp,
                        fillWidth = true,
                        modifier = Modifier.weight(1f)
                    )
                    PaperButton(
                        text = "Buka galeri",
                        onClick = {
                            onDismiss()
                            onPickGalleryClick()
                        },
                        style = PaperButtonStyle.Red,
                        small = true,
                        heightDp = 42.dp,
                        fillWidth = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onDismiss()
                            onSystemCameraClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Pakai kamera sistem",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSecondary
                    )
                }
            }
        }
    }
}
