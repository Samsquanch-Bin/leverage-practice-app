package com.samsquanch.leveragepractice

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.webkit.JavascriptInterface

/** Methods the web app can call as window.Android.* */
class Bridge(private val app: Context) {
    private val main = Handler(Looper.getMainLooper())

    /** true while there's a bot run, open position or limit order to watch. */
    @JavascriptInterface
    fun keepAlive(on: Boolean) {
        main.post { if (on) TradingService.start(app) else TradingService.stop(app) }
    }

    /** Trade events. Only shown as a notification when the app isn't on screen (the page shows its own toast). */
    @JavascriptInterface
    fun notify(title: String, text: String) {
        if (!WebHolder.activityVisible) Notifs.event(app, title, text)
    }

    @JavascriptInterface
    fun batteryOk(): Boolean {
        val pm = app.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(app.packageName)
    }

    @JavascriptInterface
    fun askBattery() {
        main.post {
            try {
                @Suppress("BatteryLife")
                val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + app.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(i)
            } catch (_: Exception) {
                try {
                    app.startActivity(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    /** Full-screen chart: hide the status and navigation bars. */
    @JavascriptInterface
    fun immersive(on: Boolean) {
        main.post { MainActivity.current?.immersiveMode(on) }
    }

    @JavascriptInterface
    fun copy(text: String): Boolean {
        main.post {
            val cm = app.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText("Leverage Practice backup", text))
        }
        return true
    }
}
