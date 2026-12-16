package com.zivlie.smartisanwidgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.core.content.ContextCompat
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
    val enableShortcutHotspots: Boolean,
) {
    val isLocalHtml: Boolean
        get() = !localFileName.isNullOrBlank()
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

data class WorldClockCity(
    val zoneId: String,
    val name: String,
)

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
    private const val KEY_HOTSPOTS_PREFIX = "widget_hotspots_"
    private const val KEY_DEFAULT_URL = "default_widget_url"
    private const val KEY_CALENDAR_PKG = "shortcut_calendar_pkg"
    private const val KEY_WEATHER_PKG = "shortcut_weather_pkg"
    private const val KEY_WORLD_CLOCK_ZONES = "world_clock_zones_v1"

    val WORLD_CLOCK_CITIES: List<WorldClockCity> = listOf(
        WorldClockCity("Asia/Shanghai", "北京"),
        WorldClockCity("Asia/Hong_Kong", "香港"),
        WorldClockCity("Asia/Taipei", "台北"),
        WorldClockCity("Asia/Tokyo", "东京"),
        WorldClockCity("Asia/Seoul", "首尔"),
        WorldClockCity("Asia/Singapore", "新加坡"),
        WorldClockCity("Asia/Bangkok", "曼谷"),
        WorldClockCity("Asia/Kolkata", "新德里"),
        WorldClockCity("Asia/Dubai", "迪拜"),
        WorldClockCity("Australia/Sydney", "悉尼"),
        WorldClockCity("Pacific/Auckland", "奥克兰"),
        WorldClockCity("Europe/London", "伦敦"),
        WorldClockCity("Europe/Paris", "巴黎"),
        WorldClockCity("Europe/Berlin", "柏林"),
        WorldClockCity("Europe/Moscow", "莫斯科"),
        WorldClockCity("Africa/Cairo", "开罗"),
        WorldClockCity("Africa/Johannesburg", "约翰内斯堡"),
        WorldClockCity("America/New_York", "纽约"),
        WorldClockCity("America/Toronto", "多伦多"),
        WorldClockCity("America/Chicago", "芝加哥"),
        WorldClockCity("America/Denver", "丹佛"),
        WorldClockCity("America/Los_Angeles", "洛杉矶"),
        WorldClockCity("America/Vancouver", "温哥华"),
        WorldClockCity("America/Sao_Paulo", "圣保罗"),
        WorldClockCity("Pacific/Honolulu", "檀香山"),
    )

    val DEFAULT_WORLD_CLOCK_ZONES: List<String> = listOf(
        "Asia/Shanghai",
        "Europe/London",
        "America/New_York",
    )

    private val KNOWN_CALENDAR_PACKAGES = listOf(
        "com.google.android.calendar",
        "com.coloros.calendar",
        "com.oplus.calendar",
        "com.android.calendar",
        "com.xiaomi.calendar",
        "com.samsung.android.calendar",
        "com.huawei.calendar",
        "com.bbk.calendar",
        "com.smartisanos.calendar",
    )

    private val KNOWN_WEATHER_PACKAGES = listOf(
        "com.google.android.apps.weather",
        "com.coloros.weather2",
        "com.oplus.weather",
        "com.heytap.weather",
        "com.miui.weather2",
        "com.sec.android.daemonapp",
        "com.huawei.android.totemweather",
        "com.vivo.weather",
        "com.smartisanos.weather",
        "com.meizu.flyme.weather",
        "com.caiyunapp.weather",
        "org.breezyweather",
        "wangdaye.com.geometricweather",
        "com.moji.mjweather",
    )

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

    fun hasCoarseLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context.applicationContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    fun getDefaultUrl(context: Context): String =
        prefs(context).getString(KEY_DEFAULT_URL, DEFAULT_URL).orEmpty().ifBlank { DEFAULT_URL }

    fun setDefaultUrl(context: Context, url: String) {
        val normalized = normalizeUrl(url)
        prefs(context).edit().putString(KEY_DEFAULT_URL, normalized).apply()
    }

    // ==================== NATIVE WORLD CLOCK CITIES ====================

    fun getWorldClockZones(context: Context): List<String> {
        val validIds = WORLD_CLOCK_CITIES.map { it.zoneId }.toSet()
        val raw = prefs(context).getString(KEY_WORLD_CLOCK_ZONES, null).orEmpty()
        val parsed = raw.split(",").map { it.trim() }.filter { it in validIds }
        return if (parsed.size == 3) parsed else DEFAULT_WORLD_CLOCK_ZONES
    }

    fun setWorldClockZones(context: Context, zones: List<String>) {
        val validIds = WORLD_CLOCK_CITIES.map { it.zoneId }.toSet()
        val sanitized = zones.filter { it in validIds }.take(3)
        if (sanitized.size == 3) {
            prefs(context).edit().putString(KEY_WORLD_CLOCK_ZONES, sanitized.joinToString(",")).apply()
        }
    }

    fun cityNameForZone(zoneId: String): String =
        WORLD_CLOCK_CITIES.firstOrNull { it.zoneId == zoneId }?.name ?: zoneId.substringAfterLast('/')

    // ==================== CUSTOM SHORTCUT APPS (CALENDAR & WEATHER) ====================

    fun getCalendarAppPackage(context: Context): String =
        prefs(context).getString(KEY_CALENDAR_PKG, "").orEmpty()

    fun setCalendarAppPackage(context: Context, packageName: String) {
        prefs(context).edit().putString(KEY_CALENDAR_PKG, packageName.trim()).apply()
    }

    fun getWeatherAppPackage(context: Context): String =
        prefs(context).getString(KEY_WEATHER_PKG, "").orEmpty()

    fun setWeatherAppPackage(context: Context, packageName: String) {
        prefs(context).edit().putString(KEY_WEATHER_PKG, packageName.trim()).apply()
    }

    fun resolveAppLabel(context: Context, packageName: String, autoFallbackText: String): String {
        if (packageName.isBlank()) return autoFallbackText
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(info).toString()
        }.getOrElse { packageName }
    }

    fun queryInstalledLauncherApps(context: Context, priorityKeywords: List<String> = emptyList()): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        val selfPkg = context.packageName
        val unique = linkedMapOf<String, InstalledAppInfo>()
        for (ri in resolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || unique.containsKey(pkg)) continue
            val label = ri.loadLabel(pm).toString().trim().ifBlank { pkg }
            unique[pkg] = InstalledAppInfo(pkg, label)
        }
        return unique.values.sortedWith(
            compareByDescending<InstalledAppInfo> { app ->
                priorityKeywords.any { kw ->
                    app.label.contains(kw, ignoreCase = true) || app.packageName.contains(kw, ignoreCase = true)
                }
            }.thenBy { it.label.lowercase() },
        )
    }

    fun launchCalendarApp(context: Context) {
        val appCtx = context.applicationContext
        val customPkg = getCalendarAppPackage(appCtx)
        if (customPkg.isNotBlank() && tryLaunchPackage(appCtx, customPkg)) return

        for (pkg in KNOWN_CALENDAR_PACKAGES) {
            if (tryLaunchPackage(appCtx, pkg)) return
        }

        val catIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(appCtx, catIntent)) return

        val calUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build()
        val viewIntent = Intent(Intent.ACTION_VIEW, calUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(appCtx, viewIntent)) {
            Toast.makeText(appCtx, "未找到日历应用，请在 Smartisan Widgets 中自定义", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchWeatherApp(context: Context) {
        val appCtx = context.applicationContext
        val customPkg = getWeatherAppPackage(appCtx)
        if (customPkg.isNotBlank() && tryLaunchPackage(appCtx, customPkg)) return

        for (pkg in KNOWN_WEATHER_PACKAGES) {
            if (tryLaunchPackage(appCtx, pkg)) return
        }

        val autoMatch = queryInstalledLauncherApps(appCtx, listOf("weather", "天气")).firstOrNull { app ->
            app.packageName.contains("weather", ignoreCase = true) || app.label.contains("天气")
        }
        if (autoMatch != null && tryLaunchPackage(appCtx, autoMatch.packageName)) return

        val webFallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(appCtx, webFallback)) {
            Toast.makeText(appCtx, "未找到天气应用，请在 Smartisan Widgets 中自定义", Toast.LENGTH_SHORT).show()
        }
    }

    fun getBatteryInfoJson(context: Context): String {
        val appCtx = context.applicationContext
        val intent = appCtx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.takeIf { it > 0 } ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return """{"level":$pct,"charging":$charging}"""
    }

    private fun tryLaunchPackage(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return tryStartActivity(context, intent)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    // ==================== PER-WIDGET CONFIG & SMART HOTSPOT INFERENCE ====================

    /**
     * Only the primary Smartisan dashboard card has the bottom-left milestone & middle weather zones.
     * Standalone cards (tasks, habits, world-clock, galleries, or arbitrary pages) open the interactive
     * viewer across the entire card by default unless the user explicitly enables hotspots.
     */
    fun inferDefaultHotspots(url: String, localFileName: String?): Boolean {
        val path = Uri.parse(url).path.orEmpty().lowercase()
        val file = localFileName.orEmpty().lowercase()
        val nonDashboardKeywords = listOf("tasks", "habits", "world-clock", "world_clock", "/widgets/")
        if (nonDashboardKeywords.any { path.contains(it) || file.contains(it) }) {
            return false
        }
        if (!localFileName.isNullOrBlank()) {
            return file.endsWith("index.html") || file.contains("dashboard") || file.contains("smartisan-widget")
        }
        val normalized = url.lowercase().substringBefore('?').substringBefore('#').trimEnd('/')
        return normalized.endsWith("/smartisan-widget") ||
            normalized.endsWith("/smartisan-widget/index.html")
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
        val hotspotsKey = KEY_HOTSPOTS_PREFIX + appWidgetId
        val enableHotspots = if (p.contains(hotspotsKey)) {
            p.getBoolean(hotspotsKey, true)
        } else {
            inferDefaultHotspots(resolvedUrl, localFile)
        }
        return WidgetConfig(
            appWidgetId = appWidgetId,
            url = resolvedUrl,
            label = label,
            refreshMinutes = refresh,
            lastUpdatedAt = updated,
            localFileName = localFile,
            enableShortcutHotspots = enableHotspots,
        )
    }

    fun saveRemoteUrl(
        context: Context,
        appWidgetId: Int,
        rawUrl: String,
        label: String? = null,
        refreshMinutes: Int? = null,
        enableShortcutHotspots: Boolean? = null,
    ): WidgetConfig {
        val normalized = normalizeUrl(rawUrl)
        val existing = getConfig(context, appWidgetId)
        deleteLocalFileIfExists(context, existing.localFileName)

        val resolvedHotspots = enableShortcutHotspots ?: inferDefaultHotspots(normalized, null)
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
            putBoolean(KEY_HOTSPOTS_PREFIX + appWidgetId, resolvedHotspots)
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
        enableShortcutHotspots: Boolean? = null,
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
        val resolvedHotspots = enableShortcutHotspots ?: inferDefaultHotspots(servedUrl, fileName)
        prefs(context).edit().apply {
            putString(KEY_LOCAL_FILE_PREFIX + appWidgetId, fileName)
            putString(KEY_URL_PREFIX + appWidgetId, servedUrl)
            putString(KEY_LABEL_PREFIX + appWidgetId, cleanLabel.ifBlank { "本地小组件 #$appWidgetId" })
            if (refreshMinutes != null) {
                putInt(KEY_REFRESH_PREFIX + appWidgetId, refreshMinutes)
            }
            putBoolean(KEY_HOTSPOTS_PREFIX + appWidgetId, resolvedHotspots)
            apply()
        }
        return getConfig(context, appWidgetId)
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
            remove(KEY_HOTSPOTS_PREFIX + appWidgetId)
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
        val lower = url.lowercase()
        return when {
            lower.contains("tasks.html") -> "随手清单"
            lower.contains("habits.html") -> "每周打卡"
            lower.contains("world-clock.html") -> "世界时钟"
            lower.contains("smartisan-widget") -> DEFAULT_LABEL
            else -> Uri.parse(url).host ?: DEFAULT_LABEL
        }
    }
}
