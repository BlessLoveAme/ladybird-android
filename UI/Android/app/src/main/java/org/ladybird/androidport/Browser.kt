package org.ladybird.androidport

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.runtime.*
import org.json.JSONArray

internal class Browser(private val activity: Activity, saved: Bundle?) {
    val tabs = mutableStateListOf<Tab>()
    var selected by mutableIntStateOf(0)
    val tab get() = tabs[selected]
    private val prefs = activity.getSharedPreferences("mira", Activity.MODE_PRIVATE)
    val stars = mutableStateListOf<String>()

    init {
        val array = runCatching { JSONArray(prefs.getString("stars", "[]")) }.getOrDefault(JSONArray())
        for (i in 0 until array.length()) array.optString(i).takeIf(::isHttps)?.let(stars::add)
        saved?.getStringArrayList("tabs")?.take(12)?.forEach { tabs.add(Tab(activity, it)) }
        if (tabs.isEmpty()) tabs.add(Tab(activity))
        selected = (saved?.getInt("selected") ?: 0).coerceIn(tabs.indices)
    }

    fun add(url: String = "") {
        if (tabs.size >= 12) return
        tabs.add(Tab(activity, url))
        selected = tabs.lastIndex
    }

    fun close(index: Int) {
        if (index !in tabs.indices) return
        val old = tabs.removeAt(index)
        if (tabs.isEmpty()) tabs.add(Tab(activity))
        selected = if (selected > index) selected - 1 else selected.coerceAtMost(tabs.lastIndex)
        old.release()
    }

    fun toggle(url: String) {
        if (!isHttps(url)) return
        if (!stars.remove(url)) stars.add(0, url)
        prefs.edit().putString("stars", JSONArray(stars.toList()).toString()).apply()
    }

    fun save(out: Bundle) {
        // Keep the activity state small. Resizing within this activity retains the live views.
        out.putStringArrayList("tabs", ArrayList(tabs.map { it.url.takeIf { s -> s.length <= 4096 } ?: "" }))
        out.putInt("selected", selected)
    }
}

internal class Tab(private val activity: Activity, initial: String = "") {
    var url by mutableStateOf(initial.takeIf(::isHttps) ?: "")
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(100)
    var back by mutableStateOf(false)
    var forward by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var view: WebView? = null
        private set

    fun navigate(target: String) {
        if (!isHttps(target)) return
        url = target
        title = ""
        failed = false
        view?.loadUrl(target)
    }

    fun home() {
        release()
        url = ""
        title = ""
        back = false
        forward = false
        progress = 100
        failed = false
    }

    fun previous() {
        if (view?.canGoBack() == true) view?.goBack() else home()
    }

    fun release() {
        val old = view ?: return
        view = null
        (old.parent as? ViewGroup)?.removeView(old)
        old.stopLoading()
        old.webChromeClient = null
        old.webViewClient = WebViewClient()
        old.destroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun renderer(): WebView {
        view?.let { return it }
        val web = WebView(activity)
        view = web
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            safeBrowsingEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                return request.isForMainFrame && !isHttps(request.url.toString())
            }
            override fun onPageStarted(v: WebView, page: String, icon: android.graphics.Bitmap?) {
                if (v !== view) return
                failed = false
                if (isHttps(page)) url = page
            }
            override fun doUpdateVisitedHistory(v: WebView, page: String, reload: Boolean) {
                if (v !== view) return
                if (isHttps(page)) url = page
                back = v.canGoBack()
                forward = v.canGoForward()
            }
            override fun onReceivedError(v: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (v === view && request.isForMainFrame) failed = true
            }
            override fun onRenderProcessGone(v: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (v === view) {
                    release()
                    failed = true
                }
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(v: WebView, text: String?) {
                if (v === view) title = text.orEmpty()
            }
            override fun onProgressChanged(v: WebView, value: Int) {
                if (v === view) progress = value
            }
        }
        web.loadUrl(url)
        return web
    }
}
