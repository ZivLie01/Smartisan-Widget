package com.zivlie.smartisanwidgets

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SnapshotResult(
    val bitmap: Bitmap,
    val widthPx: Int,
    val heightPx: Int,
)

object WebSnapshotRenderer {
    private const val MAX_RENDER_WIDTH_PX = 1040
    private const val MAX_RENDER_HEIGHT_PX = 1040
    private const val MIN_RENDER_WIDTH_PX = 360
    private const val MIN_RENDER_HEIGHT_PX = 160
    private const val DEFAULT_SETTLE_DELAY_MS = 5500L
    private const val READY_EXTRA_DELAY_MS = 300L
    private const val HARD_TIMEOUT_MS = 16_000L

    /**
     * Renders [url] inside an offscreen software-backed WebView at the widget's exact aspect ratio
     * and returns a transparent ARGB_8888 Bitmap safe for RemoteViews delivery.
     */
    suspend fun render(
        context: Context,
        appWidgetId: Int,
        url: String,
        targetWidthDp: Int,
        targetHeightDp: Int,
    ): SnapshotResult? = withContext(Dispatchers.Main) {
        val appContext = context.applicationContext
        val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)
        val safeWdp = targetWidthDp.coerceAtLeast(160)
        val safeHdp = targetHeightDp.coerceAtLeast(80)

        // Compute crisp backing pixel dimensions while keeping RemoteViews Binder payload safe.
        val desiredW = (safeWdp * density).roundToInt()
        val desiredH = (safeHdp * density).roundToInt()
        val downscale = min(
            1f,
            min(
                MAX_RENDER_WIDTH_PX.toFloat() / max(1, desiredW),
                MAX_RENDER_HEIGHT_PX.toFloat() / max(1, desiredH),
            ),
        )
        val widthPx = (desiredW * downscale).roundToInt().coerceAtLeast(MIN_RENDER_WIDTH_PX)
        val heightPx = (desiredH * downscale).roundToInt().coerceAtLeast(MIN_RENDER_HEIGHT_PX)

        val renderUrl = WidgetStore.buildWidgetRenderUrl(url)
        val assetLoader = WidgetStore.createAssetLoader(appContext)
        val mainHandler = Handler(Looper.getMainLooper())

        var webView: WebView? = null
        try {
            withTimeoutOrNull(HARD_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    val completed = AtomicBoolean(false)
                    val captureScheduled = AtomicBoolean(false)

                    val wv = WebView(appContext)
                    webView = wv

                    configureWebView(wv, widthPx, heightPx)

                    fun finishWithBitmap(bmp: Bitmap?) {
                        if (!completed.compareAndSet(false, true)) return
                        mainHandler.removeCallbacksAndMessages(null)
                        if (bmp != null) {
                            savePreviewSnapshot(appContext, appWidgetId, bmp)
                            cont.resume(SnapshotResult(bmp, widthPx, heightPx))
                        } else {
                            cont.resume(null)
                        }
                    }

                    fun captureNow() {
                        if (completed.get()) return
                        // Ensure layout & font metrics are settled before drawing.
                        wv.measure(
                            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
                        )
                        wv.layout(0, 0, widthPx, heightPx)
                        wv.invalidate()

                        val requestId = System.nanoTime()
                        val fallbackCapture = Runnable {
                            finishWithBitmap(drawWebViewBitmap(wv, widthPx, heightPx))
                        }
                        mainHandler.postDelayed(fallbackCapture, 600L)

                        wv.postVisualStateCallback(
                            requestId,
                            object : WebView.VisualStateCallback() {
                                override fun onComplete(returnedId: Long) {
                                    mainHandler.removeCallbacks(fallbackCapture)
                                    finishWithBitmap(drawWebViewBitmap(wv, widthPx, heightPx))
                                }
                            },
                        )
                    }

                    fun scheduleCapture(delayMs: Long) {
                        if (!captureScheduled.compareAndSet(false, true)) return
                        // Wait for web fonts to load (bounded by delayMs), then capture.
                        wv.evaluateJavascript(
                            "(document.fonts && document.fonts.ready) ? document.fonts.ready.then(function(){ return 'ok'; }) : 'ok';",
                        ) {
                            mainHandler.postDelayed({ captureNow() }, delayMs)
                        }
                    }

                    val bridge = object {
                        @JavascriptInterface
                        fun onReady() {
                            mainHandler.post {
                                if (!completed.get()) {
                                    captureScheduled.set(true)
                                    mainHandler.removeCallbacksAndMessages(null)
                                    mainHandler.postDelayed({ captureNow() }, READY_EXTRA_DELAY_MS)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun getBatteryJson(): String = WidgetStore.getBatteryInfoJson(appContext)

                        @JavascriptInterface
                        fun openCalendar() {
                            mainHandler.post { WidgetStore.launchCalendarApp(appContext) }
                        }

                        @JavascriptInterface
                        fun openWeather() {
                            mainHandler.post { WidgetStore.launchWeatherApp(appContext) }
                        }
                    }
                    wv.addJavascriptInterface(bridge, "SmartisanWidget")

                    wv.webChromeClient = object : WebChromeClient() {
                        override fun onGeolocationPermissionsShowPrompt(
                            origin: String?,
                            callback: GeolocationPermissions.Callback?,
                        ) {
                            // Only grant geolocation in offscreen snapshot if runtime permission is actually granted;
                            // otherwise decline immediately so the page falls back to IP estimation without stalling.
                            val granted = WidgetStore.hasCoarseLocationPermission(appContext)
                            callback?.invoke(origin, granted, false)
                        }
                    }

                    wv.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): WebResourceResponse? {
                            val reqUri = request?.url ?: return null
                            return assetLoader.shouldInterceptRequest(reqUri)
                        }

                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            if (loadedUrl == "about:blank") return
                            scheduleCapture(DEFAULT_SETTLE_DELAY_MS)
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                scheduleCapture(300L)
                            }
                        }
                    }

                    cont.invokeOnCancellation {
                        mainHandler.removeCallbacksAndMessages(null)
                    }

                    wv.onResume()
                    wv.resumeTimers()
                    wv.loadUrl(renderUrl)
                }
            }
        } finally {
            mainHandler.removeCallbacksAndMessages(null)
            webView?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.removeJavascriptInterface("SmartisanWidget")
                    wv.loadUrl("about:blank")
                    wv.onPause()
                    wv.destroy()
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(wv: WebView, widthPx: Int, heightPx: Int) {
        wv.setBackgroundColor(Color.TRANSPARENT)
        wv.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        wv.isVerticalScrollBarEnabled = false
        wv.isHorizontalScrollBarEnabled = false
        wv.overScrollMode = View.OVER_SCROLL_NEVER

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(true)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
        }

        wv.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
        )
        wv.layout(0, 0, widthPx, heightPx)
    }

    private fun drawWebViewBitmap(wv: WebView, widthPx: Int, heightPx: Int): Bitmap? {
        return runCatching {
            val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.TRANSPARENT)
            wv.draw(canvas)
            bitmap
        }.getOrNull()
    }

    private fun savePreviewSnapshot(context: Context, appWidgetId: Int, bitmap: Bitmap) {
        runCatching {
            val outFile = WidgetStore.snapshotFile(context, appWidgetId)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
        }
    }
}
