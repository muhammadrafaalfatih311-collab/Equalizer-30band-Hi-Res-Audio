paket com.rafa.pro30banddsp.ui.layout

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ScreenWidthTier {
    Ringkas, // < 600.dp
    Sedang, // 600.dp .. 840.dp
    Diperluas // > 840.dp
}

@Immutable
data class ResponsiveMetrics(
    val widthTier: ScreenWidthTier,
    val isLandscape: Boolean,
    val isShortHeight: Boolean,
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
 * perangkat lipat, organisasi lanskap, maupun tablet.
 */
@Composable
fungsi ingatResponsiveMetrics(): ResponsiveMetrics {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    kembalikan ingat(widthDp, heightDp, isLandscape) {
        val isShortHeight = tinggiDp < 600

        val tier = ketika {
            widthDp < 600 -> ScreenWidthTier.Compact
            widthDp <= 840 -> ScreenWidthTier.Medium
            else -> ScreenWidthTier.Expanded
        }

        val useTwoColumn = (isLandscape && widthDp >= 720) || tier == ScreenWidthTier.Expanded

        ResponsiveMetrics(
            widthTier = tier,
            isLandscape = isLandscape,
            isShortHeight = isShortHeight,
            useTwoColumnLayout = useTwoColumn,
            screenPadding = ketika (tier) {
                ScreenWidthTier.Compact -> 10.dp
                ScreenWidthTier.Medium -> 16.dp
                ScreenWidthTier.Expanded -> 24.dp
            },
            sectionSpacing = jika (isLandscape || isShortHeight) 10.dp jika tidak 14.dp,
            tinggi visualizer = ketika {
                isLandscape -> 104.dp
                isShortHeight -> 120 dp
                tier == ScreenWidthTier.Compact -> 128.dp
                jika tidak -> 160 dp
            },
            eqEditorHeight = ketika {
                isLandscape -> 210.dp
                isShortHeight -> 220 dp
                tier == ScreenWidthTier.Compact -> 252.dp
                jika tidak -> 300.dp
            },
            faderColumnWidth = ketika (tier) {
                ScreenWidthTier.Compact -> 48.dp
                ScreenWidthTier.Medium -> 52 dp
                ScreenWidthTier.Expanded -> 56.dp
            },
            xAxisLabelStride = ketika (tier) {
                ScreenWidthTier.Compact -> 5
                ScreenWidthTier.Medium -> 3
                ScreenWidthTier.Expanded -> 2
            }
        )
    }
}
