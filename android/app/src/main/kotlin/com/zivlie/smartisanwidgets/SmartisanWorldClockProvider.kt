package com.zivlie.smartisanwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class SmartisanWorldClockProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        const val EXTRA_OPEN_WORLD_CLOCK_CONFIG = "extra_open_world_clock_config"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SmartisanWorldClockProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_world_clock)
            val zones = WidgetStore.getWorldClockZones(context)
            val nowLocal = ZonedDateTime.now()

            val cityIds = intArrayOf(R.id.wc_city_1, R.id.wc_city_2, R.id.wc_city_3)
            val timeIds = intArrayOf(R.id.wc_time_1, R.id.wc_time_2, R.id.wc_time_3)
            val offsetIds = intArrayOf(R.id.wc_offset_1, R.id.wc_offset_2, R.id.wc_offset_3)
            val dialIds = intArrayOf(R.id.wc_dial_1, R.id.wc_dial_2, R.id.wc_dial_3)
            val analogIds = intArrayOf(R.id.wc_analog_1, R.id.wc_analog_2, R.id.wc_analog_3)

            zones.take(3).forEachIndexed { idx, zoneId ->
                val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.systemDefault() }
                val targetNow = nowLocal.withZoneSameInstant(zone)
                val isNight = targetNow.hour < 6 || targetNow.hour >= 18

                views.setTextViewText(cityIds[idx], WidgetStore.cityNameForZone(zoneId))
                // Native TextClock ticks every minute inside the launcher with zero battery wakeups
                views.setString(timeIds[idx], "setTimeZone", zone.id)
                views.setTextViewText(offsetIds[idx], buildRelativeOffset(nowLocal, targetNow))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setString(analogIds[idx], "setTimeZone", zone.id)
                } else {
                    views.setImageViewResource(
                        dialIds[idx],
                        if (isNight) R.drawable.world_clock_dial_night else R.drawable.world_clock_dial_day,
                    )
                }
            }

            val configIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_WORLD_CLOCK_CONFIG, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                9000 + appWidgetId,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.wc_root, pending)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun buildRelativeOffset(local: ZonedDateTime, target: ZonedDateTime): String {
            val offsetMinutes = Duration.ofSeconds(
                (target.offset.totalSeconds - local.offset.totalSeconds).toLong(),
            ).toMinutes().toInt()
            if (offsetMinutes == 0) return "与本地相同"

            val dayDiff = ChronoUnit.DAYS.between(local.toLocalDate(), target.toLocalDate())
            val dayLabel = when {
                dayDiff < 0 -> "昨天"
                dayDiff > 0 -> "明天"
                else -> "今天"
            }
            val absMins = abs(offsetMinutes)
            val h = absMins / 60
            val m = absMins % 60
            val dir = if (offsetMinutes > 0) "快 " else "慢 "
            val span = buildString {
                if (h > 0) append("${h}小时")
                if (m > 0) append("${m}分")
            }
            return "$dayLabel · $dir$span"
        }
    }
}
