package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.data.model.Exchange
import com.cunhac.btcradar.engine.BookView
import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.Level
import com.cunhac.btcradar.engine.StatusRow
import com.cunhac.btcradar.engine.SourceRole
import com.cunhac.btcradar.engine.TerminalState
import com.cunhac.btcradar.engine.Venue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MapModelFeedTest {
    private fun book(venue: Venue, updatedAt: Long, valid: Boolean = true) = BookView(
        venue = venue,
        valid = valid,
        bids = listOf(Level(100_000.0, 0.75)),
        asks = listOf(Level(100_001.0, 0.50)),
        bidLevels = 1,
        askLevels = 1,
        lastUpdateMs = updatedAt,
        latencyMs = 10,
        lastSeq = 42,
        resyncs = 0,
        note = "ok",
    )

    private fun status(venue: Venue, state: ConnState = ConnState.LIVE, role: SourceRole = SourceRole.BOOK) =
        StatusRow(
            venue = venue,
            channel = "book",
            role = role,
            state = state,
            lastMsgAgoMs = 0,
            lastDataAgoMs = 0,
            messages = 1,
            dataMessages = 1,
            reconnects = 0,
            lastError = null,
        )

    @Test
    fun onlyFreshValidUsdtBooksAreIncludedAndBtcSizesArePreserved() {
        val now = 100_000L
        val snapshot = TerminalState(
            books = mapOf(
                Venue.BINANCE to book(Venue.BINANCE, now - 1_000),
                Venue.BYBIT to book(Venue.BYBIT, now - 16_000),
                Venue.OKX to book(Venue.OKX, now - 1_000, valid = false),
                Venue.HYPERLIQUID to book(Venue.HYPERLIQUID, now - 2_000),
            ),
            statuses = listOf(
                status(Venue.BINANCE),
                status(Venue.BYBIT),
                status(Venue.OKX),
                status(Venue.HYPERLIQUID),
            ),
        )

        val result = liveMapBooks(snapshot, now)

        assertEquals(listOf(Exchange.BINANCE), result.map { it.exchange })
        // Hyperliquid l2Book is BTC-USD; it must not be treated as BTC-USDT without FX normalization.
        assertFalse(result.any { it.exchange == Exchange.HYPERLIQUID })
        assertEquals(0.75, result.first().bids.first().sizeBtc, 0.0)
        assertEquals(0.50, result.first().asks.first().sizeBtc, 0.0)
    }

    @Test
    fun disconnectedBooksAreNotEvidenceEvenWhenTheirLastSnapshotIsFresh() {
        val now = 100_000L
        val snapshot = TerminalState(
            books = mapOf(Venue.BYBIT to book(Venue.BYBIT, now - 500)),
            statuses = listOf(status(Venue.BYBIT, ConnState.DOWN)),
        )

        assertEquals(emptyList<Any>(), liveMapBooks(snapshot, now))
    }


    @Test
    fun staleBookChannelIsNotAcceptedAsLiveEvidence() {
        val now = 100_000L
        val snapshot = TerminalState(
            books = mapOf(Venue.BINANCE to book(Venue.BINANCE, now - 500)),
            statuses = listOf(status(Venue.BINANCE, ConnState.STALE)),
        )
        assertEquals(emptyList<Any>(), liveMapBooks(snapshot, now))
    }


    @Test
    fun liveTradeChannelDoesNotMaskMissingBookUpdates() {
        val now = 100_000L
        val snapshot = TerminalState(
            books = mapOf(Venue.BINANCE to book(Venue.BINANCE, now - 500)),
            statuses = listOf(status(Venue.BINANCE, ConnState.LIVE, SourceRole.MARKET)),
        )
        assertEquals(emptyList<Any>(), liveMapBooks(snapshot, now))
    }


}
