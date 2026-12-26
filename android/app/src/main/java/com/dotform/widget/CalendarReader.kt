package com.dotform.widget

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CalendarReader {
    @SuppressLint("MissingPermission")
    fun nextEvents(context: Context, limit: Int): List<CalendarEvent> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) return emptyList()

        val now = System.currentTimeMillis()
        val projection = arrayOf(
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.ALL_DAY
        )
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND " +
            "${CalendarContract.Events.DTSTART} <= ? AND ${CalendarContract.Events.DELETED} = 0"
        val args = arrayOf(now.toString(), (now + 7L * 24 * 60 * 60 * 1000).toString())
        val fmt = SimpleDateFormat("HH:mm", Locale.US)

        return try {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                args,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val out = mutableListOf<CalendarEvent>()
                while (cursor.moveToNext() && out.size < limit) {
                    val start = cursor.getLong(0)
                    val title = cursor.getString(1) ?: continue
                    val allDay = cursor.getInt(2) == 1
                    val time = if (allDay) "ALL DAY" else fmt.format(Date(start))
                    out.add(CalendarEvent(time, title))
                }
                out
            } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
