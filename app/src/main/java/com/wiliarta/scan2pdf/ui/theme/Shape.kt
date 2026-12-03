package com.wiliarta.scan2pdf.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Hierarki sudut arah "Meja Kerja Dokumen":
 * - 2 dp: badge mikro / thumbnail kertas
 * - 4 dp: kartu halaman / chip
 * - 8 dp: panel, tombol, input
 * - 12 dp: dialog & bottom sheet
 */
object ScanShapes {
    val Micro4 = RoundedCornerShape(2.dp)
    val Small6 = RoundedCornerShape(4.dp)
    val Medium8 = RoundedCornerShape(8.dp)
    val Large12 = RoundedCornerShape(12.dp)
}

val AppShapes = Shapes(
    extraSmall = ScanShapes.Micro4,
    small = ScanShapes.Small6,
    medium = ScanShapes.Medium8,
    large = ScanShapes.Large12,
    extraLarge = ScanShapes.Large12
)
