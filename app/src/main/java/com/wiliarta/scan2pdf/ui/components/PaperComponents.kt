package com.wiliarta.scan2pdf.ui.components

import android.app.Activity
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.wiliarta.scan2pdf.ui.theme.CanvasPaper
import com.wiliarta.scan2pdf.ui.theme.Crimson
import com.wiliarta.scan2pdf.ui.theme.CrimsonSoft
import com.wiliarta.scan2pdf.ui.theme.Hairline
import com.wiliarta.scan2pdf.ui.theme.HairlineStrong
import com.wiliarta.scan2pdf.ui.theme.IbmPlexMono
import com.wiliarta.scan2pdf.ui.theme.Ink
import com.wiliarta.scan2pdf.ui.theme.InkSecondary
import com.wiliarta.scan2pdf.ui.theme.MutedInk
import com.wiliarta.scan2pdf.ui.theme.PaperSurface
import com.wiliarta.scan2pdf.ui.theme.PlusJakartaSans
import com.wiliarta.scan2pdf.ui.theme.SegmentTrack

// ============================================================================
// Status bar
// ============================================================================

@Composable
fun StatusBarAppearance(lightIcons: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !lightIcons
            controller.isAppearanceLightNavigationBars = true
        }
    }
}

// ============================================================================
// Buttons
// ============================================================================

enum class PaperButtonStyle { Red, Paper, Outline, Ghost, OutlineLight, Tinted }

@Composable
fun PaperButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PaperButtonStyle = PaperButtonStyle.Red,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    small: Boolean = false,
    fillWidth: Boolean = false,
    heightDp: Dp? = null
) {
    val height = heightDp ?: if (small) 36.dp else 48.dp
    val shape = RoundedCornerShape(if (small) 6.dp else 8.dp)
    val color = when (style) {
        PaperButtonStyle.Red -> Crimson
        PaperButtonStyle.Paper -> PaperSurface
        PaperButtonStyle.Outline -> Color.Transparent
        PaperButtonStyle.Ghost -> Color.Transparent
        PaperButtonStyle.OutlineLight -> Color.Transparent
        PaperButtonStyle.Tinted -> SegmentTrack
    }
    val contentColor = when (style) {
        PaperButtonStyle.Red -> Color.White
        PaperButtonStyle.Paper -> Ink
        PaperButtonStyle.Outline -> Ink
        PaperButtonStyle.Ghost -> InkSecondary
        PaperButtonStyle.OutlineLight -> Color.White
        PaperButtonStyle.Tinted -> Ink
    }
    val border = when (style) {
        PaperButtonStyle.Outline -> BorderStroke(1.dp, HairlineStrong)
        PaperButtonStyle.OutlineLight -> BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
        else -> null
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (enabled) color else color.copy(alpha = 0.55f),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
        border = border,
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = height)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (small) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                    modifier = Modifier.size(if (small) 15.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontFamily = PlusJakartaSans,
                fontSize = if (small) 12.5.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaperTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = Crimson
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSans,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1
        )
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

// ============================================================================
// Segmented control & switch
// ============================================================================

@Composable
fun <T> PaperSegmentedControl(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 12.sp,
    maxWidth: Dp? = null
) {
    Row(
        modifier = modifier
            .then(if (maxWidth != null) Modifier.width(maxWidth) else Modifier)
            .height(36.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(SegmentTrack)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .then(
                        if (isSelected) Modifier
                            .shadow(1.dp, RoundedCornerShape(3.dp))
                            .background(PaperSurface)
                        else Modifier
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(item),
                    fontFamily = PlusJakartaSans,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Ink else MutedInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PaperSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Crimson
) {
    val thumbOffset by animateDpAsState(if (checked) 18.dp else 0.dp, label = "switch")
    Box(
        modifier = modifier
            .size(width = 42.dp, height = 24.dp)
            .clip(CircleShape)
            .background(if (checked) activeColor else Color(0xFFD8CFC1))
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

// ============================================================================
// Panel & headers
// ============================================================================

@Composable
fun PaperGroupHeader(title: String, number: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (!number.isNullOrBlank()) {
            Text(
                text = number,
                fontFamily = IbmPlexMono,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = Crimson
            )
        }
        Text(
            text = title.uppercase(),
            fontFamily = PlusJakartaSans,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            letterSpacing = 0.2.sp,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Hairline)
        )
    }
}

@Composable
fun PaperPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = PaperSurface,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Column(content = content)
    }
}

@Composable
fun MonoText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MutedInk,
    fontSize: TextUnit = 11.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    letterSpacing: TextUnit = 0.4.sp,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = IbmPlexMono,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        letterSpacing = letterSpacing,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

// ============================================================================
// Tab bar
// ============================================================================

@Composable
fun PaperTabBar(
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(PaperSurface)
            .border(width = 0.5.dp, color = Hairline)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        TabBarItem(
            label = "Dokumen",
            icon = Icons.Outlined.Description,
            active = activeTab == 0,
            onClick = { onTabSelected(0) }
        )
        TabBarItem(
            label = "Pengaturan",
            icon = Icons.Outlined.Settings,
            active = activeTab == 1,
            onClick = { onTabSelected(1) }
        )
    }
}

@Composable
private fun TabBarItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Crimson else MutedInk,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Crimson else MutedInk,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ============================================================================
// Page miniature & PDF badge
// ============================================================================

@Composable
fun PageMiniature(
    modifier: Modifier = Modifier,
    showPhoto: Boolean = false
) {
    Canvas(
        modifier = modifier
            .background(Color.White)
            .border(0.8.dp, HairlineStrong)
    ) {
        val w = size.width
        val h = size.height
        val stroke = 1.dp.toPx()
        val head = Color(0xFFB9AC9B)
        val line = Color(0xFFD5CBBE)
        drawRect(
            color = head,
            topLeft = Offset(w * 0.15f, h * 0.13f),
            size = Size(w * 0.7f, h * 0.045f)
        )
        val lineWidths = listOf(0.74f, 0.74f, 0.56f, 0.74f, 0.62f)
        var y = h * 0.28f
        lineWidths.forEachIndexed { index, frac ->
            if (showPhoto && index == 1) {
                drawRect(
                    color = Color(0xFFDDD6C8),
                    topLeft = Offset(w * 0.58f, y - h * 0.01f),
                    size = Size(w * 0.3f, h * 0.18f)
                )
                drawRect(
                    color = Color(0xFFC9BFB1),
                    topLeft = Offset(w * 0.58f, y - h * 0.01f),
                    size = Size(w * 0.3f, h * 0.18f),
                    style = Stroke(stroke)
                )
                y += h * 0.2f
            } else {
                drawLine(
                    color = line,
                    start = Offset(w * 0.13f, y),
                    end = Offset(w * (0.13f + frac), y),
                    strokeWidth = stroke
                )
                y += h * 0.1f
            }
        }
    }
}

@Composable
fun PageThumbnail(
    filePath: String?,
    modifier: Modifier = Modifier,
    inSampleSize: Int = 8,
    maxDimensionPx: Int = 320,
    showPhoto: Boolean = false
) {
    val bitmap = rememberAsyncImageBitmap(filePath, inSampleSize, maxDimensionPx)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .background(Color.White)
                .border(0.8.dp, HairlineStrong)
        )
    } else {
        PageMiniature(modifier = modifier, showPhoto = showPhoto)
    }
}

@Composable
fun PdfBadge(
    modifier: Modifier = Modifier,
    width: Dp = 40.dp,
    height: Dp = 52.dp
) {
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(3.dp))
            .background(Crimson),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fold = size.width * 0.26f
            val path = Path().apply {
                moveTo(size.width - fold, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, fold)
                close()
            }
            drawPath(path, color = PaperSurface)
        }
        Text(
            text = "PDF",
            fontFamily = IbmPlexMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

// ============================================================================
// Empty state illustration
// ============================================================================

@Composable
fun PaperEmptyArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = w / 120f
        val stroke = 1.4f * s
        val ink = MutedInk
        val red = Crimson

        // Document outline
        drawRoundRect(
            color = ink,
            topLeft = Offset(31f * s, 15f * s),
            size = Size(58f * s, 76f * s),
            cornerRadius = CornerRadius(2f * s),
            style = Stroke(stroke)
        )
        // Text lines
        val lines = listOf(43f to 33f, 43f to 43f, 43f to 53f)
        lines.forEachIndexed { index, (x, y) ->
            val endX = if (index == 2) 65f else 77f
            drawLine(
                color = ink,
                start = Offset(x * s, y * s),
                end = Offset(endX * s, y * s),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        // Scan corners
        val corner = 2.2f * s
        fun cornerLines(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(red, Offset(x1 * s, y1 * s), Offset(x2 * s, y1 * s), corner, StrokeCap.Round)
            drawLine(red, Offset(x1 * s, y1 * s), Offset(x1 * s, y2 * s), corner, StrokeCap.Round)
        }
        cornerLines(23f, 24f, 30f, 31f)
        cornerLines(97f, 24f, 90f, 31f)
        cornerLines(23f, 86f, 30f, 79f)
        cornerLines(97f, 86f, 90f, 79f)

        // Plus circle
        drawCircle(color = PaperBackgroundCompat, radius = 13f * s, center = Offset(86f * s, 88f * s))
        drawCircle(color = red, radius = 13f * s, center = Offset(86f * s, 88f * s), style = Stroke(2f * s))
        drawLine(red, Offset(86f * s, 82f * s), Offset(86f * s, 94f * s), 2f * s, StrokeCap.Round)
        drawLine(red, Offset(80f * s, 88f * s), Offset(92f * s, 88f * s), 2f * s, StrokeCap.Round)
    }
}

private val PaperBackgroundCompat = CanvasPaper
