package com.dotform.widget

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.BitmapImageProvider
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DotformGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_SIZES)

    companion object {
        private val RESPONSIVE_SIZES = setOf(
            DpSize(110.dp, 110.dp),
            DpSize(180.dp, 110.dp),
            DpSize(250.dp, 130.dp),
            DpSize(250.dp, 230.dp),
            DpSize(400.dp, 230.dp),
            DpSize(400.dp, 400.dp)
        )
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val design = WidgetPrefs.loadDesign(context)
        val weather = WidgetPrefs.loadWeather(context)
        val now = Date()
        val events = if (design.type == "calendar") {
            withContext(Dispatchers.IO) { CalendarReader.nextEvents(context, 5) }.ifEmpty { design.events }
        } else emptyList()

        provideContent {
            val size = LocalSize.current
            DotformContent(design, weather, now, events, size.width, size.height)
        }
    }
}

private val PAPER = ColorProvider(AndroidColor.rgb(0xF4, 0xF4, 0xF1))
private val MUTED = ColorProvider(AndroidColor.rgb(0xB8, 0xBB, 0xB4))
private val WEATHER = ColorProvider(AndroidColor.rgb(0xCA, 0xCC, 0xC6))
private val BG = ColorProvider(AndroidColor.rgb(0x17, 0x1A, 0x18))
private val MONO = FontFamily("monospace")
private val MONO_REG = FontFamily("monospace")
private val SANS = FontFamily("sans-serif")
private val DATE_FMT = SimpleDateFormat("EEE, MMM d", Locale.US)
private val TIME_FMT = SimpleDateFormat("HH:mm", Locale.US)
private val TIME_12_FMT = SimpleDateFormat("h:mm", Locale.US)

@Composable
private fun DotformContent(
    design: WidgetDesign,
    weather: WeatherInfo?,
    now: Date,
    events: List<CalendarEvent>,
    width: Dp,
    height: Dp
) {
    val compact = width < 180.dp || height < 130.dp || design.size == "small"
    val tall = height >= 230.dp || design.size == "large"
    val accent = ColorProvider(design.accentColor)
    val pad = if (compact) 12.dp else 16.dp
    val align = if (design.clockAlign == "center") Alignment.Horizontal.CenterHorizontally else Alignment.Horizontal.Start

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(BG)
            .cornerRadius(14.dp)
            .clickable(onClick = actionStartActivity<ConfigActivity>())
    ) {
        Image(
            provider = ImageProvider(R.drawable.dot_grid),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = align
        ) {
            when (design.type) {
                "notes" -> NotesContent(design, compact, tall, accent)
                "calendar" -> CalendarContent(design, now, events, compact, tall, accent)
                "timer" -> TimerContent(design, compact, tall, accent)
                "pixel" -> PixelContent(design, accent)
                else -> ClockContent(design, weather, now, compact, tall, accent, align)
            }
        }
    }
}

@Composable
private fun TopRow(text: String, accent: ColorProvider, align: Alignment.Horizontal) {
    Box(
        modifier = GlanceModifier.fillMaxWidth().height(12.dp),
        contentAlignment = if (align == Alignment.Horizontal.CenterHorizontally) Alignment.Center else Alignment.CenterStart
    ) {
        Text(text, style = TextStyle(color = MUTED, fontFamily = MONO_REG, fontSize = 9.sp))
    }
    Box(
        modifier = GlanceModifier.fillMaxWidth().height(12.dp),
        contentAlignment = if (align == Alignment.Horizontal.CenterHorizontally) Alignment.Center else Alignment.CenterEnd
    ) {
        Box(GlanceModifier.size(6.dp).background(accent)) {}
    }
}

@Composable
private fun ClockContent(
    design: WidgetDesign,
    weather: WeatherInfo?,
    now: Date,
    compact: Boolean,
    tall: Boolean,
    accent: ColorProvider,
    align: Alignment.Horizontal
) {
    if (design.date) {
        TopRow(DATE_FMT.format(now).uppercase(Locale.US), accent, align)
    } else {
        Box(GlanceModifier.height(12.dp)) {}
    }

    if (design.clock) {
        val timeSize = when {
            compact -> 34.sp
            tall -> 60.sp
            else -> 46.sp
        }
        val timeStyle = TextStyle(
            color = PAPER,
            fontFamily = if (design.clockFont == "mono") MONO else SANS,
            fontSize = timeSize,
            fontWeight = if (design.clockFont == "bold") FontWeight.Bold else FontWeight.Normal
        )
        val timeText = if (design.clockFormat == "12") TIME_12_FMT.format(now) else TIME_FMT.format(now)
        val ampm = if (design.clockFormat == "12") {
            if (SimpleDateFormat("a", Locale.US).format(now) == "AM") " AM" else " PM"
        } else ""
        val parts = timeText.split(":")
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = if (compact) 14.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = align
        ) {
            Text(parts[0], style = timeStyle)
            Text(":", style = timeStyle.copy(color = accent))
            if (parts.size > 1) Text(parts[1], style = timeStyle)
            if (design.clockSeconds) {
                Text(
                    " " + SimpleDateFormat("ss", Locale.US).format(now),
                    style = timeStyle.copy(color = MUTED, fontSize = (timeSize.value * 0.45f).sp)
                )
            }
            if (ampm.isNotEmpty()) Text(ampm, style = timeStyle.copy(color = MUTED, fontSize = 12.sp))
        }
    }

    if (design.weather && !compact) {
        val text = weather?.let { "${it.tempC}°   ${it.label}" } ?: "24°   PARTLY CLOUDY"
        Box(
            modifier = GlanceModifier.fillMaxWidth().padding(top = if (tall) 20.dp else 12.dp).height(14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(text, style = TextStyle(color = WEATHER, fontFamily = MONO_REG, fontSize = 8.sp))
        }
        Box(
            modifier = GlanceModifier.fillMaxWidth().padding(top = if (tall) 20.dp else 12.dp).height(14.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text("☀", style = TextStyle(color = accent, fontSize = 13.sp))
        }
    }
}

@Composable
private fun NotesContent(design: WidgetDesign, compact: Boolean, tall: Boolean, accent: ColorProvider) {
    if (design.noteShowTitle) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (design.noteTitle.ifBlank { "NOTES" }).uppercase(Locale.US),
                style = TextStyle(color = accent, fontFamily = MONO, fontSize = 9.sp)
            )
            Box(GlanceModifier.width(6.dp).height(6.dp).background(accent)) {}
        }
    }
    val maxLines = when {
        compact -> 3
        tall -> 10
        else -> 5
    }
    Text(
        design.noteBody,
        maxLines = maxLines,
        style = TextStyle(color = PAPER, fontFamily = SANS, fontSize = if (tall) 13.sp else 11.sp)
    )
}

@Composable
private fun CalendarContent(
    design: WidgetDesign,
    now: Date,
    events: List<CalendarEvent>,
    compact: Boolean,
    tall: Boolean,
    accent: ColorProvider
) {
    if (design.calHeader) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                DATE_FMT.format(now).uppercase(Locale.US),
                style = TextStyle(color = MUTED, fontFamily = MONO_REG, fontSize = 9.sp)
            )
            Text(
                SimpleDateFormat("yyyy", Locale.US).format(now),
                style = TextStyle(color = accent, fontFamily = MONO, fontSize = 9.sp)
            )
        }
    }
    val limit = if (compact) 2 else if (tall) 5 else 3
    events.take(limit).forEach { ev ->
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(ev.time, style = TextStyle(color = accent, fontFamily = MONO, fontSize = 9.sp))
            Text("  " + ev.title, maxLines = 1, style = TextStyle(color = WEATHER, fontFamily = MONO_REG, fontSize = 9.sp))
        }
    }
    if (events.isEmpty()) {
        Text("NO EVENTS", style = TextStyle(color = MUTED, fontFamily = MONO_REG, fontSize = 9.sp))
    }
}

@Composable
private fun TimerContent(design: WidgetDesign, compact: Boolean, tall: Boolean, accent: ColorProvider) {
    if (design.timerLabel) {
        Text(
            "COUNTDOWN",
            style = TextStyle(color = MUTED, fontFamily = MONO_REG, fontSize = 9.sp)
        )
    }
    val remaining = if (design.timerRunning) {
        (design.timerEndsAt - System.currentTimeMillis()).coerceAtLeast(0L)
    } else design.timerRemainingMs
    val totalSeconds = (remaining + 999) / 1000
    val mm = String.format(Locale.US, "%02d", totalSeconds / 60)
    val ss = String.format(Locale.US, "%02d", totalSeconds % 60)
    val size = if (tall) 56.sp else if (compact) 32.sp else 44.sp
    val style = TextStyle(color = PAPER, fontFamily = MONO, fontSize = size)
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(mm, style = style)
        Text(":", style = style.copy(color = accent))
        Text(ss, style = style)
    }
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val action = if (design.timerRunning) "pause" else "start"
        val label = if (design.timerRunning) "PAUSE" else "START"
        Text(
            label,
            modifier = GlanceModifier.clickable(
                onClick = actionRunCallback<TimerActionCallback>(
                    actionParametersOf(TimerActionCallback.ACTION_KEY to action)
                )
            ),
            style = TextStyle(color = accent, fontFamily = MONO, fontSize = 10.sp)
        )
        Text(
            "   RESET",
            modifier = GlanceModifier.clickable(
                onClick = actionRunCallback<TimerActionCallback>(
                    actionParametersOf(TimerActionCallback.ACTION_KEY to "reset")
                )
            ),
            style = TextStyle(color = MUTED, fontFamily = MONO, fontSize = 10.sp)
        )
    }
}

@Composable
private fun PixelContent(design: WidgetDesign, accent: ColorProvider) {
    val bitmap = PixelBitmap.fromGrid(design.pixelGrid, design.accentColor)
    Box(
        modifier = GlanceModifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = BitmapImageProvider(bitmap),
            contentDescription = "Pixel art",
            modifier = GlanceModifier.size(96.dp),
            contentScale = ContentScale.Fit
        )
    }
}
