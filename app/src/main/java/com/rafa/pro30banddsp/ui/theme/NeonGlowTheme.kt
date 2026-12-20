package com.rafa.pro30banddsp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NeonPalette {
    val ObsidianBg = Color(0xFF06080D)
    val CardSurface = Color(0xFF0F131D)
    val CardSurfaceElevated = Color(0xFF151B28)
    val Hairline = Color(0xFF202A3D)

    val Cyan = Color(0xFF00F3FF)
    val Purple = Color(0xFFB537F2)
    val Magenta = Color(0xFFFF007F)
    val Lime = Color(0xFF39FF14)
    val LaserRed = Color(0xFFFF1744)

    val TextPrimary = Color(0xFFEAF2FF)
    val TextSecondary = Color(0xFF93A4C3)
    val TextMuted = Color(0xFF647594)
}

private val ProDspColorScheme = darkColorScheme(
    primary = NeonPalette.Cyan,
    onPrimary = NeonPalette.ObsidianBg,
    secondary = NeonPalette.Purple,
    onSecondary = Color.White,
    tertiary = NeonPalette.Magenta,
    onTertiary = Color.White,
    background = NeonPalette.ObsidianBg,
    onBackground = NeonPalette.TextPrimary,
    surface = NeonPalette.CardSurface,
    onSurface = NeonPalette.TextPrimary,
    surfaceVariant = NeonPalette.CardSurfaceElevated,
    onSurfaceVariant = NeonPalette.TextSecondary,
    error = NeonPalette.LaserRed,
    onError = Color.White,
    outline = NeonPalette.Hairline
)

private val ProDspTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 0.8.sp,
        color = NeonPalette.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.4.sp,
        color = NeonPalette.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = NeonPalette.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp,
        color = NeonPalette.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        color = NeonPalette.TextMuted
    )
)

/**
 * Efek cahaya Neon Glow halus untuk kartu panel, tombol Master ON/OFF, chip preset aktif, dan dialog.
 */
fun Modifier.neonGlow(
    color: Color,
    radius: Dp = 14.dp,
    cornerRadius: Dp = 16.dp,
    alpha: Float = 0.45f
): Modifier = this.drawBehind {
    val shadowColor = color.copy(alpha = alpha).toArgb()
    val transparentColor = color.copy(alpha = 0f).toArgb()
    drawIntoCanvas { canvas ->
        val paint = Paint()
        val frameworkPaint = paint.asFrameworkPaint()
        frameworkPaint.color = transparentColor
        frameworkPaint.setShadowLayer(
            radius.toPx(),
            0f,
            0f,
            shadowColor
        )
        canvas.drawRoundRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            radiusX = cornerRadius.toPx(),
            radiusY = cornerRadius.toPx(),
            paint = paint
        )
    }
}

@Composable
fun Pro30BandGlobalDspTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ProDspColorScheme,
        typography = ProDspTypography,
        content = content
    )
}
