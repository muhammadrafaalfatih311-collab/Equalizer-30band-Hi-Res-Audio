package com.rafa.pro30banddsp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rafa.pro30banddsp.model.BUILT_IN_PRESETS
import com.rafa.pro30banddsp.model.DspUiState
import com.rafa.pro30banddsp.model.EqEditorMode
import com.rafa.pro30banddsp.model.EqPreset
import com.rafa.pro30banddsp.model.LIMITER_MAX_THRESHOLD_DB
import com.rafa.pro30banddsp.model.LIMITER_MIN_THRESHOLD_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MAX_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MIN_DB
import com.rafa.pro30banddsp.ui.components.EqFaderSliders
import com.rafa.pro30banddsp.ui.components.EqTouchDrawCanvas
import com.rafa.pro30banddsp.ui.components.PostDspVisualizerBar
import com.rafa.pro30banddsp.ui.layout.ScreenWidthTier
import com.rafa.pro30banddsp.ui.layout.rememberResponsiveMetrics
import com.rafa.pro30banddsp.ui.theme.NeonPalette
import com.rafa.pro30banddsp.ui.theme.neonGlow
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Antarmuka utama responsif & ringkas (optimal untuk layar kecil maupun tablet):
 * - Portrait (Compact): satu kolom rapat tanpa padding/kolom berlebih
 * - Landscape / Tablet: dua kolom sejajar otomatis
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    uiState: DspUiState,
    onToggleMaster: () -> Unit,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onEditorModeChange: (EqEditorMode) -> Unit,
    onSmoothCurve: () -> Unit,
    onResetFlat: () -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onLimiterThresholdChange: (Float) -> Unit,
    onLimiterRatioChange: (Float) -> Unit,
    onRequestVisualizerPermission: () -> Unit,
    onOpenAiEqDialog: () -> Unit,
    onOpenAboutDialog: () -> Unit
) {
    val metrics = rememberResponsiveMetrics()
    val isCompact = metrics.widthTier == ScreenWidthTier.Compact
    val scrollState = rememberScrollState()

    val outerPadding = if (isCompact) 8.dp else metrics.screenPadding
    val verticalGap = if (isCompact) 8.dp else metrics.sectionSpacing
    val cardPadding = if (isCompact) 10.dp else 14.dp
    val effectiveVizHeight = if (isCompact) (metrics.visualizerHeight - 24.dp).coerceAtLeast(88.dp) else metrics.visualizerHeight
    val effectiveEqHeight = if (isCompact) (metrics.eqEditorHeight - 36.dp).coerceAtLeast(180.dp) else metrics.eqEditorHeight
    val effectiveFaderWidth = if (isCompact) 40.dp else metrics.faderColumnWidth
    val knobSize = if (isCompact) 58.dp else 72.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeonPalette.ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(scrollState)
            .padding(outerPadding),
        verticalArrangement = Arrangement.spacedBy(verticalGap)
    ) {
        HeaderSection(
            uiState = uiState,
            widthTier = metrics.widthTier,
            cardPadding = cardPadding,
            onToggleMaster = onToggleMaster,
            onOpenAiEqDialog = onOpenAiEqDialog,
            onOpenAboutDialog = onOpenAboutDialog
        )

        if (metrics.useTwoColumnLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(verticalGap),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(verticalGap)
                ) {
                    PostDspVisualizerBar(
                        levels = uiState.visualizerLevels,
                        peaks = uiState.visualizerPeaks,
                        masterEnabled = uiState.masterEnabled,
                        hasPermission = uiState.visualizerGranted,
                        onRequestPermission = onRequestVisualizerPermission,
                        height = effectiveVizHeight
                    )
                    DynamicsControlPanel(
                        preAmpDb = uiState.preAmpDb,
                        limiterThresholdDb = uiState.limiterThresholdDb,
                        limiterRatio = uiState.limiterRatio,
                        limiterActive = uiState.limiterActive,
                        cardPadding = cardPadding,
                        knobSize = knobSize,
                        onPreAmpChange = onPreAmpChange,
                        onLimiterThresholdChange = onLimiterThresholdChange,
                        onLimiterRatioChange = onLimiterRatioChange
                    )
                    PresetStripCard(
                        activePresetId = uiState.activePresetId,
                        cardPadding = cardPadding,
                        onSelectPreset = onSelectPreset
                    )
                }

                Column(
                    modifier = Modifier.weight(1.45f),
                    verticalArrangement = Arrangement.spacedBy(verticalGap)
                ) {
                    EqualizerPanel(
                        uiState = uiState,
                        eqHeight = effectiveEqHeight,
                        faderColumnWidth = effectiveFaderWidth,
                        xAxisLabelStride = metrics.xAxisLabelStride,
                        widthTier = metrics.widthTier,
                        cardPadding = cardPadding,
                        onEditorModeChange = onEditorModeChange,
                        onBandGainChange = onBandGainChange,
                        onSmoothCurve = onSmoothCurve,
                        onResetFlat = onResetFlat
                    )
                }
            }
        } else {
            PostDspVisualizerBar(
                levels = uiState.visualizerLevels,
                peaks = uiState.visualizerPeaks,
                masterEnabled = uiState.masterEnabled,
                hasPermission = uiState.visualizerGranted,
                onRequestPermission = onRequestVisualizerPermission,
                height = effectiveVizHeight
            )
            DynamicsControlPanel(
                preAmpDb = uiState.preAmpDb,
                limiterThresholdDb = uiState.limiterThresholdDb,
                limiterRatio = uiState.limiterRatio,
                limiterActive = uiState.limiterActive,
                cardPadding = cardPadding,
                knobSize = knobSize,
                onPreAmpChange = onPreAmpChange,
                onLimiterThresholdChange = onLimiterThresholdChange,
                onLimiterRatioChange = onLimiterRatioChange
            )
            EqualizerPanel(
                uiState = uiState,
                eqHeight = effectiveEqHeight,
                faderColumnWidth = effectiveFaderWidth,
                xAxisLabelStride = metrics.xAxisLabelStride,
                widthTier = metrics.widthTier,
                cardPadding = cardPadding,
                onEditorModeChange = onEditorModeChange,
                onBandGainChange = onBandGainChange,
                onSmoothCurve = onSmoothCurve,
                onResetFlat = onResetFlat
            )
            PresetStripCard(
                activePresetId = uiState.activePresetId,
                cardPadding = cardPadding,
                onSelectPreset = onSelectPreset
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderSection(
    uiState: DspUiState,
    widthTier: ScreenWidthTier,
    cardPadding: Dp,
    onToggleMaster: () -> Unit,
    onOpenAiEqDialog: () -> Unit,
    onOpenAboutDialog: () -> Unit
) {
    val isCompact = widthTier == ScreenWidthTier.Compact
    val shape = RoundedCornerShape(if (isCompact) 12.dp else 16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neonGlow(
                color = if (uiState.masterEnabled) NeonPalette.Cyan else NeonPalette.Hairline,
                radius = if (isCompact) 8.dp else 12.dp,
                cornerRadius = if (isCompact) 12.dp else 16.dp,
                alpha = if (uiState.masterEnabled) 0.2f else 0.08f
            )
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(cardPadding),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PRO 30-BAND GLOBAL DSP",
                    style = if (isCompact) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    color = NeonPalette.Cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uiState.engineStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenAiEqDialog,
                    modifier = Modifier.size(if (isCompact) 36.dp else 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI EQ",
                        tint = NeonPalette.Purple,
                        modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)
                    )
                }
                IconButton(
                    onClick = onOpenAboutDialog,
                    modifier = Modifier.size(if (isCompact) 36.dp else 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Tentang",
                        tint = NeonPalette.TextSecondary,
                        modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onToggleMaster,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.masterEnabled) NeonPalette.Cyan else NeonPalette.CardSurfaceElevated,
                    contentColor = if (uiState.masterEnabled) NeonPalette.ObsidianBg else NeonPalette.TextSecondary
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(
                    horizontal = if (isCompact) 10.dp else 16.dp,
                    vertical = if (isCompact) 6.dp else 10.dp
                ),
                modifier = if (uiState.masterEnabled) {
                    Modifier.neonGlow(NeonPalette.Cyan, radius = 8.dp, cornerRadius = 8.dp, alpha = 0.35f)
                } else {
                    Modifier
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier
                        .size(if (isCompact) 16.dp else 18.dp)
                        .padding(end = 4.dp)
                )
                Text(
                    text = if (uiState.masterEnabled) "DSP ON" else "DSP OFF",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Text(
                text = "${uiState.outputFormat.badgeText} · ${uiState.outputFormat.deviceTypeLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.outputFormat.isHiRes) NeonPalette.Lime else NeonPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        if (uiState.outputFormat.isHiRes) NeonPalette.Lime.copy(alpha = 0.55f) else NeonPalette.Hairline,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = if (isCompact) 6.dp else 9.dp)
            )

            Text(
                text = if (uiState.limiterActive) "LIMITER ACTIVE" else "LIMITER STANDBY",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.limiterActive) NeonPalette.LaserRed else NeonPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        if (uiState.limiterActive) NeonPalette.LaserRed.copy(alpha = 0.65f) else NeonPalette.Hairline,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = if (isCompact) 6.dp else 9.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetStripCard(
    activePresetId: String,
    cardPadding: Dp,
    onSelectPreset: (EqPreset) -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(cardPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "PRESET KARAKTER SUARA",
            style = MaterialTheme.typography.labelSmall,
            color = NeonPalette.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BUILT_IN_PRESETS.forEach { preset ->
                val selected = activePresetId == preset.id
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    label = {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonPalette.Cyan.copy(alpha = 0.16f),
                        selectedLabelColor = NeonPalette.Cyan
                    ),
                    modifier = if (selected) {
                        Modifier.neonGlow(NeonPalette.Cyan, radius = 6.dp, cornerRadius = 8.dp, alpha = 0.25f)
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqualizerPanel(
    uiState: DspUiState,
    eqHeight: Dp,
    faderColumnWidth: Dp,
    xAxisLabelStride: Int,
    widthTier: ScreenWidthTier,
    cardPadding: Dp,
    onEditorModeChange: (EqEditorMode) -> Unit,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    onSmoothCurve: () -> Unit,
    onResetFlat: () -> Unit
) {
    val isCompact = widthTier == ScreenWidthTier.Compact
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(cardPadding),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = if (isCompact) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = uiState.editorMode == EqEditorMode.SLIDERS,
                    onClick = { onEditorModeChange(EqEditorMode.SLIDERS) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isCompact) "Faders" else "Fader Sliders",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = if (isCompact) Modifier.weight(1f) else Modifier
                )
                FilterChip(
                    selected = uiState.editorMode == EqEditorMode.TOUCH_DRAW,
                    onClick = { onEditorModeChange(EqEditorMode.TOUCH_DRAW) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Draw,
                            contentDescription = null,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isCompact) "Draw" else "Touch Draw Curve",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = if (isCompact) Modifier.weight(1f) else Modifier
                )
            }

            Row(
                modifier = if (isCompact) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onSmoothCurve,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(
                        horizontal = if (isCompact) 8.dp else 14.dp,
                        vertical = if (isCompact) 4.dp else 8.dp
                    ),
                    modifier = if (isCompact) Modifier.weight(1f) else Modifier
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier
                            .size(if (isCompact) 15.dp else 18.dp)
                            .padding(end = 4.dp)
                    )
                    Text("Smooth", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResetFlat,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(
                        horizontal = if (isCompact) 8.dp else 14.dp,
                        vertical = if (isCompact) 4.dp else 8.dp
                    ),
                    modifier = if (isCompact) Modifier.weight(1f) else Modifier
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .size(if (isCompact) 15.dp else 18.dp)
                            .padding(end = 4.dp)
                    )
                    Text(if (isCompact) "Flat" else "Reset Flat", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }

        if (uiState.editorMode == EqEditorMode.SLIDERS) {
            EqFaderSliders(
                bandGainsDb = uiState.bandGainsDb,
                onBandGainChange = onBandGainChange,
                sliderTrackHeight = (eqHeight - 44.dp).coerceAtLeast(136.dp),
                columnWidth = faderColumnWidth
            )
        } else {
            EqTouchDrawCanvas(
                bandGainsDb = uiState.bandGainsDb,
                onBandGainChange = onBandGainChange,
                height = eqHeight,
                xAxisLabelStride = xAxisLabelStride
            )
        }
    }
}

@Composable
private fun DynamicsControlPanel(
    preAmpDb: Float,
    limiterThresholdDb: Float,
    limiterRatio: Float,
    limiterActive: Boolean,
    cardPadding: Dp,
    knobSize: Dp,
    onPreAmpChange: (Float) -> Unit,
    onLimiterThresholdChange: (Float) -> Unit,
    onLimiterRatioChange: (Float) -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(cardPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "PRE-AMP & LIMITER ANTI-PECAH",
            style = MaterialTheme.typography.labelSmall,
            color = NeonPalette.TextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob(
                label = "Pre-Amp",
                valueText = String.format("%+.1f dB", preAmpDb),
                value = preAmpDb,
                valueRange = PRE_AMP_MIN_DB..PRE_AMP_MAX_DB,
                step = 0.5f,
                size = knobSize,
                color = NeonPalette.Cyan,
                onValueChange = onPreAmpChange
            )
            RotaryKnob(
                label = "Threshold",
                valueText = String.format("%.1f dB", limiterThresholdDb),
                value = limiterThresholdDb,
                valueRange = LIMITER_MIN_THRESHOLD_DB..LIMITER_MAX_THRESHOLD_DB,
                step = 0.1f,
                size = knobSize,
                color = if (limiterActive) NeonPalette.LaserRed else NeonPalette.Magenta,
                onValueChange = onLimiterThresholdChange
            )
            RotaryKnob(
                label = "Ratio",
                valueText = if (limiterRatio >= 95f) "LIMIT" else "${limiterRatio.toInt()}:1",
                value = limiterRatio,
                valueRange = 10f..100f,
                step = 5f,
                size = knobSize,
                color = NeonPalette.Lime,
                onValueChange = onLimiterRatioChange
            )
        }
    }
}

@Composable
private fun RotaryKnob(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    size: Dp,
    color: Color,
    onValueChange: (Float) -> Unit
) {
    val normalized = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val rangeSpan = valueRange.endInclusive - valueRange.start
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NeonPalette.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(valueRange.start, valueRange.endInclusive, step) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val sensitivity = rangeSpan / 180f
                        val raw = currentValue + ((dragAmount.x - dragAmount.y) * sensitivity)
                        val stepped = valueRange.start +
                            ((raw - valueRange.start) / step).roundToInt().toFloat() * step
                        currentOnValueChange(stepped.coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = if (size < 64.dp) 4.dp.toPx() else 5.dp.toPx()
                val radius = this.size.minDimension / 2f - strokeWidth
                drawArc(
                    color = NeonPalette.Hairline,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = 270f * normalized,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = NeonPalette.CardSurfaceElevated,
                    radius = radius * 0.72f,
                    center = center
                )
                drawCircle(
                    color = color.copy(alpha = 0.14f),
                    radius = radius * 0.68f,
                    center = center
                )
                val angleDegrees = 135f + 270f * normalized
                val angleRadians = Math.toRadians(angleDegrees.toDouble()).toFloat()
                val indicatorRadius = radius * 0.48f
                drawCircle(
                    color = color,
                    radius = if (size < 64.dp) 3.dp.toPx() else 4.dp.toPx(),
                    center = Offset(
                        center.x + cos(angleRadians) * indicatorRadius,
                        center.y + sin(angleRadians) * indicatorRadius
                    )
                )
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}
