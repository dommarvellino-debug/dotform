package com.dotform.widget

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

object WeatherClient {
    private const val CONNECT_MS = 4_000
    private const val READ_MS = 4_000

    fun fetch(lat: Double, lon: Double): WeatherInfo? {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code" +
            "&timezone=auto"
        val body = get(url) ?: return null
        return try {
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.getInt("weather_code")
            WeatherInfo(temp, labelFor(code), lat, lon, System.currentTimeMillis())
        } catch (_: Exception) {
            null
        }
    }

    fun geocode(city: String): Pair<Double, Double>? {
        if (city.isBlank()) return null
        val q = URLEncoder.encode(city.trim(), "UTF-8")
        val body = get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=en&format=json")
            ?: return null
        return try {
            val result = JSONObject(body).getJSONArray("results").getJSONObject(0)
            result.getDouble("latitude") to result.getDouble("longitude")
        } catch (_: Exception) {
            null
        }
    }

    private fun get(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_MS
                readTimeout = READ_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun labelFor(code: Int): String = when (code) {
        0 -> "CLEAR SKY"
        1 -> "MAINLY CLEAR"
        2 -> "PARTLY CLOUDY"
        3 -> "OVERCAST"
        45, 48 -> "FOG"
        51, 53, 55, 56, 57 -> "DRIZZLE"
        61, 63, 65, 66, 67 -> "RAIN"
        71, 73, 75, 77 -> "SNOW"
        80, 81, 82 -> "SHOWERS"
        85, 86 -> "SNOW SHOWERS"
        95 -> "THUNDERSTORM"
        96, 99 -> "HAILSTORM"
        else -> "PARTLY CLOUDY"
    }
}
