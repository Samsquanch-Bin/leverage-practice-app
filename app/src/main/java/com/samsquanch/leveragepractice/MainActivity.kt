package com.samsquanch.leveragepractice

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {

    companion object {
        var current: MainActivity? = null
            private set
    }

    private lateinit var root: FrameLayout

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = this
        Notifs.channels(this)

        // Draw edge to edge with light icons on the dark app, and pad the page around the system bars and keyboard.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        root = FrameLayout(this).apply { setBackgroundColor(0xFF0E1217.toInt()) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
        setContentView(root)
        reattach()

        onBackPressedDispatcher.addCallback(this) {
            val wv = WebHolder.webView
            if (wv == null) {
                moveTaskToBack(true)
            } else {
                wv.evaluateJavascript("window.__back?window.__back():''") { r ->
                    // Nothing left to go back to: send the app to the background instead of closing it,
                    // so trades and the bot keep running.
                    if (r != "\"handled\"") moveTaskToBack(true)
                }
            }
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Put the shared WebView on screen (also used after a page crash rebuilds it). */
    fun reattach() {
        val wv = WebHolder.get(this)
        WebHolder.attach(this)
        (wv.parent as? ViewGroup)?.removeView(wv)
        root.removeAllViews()
        root.addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ViewCompat.requestApplyInsets(root)
    }

    fun immersiveMode(on: Boolean) {
        val c = WindowInsetsControllerCompat(window, window.decorView)
        if (on) {
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            c.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onStart() {
        super.onStart()
        WebHolder.activityVisible = true
    }

    override fun onResume() {
        super.onResume()
        WebHolder.webView?.onResume()
        // Let the page know it's back on screen (re-checks battery setting, reconnects if needed).
        WebHolder.eval("document.dispatchEvent(new Event('visibilitychange'))")
    }

    override fun onStop() {
        WebHolder.activityVisible = false
        super.onStop()
    }

    override fun onDestroy() {
        // Keep the WebView alive for the background service; just take it off this screen.
        WebHolder.webView?.let { (it.parent as? ViewGroup)?.removeView(it) }
        WebHolder.detach(applicationContext)
        if (current === this) current = null
        super.onDestroy()
    }
}
