package com.dotform.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

object PixelBitmap {
    fun fromGrid(grid: List<String>, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.isFilterBitmap = false
        for (i in 0 until minOf(256, grid.size)) {
            val hex = grid[i]
            if (hex.isBlank()) continue
            paint.color = runCatching { Color.parseColor(hex) }.getOrDefault(accent)
            val x = (i % 16) * 8
            val y = (i / 16) * 8
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + 8).toFloat(), (y + 8).toFloat(), paint)
        }
        return bitmap
    }
}
