package com.rafa.pro30banddsp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rafa.pro30banddsp.BuildConfig
import com.rafa.pro30banddsp.ui.theme.NeonPalette
import com.rafa.pro30banddsp.ui.theme.neonGlow

/**
 * Dialog About dengan versi aplikasi dinamis (BuildConfig.VERSION_NAME),
 * spesifikasi teknis mesin DSP, dan kartu credit pembuat "Created & Engineered by RAFA".
 */
@Composable
fun AboutDialog(
    onDismiss: () -> Unit
) {
    val specs = listOf(
        "Versi Aplikasi" to "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        "Audio Session" to "Global Output Mix (Session ID 0)",
        "Equalizer" to "30-Band ISO 1/3 Oktaf (25 Hz – 20 kHz)",
        "Rentang Gain" to "-15.0 dB hingga +15.0 dB",
        "Limiter" to "Attack 1 ms · Release 50 ms · Ratio 10:1 – Limit",
        "Dukungan Hi-Res" to "24-bit / 192 kHz (USB DAC & LDAC/aptX)",
        "Visualizer" to "30-Bar Post-DSP FFT dengan Peak-Hold",
        "AI Smart EQ" to "Gemini 2.5 Flash (HttpURLConnection + org.json)"
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neonGlow(NeonPalette.Cyan, radius = 16.dp, cornerRadius = 20.dp, alpha = 0.25f)
                .background(NeonPalette.CardSurface, RoundedCornerShape(20.dp))
                .border(1.dp, NeonPalette.Hairline, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = NeonPalette.Cyan
                    )
                    Text(
                        text = "TENTANG APLIKASI",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = NeonPalette.TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NeonPalette.ObsidianBg, RoundedCornerShape(14.dp))
                    .border(1.dp, NeonPalette.Cyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "PRO 30-BAND GLOBAL DSP",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonPalette.Cyan
                )
                Text(
                    text = "Created & Engineered by RAFA",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonPalette.TextPrimary
                )
            }

            HorizontalDivider(color = NeonPalette.Hairline)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                specs.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPalette.TextMuted
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPalette.TextPrimary
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonPalette.Cyan,
                    contentColor = NeonPalette.ObsidianBg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Tutup")
            }
        }
    }
}
