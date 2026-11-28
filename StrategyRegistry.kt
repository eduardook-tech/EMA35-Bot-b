package com.emabot.ema35

/** Selección de motores independientes. Ningún motor hereda reglas del otro. */
enum class StrategyMode { EMA35, VIDEO, COMPARE }

data class StrategyStatus(
    val name: String,
    val ready: Boolean,
    val message: String
)

object StrategyRegistry {
    /** EMA35 tiene un motor numérico preliminar; necesita OHLC reales validados desde pantalla. */
    fun ema35Status(hasValidatedCandles: Boolean) = StrategyStatus(
        name = "EMA35",
        ready = hasValidatedCandles,
        message = if (hasValidatedCandles) "Datos OHLC disponibles" else "Esperando velas OHLC verificadas"
    )

    /**
     * El video muestra visualmente dos medias y un ajuste EMA cuyo valor parece 8 en un fotograma.
     * Las reglas habladas no se han transcrito; por eso este motor permanece desactivado.
     */
    fun videoStatus(rulesVerified: Boolean) = StrategyStatus(
        name = "Estrategia del video",
        ready = rulesVerified,
        message = if (rulesVerified) "Reglas verificadas" else "Pendiente de verificar parámetros y reglas del video"
    )
}
