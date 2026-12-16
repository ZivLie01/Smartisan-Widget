package com.zivlie.smartisanwidgets

import android.Manifest
import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zivlie.smartisanwidgets.ui.components.SmartisanPrimaryButton
import com.zivlie.smartisanwidgets.ui.components.SmartisanSecondaryButton
import com.zivlie.smartisanwidgets.ui.components.WidgetSourceDialog
import com.zivlie.smartisanwidgets.ui.theme.SmBlueBottom
import com.zivlie.smartisanwidgets.ui.theme.SmCanvas
import com.zivlie.smartisanwidgets.ui.theme.SmCardBottom
import com.zivlie.smartisanwidgets.ui.theme.SmCardTop
import com.zivlie.smartisanwidgets.ui.theme.SmHairline
import com.zivlie.smartisanwidgets.ui.theme.SmHairlineStrong
import com.zivlie.smartisanwidgets.ui.theme.SmTextPrimary
import com.zivlie.smartisanwidgets.ui.theme.SmTextSecondary
import com.zivlie.smartisanwidgets.ui.theme.SmartisanWidgetsTheme

class WidgetViewerActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var currentUrl by mutableStateOf(WidgetStore.DEFAULT_URL)
    private var currentLabel by mutableStateOf(WidgetStore.DEFAULT_LABEL)
    private var currentRefreshMinutes by mutableIntStateOf(WidgetStore.DEFAULT_REFRESH_MINUTES)
    private var currentHotspotsEnabled by mutableStateOf(true)
    private var isLocalSource by mutableStateOf(false)
    private var showConfigDialog by mutableStateOf(false)
    private var loadingProgress by mutableIntStateOf(0)
    private var pendingRefreshMinutes: Int = WidgetStore.DEFAULT_REFRESH_MINUTES
    private var pendingHotspotsEnabled: Boolean? = null

    private var pendingGeoOrigin: String? = null
    private var pendingGeoCallback: GeolocationPermissions.Callback? = null

    private var webViewRef: WebView? = null
    private lateinit var assetLoader: androidx.webkit.WebViewAssetLoader

    private val requestLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted: Boolean ->
        val origin = pendingGeoOrigin
        val callback = pendingGeoCallback
        pendingGeoOrigin = null
        pendingGeoCallback = null
        callback?.invoke(origin, granted, false)
        if (granted) {
            Toast.makeText(this, "已授权粗略定位，正在刷新本地气象", Toast.LENGTH_SHORT).show()
            webViewRef?.reload()
        }
    }

    private val openHtmlLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val name = queryDisplayName(uri)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val updated = WidgetStore.importLocalHtml(
                    context = this,
                    appWidgetId = appWidgetId,
                    sourceUri = uri,
                    displayName = name,
                    refreshMinutes = pendingRefreshMinutes,
                    enableShortcutHotspots = pendingHotspotsEnabled,
                )
                applyConfig(updated)
                WidgetUpdateCoordinator.ensurePeriodicRefresh(this, updated.refreshMinutes)
                WidgetUpdateCoordinator.refreshWidgetNow(this, appWidgetId)
            } else {
                // Preview-only mode without a pinned widget id: store under slot 0
                val updated = WidgetStore.importLocalHtml(
                    context = this,
                    appWidgetId = 0,
                    sourceUri = uri,
                    displayName = name,
                    refreshMinutes = pendingRefreshMinutes,
                )
                applyConfig(updated)
            }
            showConfigDialog = false
            webViewRef?.loadUrl(currentUrl)
            Toast.makeText(this, "已导入本地 HTML 并加载", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(this, "导入失败：${err.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        assetLoader = WidgetStore.createAssetLoader(this)
        loadFromIntent(intent)

        setContent {
            SmartisanWidgetsTheme {
                WidgetViewerScreen(
                    label = currentLabel,
                    subtitle = if (isLocalSource) "本地离线 HTML" else currentUrl,
                    url = currentUrl,
                    loadingProgress = loadingProgress,
                    hasPinnedWidget = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID,
                    onBackAndSync = { finish() },
                    onReload = { webViewRef?.reload() },
                    onOpenConfig = { showConfigDialog = true },
                    onSyncDesktop = {
                        syncWidgetNow()
                        Toast.makeText(this, "正在同步桌面卡片…", Toast.LENGTH_SHORT).show()
                        finish()
                    },
                    onWebViewReady = { wv -> webViewRef = wv },
                )

                if (showConfigDialog) {
                    WidgetSourceDialog(
                        title = "配置小组件来源",
                        initialUrl = if (isLocalSource) "" else currentUrl,
                        initialLabel = currentLabel,
                        initialRefreshMinutes = currentRefreshMinutes,
                        initialHotspotsEnabled = currentHotspotsEnabled,
                        showHotspotsOption = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID,
                        onDismiss = { showConfigDialog = false },
                        onSaveUrl = { rawUrl, label, refreshMins, hotspotsEnabled ->
                            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                val updated = WidgetStore.saveRemoteUrl(
                                    context = this,
                                    appWidgetId = appWidgetId,
                                    rawUrl = rawUrl,
                                    label = label,
                                    refreshMinutes = refreshMins,
                                    enableShortcutHotspots = hotspotsEnabled,
                                )
                                applyConfig(updated)
                                WidgetUpdateCoordinator.ensurePeriodicRefresh(this, updated.refreshMinutes)
                                WidgetUpdateCoordinator.refreshWidgetNow(this, appWidgetId)
                            } else {
                                val normalized = WidgetStore.normalizeUrl(rawUrl)
                                WidgetStore.setDefaultUrl(this, normalized)
                                currentUrl = normalized
                                currentLabel = label.ifBlank { WidgetStore.DEFAULT_LABEL }
                                currentRefreshMinutes = refreshMins
                                currentHotspotsEnabled = WidgetStore.inferDefaultHotspots(normalized, null)
                                isLocalSource = false
                            }
                            showConfigDialog = false
                            webViewRef?.loadUrl(currentUrl)
                        },
                        onPickLocalHtml = { refreshMins ->
                            pendingRefreshMinutes = refreshMins
                            pendingHotspotsEnabled = null // Auto-infer from imported filename
                            openHtmlLauncher.launch(arrayOf("text/html", "application/xhtml+xml", "*/*"))
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadFromIntent(intent)
        webViewRef?.loadUrl(currentUrl)
    }

    override fun onPause() {
        super.onPause()
        // Immediately sync any edits (progress, quickNote, status pill) back to the desktop widget.
        syncWidgetNow()
    }

    override fun onDestroy() {
        webViewRef?.let { wv ->
            runCatching {
                wv.stopLoading()
                wv.destroy()
            }
        }
        webViewRef = null
        super.onDestroy()
    }

    private fun loadFromIntent(intent: Intent?) {
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val previewUrl = intent?.getStringExtra(EXTRA_PREVIEW_URL)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            applyConfig(WidgetStore.getConfig(this, appWidgetId))
        } else {
            currentUrl = previewUrl?.ifBlank { WidgetStore.getDefaultUrl(this) } ?: WidgetStore.getDefaultUrl(this)
            currentLabel = intent?.getStringExtra(EXTRA_PREVIEW_LABEL)?.ifBlank { WidgetStore.DEFAULT_LABEL }
                ?: WidgetStore.DEFAULT_LABEL
            currentRefreshMinutes = WidgetStore.DEFAULT_REFRESH_MINUTES
            isLocalSource = false
        }
    }

    private fun applyConfig(config: WidgetConfig) {
        currentUrl = config.url
        currentLabel = config.label
        currentRefreshMinutes = config.refreshMinutes
        currentHotspotsEnabled = config.enableShortcutHotspots
        isLocalSource = config.isLocalHtml
    }

    private fun syncWidgetNow() {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetUpdateCoordinator.refreshWidgetNow(this, appWidgetId)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    private fun WidgetViewerScreen(
        label: String,
        subtitle: String,
        url: String,
        loadingProgress: Int,
        hasPinnedWidget: Boolean,
        onBackAndSync: () -> Unit,
        onReload: () -> Unit,
        onOpenConfig: () -> Unit,
        onSyncDesktop: () -> Unit,
        onWebViewReady: (WebView) -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SmCanvas)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Smartisan Ceramic Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(SmCardTop, SmCardBottom)))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF2F6))))
                        .border(1.dp, SmHairlineStrong, RoundedCornerShape(9.dp))
                        .clickable(onClick = onBackAndSync),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = SmTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        color = SmTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        color = SmTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF2F6))))
                        .border(1.dp, SmHairlineStrong, RoundedCornerShape(9.dp))
                        .clickable(onClick = onReload),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "刷新网页",
                        tint = SmTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF2F6))))
                        .border(1.dp, SmHairlineStrong, RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenConfig),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "配置链接",
                        tint = SmTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (loadingProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadingProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = SmBlueBottom,
                    trackColor = SmHairline,
                )
            } else {
                HorizontalDivider(thickness = 1.dp, color = SmHairline)
            }

            // Live Interactive WebView
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.parseColor("#F3F4F7"))
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                cacheMode = WebSettings.LOAD_DEFAULT
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                setGeolocationEnabled(true)
                                allowFileAccess = false
                                allowContentAccess = false
                            }
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun getBatteryJson(): String = WidgetStore.getBatteryInfoJson(this@WidgetViewerActivity)

                                    @JavascriptInterface
                                    fun openCalendar() {
                                        runOnUiThread { WidgetStore.launchCalendarApp(this@WidgetViewerActivity) }
                                    }

                                    @JavascriptInterface
                                    fun openWeather() {
                                        runOnUiThread { WidgetStore.launchWeatherApp(this@WidgetViewerActivity) }
                                    }
                                },
                                "SmartisanWidget",
                            )
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    this@WidgetViewerActivity.loadingProgress = newProgress
                                }

                                override fun onGeolocationPermissionsShowPrompt(
                                    origin: String?,
                                    callback: GeolocationPermissions.Callback?,
                                ) {
                                    if (WidgetStore.hasCoarseLocationPermission(this@WidgetViewerActivity)) {
                                        callback?.invoke(origin, true, false)
                                    } else {
                                        pendingGeoOrigin = origin
                                        pendingGeoCallback = callback
                                        requestLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): WebResourceResponse? {
                                    val reqUri = request?.url ?: return null
                                    return assetLoader.shouldInterceptRequest(reqUri)
                                }
                            }
                            onWebViewReady(this)
                            loadUrl(url)
                        }
                    },
                )
            }

            // Bottom Tactile Action Bar
            HorizontalDivider(thickness = 1.dp, color = SmHairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(SmCardTop, SmCardBottom)))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmartisanSecondaryButton(
                    text = "换源 / 本地 HTML",
                    icon = Icons.Rounded.Tune,
                    onClick = onOpenConfig,
                    modifier = Modifier.weight(1f),
                )
                if (hasPinnedWidget) {
                    SmartisanPrimaryButton(
                        text = "同步到桌面",
                        icon = Icons.Rounded.Sync,
                        onClick = onSyncDesktop,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_PREVIEW_URL = "extra_preview_url"
        const val EXTRA_PREVIEW_LABEL = "extra_preview_label"
    }
}
