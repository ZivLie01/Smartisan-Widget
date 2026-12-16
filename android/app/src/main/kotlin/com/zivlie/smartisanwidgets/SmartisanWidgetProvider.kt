package com.zivlie.smartisanwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

object WidgetUpdateCoordinator {
    const val ACTION_REFRESH_WIDGET = "com.zivlie.smartisanwidgets.ACTION_REFRESH_WIDGET"
    const val ACTION_OPEN_CALENDAR = "com.zivlie.smartisanwidgets.ACTION_OPEN_CALENDAR"
    const val ACTION_OPEN_WEATHER = "com.zivlie.smartisanwidgets.ACTION_OPEN_WEATHER"
    const val ACTION_SNAPSHOT_UPDATED = "com.zivlie.smartisanwidgets.ACTION_SNAPSHOT_UPDATED"
    const val EXTRA_WIDGET_ID = "extra_widget_id"
    private const val PERIODIC_WORK_NAME = "smartisan_widget_periodic_refresh"
    private const val DEFAULT_WIDTH_DP = 342
    private const val DEFAULT_HEIGHT_DP = 158

    fun refreshWidgetNow(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val input = Data.Builder()
            .putInt(EXTRA_WIDGET_ID, appWidgetId)
            .build()

        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInputData(input)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "smartisan_widget_once_$appWidgetId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun refreshAllWidgets(context: Context) {
        val ids = WidgetStore.getActiveWidgetIds(context)
        ids.forEach { refreshWidgetNow(context, it) }
    }

    fun ensurePeriodicRefresh(context: Context, intervalMinutes: Int = WidgetStore.DEFAULT_REFRESH_MINUTES) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val activeIds = WidgetStore.getActiveWidgetIds(context)
        if (activeIds.isEmpty() || intervalMinutes <= 0) {
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }
        val clamped = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(clamped, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun resolveWidgetSizeDp(context: Context, appWidgetId: Int): Pair<Int, Int> {
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val rawW = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        }
        val rawH = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        }
        val widthDp = if (rawW > 0) rawW else DEFAULT_WIDTH_DP
        val heightDp = if (rawH > 0) rawH else DEFAULT_HEIGHT_DP
        return widthDp to heightDp
    }

    fun applyLoadingOrCachedViews(context: Context, appWidgetId: Int) {
        val cachedFile = WidgetStore.snapshotFile(context, appWidgetId)
        if (cachedFile.exists()) {
            val cached = runCatching { BitmapFactory.decodeFile(cachedFile.absolutePath) }.getOrNull()
            if (cached != null) {
                updateWidgetBitmap(context, appWidgetId, cached)
                return
            }
        }
        val views = RemoteViews(context.packageName, R.layout.widget_smartisan)
        views.setViewVisibility(R.id.widget_placeholder, View.VISIBLE)
        bindHotspots(context, appWidgetId, views)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    fun updateWidgetBitmap(context: Context, appWidgetId: Int, bitmap: Bitmap) {
        val views = RemoteViews(context.packageName, R.layout.widget_smartisan)
        views.setImageViewBitmap(R.id.widget_image, bitmap)
        views.setViewVisibility(R.id.widget_placeholder, View.GONE)
        bindHotspots(context, appWidgetId, views)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    private fun bindHotspots(context: Context, appWidgetId: Int, views: RemoteViews) {
        val viewerIntent = createViewerPendingIntent(context, appWidgetId)
        val config = WidgetStore.getConfig(context, appWidgetId)

        views.setOnClickPendingIntent(R.id.widget_root, viewerIntent)
        views.setOnClickPendingIntent(R.id.widget_image, viewerIntent)

        if (config.enableShortcutHotspots) {
            val calendarIntent = createBroadcastPendingIntent(context, ACTION_OPEN_CALENDAR, appWidgetId * 10 + 1)
            val weatherIntent = createBroadcastPendingIntent(context, ACTION_OPEN_WEATHER, appWidgetId * 10 + 2)
            views.setViewVisibility(R.id.widget_hotspots, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.hotspot_left_main, viewerIntent)
            views.setOnClickPendingIntent(R.id.hotspot_right_top, viewerIntent)
            views.setOnClickPendingIntent(R.id.hotspot_github, viewerIntent)
            views.setOnClickPendingIntent(R.id.hotspot_right_bottom, viewerIntent)
            views.setOnClickPendingIntent(R.id.hotspot_calendar, calendarIntent)
            views.setOnClickPendingIntent(R.id.hotspot_weather, weatherIntent)
        } else {
            views.setViewVisibility(R.id.widget_hotspots, View.GONE)
        }
    }

    private fun createViewerPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetViewerActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createBroadcastPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, SmartisanWidgetProvider::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val targetId = inputData.getInt(
            WidgetUpdateCoordinator.EXTRA_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        val ids = if (targetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            intArrayOf(targetId)
        } else {
            WidgetStore.getActiveWidgetIds(applicationContext)
        }

        if (ids.isEmpty()) return Result.success()

        var anySucceeded = false
        for (widgetId in ids) {
            val config = WidgetStore.getConfig(applicationContext, widgetId)
            val (widthDp, heightDp) = WidgetUpdateCoordinator.resolveWidgetSizeDp(applicationContext, widgetId)
            val rendered = WebSnapshotRenderer.render(
                context = applicationContext,
                appWidgetId = widgetId,
                url = config.url,
                targetWidthDp = widthDp,
                targetHeightDp = heightDp,
            )
            if (rendered != null) {
                WidgetUpdateCoordinator.updateWidgetBitmap(applicationContext, widgetId, rendered.bitmap)
                WidgetStore.markUpdated(applicationContext, widgetId)
                anySucceeded = true
                applicationContext.sendBroadcast(
                    Intent(WidgetUpdateCoordinator.ACTION_SNAPSHOT_UPDATED).apply {
                        setPackage(applicationContext.packageName)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    },
                )
            }
        }
        return if (anySucceeded) Result.success() else Result.retry()
    }
}

class SmartisanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            WidgetUpdateCoordinator.applyLoadingOrCachedViews(context, appWidgetId)
            WidgetUpdateCoordinator.refreshWidgetNow(context, appWidgetId)
        }
        val minInterval = appWidgetIds
            .map { WidgetStore.getConfig(context, it).refreshMinutes }
            .filter { it > 0 }
            .minOrNull() ?: WidgetStore.DEFAULT_REFRESH_MINUTES
        WidgetUpdateCoordinator.ensurePeriodicRefresh(context, minInterval)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        WidgetUpdateCoordinator.refreshWidgetNow(context, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdateCoordinator.ACTION_REFRESH_WIDGET -> {
                val id = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID,
                )
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetUpdateCoordinator.refreshWidgetNow(context, id)
                } else {
                    WidgetUpdateCoordinator.refreshAllWidgets(context)
                }
            }
            WidgetUpdateCoordinator.ACTION_OPEN_CALENDAR -> {
                WidgetStore.launchCalendarApp(context)
            }
            WidgetUpdateCoordinator.ACTION_OPEN_WEATHER -> {
                WidgetStore.launchWeatherApp(context)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetStore.deleteWidget(context, it) }
        if (WidgetStore.getActiveWidgetIds(context).isEmpty()) {
            WidgetUpdateCoordinator.ensurePeriodicRefresh(context, 0)
        }
    }
}
