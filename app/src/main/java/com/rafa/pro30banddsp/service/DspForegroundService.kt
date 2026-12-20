package com.rafa.pro30banddsp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.rafa.pro30banddsp.MainActivity
import com.rafa.pro30banddsp.R
import com.rafa.pro30banddsp.data.DspPreferences
import com.rafa.pro30banddsp.dsp.GlobalDsp30Engine

/**
 * Foreground Service untuk menjaga GlobalDsp30Engine tetap aktif di latar belakang
 * dengan notifikasi persisten berjudul "PRO 30-BAND GLOBAL DSP".
 */
class DspForegroundService : Service() {

    private val binder = LocalBinder()
    val dspEngine: GlobalDsp30Engine = GlobalDsp30Engine()
    private lateinit var preferences: DspPreferences

    inner class LocalBinder : Binder() {
        fun getService(): DspForegroundService = this@DspForegroundService
    }

    override fun onCreate() {
        super.onCreate()
        preferences = DspPreferences(this)
        ensureNotificationChannel()

        dspEngine.setAllBandGains(preferences.getBandGains())
        dspEngine.setPreAmpGain(preferences.getPreAmpDb())
        dspEngine.setLimiterConfig(
            enabled = true,
            thresholdDb = preferences.getLimiterThresholdDb(),
            ratio = preferences.getLimiterRatio()
        )
        dspEngine.setMasterEnabled(preferences.getMasterEnabled())
        dspEngine.initialize(GlobalDsp30Engine.GLOBAL_AUDIO_SESSION_ID)

        startForegroundSafely(buildNotification(preferences.getMasterEnabled()))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_MASTER -> {
                val next = !preferences.getMasterEnabled()
                preferences.saveMasterEnabled(next)
                dspEngine.setMasterEnabled(next)
                updateNotification(next)
            }
            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun updateNotification(masterEnabled: Boolean) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(masterEnabled))
    }

    private fun startForegroundSafely(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(masterEnabled: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = Intent(this, DspForegroundService::class.java).apply {
            action = ACTION_TOGGLE_MASTER
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val statusText = if (masterEnabled) {
            "Engine Aktif · 30-Band ISO EQ & Limiter"
        } else {
            "Bypass · Output Asli Tanpa Pemrosesan"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dsp_notification)
            .setContentTitle("PRO 30-BAND GLOBAL DSP")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                0,
                if (masterEnabled) "Bypass" else "Aktifkan",
                togglePendingIntent
            )
            .build()
    }

    override fun onDestroy() {
        dspEngine.release()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "pro_30_band_dsp_channel"
        const val NOTIFICATION_ID = 3001
        const val ACTION_TOGGLE_MASTER = "com.rafa.pro30banddsp.ACTION_TOGGLE_MASTER"
        const val ACTION_STOP_SERVICE = "com.rafa.pro30banddsp.ACTION_STOP_SERVICE"
    }
}
