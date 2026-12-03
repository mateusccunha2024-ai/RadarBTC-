package com.cunhac.btcradar.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cunhac.btcradar.data.exchanges.Binance
import com.cunhac.btcradar.data.exchanges.Bybit
import com.cunhac.btcradar.data.exchanges.Okx
import com.cunhac.btcradar.data.model.Candle
import com.cunhac.btcradar.data.model.Exchange
import com.cunhac.btcradar.data.model.MarketStats
import com.cunhac.btcradar.data.model.OrderBookSnapshot
import com.cunhac.btcradar.data.model.PriceBin
import com.cunhac.btcradar.domain.LiquidityMap
import com.cunhac.btcradar.domain.StopLossZones
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
    val intervalIndex: Int = 0,
    val sensitivityIndex: Int = 1,
    val confidenceIndex: Int = 0,
    val rangeIndex: Int = 1,
    val rangePct: Double = 0.05,
    val booksOk: List<Exchange> = emptyList(),
    val updatedAt: Long = 0,
)

class MapViewModel : ViewModel() {
    val ranges = listOf(0.02, 0.05, 0.10)
    val intervals = listOf("15m", "1h", "4h")
    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state
    private var levels: List<LiquidityMap.Level> = emptyList()
    private var books: List<OrderBookSnapshot> = emptyList()
    private var candles: List<Candle> = emptyList()
    private var loop: Job? = null

    init { start() }

    fun start() {
        loop?.cancel()
        loop = viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(30_000)
            }
        }
    }

    fun setRange(i: Int) {
        val index = i.coerceIn(ranges.indices)
        _state.update { it.copy(rangeIndex = index, rangePct = ranges[index]) }
        rebuild()
    }
    fun setRangePct(value: Double) {
        if (!value.isFinite()) return
        _state.update { it.copy(rangePct = value.coerceIn(0.02, 0.30)) }
        rebuild()
    }
    fun setStopLossVisible(value: Boolean) { _state.update { it.copy(showStopLoss = value) } }
    fun setBuySideVisible(value: Boolean) { _state.update { it.copy(showBuySide = value) } }
    fun setSellSideVisible(value: Boolean) { _state.update { it.copy(showSellSide = value) } }
    fun setSensitivity(i: Int) { _state.update { it.copy(sensitivityIndex = i.coerceIn(0, 2)) }; rebuild() }
    fun setConfidence(i: Int) { _state.update { it.copy(confidenceIndex = i.coerceIn(0, 2)) } }
    fun setSweepsVisible(value: Boolean) { _state.update { it.copy(showSweeps = value) } }
    fun setInterval(i: Int) { _state.update { it.copy(intervalIndex = i.coerceIn(intervals.indices)) }; start() }

    private suspend fun refresh() {
        try {
            coroutineScope {
                val interval = intervals[_state.value.intervalIndex]
                val candleJob = async { Binance.klines(interval, 500) }
                val oiJob = async { Binance.openInterestHist(interval, 500) }
                val statsJob = async { Binance.stats() }
                val bookJobs = listOf(
                    async { runCatching { Binance.orderBook() }.getOrNull() },
                    async { runCatching { Bybit.orderBook() }.getOrNull() },
                    async { runCatching { Okx.orderBook() }.getOrNull() },
                )
                candles = candleJob.await()
                levels = LiquidityMap.estimateLevels(candles, oiJob.await())
                books = bookJobs.mapNotNull { it.await() }
                val st = statsJob.await()
                _state.update {
                    it.copy(
                        loading = false, error = null, stats = st,
                        booksOk = books.map { b -> b.exchange }, updatedAt = System.currentTimeMillis(),
                    )
                }
                rebuild()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(loading = false, error = it.error ?: "Sem conexão com as corretoras (${e.message})") }
        }
    }

    private fun rebuild() {
        val s = _state.value
        val price = s.stats?.price ?: return
        val range = s.rangePct
        val bins = LiquidityMap.buildBins(price, range, levels, books)
        val sensitivity = listOf(0.75, 1.0, 1.5)[s.sensitivityIndex]
        val zones = StopLossZones.estimate(candles, books, price, range, sensitivity)
        val sweeps = StopLossZones.detectSweeps(candles, zones)
        StopLossZones.publishSnapshot(price, zones, sweeps)
        _state.update {
            it.copy(
                bins = bins,
                magnets = LiquidityMap.magnets(price, bins),
                stopZones = zones,
                sweeps = sweeps,
            )
        }
    }
}
