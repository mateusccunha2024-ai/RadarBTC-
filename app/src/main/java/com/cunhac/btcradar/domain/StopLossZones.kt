package com.cunhac.btcradar.domain

import com.cunhac.btcradar.data.model.Candle
import com.cunhac.btcradar.data.model.OrderBookSnapshot
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Estimated stop-liquidity regions only; public feeds do not reveal individual stop orders. */
object StopLossZones {
    enum class Side { BUY_SIDE, SELL_SIDE }
    enum class Confidence { LOW, MEDIUM, HIGH }
    enum class SweepKind { BUY_SIDE_SWEEP, SELL_SIDE_SWEEP, BREAKOUT_UNCONFIRMED, BREAKOUT_CONFIRMED }
    data class Zone(
        val low: Double, val high: Double, val side: Side, val intensity: Double,
        val evidenceCount: Int, val confidence: Confidence, val distancePct: Double, val bookEvidence: Boolean,
    ) { val mid: Double get() = (low + high) / 2.0 }
    data class SweepEvent(
        val kind: SweepKind, val price: Double, val timeMs: Long,
        val confirmedByFlow: Boolean = false, val confirmedByVolume: Boolean = false, val volumeRatio: Double = 0.0,
    )
    data class Snapshot(val price: Double, val zones: List<Zone>, val sweeps: List<SweepEvent>, val updatedAt: Long)
    @Volatile private var latestSnapshot: Snapshot? = null
    fun publishSnapshot(price: Double, zones: List<Zone>, sweeps: List<SweepEvent>) {
        latestSnapshot = Snapshot(price, zones.toList(), sweeps.toList(), System.currentTimeMillis())
    }
    fun snapshot(): Snapshot? = latestSnapshot

    fun estimate(candles: List<Candle>, books: List<OrderBookSnapshot>, currentPrice: Double,
                 rangePct: Double, sensitivity: Double = 1.0): List<Zone> {
        if (candles.size < 5 || currentPrice <= 0.0) return emptyList()
        val sorted = candles.sortedBy { it.timeMs }
        val tol = (currentPrice * 0.0015 * sensitivity.coerceIn(0.5, 2.0)).coerceAtLeast(1.0)
        val candidates = mutableListOf<Pair<Double, Side>>()
        for (i in 2 until sorted.lastIndex - 1) {
            val c = sorted[i]
            val w = sorted.subList(i - 2, i + 3)
            if (c.high >= w.maxOf { it.high }) candidates += c.high to Side.BUY_SIDE
            if (c.low <= w.minOf { it.low }) candidates += c.low to Side.SELL_SIDE
        }
        sorted.groupBy { it.timeMs / 86_400_000L }.values.forEach { day ->
            if (day.isNotEmpty()) {
                candidates += day.maxOf { it.high } to Side.BUY_SIDE
                candidates += day.minOf { it.low } to Side.SELL_SIDE
            }
        }
        val minPrice = currentPrice * (1.0 - rangePct)
        val maxPrice = currentPrice * (1.0 + rangePct)
        val raw = candidates.filter { (p, side) ->
            p in minPrice..maxPrice && ((side == Side.BUY_SIDE && p > currentPrice) ||
                (side == Side.SELL_SIDE && p < currentPrice))
        }
        val result = mutableListOf<Zone>()
        for (side in Side.values()) {
            val points = raw.filter { it.second == side }.map { it.first }.sorted()
            val clusters = mutableListOf<MutableList<Double>>()
            points.forEach { p ->
                val last = clusters.lastOrNull()
                if (last != null && abs(last.average() - p) <= tol) last += p else clusters += mutableListOf(p)
            }
            clusters.forEach clusterLoop@{ cluster ->
                val center = cluster.average()
                val touches = cluster.size
                // Uma exchange conta no máximo uma evidência independente, não cada nível do livro.
                val venues = books.count { b ->
                    val levels = if (side == Side.BUY_SIDE) b.asks else b.bids
                    levels.any { it.sizeBtc > 0.0 && abs(it.price - center) <= tol * 2.0 }
                }
                val evidence = touches + venues
                if (evidence < 2) return@clusterLoop
                val structure = min(1.0, touches / 4.0)
                val book = min(1.0, venues / 3.0)
                val intensity = (0.70 * structure + 0.30 * book).coerceIn(0.0, 1.0)
                val confidence = when {
                    touches >= 4 && venues >= 2 -> Confidence.HIGH
                    touches >= 3 || venues >= 2 -> Confidence.MEDIUM
                    else -> Confidence.LOW
                }
                val half = max(tol * 0.5, currentPrice * 0.00025)
                result += Zone(center - half, center + half, side, intensity, evidence, confidence,
                    (center / currentPrice - 1.0) * 100.0, venues > 0)
            }
        }
        return result.sortedByDescending { it.intensity }
    }

    /** Volume confirma participação relativa somente; sem trades agressores sincronizados, fluxo permanece não confirmado. */
    fun detectSweeps(candles: List<Candle>, zones: List<Zone>): List<SweepEvent> {
        if (candles.size < 2 || zones.isEmpty()) return emptyList()
        val s = candles.sortedBy { it.timeMs }
        val lastIndex = s.lastIndex
        val last = s[lastIndex]
        val previous = s[lastIndex - 1]
        val baseline = s.subList(max(0, lastIndex - 20), lastIndex).map { it.volumeBtc }.filter { it > 0.0 }
        val ratio = if (last.volumeBtc > 0.0 && baseline.size >= 5 && baseline.average() > 0.0)
            last.volumeBtc / baseline.average() else 0.0
        val volumeOk = ratio >= 1.5
        return zones.mapNotNull { z ->
            when {
                z.side == Side.BUY_SIDE && last.high > z.high && last.close < z.low ->
                    SweepEvent(SweepKind.BUY_SIDE_SWEEP, last.high, last.timeMs, confirmedByVolume = volumeOk, volumeRatio = ratio)
                z.side == Side.SELL_SIDE && last.low < z.low && last.close > z.high ->
                    SweepEvent(SweepKind.SELL_SIDE_SWEEP, last.low, last.timeMs, confirmedByVolume = volumeOk, volumeRatio = ratio)
                last.close > z.high && previous.close <= z.high ->
                    SweepEvent(if (volumeOk) SweepKind.BREAKOUT_CONFIRMED else SweepKind.BREAKOUT_UNCONFIRMED,
                        last.close, last.timeMs, confirmedByVolume = volumeOk, volumeRatio = ratio)
                last.close < z.low && previous.close >= z.low ->
                    SweepEvent(if (volumeOk) SweepKind.BREAKOUT_CONFIRMED else SweepKind.BREAKOUT_UNCONFIRMED,
                        last.close, last.timeMs, confirmedByVolume = volumeOk, volumeRatio = ratio)
                else -> null
            }
        }.distinctBy { it.kind to it.timeMs }
    }
}
