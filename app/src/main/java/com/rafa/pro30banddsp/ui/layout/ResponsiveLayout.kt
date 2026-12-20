package com.rafa.pro30banddsp.ui.layout

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ScreenWidthTier {
    Compact,  // < 600.dp
    Medium,   // 600.dp .. 840.dp
    Expanded  // > 840.dp
}

@Immutable
data class ResponsiveMetrics(
    val widthTier: ScreenWidthTier,
    val isLandscape: Boolean,
    val useTwoColumnLayout: Boolean,
    val screenPadding: Dp,
    val sectionSpacing: Dp,
    val visualizerHeight: Dp,
    val eqEditorHeight: Dp,
    val faderColumnWidth: Dp,
    val xAxisLabelStride: Int
)

/**
 * Klasifikasi layar otomatis untuk mencegah elemen bertumpuk di ponsel,
 * perangkat lipat, orientasi lanskap, maupun tablet.
 */
@Composable
fun rememberResponsiveMetrics(): ResponsiveMetrics {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val tier = when {
        widthDp < 600 -> ScreenWidthTier.Compact
        widthDp <= 840 -> ScreenWidthTier.Medium
        else -> ScreenWidthTier.Expanded
    }

    val useTwoColumn = isLandscape || tier == ScreenWidthTier.Expanded

    return ResponsiveMetrics(
        widthTier = tier,
        isLandscape = isLandscape,
        useTwoColumnLayout = useTwoColumn,
        screenPadding = when (tier) {
            ScreenWidthTier.Compact -> 14.dp
            ScreenWidthTier.Medium -> 18.dp
            ScreenWidthTier.Expanded -> 24.dp
        },
        sectionSpacing = if (isLandscape) 12.dp else 14.dp,
        visualizerHeight = when {
            isLandscape -> 112.dp
            tier == ScreenWidthTier.Compact -> 136.dp
            else -> 160.dp
        },
        eqEditorHeight = when {
            isLandscape -> 230.dp
            tier == ScreenWidthTier.Compact -> 268.dp
            else -> 300.dp
        },
        faderColumnWidth = when (tier) {
            ScreenWidthTier.Compact -> 48.dp
            ScreenWidthTier.Medium -> 52.dp
            ScreenWidthTier.Expanded -> 56.dp
        },
        xAxisLabelStride = when (tier) {
            ScreenWidthTier.Compact -> 5
            ScreenWidthTier.Medium -> 3
            ScreenWidthTier.Expanded -> 2
        }
    )
}
