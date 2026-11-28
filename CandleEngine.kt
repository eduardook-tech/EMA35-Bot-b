package com.emabot.ema35

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Motor numérico EMA35. Recibe OHLC ya validados; no interpreta píxeles de pantalla. */
data class Candle(val time: Long, val open: Double, val high: Double, val low: Double, val close: Double)
enum class TouchKind { BULLISH_REJECTION, BEARISH_REJECTION, BREAKOUT_UP, BREAKOUT_DOWN, CONTACT_UNCONFIRMED }
data class TouchEvent(val candleTime: Long, val number: Int, val kind: TouchKind, val ema: Double)

class CandleEngine(private val period: Int = 35, private val tolerance: Double = 0.0008) {
    fun ema(candles: List<Candle>): List<Double?> {
        val k = 2.0 / (period + 1.0)
        var value: Double? = null
        return candles.mapIndexed { index, candle ->
            value = if (index == 0) candle.close else value!! + k * (candle.close - value!!)
            if (index + 1 < period) null else value
        }
    }

    /** Cuenta un toque por episodio: velas contiguas tocando la media son un solo contacto. */
    fun detectTouches(candles: List<Candle>): List<TouchEvent> {
        val averages = ema(candles)
        val events = mutableListOf<TouchEvent>()
        var inContact = false
        var count = 0
        candles.forEachIndexed { i, c ->
            val e = averages[i] ?: return@forEachIndexed
            val margin = abs(e) * tolerance
            val contact = c.low <= e + margin && c.high >= e - margin
            if (!contact) { inContact = false; return@forEachIndexed }
            if (inContact) return@forEachIndexed
            inContact = true
            count++
            val kind = when {
                c.close > e + margin && c.open >= e - margin -> TouchKind.BULLISH_REJECTION
                c.close < e - margin && c.open <= e + margin -> TouchKind.BEARISH_REJECTION
                c.close > e + margin -> TouchKind.BREAKOUT_UP
                c.close < e - margin -> TouchKind.BREAKOUT_DOWN
                else -> TouchKind.CONTACT_UNCONFIRMED
            }
            events += TouchEvent(c.time, count, kind, e)
        }
        return events
    }

    companion object {
        fun appendCsv(context: Context, candles: List<Candle>, events: List<TouchEvent>) {
            val file = File(context.filesDir, "ema35_candles.csv")
            val fresh = !file.exists()
            file.appendText(buildString {
                if (fresh) append("time,open,high,low,close,ema35,touch_number,event\n")
                val eventByTime = events.associateBy { it.candleTime }
                val engine = CandleEngine()
                val emas = engine.ema(candles)
                candles.forEachIndexed { i, c ->
                    val event = eventByTime[c.time]
                    append("${c.time},${c.open},${c.high},${c.low},${c.close},${emas[i] ?: ""},${event?.number ?: ""},${event?.kind ?: ""}\n")
                }
            })
        }
    }
}
