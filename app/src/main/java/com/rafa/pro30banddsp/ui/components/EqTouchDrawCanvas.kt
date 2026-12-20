package com.rafa.pro30banddsp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
import com.rafa.pro30banddsp.model.ISO_30_BAND_LABELS
import com.rafa.pro30banddsp.ui.theme.NeonPalette
import kotlin.math.roundToInt

/**
 * Kanvas gambar kurva EQ 30-band interaktif (Touch Draw Curve) dengan interpolasi sentuhan
 * halus antar jari dan label sumbu-X adaptif anti-tabrakan.
 */
@Composable
fun EqTouchDrawCanvas(
    bandGainsDb: List<Float>,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    height: Dp,
    xAxisLabelStride: Int,
    modifier: Modifier = Modifier
) {
    var lastTouchedBand by remember { mutableStateOf<Int?>(null) }
    var lastTouchedGain by remember { mutableStateOf<Float?>(null) }

    fun applyPointer(
        position: Offset,
        widthPx: Float,
        heightPx: Float,
        prevBand: Int?,
        prevGain: Float?
    ) {
        if (widthPx <= 0f || heightPx <= 0f) return
        val xNorm = (position.x / widthPx).coerceIn(0f, 1f)
        val yNorm = (position.y / heightPx).coerceIn(0f, 1f)
        val bandIdx = (xNorm * 29f).roundToInt().coerceIn(0, 29)
        val gainDb = (EQ_MAX_GAIN_DB - yNorm * (EQ_MAX_GAIN_DB - EQ_MIN_GAIN_DB))
            .coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB)

        if (prevBand != null && prevGain != null && prevBand != bandIdx) {
            val step = if (bandIdx > prevBand) 1 else -1
            val distance = kotlin.math.abs(bandIdx - prevBand)
            var current = prevBand + step
            while (true) {
                val t = kotlin.math.abs(current - prevBand).toFloat() / distance.toFloat()
                val interpolated = prevGain + (gainDb - prevGain) * t
                onBandGainChange(current, interpolated)
                if (current == bandIdx) break
                current += step
            }
        } else {
            onBandGainChange(bandIdx, gainDb)
        }

        lastTouchedBand = bandIdx
        lastTouchedGain = gainDb
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NeonPalette.ObsidianBg, RoundedCornerShape(12.dp))
            .border(1.dp, NeonPalette.Hairline.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            applyPointer(
                                position = offset,
                                widthPx = size.width.toFloat(),
                                heightPx = size.height.toFloat(),
                                prevBand = null,
                                prevGain = null
                            )
                            lastTouchedBand = null
                            lastTouchedGain = null
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                applyPointer(
                                    position = start,
                                    widthPx = size.width.toFloat(),
                                    heightPx = size.height.toFloat(),
                                    prevBand = null,
                                    prevGain = null
                                )
                            },
                            onDragEnd = {
                                lastTouchedBand = null
                                lastTouchedGain = null
                            },
                            onDragCancel = {
                                lastTouchedBand = null
                                lastTouchedGain = null
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                applyPointer(
                                    position = change.position,
                                    widthPx = size.width.toFloat(),
                                    heightPx = size.height.toFloat(),
                                    prevBand = lastTouchedBand,
                                    prevGain = lastTouchedGain
                                )
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val centerY = h / 2f

                // Grid horizontal dB (+15, +7.5, 0, -7.5, -15)
                val gridLines = 4
                for (i in 0..gridLines) {
                    val y = h * (i.toFloat() / gridLines)
                    val isZeroLine = i == 2
                    drawLine(
                        color = if (isZeroLine) NeonPalette.Cyan.copy(alpha = 0.4f)
                        else NeonPalette.Hairline.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (isZeroLine) 1.5f else 1f
                    )
                }

                // Titik koordinat 30 pita frekuensi
                val points = List(30) { idx ->
                    val x = (idx / 29f) * w
                    val gain = bandGainsDb.getOrElse(idx) { 0f }.coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB)
                    val y = ((EQ_MAX_GAIN_DB - gain) / (EQ_MAX_GAIN_DB - EQ_MIN_GAIN_DB)) * h
                    Offset(x, y)
                }

                val curvePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.size - 1) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        val midY = (p0.y + p1.y) / 2f
                        quadraticBezierTo(p0.x, p0.y, midX, midY)
                    }
                    lineTo(points.last().x, points.last().y)
                }

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(w, centerY)
                    lineTo(0f, centerY)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            NeonPalette.Cyan.copy(alpha = 0.28f),
                            NeonPalette.Purple.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h
                    )
                )

                // Lapisan glow lembut
                drawPath(
                    path = curvePath,
                    color = NeonPalette.Cyan.copy(alpha = 0.3f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )

                // Garis kurva utama
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            NeonPalette.Cyan,
                            NeonPalette.Purple,
                            NeonPalette.Magenta
                        )
                    ),
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )

                // Node tiap pita frekuensi
                points.forEachIndexed { idx, pt ->
                    val isActive = idx == lastTouchedBand
                    drawCircle(
                        color = if (isActive) NeonPalette.Magenta else NeonPalette.Cyan,
                        radius = if (isActive) 6f else 3.2f,
                        center = pt
                    )
                }
            }
        }

        // Label sumbu-X adaptif anti-tabrakan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            ISO_30_BAND_LABELS.forEachIndexed { index, label ->
                val show = index == 0 || index == 29 || index % xAxisLabelStride == 0
                if (show) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonPalette.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
