package com.dotform.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DotformWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DotformGlanceWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val design = WidgetPrefs.loadDesign(context)
        scheduleTick(context, if (design.type == "timer" && design.timerRunning) 10_000L else 60_000L)
        if (design.type == "clock") refreshWeatherIfStale(context, design.city)
    }

    companion object {
        private const val STALE_MS = 20 * 60 * 1000L

        fun updateAll(context: Context) {
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, DotformWidgetReceiver::class.java)
            )
            if (ids.isEmpty()) return
            val intent = Intent(context, DotformWidgetReceiver::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        private fun scheduleTick(context: Context, intervalMs: Long) {
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, DotformWidgetReceiver::class.java)
            )
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pending = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, DotformWidgetReceiver::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    if (ids.isNotEmpty()) {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                },
                flags
            )
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            runCatching {
                alarm.setInexactRepeating(
                    AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + intervalMs,
                    intervalMs,
                    pending
                )
            }
        }

        private fun refreshWeatherIfStale(context: Context, city: String) {
            val cached = WidgetPrefs.loadWeather(context)
            if (cached != null && System.currentTimeMillis() - cached.fetchedAt < STALE_MS) return

            CoroutineScope(Dispatchers.IO).launch {
                val lat: Double
                val lon: Double
                if (cached != null) {
                    lat = cached.latitude
                    lon = cached.longitude
                } else {
                    val coords = WeatherClient.geocode(city.ifBlank { "London" }) ?: return@launch
                    lat = coords.first
                    lon = coords.second
                }
                WeatherClient.fetch(lat, lon)?.let {
                    WidgetPrefs.saveWeather(context, it)
                    updateAll(context)
                }
            }
        }

        fun refreshWeatherFor(context: Context, lat: Double, lon: Double) {
            CoroutineScope(Dispatchers.IO).launch {
                WeatherClient.fetch(lat, lon)?.let {
                    WidgetPrefs.saveWeather(context, it)
                    updateAll(context)
                }
            }
        }

        fun refreshWeatherForCity(context: Context, city: String): Boolean {
            val coords = WeatherClient.geocode(city) ?: return false
            val design = WidgetPrefs.loadDesign(context).copy(city = city)
            WidgetPrefs.saveDesign(context, design)
            refreshWeatherFor(context, coords.first, coords.second)
            return true
        }
    }
}
