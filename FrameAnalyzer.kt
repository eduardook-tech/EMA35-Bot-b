package com.emabot.ema35

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/** Exploratory pixel detector. It identifies colored chart elements only; it does NOT derive OHLC. */
data class FrameReport(
    val width: Int,
    val height: Int,
    val turquoisePixels: Int,
    val greenPixels: Int,
    val redPixels: Int,
    val emaMinX: Int?,
    val emaMaxX: Int?,
    val emaMinY: Int?,
    val emaMaxY: Int?,
    val confidence: String
) {
    fun asText(): String = "Pantalla ${width}x$height | posibles píxeles turquesa: $turquoisePixels px | velas verdes: $greenPixels px | velas rojas: $redPixels px | confianza: $confidence"
}

object FrameAnalyzer {
    fun analyze(bitmap: Bitmap): FrameReport {
        val w = bitmap.width
        val h = bitmap.height
        // Exclude outer status/navigation strips; restrict to the left ~80% where chart is shown.
        val left = (w * 0.04f).toInt().coerceIn(0, w - 1)
        val right = (w * 0.80f).toInt().coerceIn(left + 1, w)
        val top = (h * 0.18f).toInt().coerceIn(0, h - 1)
        val bottom = h
        var turquoise = 0; var green = 0; var red = 0
        var minX = w; var maxX = -1; var minY = h; var maxY = -1
        val hsv = FloatArray(3)
        // Sample every second pixel to keep analysis light on mid-range devices.
        var y = top
        while (y < bottom) {
            var x = left
            while (x < right) {
                val c = bitmap.getPixel(x, y)
                Color.colorToHSV(c, hsv)
                val hue = hsv[0]; val sat = hsv[1]; val value = hsv[2]
                if (sat > 0.42f && value > 0.30f) {
                    when {
                        hue in 160f..205f -> {
                            turquoise++
                            minX = min(minX, x); maxX = max(maxX, x)
                            minY = min(minY, y); maxY = max(maxY, y)
                        }
                        hue in 95f..155f -> green++
                        hue <= 12f || hue >= 345f -> red++
                    }
                }
                x += 2
            }
            y += 2
        }
        val confidence = when {
            turquoise > 250 && green > 100 && red > 100 -> "MEDIA: turquesa detectado; falta confirmar que sea EMA35"
            turquoise > 80 -> "BAJA: posible línea turquesa; verificar encuadre"
            else -> "NO CONFIABLE: no se identifica línea turquesa"
        }
        return FrameReport(w, h, turquoise, green, red,
            if (maxX >= 0) minX else null, if (maxX >= 0) maxX else null,
            if (maxY >= 0) minY else null, if (maxY >= 0) maxY else null, confidence)
    }
}
