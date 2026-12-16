package com.zivlie.smartisanwidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.io.FileOutputStream

data class WidgetConfig(
    val appWidgetId: Int,
    val url: String,
    val label: String,
    val refreshMinutes: Int,
    val lastUpdatedAt: Long,
    val localFileName: String?,
) {
    val isLocalHtml: Boolean
        get() = !localFileName.isNullOrBlank()
}

object WidgetStore {
    const val DEFAULT_URL = "https://zivlie01.github.io/Smartisan-Widget/"
    const val DEFAULT_LABEL = "Smartisan OS 8 · Dev & Weather"
    const val DEFAULT_REFRESH_MINUTES = 30
    const val LOCAL_ASSET_HOST = "appassets.androidplatform.net"
    const val LOCAL_ASSET_PATH = "/local-widgets/"

    private const val PREFS_NAME = "smartisan_widgets_prefs"
    private const val KEY_URL_PREFIX = "widget_url_"
    private const val KEY_LABEL_PREFIX = "widget_label_"
    private const val KEY_REFRESH_PREFIX = "widget_refresh_"
    private const val KEY_UPDATED_PREFIX = "widget_updated_"
    private const val KEY_LOCAL_FILE_PREFIX = "widget_local_"
    private const val KEY_DEFAULT_URL = "default_widget_url"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun localWidgetsDir(context: Context): File =
        File(context.applicationContext.filesDir, "local_widgets").apply { mkdirs() }

    fun snapshotsDir(context: Context): File =
        File(context.applicationContext.cacheDir, "widget_snapshots").apply { mkdirs() }

    fun snapshotFile(context: Context, appWidgetId: Int): File =
        File(snapshotsDir(context), "widget_$appWidgetId.png")

    fun createAssetLoader(context: Context): WebViewAssetLoader =
        WebViewAssetLoader.Builder()
            .setDomain(LOCAL_ASSET_HOST)
            .addPathHandler(
                LOCAL_ASSET_PATH,
                WebViewAssetLoader.InternalStoragePathHandler(context.applicationContext, localWidgetsDir(context)),
            )
            .build()

    fun getDefaultUrl(context: Context): String =
        prefs(context).getString(KEY_DEFAULT_URL, DEFAULT_URL).orEmpty().ifBlank { DEFAULT_URL }

    fun setDefaultUrl(context: Context, url: String) {
        val normalized = normalizeUrl(url)
        prefs(context).edit().putString(KEY_DEFAULT_URL, normalized).apply()
    }

    fun getConfig(context: Context, appWidgetId: Int): WidgetConfig {
        val p = prefs(context)
        val localFile = p.getString(KEY_LOCAL_FILE_PREFIX + appWidgetId, null)
        val savedUrl = p.getString(KEY_URL_PREFIX + appWidgetId, null)
        val resolvedUrl = when {
            !localFile.isNullOrBlank() -> localWidgetUrl(localFile)
            !savedUrl.isNullOrBlank() -> savedUrl
            else -> getDefaultUrl(context)
        }
        val label = p.getString(KEY_LABEL_PREFIX + appWidgetId, null)
            .orEmpty()
            .ifBlank { inferLabel(resolvedUrl, localFile) }
        val refresh = p.getInt(KEY_REFRESH_PREFIX + appWidgetId, DEFAULT_REFRESH_MINUTES)
        val updated = p.getLong(KEY_UPDATED_PREFIX + appWidgetId, 0L)
        return WidgetConfig(
            appWidgetId = appWidgetId,
            url = resolvedUrl,
            label = label,
            refreshMinutes = refresh,
            lastUpdatedAt = updated,
            localFileName = localFile,
        )
    }

    fun saveRemoteUrl(
        context: Context,
        appWidgetId: Int,
        rawUrl: String,
        label: String? = null,
        refreshMinutes: Int? = null,
    ): WidgetConfig {
        val normalized = normalizeUrl(rawUrl)
        val existing = getConfig(context, appWidgetId)
        deleteLocalFileIfExists(context, existing.localFileName)

        prefs(context).edit().apply {
            putString(KEY_URL_PREFIX + appWidgetId, normalized)
            remove(KEY_LOCAL_FILE_PREFIX + appWidgetId)
            putString(
                KEY_LABEL_PREFIX + appWidgetId,
                label?.trim().orEmpty().ifBlank { inferLabel(normalized, null) },
            )
            if (refreshMinutes != null) {
                putInt(KEY_REFRESH_PREFIX + appWidgetId, refreshMinutes)
            }
            apply()
        }
        return getConfig(context, appWidgetId)
    }

    fun importLocalHtml(
        context: Context,
        appWidgetId: Int,
        sourceUri: Uri,
        displayName: String?,
        refreshMinutes: Int? = null,
    ): WidgetConfig {
        val safeBase = (displayName ?: "widget_$appWidgetId.html")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".html", ignoreCase = true) || it.endsWith(".htm", ignoreCase = true)) it else "$it.html" }
        val fileName = "w${appWidgetId}_$safeBase"
        val destFile = File(localWidgetsDir(context), fileName)

        val existing = getConfig(context, appWidgetId)
        deleteLocalFileIfExists(context, existing.localFileName)

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("无法读取所选 HTML 文件")

        val servedUrl = localWidgetUrl(fileName)
        val cleanLabel = (displayName ?: safeBase).removeSuffix(".html").removeSuffix(".htm")
        prefs(context).edit().apply {
            putString(KEY_LOCAL_FILE_PREFIX + appWidgetId, fileName)
            putString(KEY_URL_PREFIX + appWidgetId, servedUrl)
            putString(KEY_LABEL_PREFIX + appWidgetId, cleanLabel.ifBlank { "本地小组件 #$appWidgetId" })
            if (refreshMinutes != null) {
                putInt(KEY_REFRESH_PREFIX + appWidgetId, refreshMinutes)
            }
            apply()
        }
        return getConfig(context, appWidgetId)
    }

    fun setRefreshMinutes(context: Context, appWidgetId: Int, minutes: Int) {
        prefs(context).edit().putInt(KEY_REFRESH_PREFIX + appWidgetId, minutes).apply()
    }

    fun markUpdated(context: Context, appWidgetId: Int, timestamp: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_UPDATED_PREFIX + appWidgetId, timestamp).apply()
    }

    fun deleteWidget(context: Context, appWidgetId: Int) {
        val existing = getConfig(context, appWidgetId)
        deleteLocalFileIfExists(context, existing.localFileName)
        snapshotFile(context, appWidgetId).delete()
        prefs(context).edit().apply {
            remove(KEY_URL_PREFIX + appWidgetId)
            remove(KEY_LABEL_PREFIX + appWidgetId)
            remove(KEY_REFRESH_PREFIX + appWidgetId)
            remove(KEY_UPDATED_PREFIX + appWidgetId)
            remove(KEY_LOCAL_FILE_PREFIX + appWidgetId)
            apply()
        }
    }

    fun getActiveWidgetIds(context: Context): IntArray {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, SmartisanWidgetProvider::class.java)
        return manager.getAppWidgetIds(component)
    }

    fun getActiveConfigs(context: Context): List<WidgetConfig> =
        getActiveWidgetIds(context).map { getConfig(context, it) }

    fun buildWidgetRenderUrl(rawUrl: String): String {
        val uri = Uri.parse(normalizeUrl(rawUrl))
        if (uri.getQueryParameter("widget") == "1") return uri.toString()
        return uri.buildUpon()
            .appendQueryParameter("widget", "1")
            .build()
            .toString()
    }

    fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return DEFAULT_URL
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        return "https://$trimmed"
    }

    private fun localWidgetUrl(fileName: String): String =
        "https://$LOCAL_ASSET_HOST$LOCAL_ASSET_PATH$fileName"

    private fun deleteLocalFileIfExists(context: Context, fileName: String?) {
        if (fileName.isNullOrBlank()) return
        File(localWidgetsDir(context), fileName).delete()
    }

    private fun inferLabel(url: String, localFileName: String?): String {
        if (!localFileName.isNullOrBlank()) {
            return localFileName.substringAfter("_", localFileName)
                .removeSuffix(".html")
                .removeSuffix(".htm")
        }
        if (url.contains("Smartisan-Widget", ignoreCase = true)) {
            return DEFAULT_LABEL
        }
        val uri = Uri.parse(url)
        return uri.host ?: DEFAULT_LABEL
    }
}
