package com.rafa.pro30banddsp

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.rafa.pro30banddsp.data.DspPreferences
import com.rafa.pro30banddsp.dsp.AiEqPresetGenerator
import com.rafa.pro30banddsp.dsp.GlobalDsp30Engine
import com.rafa.pro30banddsp.dsp.HiResAudioMonitor
import com.rafa.pro30banddsp.dsp.PostDspVisualizerEngine
import com.rafa.pro30banddsp.model.AiEqResult
import com.rafa.pro30banddsp.model.DspUiState
import com.rafa.pro30banddsp.model.EqEditorMode
import com.rafa.pro30banddsp.model.EqPreset
import com.rafa.pro30banddsp.model.smoothEqCurve
import com.rafa.pro30banddsp.service.DspForegroundService
import com.rafa.pro30banddsp.ui.MainScreen
import com.rafa.pro30banddsp.ui.components.AboutDialog
import com.rafa.pro30banddsp.ui.components.AiEqDialog
import com.rafa.pro30banddsp.ui.theme.Pro30BandGlobalDspTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var preferences: DspPreferences
    private lateinit var hiResMonitor: HiResAudioMonitor
    private lateinit var visualizerEngine: PostDspVisualizerEngine

    private var dspService: DspForegroundService? = null
    private var serviceBound = false

    private var uiState by mutableStateOf(DspUiState())
    private var showAiDialog by mutableStateOf(false)
    private var openApiKeyTab by mutableStateOf(false)
    private var showAboutDialog by mutableStateOf(false)
    private var aiGenerating by mutableStateOf(false)
    private var aiError by mutableStateOf<String?>(null)
    private var aiLastResult by mutableStateOf<AiEqResult?>(null)

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val started = visualizerEngine.start(GlobalDsp30Engine.GLOBAL_AUDIO_SESSION_ID)
            uiState = uiState.copy(visualizerGranted = started)
        } else {
            uiState = uiState.copy(visualizerGranted = false)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notifikasi opsional pada Android 13+; service tetap berjalan */ }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val localBinder = service as? DspForegroundService.LocalBinder ?: return
            dspService = localBinder.getService()
            serviceBound = true
            val engine = localBinder.getService().dspEngine
            uiState = uiState.copy(
                engineStatus = engine.statusMessage,
                engineUsingFallback = engine.isUsingFallback,
                limiterActive = engine.isLimiterLikelyEngaging()
            )
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            dspService = null
            serviceBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        preferences = DspPreferences(this)
        uiState = DspUiState(
            masterEnabled = preferences.getMasterEnabled(),
            bandGainsDb = preferences.getBandGains(),
            preAmpDb = preferences.getPreAmpDb(),
            limiterThresholdDb = preferences.getLimiterThresholdDb(),
            limiterRatio = preferences.getLimiterRatio(),
            activePresetId = preferences.getActivePresetId(),
            hasApiKey = AiEqPresetGenerator.resolveEffectiveApiKey(preferences.getCustomApiKey()).isNotEmpty()
        )

        hiResMonitor = HiResAudioMonitor(this) { format ->
            uiState = uiState.copy(outputFormat = format)
        }
        hiResMonitor.start()

        visualizerEngine = PostDspVisualizerEngine { levels, peaks ->
            runOnUiThread {
                uiState = uiState.copy(
                    visualizerLevels = levels,
                    visualizerPeaks = peaks,
                    limiterActive = dspService?.dspEngine?.isLimiterLikelyEngaging() == true ||
                        peaks.any { it > 0.94f }
                )
            }
        }

        requestNotificationPermissionIfNeeded()
        startAndBindDspService()

        if (hasRecordAudioPermission()) {
            val started = visualizerEngine.start(GlobalDsp30Engine.GLOBAL_AUDIO_SESSION_ID)
            uiState = uiState.copy(visualizerGranted = started)
        }

        setContent {
            Pro30BandGlobalDspTheme {
                val scope = rememberCoroutineScope()

                MainScreen(
                    uiState = uiState,
                    onToggleMaster = ::toggleMaster,
                    onBandGainChange = ::updateBandGain,
                    onSelectPreset = ::applyPreset,
                    onEditorModeChange = { mode -> uiState = uiState.copy(editorMode = mode) },
                    onSmoothCurve = ::smoothCurve,
                    onResetFlat = ::resetFlat,
                    onPreAmpChange = ::updatePreAmp,
                    onLimiterThresholdChange = ::updateLimiterThreshold,
                    onLimiterRatioChange = ::updateLimiterRatio,
                    onRequestVisualizerPermission = {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenAiEqDialog = {
                        openApiKeyTab = false
                        aiError = null
                        showAiDialog = true
                    },
                    onOpenApiKeyDialog = {
                        openApiKeyTab = true
                        aiError = null
                        showAiDialog = true
                    },
                    onOpenAboutDialog = { showAboutDialog = true }
                )

                if (showAiDialog) {
                    AiEqDialog(
                        initialTabIsKeySettings = openApiKeyTab,
                        savedCustomApiKey = preferences.getCustomApiKey(),
                        isGenerating = aiGenerating,
                        errorMessage = aiError,
                        lastResult = aiLastResult,
                        onDismiss = { showAiDialog = false },
                        onGenerate = { prompt ->
                            scope.launch {
                                aiGenerating = true
                                aiError = null
                                val result = AiEqPresetGenerator.generatePreset(
                                    userPrompt = prompt,
                                    customApiKey = preferences.getCustomApiKey()
                                )
                                aiGenerating = false
                                result.onSuccess { eq ->
                                    aiLastResult = eq
                                    applyGainsAndDynamics(
                                        gains = eq.bandGainsDb,
                                        preAmp = eq.preAmpDb,
                                        limiterThreshold = eq.limiterThresholdDb,
                                        presetId = "ai_custom"
                                    )
                                }.onFailure { err ->
                                    aiError = err.message
                                }
                            }
                        },
                        onSaveApiKey = { key ->
                            preferences.saveCustomApiKey(key)
                            uiState = uiState.copy(
                                hasApiKey = AiEqPresetGenerator.resolveEffectiveApiKey(key).isNotEmpty()
                            )
                        },
                        onClearApiKey = {
                            preferences.clearCustomApiKey()
                            uiState = uiState.copy(
                                hasApiKey = AiEqPresetGenerator.resolveEffectiveApiKey("").isNotEmpty()
                            )
                        }
                    )
                }

                if (showAboutDialog) {
                    AboutDialog(onDismiss = { showAboutDialog = false })
                }
            }
        }
    }

    private fun toggleMaster() {
        val next = !uiState.masterEnabled
        preferences.saveMasterEnabled(next)
        dspService?.dspEngine?.setMasterEnabled(next)
        dspService?.updateNotification(next)
        uiState = uiState.copy(
            masterEnabled = next,
            limiterActive = next && (dspService?.dspEngine?.isLimiterLikelyEngaging() == true)
        )
    }

    private fun updateBandGain(index: Int, gainDb: Float) {
        val updated = uiState.bandGainsDb.toMutableList()
        if (index !in updated.indices) return
        updated[index] = gainDb.coerceIn(-15f, 15f)
        preferences.saveBandGains(updated)
        preferences.saveActivePresetId("custom")
        dspService?.dspEngine?.setBandGain(index, updated[index])
        uiState = uiState.copy(
            bandGainsDb = updated,
            activePresetId = "custom",
            limiterActive = dspService?.dspEngine?.isLimiterLikelyEngaging() == true
        )
    }

    private fun applyPreset(preset: EqPreset) {
        applyGainsAndDynamics(
            gains = preset.bandGainsDb,
            preAmp = preset.preAmpDb,
            limiterThreshold = preset.limiterThresholdDb,
            presetId = preset.id
        )
    }

    private fun applyGainsAndDynamics(
        gains: List<Float>,
        preAmp: Float,
        limiterThreshold: Float,
        presetId: String
    ) {
        preferences.saveBandGains(gains)
        preferences.savePreAmpDb(preAmp)
        preferences.saveLimiterThresholdDb(limiterThreshold)
        preferences.saveActivePresetId(presetId)

        dspService?.dspEngine?.apply {
            setAllBandGains(gains)
            setPreAmpGain(preAmp)
            setLimiterConfig(true, limiterThreshold, uiState.limiterRatio)
        }
        uiState = uiState.copy(
            bandGainsDb = gains,
            preAmpDb = preAmp,
            limiterThresholdDb = limiterThreshold,
            activePresetId = presetId,
            limiterActive = dspService?.dspEngine?.isLimiterLikelyEngaging() == true
        )
    }

    private fun smoothCurve() {
        val smoothed = smoothEqCurve(uiState.bandGainsDb)
        preferences.saveBandGains(smoothed)
        dspService?.dspEngine?.setAllBandGains(smoothed)
        uiState = uiState.copy(
            bandGainsDb = smoothed,
            activePresetId = "custom"
        )
    }

    private fun resetFlat() {
        val flat = List(30) { 0f }
        applyGainsAndDynamics(flat, 0f, -0.5f, "flat")
    }

    private fun updatePreAmp(gainDb: Float) {
        preferences.savePreAmpDb(gainDb)
        dspService?.dspEngine?.setPreAmpGain(gainDb)
        uiState = uiState.copy(
            preAmpDb = gainDb,
            limiterActive = dspService?.dspEngine?.isLimiterLikelyEngaging() == true
        )
    }

    private fun updateLimiterThreshold(thresholdDb: Float) {
        preferences.saveLimiterThresholdDb(thresholdDb)
        dspService?.dspEngine?.setLimiterConfig(true, thresholdDb, uiState.limiterRatio)
        uiState = uiState.copy(
            limiterThresholdDb = thresholdDb,
            limiterActive = dspService?.dspEngine?.isLimiterLikelyEngaging() == true
        )
    }

    private fun updateLimiterRatio(ratio: Float) {
        preferences.saveLimiterRatio(ratio)
        dspService?.dspEngine?.setLimiterConfig(true, uiState.limiterThresholdDb, ratio)
        uiState = uiState.copy(limiterRatio = ratio)
    }

    private fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun startAndBindDspService() {
        val intent = Intent(this, DspForegroundService::class.java)
        ContextCompat.startForegroundService(this, intent)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        visualizerEngine.stop()
        hiResMonitor.stop()
        if (serviceBound) {
            unbindService(serviceConnection)
            serviceBound = false
        }
        super.onDestroy()
    }
}
