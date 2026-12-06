package com.samsquanch.leveragepractice

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader

/**
 * Owns the single WebView that runs the app. It lives as long as the process does
 * (not as long as the screen), so the trading engine and bot keep running after the
 * activity closes, as long as TradingService keeps the process alive.
 */
object WebHolder {
    const val URL = "https://appassets.androidplatform.net/assets/index.html"

    var webView: WebView? = null
        private set
    private var wrapper: MutableContextWrapper? = null

    @Volatile
    var activityVisible = false

    @SuppressLint("SetJavaScriptEnabled")
    fun get(context: Context): WebView {
        webView?.let { return it }
        val app = context.applicationContext
        val ctx = MutableContextWrapper(app)
        wrapper = ctx
        val wv = WebView(ctx)

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            textZoom = 100
            useWideViewPort = true
            loadWithOverviewMode = false
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = true
        }
        // Keep the page running at full priority even when it isn't on screen.
        wv.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        wv.setBackgroundColor(0xFF0E1217.toInt())
        wv.isVerticalScrollBarEnabled = false

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(app))
            .build()

        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url
                if (u.host == "appassets.androidplatform.net") return false
                // Open any outside link in the phone's browser.
                try {
                    view.context.startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                }
                return true
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                // The page crashed or was killed for memory: throw this WebView away and build a fresh one.
                if (webView === view) {
                    webView = null
                    wrapper = null
                }
                (view.parent as? android.view.ViewGroup)?.removeView(view)
                view.destroy()
                MainActivity.current?.reattach()
                return true
            }
        }
        wv.addJavascriptInterface(Bridge(app), "Android")
        wv.loadUrl(URL)
        webView = wv
        return wv
    }

    fun attach(activity: Activity) {
        wrapper?.baseContext = activity
    }

    fun detach(context: Context) {
        wrapper?.baseContext = context.applicationContext
    }

    fun eval(js: String, callback: ((String?) -> Unit)? = null) {
        val wv = webView ?: return
        wv.evaluateJavascript(js) { callback?.invoke(it) }
    }
}
