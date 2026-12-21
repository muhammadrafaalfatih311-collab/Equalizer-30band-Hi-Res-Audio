package com.rafa.pro30banddsp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rafa.pro30banddsp.ui.theme.NeonPalette
import com.rafa.pro30banddsp.ui.theme.neonGlow

/**
 * Visualizer bar Post-DSP 30 pita dengan smooth decay, peak-hold,
 * serta tombol aktivasi ramah jika izin RECORD_AUDIO belum diberikan.
 */
@Composable
fun PostDspVisualizerBar(
    levels: List<Float>,
    peaks: List<Float>,
    masterEnabled: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neonGlow(
                color = if (masterEnabled) NeonPalette.Cyan else NeonPalette.Hairline,
                radius = 10.dp,
                cornerRadius = 16.dp,
                alpha = if (masterEnabled) 0.18f else 0.08f
            )
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "POST-DSP SPECTRUM ANALYZER",
                style = MaterialTheme.typography.labelMedium,
                color = NeonPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (hasPermission) "30-BAR FFT · SESSION 0" else "IZIN AUDIO DIPERLUKAN",
                style = MaterialTheme.typography.labelSmall,
                color = if (hasPermission) NeonPalette.Cyan else NeonPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(NeonPalette.ObsidianBg, RoundedCornerShape(12.dp))
                .border(1.dp, NeonPalette.Hairline.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!hasPermission) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Engine DSP tetap berjalan normal tanpa visualizer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonPalette.TextSecondary
                    )
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonPalette.Cyan,
                            contentColor = NeonPalette.ObsidianBg
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(text = "Aktifkan Visualizer")
                    }
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    val barCount = 30
                    val gap = size.width * 0.008f
                    val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)

                    // Garis grid horizontal halus
                    val gridSteps = 4
                    for (g in 1 until gridSteps) {
                        val y = size.height * (g.toFloat() / gridSteps)
                        drawLine(
                            color = NeonPalette.Hairline.copy(alpha = 0.45f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }

                    val gradientBrush = Brush.verticalGradient(
                        colors = listOf(
                            NeonPalette.Magenta,
                            NeonPalette.Purple,
                            NeonPalette.Cyan
                        ),
                        startY = 0f,
                        endY = size.height
                    )

                    for (i in 0 until barCount) {
                        val rawLevel = levels.getOrElse(i) { 0f }.coerceIn(0f, 1f)
                        val level = if (masterEnabled) rawLevel else rawLevel * 0.25f
                        val peak = (if (masterEnabled) peaks.getOrElse(i) { 0f } else 0f).coerceIn(0f, 1f)

                        val barHeight = (level * size.height).coerceAtLeast(3f)
                        val x = i * (barWidth + gap)
                        val y = size.height - barHeight

                        drawRoundRect(
                            brush = if (masterEnabled) gradientBrush else Brush.verticalGradient(
                                listOf(NeonPalette.TextMuted, NeonPalette.Hairline)
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(3f, 3f)
                        )

                        if (peak > 0.03f) {
                            val peakY = (size.height - peak * size.height).coerceIn(0f, size.height - 3f)
                            drawRect(
                                color = if (peak > 0.88f) NeonPalette.LaserRed else Color.White,
                                topLeft = Offset(x, peakY),
                                size = Size(barWidth, 2.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
