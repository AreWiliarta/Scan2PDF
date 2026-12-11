package com.wiliarta.scan2pdf.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Arah visual "Meja Kerja Dokumen" — kertas hangat, tinta, crimson tunggal.
// Token baru memakai nama semantik; alias lama dipertahankan agar komponen
// dialog/overlay yang sudah ada ikut memakai palet yang sama.
// ============================================================================

val PaperBackground = Color(0xFFF5F0E7)   // Latar kertas hangat
val PaperSurface = Color(0xFFFFFDF8)      // Permukaan kartu / panel
val Ink = Color(0xFF1B1714)               // Teks utama
val InkSecondary = Color(0xFF4F4841)      // Teks sekunder
val MutedInk = Color(0xFF8A8076)          // Metadata / placeholder
val Hairline = Color(0xFFE2D8C9)          // Garis rambut
val HairlineStrong = Color(0xFFCBBFAE)    // Garis lebih tegas
val Crimson = Color(0xFFDC143C)           // Aksi utama
val CrimsonDeep = Color(0xFF8A0F14)       // Crimson pressed
val CrimsonSoft = Color(0xFFF7E5E3)       // Tint crimson lembut
val SaveGreen = Color(0xFF1F6B4C)         // Status simpan
val SaveGreenSoft = Color(0xFFE7F0EA)
val ImportantAmber = Color(0xFFA9761C)    // Tanda penting
val CanvasPaper = Color(0xFFE9E2D6)       // Kanvas editor
val SegmentTrack = Color(0xFFEFE8DD)      // Track segmented control

// ----------------------------------------------------------------------------
// Alias kompatibilitas untuk komponen lama (dialog, preview, crop, dll.)
// ----------------------------------------------------------------------------
val RoyalBlue = Crimson
val RoyalBlueDark = CrimsonDeep
val PrimaryContainerBlue = CrimsonSoft
val PrimaryBorderBlue = Color(0xFFE9C6C3)

val OffWhiteBackground = PaperBackground
val PureWhiteSurface = PaperSurface
val SurfaceContainerGray = SegmentTrack
val StructuralBorder = Hairline
val ObsidianSurface = Ink

val DeepSlateText = Ink
val SlateSecondaryText = MutedInk
val MutedSlateText = Color(0xFFA69B8E)

val EmeraldSuccess = SaveGreen
val EmeraldContainer = SaveGreenSoft
val EmeraldBorder = Color(0xFFBFD5C7)

val CrimsonDanger = Crimson
val CrimsonContainer = CrimsonSoft
val WarningOrange = ImportantAmber
val AmberFolder = ImportantAmber
val AmberContainer = Color(0xFFF7EDD9)

val IosDarkCanvas = Color(0xFF15110E)
val IosDarkSurface = Color(0xFF23201C)
