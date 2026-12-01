package com.cunhac.btcradar.domain

import com.cunhac.btcradar.data.model.Candle
import com.cunhac.btcradar.data.model.OrderBookSnapshot
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Zonas prováveis de liquidez de stops. São inferências estruturais, nunca ordens Stop reais.
 * Não estima nem inventa quantidade em BTC/USDT para stops que não são públicos.
 */
object StopLossZones {
    enum class Side { BUY_SIDE, SELL_SIDE }
    enum class Confidence { LOW, MEDIUM, HIGH }
    enum class SweepKind { BUY_SIDE_SWEEP, SELL_SIDE_SWEEP, BREAKOUT_UNCONFIRMED }

    data class Zone(
        val low: Double,
        val high: Double,
        val side: Side,
        val intensity: Double,
        val evidenceCount: Int,
        val confidence: Confidence,
        val distancePct: Double,
        val bookEvidence: Boolean,
    ) {
        val mid: Double get() = (low + high) / 2.0
    }

    data class Snapshot(
        val price: Double,
        val zones: List<Zone>,
        val sweeps: List<SweepEvent>,
        val updatedAt: Long,
    )

    @Volatile private var latestSnapshot: Snapshot? = null

    fun publishSnapshot(price: Double, zones: List<Zone>, sweeps: List<SweepEvent>) {
        latestSnapshot = Snapshot(price, zones.toList(), sweeps.toList(), System.currentTimeMillis())
    }

    fun snapshot(): Snapshot? = latestSnapshot
    data class SweepEvent(
        val kind: SweepKind,
        val price: Double,
        val timeMs: Long,
        val confirmedByFlow: Boolean = false,
    )

    fun estimate(
        candles: List<Candle>,
        books: List<OrderBookSnapshot>,
        currentPrice: Double,
        rangePct: Double,
        sensitivity: Double = 1.0,
    ): List<Zone> {
        if (candles.size < 5 || currentPrice <= 0.0) return emptyList()
        val sorted = candles.sortedBy { it.timeMs }
        val tol = (currentPrice * 0.0015 * sensitivity.coerceIn(0.5, 2.0)).coerceAtLeast(1.0)
        val candidates = mutableListOf<Pair<Double, Side>>()

        // Pivôs locais (2 candles de cada lado).
        for (i in 2 until sorted.lastIndex - 1) {
            val c = sorted[i]
            val window = sorted.subList(i - 2, i + 3)
            if (c.high >= window.maxOf { it.high }) candidates += c.high to Side.BUY_SIDE
            if (c.low <= window.minOf { it.low }) candidates += c.low to Side.SELL_SIDE
        }

        // Máxima/mínima diária anterior (UTC), preservando a estrutura de sessão.
        sorted.groupBy { it.timeMs / 86_400_000L }.values.forEach { day ->
            if (day.isNotEmpty()) {
                candidates += day.maxOf { it.high } to Side.BUY_SIDE
                candidates += day.minOf { it.low } to Side.SELL_SIDE
            }
        }

        val minPrice = currentPrice * (1.0 - rangePct)
        val maxPrice = currentPrice * (1.0 + rangePct)
        val raw = candidates.filter { it.first in minPrice..maxPrice }
        val bookLevels = books.flatMap { b ->
            b.bids.map { it.price to Side.SELL_SIDE } + b.asks.map { it.price to Side.BUY_SIDE }
        }
        val result = mutableListOf<Zone>()
        for (side in Side.values()) {
            val points = raw.filter { it.second == side }.map { it.first }.sorted()
            val clusters = mutableListOf<MutableList<Double>>()
            points.forEach { point ->
                val last = clusters.lastOrNull()
                if (last != null && abs(last.average() - point) <= tol) last += point
                else clusters += mutableListOf(point)
            }
            clusters.forEach clusterLoop@{ cluster ->
                val center = cluster.average()
                val touches = cluster.size
                val bookHits = bookLevels.count { (p, s) -> s == side && abs(p - center) <= tol * 2 }
                val evidence = touches + if (bookHits > 0) 1 else 0
                if (evidence < 2) return@clusterLoop
                val intensity = (0.55 * min(1.0, touches / 4.0) +
                    0.45 * min(1.0, bookHits / 8.0)).coerceIn(0.0, 1.0)
                val confidence = when {
                    evidence >= 5 && bookHits >= 3 -> Confidence.HIGH
                    evidence >= 3 -> Confidence.MEDIUM
                    else -> Confidence.LOW
                }
                val half = max(tol * 0.5, currentPrice * 0.00025)
                result += Zone(center - half, center + half, side, intensity, evidence,
                    confidence, (center / currentPrice - 1.0) * 100.0, bookHits > 0)
            }
        }
        return result.sortedByDescending { it.intensity }
    }

    /**
     * Detecta apenas candidatos de sweep por candle. Sem feed público de volume/agressor associado
     * à zona, nenhum evento recebe confirmação por fluxo.
     */
    fun detectSweeps(candles: List<Candle>, zones: List<Zone>): List<SweepEvent> {
        if (candles.size < 2 || zones.isEmpty()) return emptyList()
        val sorted = candles.sortedBy { it.timeMs }
        val last = sorted.last()
        val previous = sorted[sorted.lastIndex - 1]
        return zones.mapNotNull { z ->
            when {
                z.side == Side.BUY_SIDE && last.high > z.high && last.close < z.low ->
                    SweepEvent(SweepKind.BUY_SIDE_SWEEP, last.high, last.timeMs)
                z.side == Side.SELL_SIDE && last.low < z.low && last.close > z.high ->
                    SweepEvent(SweepKind.SELL_SIDE_SWEEP, last.low, last.timeMs)
                last.close > z.high && previous.close <= z.high ->
                    SweepEvent(SweepKind.BREAKOUT_UNCONFIRMED, last.close, last.timeMs)
                last.close < z.low && previous.close >= z.low ->
                    SweepEvent(SweepKind.BREAKOUT_UNCONFIRMED, last.close, last.timeMs)
                else -> null
            }
        }.distinctBy { it.kind to it.timeMs }
    }
}
