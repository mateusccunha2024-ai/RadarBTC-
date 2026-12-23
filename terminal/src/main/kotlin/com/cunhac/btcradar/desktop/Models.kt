package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.data.etf.FarsideEtfSource
import com.cunhac.btcradar.data.exchanges.Binance
import com.cunhac.btcradar.data.exchanges.LiquidationStream
import com.cunhac.btcradar.data.model.BookLevel
import com.cunhac.btcradar.data.model.Candle
import com.cunhac.btcradar.data.model.EtfDay
import com.cunhac.btcradar.data.model.Exchange
import com.cunhac.btcradar.data.model.Liquidation
import com.cunhac.btcradar.data.model.MarketStats
import com.cunhac.btcradar.data.model.OrderBookSnapshot
import com.cunhac.btcradar.data.model.PriceBin
import com.cunhac.btcradar.data.model.Side
import com.cunhac.btcradar.domain.LiquidityMap
import com.cunhac.btcradar.domain.StopLossZones
import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.SourceRole
import com.cunhac.btcradar.engine.Hub
import com.cunhac.btcradar.engine.TerminalState
import com.cunhac.btcradar.engine.Venue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// ---------- Mapa de liquidez ----------

data class MapState(
    val loading: Boolean = true,
    val error: String? = null,
    val stats: MarketStats? = null,
    val bins: List<PriceBin> = emptyList(),
    val magnets: List<LiquidityMap.Magnet> = emptyList(),
    val stopZones: List<StopLossZones.Zone> = emptyList(),
    val sweeps: List<StopLossZones.SweepEvent> = emptyList(),
    val showStopLoss: Boolean = true,
    val showBuySide: Boolean = true,
    val showSellSide: Boolean = true,
    val showSweeps: Boolean = true,
    val sensitivityIndex: Int = 1,
    val confidenceIndex: Int = 0,
    val intervalIndex: Int = 0,
    val rangeIndex: Int = 1,
    val rangePct: Double = 0.05,
    val booksOk: List<Exchange> = emptyList(),
)

/**
 * Converte somente livros vivos do Hub compartilhado. Livro inválido, desconectado ou
 * com timestamp antigo não entra no cálculo de evidência de Stop Loss.
 */
fun liveMapBooks(snapshot: TerminalState, nowMs: Long = System.currentTimeMillis()): List<OrderBookSnapshot> {
    // Hyperliquid publica BTC-USD (não BTC-USDT). Não misturar a cotação na escada USDT
    // até existir uma fonte explícita e timestampada de conversão USD/USDT.
    val sources = listOf(
        Venue.BINANCE to Exchange.BINANCE,
        Venue.BYBIT to Exchange.BYBIT,
        Venue.OKX to Exchange.OKX,
    )
    return sources.mapNotNull { (venue, exchange) ->
        val book = snapshot.books[venue] ?: return@mapNotNull null
        val live = snapshot.statuses.any {
            it.venue == venue && (it.role == SourceRole.BOOK || it.role == SourceRole.MIXED) && it.state == ConnState.LIVE
        }
        val ageMs = nowMs - book.lastUpdateMs
        if (!book.valid || !live || book.lastUpdateMs <= 0L || ageMs !in 0L..15_000L ||
            book.bids.isEmpty() || book.asks.isEmpty()) return@mapNotNull null
        OrderBookSnapshot(
            exchange = exchange,
            bids = book.bids.map { BookLevel(it.price, it.qtyBtc) },
            asks = book.asks.map { BookLevel(it.price, it.qtyBtc) },
        )
    }
}

class MapModel(private val scope: CoroutineScope, private val hub: Hub) {
    val ranges = listOf(0.02, 0.05, 0.10)
    val intervals = listOf("15m", "1h", "4h")
    val state = MutableStateFlow(MapState())
    private val snapshotLock = Any()
    private var levels: List<LiquidityMap.Level> = emptyList()
    private var books: List<OrderBookSnapshot> = emptyList()
    private var candles: List<Candle> = emptyList()
    private var loop: Job? = null
    private var hubObserver: Job? = null

    init {
        // O livro e o preço vêm do mesmo Hub que alimenta Orderflow, Walls e Flow.
        // A tela não abre um segundo conjunto de consultas REST a Binance/Bybit/OKX.
        hubObserver = scope.launch {
            hub.stateFlow.collect { market ->
                synchronized(snapshotLock) {
                    books = liveMapBooks(market)
                    val livePrice = livePrice(market)
                    state.update { current ->
                        current.copy(
                            stats = current.stats?.let { if (livePrice != null) it.copy(price = livePrice) else it },
                            booksOk = books.map { it.exchange },
                        )
                    }
                    rebuildLocked()
                }
            }
        }
        start()
    }

    fun start() {
        loop?.cancel()
        loop = scope.launch {
            while (isActive) {
                refresh()
                delay(30_000)
            }
        }
    }

    fun setRange(i: Int) {
        val index = i.coerceIn(ranges.indices)
        state.update { it.copy(rangeIndex = index, rangePct = ranges[index]) }
        rebuild()
    }
    fun setRangePct(value: Double) {
        if (!value.isFinite()) return
        state.update { it.copy(rangePct = value.coerceIn(0.02, 0.30)) }
        rebuild()
    }
    fun setStopLossVisible(value: Boolean) { state.update { it.copy(showStopLoss = value) } }
    fun setBuySideVisible(value: Boolean) { state.update { it.copy(showBuySide = value) } }
    fun setSellSideVisible(value: Boolean) { state.update { it.copy(showSellSide = value) } }
    fun setSweepsVisible(value: Boolean) { state.update { it.copy(showSweeps = value) } }
    fun setSensitivity(i: Int) { state.update { it.copy(sensitivityIndex = i.coerceIn(0, 2)) }; rebuild() }
    fun setConfidence(i: Int) { state.update { it.copy(confidenceIndex = i.coerceIn(0, 2)) } }
    fun setInterval(i: Int) { state.update { it.copy(intervalIndex = i.coerceIn(intervals.indices)) }; start() }

    private fun livePrice(snapshot: TerminalState): Double? {
        // O mapa é denominado em USDT: ancora o preço no BTCUSDT da Binance, não na média
        // do Hub, que também contém feeds BTC-USD (Hyperliquid/Coinbase).
        val binance = liveMapBooks(snapshot).firstOrNull { it.exchange == Exchange.BINANCE } ?: return null
        val bid = binance.bids.firstOrNull()?.price ?: return null
        val ask = binance.asks.firstOrNull()?.price ?: return null
        return ((bid + ask) / 2.0).takeIf { it > 0.0 && it.isFinite() }
    }

    private suspend fun refresh() {
        try {
            coroutineScope {
                val interval = intervals[state.value.intervalIndex]
                // Candle/OI e estatísticas são históricos/resumos REST; o Order Book é sempre o feed compartilhado.
                val candleJob = async { Binance.klines(interval, 500) }
                val oiJob = async { Binance.openInterestHist(interval, 500) }
                val statsJob = async { Binance.stats() }
                val freshCandles = candleJob.await()
                val freshLevels = LiquidityMap.estimateLevels(freshCandles, oiJob.await())
                val remoteStats = statsJob.await()
                synchronized(snapshotLock) {
                    candles = freshCandles
                    levels = freshLevels
                    val currentPrice = livePrice(hub.stateFlow.value)
                    state.update { current ->
                        current.copy(
                            loading = false,
                            error = null,
                            stats = if (currentPrice != null) remoteStats.copy(price = currentPrice) else remoteStats,
                            booksOk = books.map { it.exchange },
                        )
                    }
                    rebuildLocked()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.update { it.copy(loading = false, error = it.error ?: "Sem conexão com as fontes de histórico (${e.message})") }
        }
    }

    private fun rebuild() = synchronized(snapshotLock) { rebuildLocked() }

    private fun rebuildLocked() {
        val s = state.value
        val price = livePrice(hub.stateFlow.value) ?: s.stats?.price ?: return
        val range = s.rangePct
        val currentCandles = candles
        val currentBooks = books
        val bins = LiquidityMap.buildBins(price, range, levels, currentBooks)
        val sensitivity = listOf(0.75, 1.0, 1.5)[s.sensitivityIndex]
        val zones = StopLossZones.estimate(currentCandles, currentBooks, price, range, sensitivity)
        val sweeps = StopLossZones.detectSweeps(currentCandles, zones)
        StopLossZones.publishSnapshot(price, zones, sweeps)
        state.update {
            it.copy(
                stats = it.stats?.let { stats -> if (stats.price != price) stats.copy(price = price) else stats },
                bins = bins,
                magnets = LiquidityMap.magnets(price, bins),
                stopZones = zones,
                sweeps = sweeps,
            )
        }
    }
}

// ---------- Liquidações ao vivo ----------

data class LiqState(
    val recent: List<Liquidation> = emptyList(),
    val longUsd1h: Double = 0.0,
    val shortUsd1h: Double = 0.0,
    val byExchange1h: Map<Exchange, Double> = emptyMap(),
    val largest1h: Liquidation? = null,
    val minIndex: Int = 0,
)

class LiqModel(scope: CoroutineScope) {
    val minOptions = listOf(0.0, 10_000.0, 100_000.0)
    private val window = ArrayDeque<Liquidation>()
    val state = MutableStateFlow(LiqState())

    init {
        scope.launch { LiquidationStream.all().collect { add(it) } }
    }

    fun setMin(i: Int) {
        state.update { it.copy(minIndex = i) }
        publish()
    }

    private fun add(l: Liquidation) {
        window.addFirst(l)
        val cutoff = System.currentTimeMillis() - 3_600_000
        while (window.isNotEmpty() && window.last().timeMs < cutoff) window.removeAt(window.size - 1)
        publish()
    }

    private fun publish() {
        val min = minOptions[state.value.minIndex]
        state.update {
            it.copy(
                recent = window.asSequence().filter { l -> l.usd >= min }.take(300).toList(),
                longUsd1h = window.filter { l -> l.side == Side.LONG }.sumOf { l -> l.usd },
                shortUsd1h = window.filter { l -> l.side == Side.SHORT }.sumOf { l -> l.usd },
                byExchange1h = window.groupBy { l -> l.exchange }.mapValues { e -> e.value.sumOf { l -> l.usd } },
                largest1h = window.maxByOrNull { l -> l.usd },
            )
        }
    }
}

// ---------- ETFs ----------

data class EtfState(
    val loading: Boolean = true,
    val error: String? = null,
    val days: List<EtfDay> = emptyList(),
) {
    val latest: EtfDay? get() = days.firstOrNull()
    fun sum(n: Int) = days.take(n).sumOf { it.total }
}

class EtfModel(private val scope: CoroutineScope) {
    val state = MutableStateFlow(EtfState())

    init { load() }

    fun load() {
        state.value = state.value.copy(loading = true, error = null)
        scope.launch {
            state.value = runCatching { FarsideEtfSource.fetch() }.fold(
                onSuccess = { EtfState(loading = false, days = it) },
                onFailure = { EtfState(loading = false, error = "Não foi possível carregar os fluxos dos ETFs (${it.message})") },
            )
        }
    }
}
