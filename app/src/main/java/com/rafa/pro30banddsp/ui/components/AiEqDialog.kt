package com.rafa.pro30banddsp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rafa.pro30banddsp.model.AiEqResult
import com.rafa.pro30banddsp.ui.theme.NeonPalette
import com.rafa.pro30banddsp.ui.theme.neonGlow

/** Dialog untuk membuat preset AI Smart EQ melalui Gemini API. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiEqDialog(
    isGenerating: Boolean,
    errorMessage: String?,
    lastResult: AiEqResult?,
    customApiKey: String,
    onDismiss: () -> Unit,
    onCustomApiKeyChange: (String) -> Unit,
    onGenerate: (prompt: String) -> Unit,
) {
    var promptText by remember { mutableStateOf("") }
    var apiKeyText by remember { mutableStateOf(customApiKey) }

    val examplePrompts = listOf(
        "Bass dalam untuk EDM tapi vokal tetap jernih",
        "Suara akustik hangat untuk headset",
        "Dialog podcast tegas tanpa desis",
        "Rock panggung dengan snare punchy"
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neonGlow(NeonPalette.Purple, radius = 16.dp, cornerRadius = 20.dp, alpha = 0.28f)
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = NeonPalette.Purple
                    )
                    Text(
                        text = "AI SMART EQ GENERATOR",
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
}

            HorizontalDivider(color = NeonPalette.Hairline)

            Text(
                text = "Kunci API Google (opsional; kunci kustom mengesampingkan konfigurasi aplikasi). DSP tetap berfungsi offline tanpa kunci.",
                style = MaterialTheme.typography.bodySmall,
                color = NeonPalette.TextSecondary
            )

            OutlinedTextField(
                value = apiKeyText,
                onValueChange = {
                    apiKeyText = it
                    onCustomApiKeyChange(it)
                },
                label = { Text("GOOGLE_API_KEY") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Jelaskan karakter suara yang diinginkan. Gemini akan menghasilkan 30 nilai gain dB, Pre-Amp, dan Limiter Threshold.",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("Deskripsi karakter suara") },
                placeholder = { Text("Contoh: Bass dalam untuk EDM tapi vokal jernih") },
                minLines = 3,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                examplePrompts.forEach { sample ->
                    OutlinedButton(
                        onClick = { promptText = sample },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPalette.TextSecondary
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonPalette.LaserRed
                )
            }

            if (lastResult != null && errorMessage == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NeonPalette.ObsidianBg, RoundedCornerShape(12.dp))
                        .border(1.dp, NeonPalette.Lime.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Diterapkan: ${lastResult.presetName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonPalette.Lime
                    )
                    Text(
                        text = lastResult.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = String.format(
                            "Pre-Amp: %+.1f dB · Limiter: %.1f dB",
                            lastResult.preAmpDb,
                            lastResult.limiterThresholdDb
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonPalette.Cyan
                    )
                }
            }

            Button(
                onClick = { onGenerate(promptText) },
                enabled = !isGenerating && promptText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonPalette.Purple,
                    contentColor = NeonPalette.TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = NeonPalette.TextPrimary
                    )
                } else {
                    Text(text = "Buat & Terapkan Kurva 30-Band")
                }
            }
        }
    }
