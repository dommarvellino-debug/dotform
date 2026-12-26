package com.dotform.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

class TimerActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val action = parameters[ACTION_KEY] ?: return
        val design = WidgetPrefs.loadDesign(context)
        val updated = when (action) {
            "start" -> {
                val base = if (design.timerRemainingMs > 0) design.timerRemainingMs else design.timerDurationMs
                design.copy(timerEndsAt = System.currentTimeMillis() + base, timerRunning = true)
            }
            "pause" -> design.copy(
                timerRemainingMs = (design.timerEndsAt - System.currentTimeMillis()).coerceAtLeast(0L),
                timerRunning = false
            )
            else -> design.copy(
                timerRemainingMs = design.timerDurationMs,
                timerRunning = false,
                timerEndsAt = 0L
            )
        }
        WidgetPrefs.saveDesign(context, updated)
        DotformWidgetReceiver.updateAll(context)
    }

    companion object {
        val ACTION_KEY = ActionParameters.Key<String>("dotform_timer_action")
    }
}
