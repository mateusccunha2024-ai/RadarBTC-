package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.Hub
import com.cunhac.btcradar.engine.OI_VENUES
import com.cunhac.btcradar.engine.TerminalState
import com.cunhac.btcradar.engine.Venue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Série persistida e quote-consistente para análises do J.A.R.V.I.S.
 *
 * Preço vem do mid do livro Binance BTCUSDT; OI só é agregado quando todas as venues
 * definidas em OI_VENUES têm observações recentes. Não reutiliza o preço composto do Hub,
 * que pode misturar livros USD e USDT.
 */
data class JarvisMarketSample(
    val timeMs: Long,
    val priceBtcUsdt: Double?,
    val openInterestBtc: Double?,
)

/** Contrato de persistência implementado pelos adaptadores SQLite de Android e Windows. */
interface JarvisMarketHistoryStore {
    fun saveJarvisMarketSample(sample: JarvisMarketSample)
    fun loadJarvisMarketSamples(sinceMs: Long): List<JarvisMarketSample>
}

internal object JarvisMarketHistory {
    private const val BOOK_MAX_AGE_MS = 15_000L
    private const val OI_MAX_AGE_MS = 30_000L
    private const val HISTORY_WINDOW_MS = 14_500_000L
    private const val SAMPLE_INTERVAL_MS = 5_000L
    private const val MAX_SAMPLES = 20_000

    private val lock = Any()
    private val samples = ArrayDeque<JarvisMarketSample>()
    private var observedHub: Hub? = null
    private var observedStore: JarvisMarketHistoryStore? = null
    private var observerJob: Job? = null

    fun observe(hub: Hub, store: JarvisMarketHistoryStore) {
        synchronized(lock) {
            if (observedHub === hub && observedStore === store && observerJob?.isActive == true) return
            observerJob?.cancel()
            samples.clear()
            observedHub = hub
            observedStore = store
            observerJob = hub.scope.launch(Dispatchers.IO) {
                val restored = runCatching {
                    store.loadJarvisMarketSamples(System.currentTimeMillis() - HISTORY_WINDOW_MS)
                }.getOrDefault(emptyList())
                synchronized(lock) {
                    if (observedHub !== hub || observedStore !== store) return@launch
                    samples.clear()
                    restored.asSequence()
                        .filter { it.timeMs > 0L && (it.priceBtcUsdt?.let { v -> v.isFinite() && v > 0.0 } == true ||
                            it.openInterestBtc?.let { v -> v.isFinite() && v > 0.0 } == true) }
                        .sortedBy { it.timeMs }
                        .toList()
                        .takeLast(MAX_SAMPLES)
                        .forEach(samples::addLast)
                }
                hub.stateFlow.collect { state ->
                    val timeMs = state.now.takeIf { it > 0L } ?: System.currentTimeMillis()
                    record(state, timeMs, store)
                }
            }
        }
    }

    fun currentPrice(state: TerminalState, nowMs: Long): Double? = binanceBtcUsdtMid(state, nowMs)

    fun currentOpenInterest(state: TerminalState, nowMs: Long): Double? = aggregateFreshOi(state, nowMs)

    fun priceChangePct(windowMs: Long, nowMs: Long): Double? =
        changePct(samplesSnapshot(), windowMs, nowMs, BOOK_MAX_AGE_MS) { it.priceBtcUsdt }

    fun openInterestChangePct(windowMs: Long, nowMs: Long): Double? =
        changePct(samplesSnapshot(), windowMs, nowMs, OI_MAX_AGE_MS) { it.openInterestBtc }

    internal fun changePct(
        history: List<JarvisMarketSample>,
        windowMs: Long,
        nowMs: Long,
        maxAgeMs: Long,
        value: (JarvisMarketSample) -> Double?,
    ): Double? {
        if (windowMs <= 0L) return null
        val windowSamples = history.filter { sample ->
            nowMs - sample.timeMs in 0L..windowMs &&
                value(sample)?.let { it.isFinite() && it > 0.0 } == true
        }
        if (windowSamples.size < 2) return null
        if (windowSamples.zipWithNext().any { (a, b) -> b.timeMs <= a.timeMs }) return null
        val first = windowSamples.first()
        val latest = windowSamples.lastOrNull { nowMs - it.timeMs in 0L..maxAgeMs } ?: return null
        if (nowMs - first.timeMs < windowMs * 9L / 10L) return null
        val maxAllowedGapMs = minOf(120_000L, windowMs / 4L)
        val largestGapMs = windowSamples.zipWithNext().maxOfOrNull { (a, b) -> b.timeMs - a.timeMs } ?: return null
        if (largestGapMs > maxAllowedGapMs) return null
        val start = value(first) ?: return null
        val end = value(latest) ?: return null
        if (!start.isFinite() || !end.isFinite() || start <= 0.0 || end <= 0.0) return null
        return (((end / start) - 1.0) * 100.0).takeIf { it.isFinite() }
    }

    private fun record(state: TerminalState, nowMs: Long, store: JarvisMarketHistoryStore) {
        val price = binanceBtcUsdtMid(state, nowMs)
        val oi = aggregateFreshOi(state, nowMs)
        if (price == null && oi == null) return
        val sample = JarvisMarketSample(nowMs, price, oi)
        val appended = synchronized(lock) {
            val last = samples.lastOrNull()
            if (last != null && nowMs <= last.timeMs) return@synchronized false
            if (last != null && nowMs - last.timeMs < SAMPLE_INTERVAL_MS) return@synchronized false
            samples.addLast(sample)
            while (samples.firstOrNull()?.let { nowMs - it.timeMs > HISTORY_WINDOW_MS } == true) {
                samples.removeFirst()
            }
            while (samples.size > MAX_SAMPLES) samples.removeFirst()
            true
        }
        if (appended) runCatching { store.saveJarvisMarketSample(sample) }
    }

    private fun samplesSnapshot(): List<JarvisMarketSample> = synchronized(lock) { samples.toList() }

    private fun binanceBtcUsdtMid(state: TerminalState, nowMs: Long): Double? {
        val venue = Venue.BINANCE
        val book = state.books[venue] ?: return null
        val live = state.statuses.any { it.venue == venue && it.state == ConnState.LIVE }
        if (!book.valid || !live || book.lastUpdateMs <= 0L || nowMs - book.lastUpdateMs !in 0L..BOOK_MAX_AGE_MS) return null
        val bid = book.bids.firstOrNull()?.price ?: return null
        val ask = book.asks.firstOrNull()?.price ?: return null
        if (bid <= 0.0 || ask <= 0.0 || ask < bid) return null
        return ((bid + ask) / 2.0).takeIf { it.isFinite() && it > 0.0 }
    }

    private fun aggregateFreshOi(state: TerminalState, nowMs: Long): Double? {
        if (OI_VENUES.isEmpty()) return null
        var total = 0.0
        for (venue in OI_VENUES) {
            val ticker = state.tickers[venue] ?: return null
            val oi = ticker.oiBtc ?: return null
            if (ticker.timeMs <= 0L || nowMs - ticker.timeMs !in 0L..OI_MAX_AGE_MS) return null
            total += oi
        }
        return total.takeIf { it > 0.0 && it.isFinite() }
    }
}
