package com.rafa.pro30banddsp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Key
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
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
import com.rafa.pro30banddsp.ui.layout.rememberResponsiveMetrics
import com.rafa.pro30banddsp.ui.theme.NeonPalette
import com.rafa.pro30banddsp.ui.theme.neonGlow

/**
 * Antarmuka utama responsif anti-bertumpuk:
 * - Portrait: satu kolom vertikal dengan FlowRow preset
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
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeonPalette.ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(scrollState)
            .padding(metrics.screenPadding),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
        HeaderSection(
            uiState = uiState,
            widthTier = metrics.widthTier,
            onToggleMaster = onToggleMaster,
            onOpenAiEqDialog = onOpenAiEqDialog,
            onOpenAboutDialog = onOpenAboutDialog
        )

        if (metrics.useTwoColumnLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    PostDspVisualizerBar(
                        levels = uiState.visualizerLevels,
                        peaks = uiState.visualizerPeaks,
                        masterEnabled = uiState.masterEnabled,
                        hasPermission = uiState.visualizerGranted,
                        onRequestPermission = onRequestVisualizerPermission,
                        height = metrics.visualizerHeight
                    )
                    DynamicsControlPanel(
                        preAmpDb = uiState.preAmpDb,
                        limiterThresholdDb = uiState.limiterThresholdDb,
                        limiterRatio = uiState.limiterRatio,
                        limiterActive = uiState.limiterActive,
                        onPreAmpChange = onPreAmpChange,
                        onLimiterThresholdChange = onLimiterThresholdChange,
                        onLimiterRatioChange = onLimiterRatioChange
                    )
                    PresetStripCard(
                        activePresetId = uiState.activePresetId,
                        onSelectPreset = onSelectPreset
                    )
                }

                Column(
                    modifier = Modifier.weight(1.45f),
                    verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    EqualizerPanel(
                        uiState = uiState,
                        eqHeight = metrics.eqEditorHeight,
                        faderColumnWidth = metrics.faderColumnWidth,
                        xAxisLabelStride = metrics.xAxisLabelStride,
                        widthTier = metrics.widthTier,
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
                height = metrics.visualizerHeight
            )
            PresetStripCard(
                activePresetId = uiState.activePresetId,
                onSelectPreset = onSelectPreset
            )
            EqualizerPanel(
                uiState = uiState,
                eqHeight = metrics.eqEditorHeight,
                faderColumnWidth = metrics.faderColumnWidth,
                xAxisLabelStride = metrics.xAxisLabelStride,
                widthTier = metrics.widthTier,
                onEditorModeChange = onEditorModeChange,
                onBandGainChange = onBandGainChange,
                onSmoothCurve = onSmoothCurve,
                onResetFlat = onResetFlat
            )
            DynamicsControlPanel(
                preAmpDb = uiState.preAmpDb,
                limiterThresholdDb = uiState.limiterThresholdDb,
                limiterRatio = uiState.limiterRatio,
                limiterActive = uiState.limiterActive,
                onPreAmpChange = onPreAmpChange,
                onLimiterThresholdChange = onLimiterThresholdChange,
                onLimiterRatioChange = onLimiterRatioChange
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderSection(
    uiState: DspUiState,
    widthTier: com.rafa.pro30banddsp.ui.layout.ScreenWidthTier,
    onToggleMaster: () -> Unit,
    onOpenAiEqDialog: () -> Unit,
    onOpenAboutDialog: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neonGlow(
                color = if (uiState.masterEnabled) NeonPalette.Cyan else NeonPalette.Hairline,
                radius = 12.dp,
                cornerRadius = 16.dp,
                alpha = if (uiState.masterEnabled) 0.22f else 0.08f
            )
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PRO 30-BAND GLOBAL DSP",
                    style = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                        MaterialTheme.typography.titleMedium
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
                    color = NeonPalette.TextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenAiEqDialog) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI EQ",
                        tint = NeonPalette.Purple
                    )
                }
                IconButton(onClick = onOpenAboutDialog) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Tentang",
                        tint = NeonPalette.TextSecondary
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onToggleMaster,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.masterEnabled) NeonPalette.Cyan else NeonPalette.CardSurfaceElevated,
                    contentColor = if (uiState.masterEnabled) NeonPalette.ObsidianBg else NeonPalette.TextSecondary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = if (uiState.masterEnabled) {
                    Modifier.neonGlow(NeonPalette.Cyan, radius = 10.dp, cornerRadius = 10.dp, alpha = 0.4f)
                } else {
                    Modifier
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(text = if (uiState.masterEnabled) "DSP ON" else "DSP OFF")
            }

            Text(
                text = "${uiState.outputFormat.badgeText} · ${uiState.outputFormat.deviceTypeLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = if (uiState.outputFormat.isHiRes) NeonPalette.Lime else NeonPalette.TextSecondary,
                modifier = Modifier
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        if (uiState.outputFormat.isHiRes) NeonPalette.Lime.copy(alpha = 0.55f) else NeonPalette.Hairline,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )

            Text(
                text = if (uiState.limiterActive) "LIMITER ACTIVE" else "LIMITER STANDBY",
                style = MaterialTheme.typography.labelMedium,
                color = if (uiState.limiterActive) NeonPalette.LaserRed else NeonPalette.TextMuted,
                modifier = Modifier
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        if (uiState.limiterActive) NeonPalette.LaserRed.copy(alpha = 0.65f) else NeonPalette.Hairline,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetStripCard(
    activePresetId: String,
    onSelectPreset: (EqPreset) -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "PRESET KARAKTER SUARA",
            style = MaterialTheme.typography.labelMedium,
            color = NeonPalette.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BUILT_IN_PRESETS.forEach { preset ->
                val selected = activePresetId == preset.id
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonPalette.Cyan.copy(alpha = 0.16f),
                        selectedLabelColor = NeonPalette.Cyan
                    ),
                    modifier = if (selected) {
                        Modifier.neonGlow(NeonPalette.Cyan, radius = 8.dp, cornerRadius = 8.dp, alpha = 0.25f)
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
    eqHeight: androidx.compose.ui.unit.Dp,
    faderColumnWidth: androidx.compose.ui.unit.Dp,
    xAxisLabelStride: Int,
    widthTier: com.rafa.pro30banddsp.ui.layout.ScreenWidthTier,
    onEditorModeChange: (EqEditorMode) -> Unit,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    onSmoothCurve: () -> Unit,
    onResetFlat: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                },
                horizontalArrangement = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                    Arrangement.SpaceEvenly
                } else {
                    Arrangement.spacedBy(8.dp)
                }
            ) {
                FilterChip(
                    selected = uiState.editorMode == EqEditorMode.SLIDERS,
                    onClick = { onEditorModeChange(EqEditorMode.SLIDERS) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Tune, contentDescription = null)
                    },
                    label = {
                        Text(
                            text = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                                "Faders"
                            } else {
                                "Fader Sliders"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Modifier
                    }
                )
                FilterChip(
                    selected = uiState.editorMode == EqEditorMode.TOUCH_DRAW,
                    onClick = { onEditorModeChange(EqEditorMode.TOUCH_DRAW) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Draw, contentDescription = null)
                    },
                    label = {
                        Text(
                            text = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                                "Draw Curve"
                            } else {
                                "Touch Draw Curve"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Modifier
                    }
                )
            }

            Row(
                modifier = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                },
                horizontalArrangement = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                    Arrangement.SpaceEvenly
                } else {
                    Arrangement.spacedBy(8.dp)
                }
            ) {
                OutlinedButton(
                    onClick = onSmoothCurve,
                    shape = RoundedCornerShape(10.dp),
                    modifier = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Smooth")
                }
                OutlinedButton(
                    onClick = onResetFlat,
                    shape = RoundedCornerShape(10.dp),
                    modifier = if (widthTier == com.rafa.pro30banddsp.ui.layout.ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Reset Flat")
                }
            }
        }

        if (uiState.editorMode == EqEditorMode.SLIDERS) {
            EqFaderSliders(
                bandGainsDb = uiState.bandGainsDb,
                onBandGainChange = onBandGainChange,
                sliderTrackHeight = (eqHeight - 54.dp).coerceAtLeast(150.dp),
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
    onPreAmpChange: (Float) -> Unit,
    onLimiterThresholdChange: (Float) -> Unit,
    onLimiterRatioChange: (Float) -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "PRE-AMP & LIMITER ANTI-PECAH",
            style = MaterialTheme.typography.labelMedium,
            color = NeonPalette.TextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pre-Amp Gain", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = String.format("%+.1f dB", preAmpDb),
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonPalette.Cyan
                )
            }
            Slider(
                value = preAmpDb,
                onValueChange = onPreAmpChange,
                valueRange = PRE_AMP_MIN_DB..PRE_AMP_MAX_DB,
                colors = SliderDefaults.colors(
                    thumbColor = NeonPalette.Cyan,
                    activeTrackColor = NeonPalette.Cyan,
                    inactiveTrackColor = NeonPalette.Hairline
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob(
                label = "Limiter Threshold",
                valueText = String.format("%.1f dB", limiterThresholdDb),
                value = limiterThresholdDb,
                valueRange = LIMITER_MIN_THRESHOLD_DB..LIMITER_MAX_THRESHOLD_DB,
                step = 0.1f,
                color = if (limiterActive) NeonPalette.LaserRed else NeonPalette.Magenta,
                onValueChange = onLimiterThresholdChange
            )
            RotaryKnob(
                label = "Limiter Ratio",
                valueText = if (limiterRatio >= 95f) "LIMIT" else "${limiterRatio.toInt()}:1",
                value = limiterRatio,
                valueRange = 10f..100f,
                step = 5f,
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
    color: androidx.compose.ui.graphics.Color,
    onValueChange: (Float) -> Unit
) {
    val normalized = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val rangeSpan = valueRange.endInclusive - valueRange.start

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NeonPalette.TextSecondary
        )
        Box(
            modifier = Modifier
                .size(72.dp)
                .pointerInput(valueRange.start, valueRange.endInclusive, step) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val sensitivity = rangeSpan / 180f
                        val raw = value + ((dragAmount.x - dragAmount.y) * sensitivity)
                        val stepped = valueRange.start +
                            ((raw - valueRange.start) / step).toInt().toFloat() * step
                        onValueChange(stepped.coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                val radius = size.minDimension / 2f - strokeWidth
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
                    radius = 4.dp.toPx(),
                    center = Offset(
                        center.x + kotlin.math.cos(angleRadians) * indicatorRadius,
                        center.y + kotlin.math.sin(angleRadians) * indicatorRadius
                    )
                )
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}
