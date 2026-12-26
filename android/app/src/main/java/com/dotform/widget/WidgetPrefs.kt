package com.dotform.widget

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class CalendarEvent(val time: String, val title: String)

data class WidgetDesign(
    val type: String = "clock",
    val size: String = "medium",
    val accent: String = "#dfff4f",
    val clock: Boolean = true,
    val date: Boolean = true,
    val weather: Boolean = true,
    val clockFormat: String = "24",
    val clockFont: String = "mono",
    val clockAlign: String = "left",
    val clockSeconds: Boolean = false,
    val clockBlink: Boolean = true,
    val noteTitle: String = "Today",
    val noteBody: String = "",
    val noteShowTitle: Boolean = true,
    val calHeader: Boolean = true,
    val events: List<CalendarEvent> = emptyList(),
    val timerDurationMs: Long = 300_000L,
    val timerEndsAt: Long = 0L,
    val timerRemainingMs: Long = 300_000L,
    val timerRunning: Boolean = false,
    val timerLabel: Boolean = true,
    val pixelGrid: List<String> = emptyList(),
    val city: String = "London"
) {
    val accentColor: Int
        get() = runCatching { Color.parseColor(accent) }.getOrDefault(Color.rgb(0xDF, 0xFF, 0x4F))

    companion object {
        fun fromJson(json: String): WidgetDesign = try {
            val o = JSONObject(json)
            val f = o.optJSONObject("features")
            val c = o.optJSONObject("clock")
            val n = o.optJSONObject("notes")
            val cal = o.optJSONObject("calendar")
            val t = o.optJSONObject("timer")
            val p = o.optJSONObject("pixel")
            val events = mutableListOf<CalendarEvent>()
            cal?.optJSONArray("events")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val e = arr.optJSONObject(i) ?: continue
                    events.add(CalendarEvent(e.optString("time"), e.optString("title")))
                }
            }
            val grid = mutableListOf<String>()
            p?.optJSONArray("grid")?.let { arr ->
                for (i in 0 until arr.length()) grid.add(arr.optString(i, ""))
            }
            WidgetDesign(
                type = o.optString("type", "clock"),
                size = o.optString("size", "medium"),
                accent = o.optString("accent", "#dfff4f"),
                clock = f?.optBoolean("clock", true) ?: true,
                date = f?.optBoolean("date", true) ?: true,
                weather = f?.optBoolean("weather", true) ?: true,
                clockFormat = c?.optString("format", "24") ?: "24",
                clockFont = c?.optString("font", "mono") ?: "mono",
                clockAlign = c?.optString("align", "left") ?: "left",
                clockSeconds = c?.optBoolean("seconds", false) ?: false,
                clockBlink = c?.optBoolean("blink", true) ?: true,
                noteTitle = n?.optString("title", "Today") ?: "Today",
                noteBody = n?.optString("body", "") ?: "",
                noteShowTitle = n?.optBoolean("showTitle", true) ?: true,
                calHeader = cal?.optBoolean("header", true) ?: true,
                events = events,
                timerDurationMs = t?.optLong("durationMs", 300_000L) ?: 300_000L,
                timerEndsAt = t?.optLong("endsAt", 0L) ?: 0L,
                timerRemainingMs = t?.optLong("remainingMs", 300_000L) ?: 300_000L,
                timerRunning = t?.optBoolean("running", false) ?: false,
                timerLabel = t?.optBoolean("label", true) ?: true,
                pixelGrid = grid,
                city = o.optString("city", "London")
            )
        } catch (_: Exception) {
            WidgetDesign()
        }
    }
}

data class WeatherInfo(
    val tempC: Int,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val fetchedAt: Long
)

object WidgetPrefs {
    private const val FILE = "dotform-widget"
    private const val DESIGN = "design"
    private const val WEATHER = "weather"

    fun saveDesign(context: Context, design: WidgetDesign) {
        val events = JSONArray().apply {
            design.events.forEach { put(JSONObject().put("time", it.time).put("title", it.title)) }
        }
        val grid = JSONArray().apply { design.pixelGrid.forEach { put(it) } }
        val json = JSONObject().apply {
            put("type", design.type)
            put("size", design.size)
            put("accent", design.accent)
            put("city", design.city)
            put("features", JSONObject()
                .put("clock", design.clock)
                .put("date", design.date)
                .put("weather", design.weather))
            put("clock", JSONObject()
                .put("format", design.clockFormat)
                .put("font", design.clockFont)
                .put("align", design.clockAlign)
                .put("seconds", design.clockSeconds)
                .put("blink", design.clockBlink))
            put("notes", JSONObject()
                .put("title", design.noteTitle)
                .put("body", design.noteBody)
                .put("showTitle", design.noteShowTitle))
            put("calendar", JSONObject()
                .put("header", design.calHeader)
                .put("events", events))
            put("timer", JSONObject()
                .put("durationMs", design.timerDurationMs)
                .put("endsAt", design.timerEndsAt)
                .put("remainingMs", design.timerRemainingMs)
                .put("running", design.timerRunning)
                .put("label", design.timerLabel))
            put("pixel", JSONObject().put("grid", grid))
        }.toString()
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(DESIGN, json).apply()
    }

    fun loadDesign(context: Context): WidgetDesign {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(DESIGN, null)
            ?: return WidgetDesign()
        return WidgetDesign.fromJson(raw)
    }

    fun saveWeather(context: Context, info: WeatherInfo) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(WEATHER, JSONObject().apply {
                put("tempC", info.tempC)
                put("label", info.label)
                put("lat", info.latitude)
                put("lon", info.longitude)
                put("fetchedAt", info.fetchedAt)
            }.toString())
            .apply()
    }

    fun loadWeather(context: Context): WeatherInfo? {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(WEATHER, null)
            ?: return null
        return try {
            val o = JSONObject(raw)
            WeatherInfo(
                tempC = o.getInt("tempC"),
                label = o.getString("label"),
                latitude = o.getDouble("lat"),
                longitude = o.getDouble("lon"),
                fetchedAt = o.getLong("fetchedAt")
            )
        } catch (_: Exception) {
            null
        }
    }
}
