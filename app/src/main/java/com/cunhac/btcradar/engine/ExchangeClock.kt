package com.cunhac.btcradar.engine

import com.cunhac.btcradar.data.net.Net
import com.cunhac.btcradar.data.net.o
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Diferença entre o relógio das corretoras e o do aparelho. Um PC com o relógio atrasado (visto: 58 s) fazia a
 * latência dos livros sair negativa (mostrada como 0 ms). Medida pela hora oficial da Bybit (a Binance pode estar
 * bloqueada na região), descontando metade do tempo de ida e volta. Positivo = relógio do aparelho atrasado.
 */
object ExchangeClock {
    @Volatile var skewMs: Long = 0L; private set
    @Volatile var measuredAt: Long = 0L; private set

    /** Agora no relógio das corretoras. */
    fun now(): Long = System.currentTimeMillis() + skewMs

    /** Relógio do aparelho mais de 2 s fora? (vale avisar a pessoa) */
    val off: Boolean get() = measuredAt > 0 && kotlin.math.abs(skewMs) > 2_000

    suspend fun measure(): Long? = runCatching {
        val t0 = System.currentTimeMillis()
        val j = Net.getJson("https://api.bybit.com/v5/market/time").o
        val t1 = System.currentTimeMillis()
        val server = j["time"]?.jsonPrimitive?.longOrNull ?: return null
        val skew = server - (t0 + t1) / 2
        skewMs = skew; measuredAt = t1
        skew
    }.getOrNull()
}
