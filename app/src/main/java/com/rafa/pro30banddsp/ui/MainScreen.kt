paket com.rafa.pro30banddsp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
 * Antarmuka utama responsif anti-bertumpuk:
 * - Potret: satu kolom vertikal dengan preset FlowRow
 * - Pemandangan / Tablet: dua kolom sejajar otomatis
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    uiState: DspUiState,
    onToggleMaster: () -> Unit,
    onBandGainChange: (indeks: Int, gainDb: Float) -> Unit,
    onSelectPreset: (EqPreset) -> Satuan,
    onEditorModeChange: (EqEditorMode) -> Unit,
    pada Kurva Halus: () -> Unit,
    onResetFlat: () -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onLimiterThresholdChange: (Float) -> Satuan,
    onLimiterRatioChange: (Mengambang) -> Satuan,
    onRequestVisualizerPermission: () -> Unit,
    padaOpenAiEqDialog: () -> Unit,
    padaOpenAboutDialog: () -> Unit
) {
    val metrics = rememberResponsiveMetrics()
    val scrollState = rememberScrollState()

    Kolom(
        pengubah = Pengubah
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

        jika (metrics.useTwoColumnLayout) {
            Baris(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                Kolom(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    PostDspVisualizerBar(
                        levels = uiState.visualizerLevels,
                        peaks = uiState.visualizerPeaks,
                        masterEnabled = uiState.masterEnabled,
                        hasPermission = uiState.visualizerGranted,
                        onRequestPermission = onRequestVisualizerPermission,
                        tinggi = metrics.visualizerHeight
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

                Kolom(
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
                tinggi = metrics.visualizerHeight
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
    widthTier: ScreenWidthTier,
    onToggleMaster: () -> Unit,
    padaOpenAiEqDialog: () -> Unit,
    padaOpenAboutDialog: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Kolom(
        pengubah = Pengubah
            .fillMaxWidth()
            .neonGlow(
                warna = jika (uiState.masterEnabled) NeonPalette.Cyan jika tidak NeonPalette.Hairline,
                radius = 12 dp,
                cornerRadius = 16.dp,
                alpha = jika (uiState.masterEnabled) 0.22f jika tidak 0.08f
            )
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Baris(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Kolom(pengubah = Pengubah.bobot(1f)) {
                Teks(
                    teks = "PRO 30-BAND GLOBAL DSP",
                    gaya = jika (widthTier == ScreenWidthTier.Compact) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    warna = NeonPalette.Cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Teks(
                    teks = uiState.engineStatus,
                    style = MaterialTheme.typography.labelSmall,
                    warna = NeonPalette.TextSecondary
                )
            }

            Baris(penyelarasan vertikal = Penyelarasan.PusatVertikal) {
                IconButton(onClick = onOpenAiEqDialog) {
                    Ikon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Kecerdasan Buatan AI",
                        tint = NeonPalette.Ungu
                    )
                }
                IconButton(onClick = onOpenAboutDialog) {
                    Ikon(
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
            Tombol(
                onClick = onToggleMaster,
                warna = ButtonDefaults.buttonColors(
                    containerColor = jika (uiState.masterEnabled) NeonPalette.Cyan else NeonPalette.CardSurfaceElevated,
                    contentColor = jika (uiState.masterEnabled) NeonPalette.ObsidianBg else NeonPalette.TextSecondary
                ),
                bentuk = Bentuk Sudut Membulat (10 dp),
                pengubah = jika (uiState.masterEnabled) {
                    Modifier.neonGlow(NeonPalette.Cyan, radius = 10.dp, cornerRadius = 10.dp, alpha = 0.4f)
                } else {
                    Pengubah
                }
            ) {
                Ikon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    pengubah = Pengubah.padding(akhir = 6.dp)
                )
                Teks(teks = jika (uiState.masterEnabled) "DSP AKTIF" else "DSP NONAKTIF")
            }

            Teks(
                teks = "${uiState.outputFormat.badgeText} · ${uiState.outputFormat.deviceTypeLabel}",
                style = MaterialTheme.typography.labelMedium,
                warna = jika (uiState.outputFormat.isHiRes) NeonPalette.Lime else NeonPalette.TextSecondary,
                pengubah = Pengubah
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        jika (uiState.outputFormat.isHiRes) NeonPalette.Lime.copy(alpha = 0.55f) else NeonPalette.Hairline,
                        Bentuk Sudut Membulat (10 dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )

            Teks(
                teks = jika (uiState.limiterActive) "LIMITER AKTIF" else "LIMITER SIAGA",
                style = MaterialTheme.typography.labelMedium,
                warna = jika (uiState.limiterActive) NeonPalette.LaserRed jika tidak NeonPalette.TextMuted,
                pengubah = Pengubah
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        jika (uiState.limiterActive) NeonPalette.LaserRed.copy(alpha = 0.65f) else NeonPalette.Hairline,
                        Bentuk Sudut Membulat (10 dp)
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
    onSelectPreset: (EqPreset) -> Satuan
) {
    val shape = RoundedCornerShape(16.dp)
    Kolom(
        pengubah = Pengubah
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Teks(
            text = "PRESET KARAKTER SUARA",
            style = MaterialTheme.typography.labelMedium,
            warna = NeonPalette.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BUILT_IN_PRESETS.forEach { preset ->
                val selected = activePresetId == preset.id
                FilterChip(
                    terpilih = terpilih,
                    onClick = { onSelectPreset(preset) },
                    label = { Teks(nama preset) },
                    warna = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonPalette.Cyan.copy(alpha = 0.16f),
                        selectedLabelColor = NeonPalette.Cyan
                    ),
                    pengubah = jika (terpilih) {
                        Modifier.neonGlow(NeonPalette.Cyan, radius = 8.dp, cornerRadius = 8.dp, alpha = 0.25f)
                    } else {
                        Pengubah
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
    onEditorModeChange: (EqEditorMode) -> Unit,
    onBandGainChange: (indeks: Int, gainDb: Float) -> Unit,
    pada Kurva Halus: () -> Unit,
    onResetFlat: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Kolom(
        pengubah = Pengubah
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
            Baris(
                pengubah = jika (widthTier == ScreenWidthTier.Compact) {
                    Modifier.fillMaxWidth()
                } else {
                    Pengubah
                },
                horizontalArrangement = jika (widthTier == ScreenWidthTier.Compact) {
                    Arrangement.spacedBy(8.dp)
                } else {
                    Arrangement.spacedBy(8.dp)
                }
            ) {
                FilterChip(
                    terpilih = uiState.editorMode == EqEditorMode.SLIDERS,
                    onClick = { onEditorModeChange(EqEditorMode.SLIDERS) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Tune, contentDescription = null)
                    },
                    label = {
                        Teks(
                            teks = jika (widthTier == ScreenWidthTier.Compact) {
                                "Fader"
                            } else {
                                "Fader Sliders"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    pengubah = jika (widthTier == ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Pengubah
                    }
                )
                FilterChip(
                    dipilih = uiState.editorMode == EqEditorMode.TOUCH_DRAW,
                    onClick = { onEditorModeChange(EqEditorMode.TOUCH_DRAW) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Draw, contentDescription = null)
                    },
                    label = {
                        Teks(
                            teks = jika (widthTier == ScreenWidthTier.Compact) {
                                "Gambar Kurva"
                            } else {
                                "Sentuh Gambar Kurva"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    pengubah = jika (widthTier == ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Pengubah
                    }
                )
            }

            Baris(
                pengubah = jika (widthTier == ScreenWidthTier.Compact) {
                    Modifier.fillMaxWidth()
                } else {
                    Pengubah
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSmoothCurve,
                    bentuk = Bentuk Sudut Membulat (10 dp),
                    pengubah = jika (widthTier == ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Pengubah
                    }
                ) {
                    Ikon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        pengubah = Pengubah.padding(akhir = 6.dp)
                    )
                    Teks ("Halus")
                }
                OutlinedButton(
                    onClick = onResetFlat,
                    bentuk = Bentuk Sudut Membulat (10 dp),
                    pengubah = jika (widthTier == ScreenWidthTier.Compact) {
                        Modifier.weight(1f)
                    } else {
                        Pengubah
                    }
                ) {
                    Ikon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        pengubah = Pengubah.padding(akhir = 6.dp)
                    )
                    Teks ("Reset Flat")
                }
            }
        }

        jika (uiState.editorMode == EqEditorMode.SLIDERS) {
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
                tinggi = eqHeight,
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
    onLimiterThresholdChange: (Float) -> Satuan,
    onLimiterRatioChange: (Mengambang) -> Satuan
) {
    val shape = RoundedCornerShape(16.dp)
    Kolom(
        pengubah = Pengubah
            .fillMaxWidth()
            .background(NeonPalette.CardSurface, shape)
            .border(1.dp, NeonPalette.Hairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Teks(
            text = "PRE-AMP & LIMITER ANTI-PECAH",
            style = MaterialTheme.typography.labelMedium,
            warna = NeonPalette.TextPrimary
        )

        Baris(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Kenop Putar(
                label = "Penguatan Pra-Amplifikasi",
                valueText = String.format("%+.1f dB", preAmpDb),
                nilai = preAmpDb,
                valueRange = PRE_AMP_MIN_DB..PRE_AMP_MAX_DB,
                langkah = 0,5f,
                warna = NeonPalette.Cyan,
                onValueChange = onPreAmpChange
            )
            Kenop Putar(
                label = "Thr. Pembatas",
                valueText = String.format("%.1f dB", limiterThresholdDb),
                nilai = limiterThresholdDb,
                valueRange = LIMITER_MIN_THRESHOLD_DB..LIMITER_MAX_THRESHOLD_DB,
                langkah = 0,1f,
                warna = jika (limiterActive) NeonPalette.LaserRed jika tidak NeonPalette.Magenta,
                onValueChange = onLimiterThresholdChange
            )
            Kenop Putar(
                label = "Rasio Pembatas",
                valueText = jika (limiterRatio >= 95f) "BATAS" else "${limiterRatio.toInt()}:1",
                nilai = limiterRatio,
                valueRange = 10f..100f,
                langkah = 5f,
                warna = NeonPalette.Lime,
                onValueChange = onLimiterRatioChange
            )
        }
    }
}

@Composable
kesenangan pribadi RotaryKnob(
    label: String,
    valueText: String,
    nilai: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    langkah: Mengapung,
    warna: Warna,
    onValueChange: (Float) -> Unit
) {
    val normalized = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val rangeSpan = valueRange.endInclusive - valueRange.start
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Kolom(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        pengubah = Pengubah.padding(horizontal = 4.dp)
    ) {
        Teks(
            teks = label,
            style = MaterialTheme.typography.labelSmall,
            warna = NeonPalette.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Kotak(
            pengubah = Pengubah
                .ukuran (72 dp)
                .pointerInput(valueRange.start, valueRange.endInclusive, step) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        sensitivitas val = rentangSpan / 180f
                        val raw = currentValue + ((dragAmount.x - dragAmount.y) * sensitivity)
                        val stepped = valueRange.start +
                            ((raw - valueRange.start) / step).roundToInt().toFloat() * step
                        currentOnValueChange(stepped.coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Kanvas(pengubah = Pengubah.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                val radius = size.minDimension / 2f - strokeWidth
                drawArc(
                    warna = NeonPalette.Hairline,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    ukuran = Ukuran(jari-jari * 2f, jari-jari * 2f),
                    gaya = Garis(lebar = lebar garis, ujung = ujung garis.Bulat)
                )
                drawArc(
                    warna = warna,
                    startAngle = 135f,
                    Sudut sapuan = 270f * dinormalisasi,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    ukuran = Ukuran(jari-jari * 2f, jari-jari * 2f),
                    gaya = Garis(lebar = lebar garis, ujung = ujung garis.Bulat)
                )
                drawCircle(
                    warna = NeonPalette.CardSurfaceElevated,
                    jari-jari = jari-jari * 0,72f,
                    tengah = tengah
                )
                drawCircle(
                    warna = warna.salin(alpha = 0.14f),
                    jari-jari = jari-jari * 0,68f,
                    tengah = tengah
                )
                val angleDegrees = 135f + 270f * normalized
                val angleRadians = Math.toRadians(angleDegrees.toDouble()).toFloat()
                val indicatorRadius = radius * 0.48f
                drawCircle(
                    warna = warna,
                    radius = 4.dp.toPx(),
                    tengah = Offset(
                        pusat.x + cos(sudutRadian) * indikatorRadius,
                        pusat.y + sin(sudutRadian) * indikatorRadius
                    )
                )
            }
        }
        Teks(
            teks = nilaiTeks,
            style = MaterialTheme.typography.labelMedium,
            warna = warna
        )
    }
}
