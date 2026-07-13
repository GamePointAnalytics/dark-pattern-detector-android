package com.safeweb.darkpatterndetector.web

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONTokener

private const val EXTRACTION_TIMEOUT_MS = 20_000L

class WebsiteTextExtractor(private val activity: Activity) {
    private val handler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var completed = false

    @SuppressLint("SetJavaScriptEnabled")
    fun extract(
        rawUrl: String,
        onTextExtracted: (String) -> Unit,
        onError: (String) -> Unit
    ): String? {
        val initialUrl = WebsiteUrlValidator.normalize(rawUrl)
        if (initialUrl == null) {
            onError("Enter a valid HTTPS website address.")
            return null
        }

        destroy()
        completed = false
        val view = WebView(activity)
        webView = view
        view.settings.apply {
            javaScriptEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_NO_CACHE
            domStorageEnabled = true
            loadsImagesAutomatically = false
            blockNetworkImage = true
            safeBrowsingEnabled = true
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false)

        fun fail(message: String) {
            if (completed) return
            completed = true
            destroyWebView()
            onError(message)
        }

        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest
            ): Boolean {
                return request.isForMainFrame &&
                    !WebsiteUrlValidator.isSameSite(request.url.toString(), initialUrl)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest,
                error: WebResourceError?
            ) {
                if (request.isForMainFrame) fail("Could not load that website securely.")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (completed || url == null || !WebsiteUrlValidator.isSameSite(url, initialUrl)) return
                view?.evaluateJavascript(
                    "(function(){return (document.body ? document.body.innerText : '').slice(0,50000);})();"
                ) { encoded ->
                    if (completed) return@evaluateJavascript
                    val text = runCatching { JSONTokener(encoded).nextValue() as? String }
                        .getOrNull()
                        .orEmpty()
                    if (text.isBlank()) {
                        fail("No readable text was found on that website.")
                    } else {
                        completed = true
                        destroyWebView()
                        onTextExtracted(text)
                    }
                }
            }
        }

        handler.postDelayed({ fail("The website took too long to load.") }, EXTRACTION_TIMEOUT_MS)
        view.loadUrl(initialUrl)
        return initialUrl
    }

    fun destroy() {
        completed = true
        handler.removeCallbacksAndMessages(null)
        destroyWebView()
    }

    private fun destroyWebView() {
        handler.removeCallbacksAndMessages(null)
        webView?.apply {
            stopLoading()
            webViewClient = WebViewClient()
            clearHistory()
            clearCache(true)
            removeAllViews()
            destroy()
        }
        webView = null
    }
}
