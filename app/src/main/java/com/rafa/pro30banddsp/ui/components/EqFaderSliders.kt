package com.rafa.pro30banddsp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
import com.rafa.pro30banddsp.model.ISO_30_BAND_LABELS
import com.rafa.pro30banddsp.ui.theme.NeonPalette

/**
 * Daftar 30 fader vertikal lega berbasis LazyRow dengan label dB dan frekuensi ISO 1/3 oktaf.
 * Ketuk dua kali pada label dB untuk mengembalikan pita ke 0.0 dB.
 */
@Composable
fun EqFaderSliders(
    bandGainsDb: List<Float>,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    sliderTrackHeight: Dp,
    columnWidth: Dp,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .background(NeonPalette.ObsidianBg, RoundedCornerShape(12.dp))
            .border(1.dp, NeonPalette.Hairline.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsIndexed(ISO_30_BAND_LABELS) { index, freqLabel ->
            val gain = bandGainsDb.getOrElse(index) { 0f }
            val activeColor = when {
                gain > 0.2f -> NeonPalette.Cyan
                gain < -0.2f -> NeonPalette.Purple
                else -> NeonPalette.TextMuted
            }

            Column(
                modifier = Modifier.width(columnWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = String.format("%+.1f", gain),
                    style = MaterialTheme.typography.labelSmall,
                    color = activeColor,
                    modifier = Modifier.pointerInput(index) {
                        detectTapGestures(onDoubleTap = { onBandGainChange(index, 0f) })
                    }
                )

                Box(
                    modifier = Modifier
                        .height(sliderTrackHeight)
                        .width(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Slider(
                        value = gain,
                        onValueChange = { onBandGainChange(index, it) },
                        valueRange = EQ_MIN_GAIN_DB..EQ_MAX_GAIN_DB,
                        colors = SliderDefaults.colors(
                            thumbColor = if (gain >= 0f) NeonPalette.Cyan else NeonPalette.Purple,
                            activeTrackColor = if (gain >= 0f) NeonPalette.Cyan else NeonPalette.Purple,
                            inactiveTrackColor = NeonPalette.Hairline
                        ),
                        modifier = Modifier
                            .graphicsLayer {
                                rotationZ = 270f
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    Constraints(
                                        minWidth = constraints.minHeight,
                                        maxWidth = constraints.maxHeight,
                                        minHeight = constraints.minWidth,
                                        maxHeight = constraints.maxWidth
                                    )
                                )
                                layout(placeable.height, placeable.width) {
                                    placeable.place(
                                        x = -(placeable.width - placeable.height) / 2,
                                        y = (placeable.width - placeable.height) / 2
                                    )
                                }
                            }
                    )
                }

                Text(
                    text = freqLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPalette.TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
