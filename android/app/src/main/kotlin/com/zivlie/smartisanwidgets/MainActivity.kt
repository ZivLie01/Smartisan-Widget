package com.zivlie.smartisanwidgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zivlie.smartisanwidgets.ui.components.AppPickerDialog
import com.zivlie.smartisanwidgets.ui.components.SmartisanCard
import com.zivlie.smartisanwidgets.ui.components.SmartisanPrimaryButton
import com.zivlie.smartisanwidgets.ui.components.SmartisanRedPill
import com.zivlie.smartisanwidgets.ui.components.SmartisanSecondaryButton
import com.zivlie.smartisanwidgets.ui.components.SmartisanStatusPill
import com.zivlie.smartisanwidgets.ui.components.SmartisanWell
import com.zivlie.smartisanwidgets.ui.components.WidgetSourceDialog
import com.zivlie.smartisanwidgets.ui.components.WorldClockCityDialog
import com.zivlie.smartisanwidgets.ui.theme.SmBlueBottom
import com.zivlie.smartisanwidgets.ui.theme.SmCanvas
import com.zivlie.smartisanwidgets.ui.theme.SmHairline
import com.zivlie.smartisanwidgets.ui.theme.SmTextPrimary
import com.zivlie.smartisanwidgets.ui.theme.SmTextSecondary
import com.zivlie.smartisanwidgets.ui.theme.SmartisanWidgetsTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var defaultUrl by mutableStateOf(WidgetStore.DEFAULT_URL)
    private var calendarPkg by mutableStateOf("")
    private var weatherPkg by mutableStateOf("")
    private var worldClockZones by mutableStateOf(WidgetStore.DEFAULT_WORLD_CLOCK_ZONES)
    private var locationGranted by mutableStateOf(false)
    private var activeWidgets by mutableStateOf<List<WidgetConfig>>(emptyList())
    private var snapshotRevision by mutableLongStateOf(0L)
    private var editingWidget by mutableStateOf<WidgetConfig?>(null)
    private var editingDefaultUrl by mutableStateOf(false)
    private var editingWorldClock by mutableStateOf(false)
    private var pickingShortcutType by mutableStateOf<String?>(null)
    private var installedAppsCache by mutableStateOf<List<InstalledAppInfo>>(emptyList())
    private var pendingImportWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingImportRefresh: Int = WidgetStore.DEFAULT_REFRESH_MINUTES

    private val snapshotReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reloadState()
        }
    }

    private val requestLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted: Boolean ->
        locationGranted = granted
        if (granted) {
            WidgetUpdateCoordinator.refreshAllWidgets(this)
            Toast.makeText(this, "已授权粗略定位，正在刷新桌面气象…", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "未授予定位，天气将按 IP 估算或手动固定城市", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickLocalHtmlLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val targetId = pendingImportWidgetId
        if (targetId == AppWidgetManager.INVALID_APPWIDGET_ID) return@registerForActivityResult
        runCatching {
            val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            val updated = WidgetStore.importLocalHtml(
                context = this,
                appWidgetId = targetId,
                sourceUri = uri,
                displayName = name,
                refreshMinutes = pendingImportRefresh,
                enableShortcutHotspots = null, // Auto-infer: OFF for tasks/habits/world-clock
            )
            WidgetUpdateCoordinator.ensurePeriodicRefresh(this, updated.refreshMinutes)
            WidgetUpdateCoordinator.refreshWidgetNow(this, targetId)
            editingWidget = null
            reloadState()
            Toast.makeText(this, "已绑定本地 HTML，正在渲染桌面卡片…", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(this, "导入失败：${err.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        reloadState()
        handleLaunchIntent(intent)

        setContent {
            SmartisanWidgetsTheme {
                MainDashboardScreen(
                    defaultUrl = defaultUrl,
                    calendarLabel = WidgetStore.resolveAppLabel(this, calendarPkg, "自动（优先 Google / 系统日历）"),
                    weatherLabel = WidgetStore.resolveAppLabel(this, weatherPkg, "自动（系统 / 已安装天气）"),
                    worldClockSummary = worldClockZones.joinToString(" · ") { WidgetStore.cityNameForZone(it) },
                    locationGranted = locationGranted,
                    widgets = activeWidgets,
                    snapshotRevision = snapshotRevision,
                    onPinHtmlWidget = { requestPinWidget(SmartisanWidgetProvider::class.java, "Smartisan 轻拟物小组件") },
                    onPinWorldClock = { requestPinWidget(SmartisanWorldClockProvider::class.java, "Smartisan 实时世界时钟") },
                    onEditWorldClock = { editingWorldClock = true },
                    onRequestLocation = {
                        requestLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onPreviewDefault = {
                        startActivity(
                            Intent(this, WidgetViewerActivity::class.java).apply {
                                putExtra(WidgetViewerActivity.EXTRA_PREVIEW_URL, defaultUrl)
                                putExtra(WidgetViewerActivity.EXTRA_PREVIEW_LABEL, WidgetStore.DEFAULT_LABEL)
                            },
                        )
                    },
                    onEditDefaultUrl = { editingDefaultUrl = true },
                    onPickCalendarApp = {
                        installedAppsCache = WidgetStore.queryInstalledLauncherApps(
                            this,
                            listOf("calendar", "日历", "日程", "cal"),
                        )
                        pickingShortcutType = "calendar"
                    },
                    onPickWeatherApp = {
                        installedAppsCache = WidgetStore.queryInstalledLauncherApps(
                            this,
                            listOf("weather", "天气", "气象", "彩云", "几何", "breezy"),
                        )
                        pickingShortcutType = "weather"
                    },
                    onRefreshAll = {
                        WidgetUpdateCoordinator.refreshAllWidgets(this)
                        SmartisanWorldClockProvider.updateAll(this)
                        Toast.makeText(this, "已触发全部桌面卡片重绘", Toast.LENGTH_SHORT).show()
                    },
                    onOpenWidget = { config ->
                        startActivity(
                            Intent(this, WidgetViewerActivity::class.java).apply {
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.appWidgetId)
                            },
                        )
                    },
                    onRefreshWidget = { config ->
                        WidgetUpdateCoordinator.refreshWidgetNow(this, config.appWidgetId)
                        Toast.makeText(this, "正在重绘「${config.label}」…", Toast.LENGTH_SHORT).show()
                    },
                    onEditWidget = { config -> editingWidget = config },
                )

                val target = editingWidget
                if (target != null) {
                    WidgetSourceDialog(
                        title = "编辑桌面小组件 #${target.appWidgetId}",
                        initialUrl = if (target.isLocalHtml) "" else target.url,
                        initialLabel = target.label,
                        initialRefreshMinutes = target.refreshMinutes,
                        initialHotspotsEnabled = target.enableShortcutHotspots,
                        showHotspotsOption = true,
                        onDismiss = { editingWidget = null },
                        onSaveUrl = { rawUrl, label, refreshMins, hotspotsEnabled ->
                            val updated = WidgetStore.saveRemoteUrl(
                                context = this,
                                appWidgetId = target.appWidgetId,
                                rawUrl = rawUrl,
                                label = label,
                                refreshMinutes = refreshMins,
                                enableShortcutHotspots = hotspotsEnabled,
                            )
                            WidgetUpdateCoordinator.ensurePeriodicRefresh(this, updated.refreshMinutes)
                            WidgetUpdateCoordinator.refreshWidgetNow(this, target.appWidgetId)
                            editingWidget = null
                            reloadState()
                        },
                        onPickLocalHtml = { refreshMins ->
                            pendingImportWidgetId = target.appWidgetId
                            pendingImportRefresh = refreshMins
                            pickLocalHtmlLauncher.launch(arrayOf("text/html", "application/xhtml+xml", "*/*"))
                        },
                    )
                }

                if (editingDefaultUrl) {
                    WidgetSourceDialog(
                        title = "默认新卡片网址",
                        initialUrl = defaultUrl,
                        initialLabel = WidgetStore.DEFAULT_LABEL,
                        initialRefreshMinutes = WidgetStore.DEFAULT_REFRESH_MINUTES,
                        showHotspotsOption = false,
                        onDismiss = { editingDefaultUrl = false },
                        onSaveUrl = { rawUrl, _, _, _ ->
                            WidgetStore.setDefaultUrl(this, rawUrl)
                            editingDefaultUrl = false
                            reloadState()
                            Toast.makeText(this, "已更新默认网址", Toast.LENGTH_SHORT).show()
                        },
                        onPickLocalHtml = {
                            Toast.makeText(this, "请先将小组件添加到桌面，再为其导入本地 HTML", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                if (editingWorldClock) {
                    WorldClockCityDialog(
                        initialZones = worldClockZones,
                        cities = WidgetStore.WORLD_CLOCK_CITIES,
                        onDismiss = { editingWorldClock = false },
                        onSave = { newZones ->
                            WidgetStore.setWorldClockZones(this, newZones)
                            SmartisanWorldClockProvider.updateAll(this)
                            editingWorldClock = false
                            reloadState()
                            Toast.makeText(this, "已更新原生世界时钟城市", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                when (pickingShortcutType) {
                    "calendar" -> AppPickerDialog(
                        title = "选择点击「时间节点」跳转的日历应用",
                        autoOptionLabel = "自动识别（优先 Google / 系统日历）",
                        currentPackage = calendarPkg,
                        apps = installedAppsCache,
                        onDismiss = { pickingShortcutType = null },
                        onSelect = { pkg ->
                            WidgetStore.setCalendarAppPackage(this, pkg)
                            pickingShortcutType = null
                            reloadState()
                            Toast.makeText(this, "已更新日历快捷跳转", Toast.LENGTH_SHORT).show()
                        },
                    )
                    "weather" -> AppPickerDialog(
                        title = "选择点击「气象位置」跳转的天气应用",
                        autoOptionLabel = "自动识别（系统 / 已安装天气）",
                        currentPackage = weatherPkg,
                        apps = installedAppsCache,
                        onDismiss = { pickingShortcutType = null },
                        onSelect = { pkg ->
                            WidgetStore.setWeatherAppPackage(this, pkg)
                            pickingShortcutType = null
                            reloadState()
                            Toast.makeText(this, "已更新天气快捷跳转", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            snapshotReceiver,
            IntentFilter(WidgetUpdateCoordinator.ACTION_SNAPSHOT_UPDATED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onResume() {
        super.onResume()
        reloadState()
    }

    override fun onStop() {
        runCatching { unregisterReceiver(snapshotReceiver) }
        super.onStop()
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(SmartisanWorldClockProvider.EXTRA_OPEN_WORLD_CLOCK_CONFIG, false) == true) {
            editingWorldClock = true
        }
    }

    private fun reloadState() {
        defaultUrl = WidgetStore.getDefaultUrl(this)
        calendarPkg = WidgetStore.getCalendarAppPackage(this)
        weatherPkg = WidgetStore.getWeatherAppPackage(this)
        worldClockZones = WidgetStore.getWorldClockZones(this)
        locationGranted = WidgetStore.hasCoarseLocationPermission(this)
        activeWidgets = WidgetStore.getActiveConfigs(this)
        snapshotRevision = System.currentTimeMillis()
    }

    private fun requestPinWidget(providerClass: Class<*>, displayName: String) {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, providerClass)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val accepted = manager.requestPinAppWidget(provider, null, null)
            if (!accepted) {
                Toast.makeText(this, "当前桌面暂不支持直接添加，请长按桌面手动添加「$displayName」", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "请长按手机桌面空白处 → 添加小组件 → $displayName", Toast.LENGTH_LONG).show()
        }
    }

    @Composable
    private fun MainDashboardScreen(
        defaultUrl: String,
        calendarLabel: String,
        weatherLabel: String,
        worldClockSummary: String,
        locationGranted: Boolean,
        widgets: List<WidgetConfig>,
        snapshotRevision: Long,
        onPinHtmlWidget: () -> Unit,
        onPinWorldClock: () -> Unit,
        onEditWorldClock: () -> Unit,
        onRequestLocation: () -> Unit,
        onPreviewDefault: () -> Unit,
        onEditDefaultUrl: () -> Unit,
        onPickCalendarApp: () -> Unit,
        onPickWeatherApp: () -> Unit,
        onRefreshAll: () -> Unit,
        onOpenWidget: (WidgetConfig) -> Unit,
        onRefreshWidget: (WidgetConfig) -> Unit,
        onEditWidget: (WidgetConfig) -> Unit,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SmCanvas)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Smartisan Widgets",
                                color = SmTextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                            )
                            Spacer(Modifier.width(8.dp))
                            SmartisanRedPill("v1.0.3")
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "HTML 离屏高清渲染 · 原生实时走时世界时钟",
                            color = SmTextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    SmartisanStatusPill(if (widgets.isEmpty()) "待添加" else "${widgets.size} 个运行中")
                }
            }

            // Default HTML Widget Card
            item {
                SmartisanCard {
                    Text(
                        text = "默认 HTML 小组件来源",
                        color = SmTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    SmartisanWell(padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "新添加到桌面的卡片将默认加载此地址（自动附加 ?widget=1 透明模式）",
                            color = SmTextSecondary,
                            fontSize = 11.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = defaultUrl,
                            color = SmBlueBottom,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmartisanPrimaryButton(
                            text = "添加到桌面",
                            icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                            onClick = onPinHtmlWidget,
                            modifier = Modifier.weight(1f),
                        )
                        SmartisanSecondaryButton(
                            text = "预览",
                            icon = Icons.Rounded.OpenInBrowser,
                            onClick = onPreviewDefault,
                        )
                        SmartisanSecondaryButton(
                            text = "修改",
                            icon = Icons.Rounded.Tune,
                            onClick = onEditDefaultUrl,
                        )
                    }
                }
            }

            // Native Live-Ticking World Clock Card
            item {
                SmartisanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "原生实时世界时钟 (4×2)",
                            color = SmTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        SmartisanStatusPill("逐分钟零耗电")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "原生 TextClock / AnalogClock 驱动，按系统节拍逐分钟实时走时，突破快照刷新周期限制。",
                        color = SmTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    SmartisanWell(padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("当前三城市", color = SmTextSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = worldClockSummary,
                            color = SmTextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmartisanPrimaryButton(
                            text = "添加实时时钟",
                            icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                            onClick = onPinWorldClock,
                            modifier = Modifier.weight(1f),
                        )
                        SmartisanSecondaryButton(
                            text = "选城市",
                            icon = Icons.Rounded.Public,
                            onClick = onEditWorldClock,
                        )
                    }
                }
            }

            // Custom Direct-Launch Shortcut Apps & Runtime Location Permission Card
            item {
                SmartisanCard {
                    Text(
                        text = "快捷跳转与定位权限",
                        color = SmTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "主仪表盘默认开启日历/天气直达热区，清单、打卡与世界时钟自动改为整卡打开交互页（可在「换源」中单独调整）。",
                        color = SmTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    SmartisanWell(padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("自动定位气象权限", color = SmTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (locationGranted) "已授权粗略定位（使用设备真实位置）" else "未授权（当前按 IP 估算或使用固定城市）",
                                    color = if (locationGranted) SmBlueBottom else SmTextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (locationGranted) {
                                SmartisanStatusPill("已授权")
                            } else {
                                SmartisanSecondaryButton(
                                    text = "授权",
                                    icon = Icons.Rounded.MyLocation,
                                    onClick = onRequestLocation,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = SmHairline)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("时间节点 → 日历", color = SmTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = calendarLabel,
                                    color = SmBlueBottom,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            SmartisanSecondaryButton(
                                text = "选择",
                                icon = Icons.Rounded.CalendarMonth,
                                onClick = onPickCalendarApp,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = SmHairline)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("当前位置 → 天气", color = SmTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = weatherLabel,
                                    color = SmBlueBottom,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            SmartisanSecondaryButton(
                                text = "选择",
                                icon = Icons.Rounded.WbSunny,
                                onClick = onPickWeatherApp,
                            )
                        }
                    }
                }
            }

            // Section Header for Active HTML Widgets
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "已放置的 HTML 桌面卡片 (${widgets.size})",
                        color = SmTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (widgets.isNotEmpty()) {
                        SmartisanSecondaryButton(
                            text = "全部重绘",
                            icon = Icons.Rounded.Refresh,
                            onClick = onRefreshAll,
                        )
                    }
                }
            }

            if (widgets.isEmpty()) {
                item {
                    SmartisanCard {
                        SmartisanWell(padding = PaddingValues(16.dp)) {
                            Text(
                                text = "桌面还没有放置 Smartisan HTML 卡片",
                                color = SmTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "点击上方「添加到桌面」，或长按手机桌面空白处选择「小组件 → Smartisan 轻拟物小组件 (4×2)」。添加后支持自由拖拽缩放、点击交互与独立更换 URL 或本地 HTML 文件。",
                                color = SmTextSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                            )
                        }
                    }
                }
            } else {
                items(widgets, key = { it.appWidgetId }) { config ->
                    ActiveWidgetItemCard(
                        config = config,
                        snapshotRevision = snapshotRevision,
                        onOpen = { onOpenWidget(config) },
                        onRefresh = { onRefreshWidget(config) },
                        onEdit = { onEditWidget(config) },
                    )
                }
            }
        }
    }

    @Composable
    private fun ActiveWidgetItemCard(
        config: WidgetConfig,
        snapshotRevision: Long,
        onOpen: () -> Unit,
        onRefresh: () -> Unit,
        onEdit: () -> Unit,
    ) {
        val snapshotBitmap = remember(config.appWidgetId, snapshotRevision) {
            val file = WidgetStore.snapshotFile(this, config.appWidgetId)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
        }

        val timeStr = remember(config.lastUpdatedAt) {
            if (config.lastUpdatedAt <= 0L) "尚未渲染"
            else SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(config.lastUpdatedAt))
        }

        val hotspotTag = if (config.enableShortcutHotspots) "直达热区" else "整卡交互"

        SmartisanCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.label,
                        color = SmTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (config.isLocalHtml) "本地 HTML · $hotspotTag · $timeStr" else "${config.url} · $hotspotTag · $timeStr",
                        color = SmTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                SmartisanStatusPill(if (config.refreshMinutes > 0) "每${config.refreshMinutes}分" else "手动")
            }

            Spacer(Modifier.height(10.dp))

            SmartisanWell(padding = PaddingValues(8.dp)) {
                if (snapshotBitmap != null) {
                    Image(
                        bitmap = snapshotBitmap,
                        contentDescription = config.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(540f / 250f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(540f / 250f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, SmHairline, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "点击「重绘」生成最新桌面快照",
                            color = SmTextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmartisanPrimaryButton(
                    text = "交互",
                    icon = Icons.Rounded.OpenInBrowser,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                )
                SmartisanSecondaryButton(
                    text = "重绘",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRefresh,
                )
                SmartisanSecondaryButton(
                    text = "换源",
                    icon = Icons.Rounded.Tune,
                    onClick = onEdit,
                )
            }
        }
    }
}
