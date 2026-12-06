package com.samsquanch.leveragepractice

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Foreground service that keeps the app alive while there's something to watch
 * (a bot run, open positions, or limit orders). Every few seconds it pokes the page
 * (window.__bg) so prices, stops, targets, funding and the bot keep ticking with the
 * screen off, and it keeps the status notification up to date.
 */
class TradingService : Service() {

    companion object {
        @Volatile
        var running = false
            private set

        private const val BEAT_MS = 4000L

        fun start(c: Context) {
            if (running) return
            try {
                ContextCompat.startForegroundService(c, Intent(c, TradingService::class.java))
            } catch (_: Exception) {
                // Android refuses to start it from the background; the next time the app is opened it starts again.
            }
        }

        fun stop(c: Context) {
            if (!running) return
            c.stopService(Intent(c, TradingService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var lastText = ""

    private val beat = object : Runnable {
        override fun run() {
            if (!running) return
            // Keep the CPU awake (renewed every beat, so it can never be left on by accident).
            try {
                wakeLock?.acquire(10 * 60 * 1000L)
            } catch (_: Exception) {
            }
            val wv = WebHolder.webView ?: WebHolder.get(this@TradingService)
            wv.evaluateJavascript("window.__bg?window.__bg():null") { handle(it) }
            handler.postDelayed(this, BEAT_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Notifs.channels(this)
        val n = Notifs.ongoing(this, "Watching your trades…")
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(Notifs.ONGOING_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(Notifs.ONGOING_ID, n)
            }
        } catch (_: Exception) {
            stopSelf()
            return
        }
        running = true

        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LeveragePractice:trading")?.apply {
            setReferenceCounted(false)
        }
        val wm = applicationContext.getSystemService(WifiManager::class.java)
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY else WifiManager.WIFI_MODE_FULL_HIGH_PERF
        wifiLock = try {
            wm?.createWifiLock(mode, "LeveragePractice:prices")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
            null
        }
        handler.post(beat)
    }

    private fun handle(result: String?) {
        if (!running || result == null) return
        try {
            val v = JSONTokener(result).nextValue()
            if (v !is String) return // page still loading
            val o = JSONObject(v)
            if (!o.optBoolean("keep", false)) {
                stopSelf()
                return
            }
            val text = o.optString("text", "")
            if (text.isNotEmpty() && text != lastText) {
                lastText = text
                Notifs.updateOngoing(this, text)
            }
        } catch (_: Exception) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(beat)
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
