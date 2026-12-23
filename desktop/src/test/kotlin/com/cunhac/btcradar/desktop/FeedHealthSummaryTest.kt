package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.engine.BookView
import com.cunhac.btcradar.engine.CORE_VENUES
import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.Level
import com.cunhac.btcradar.engine.StatusRow
import com.cunhac.btcradar.engine.TerminalState
import com.cunhac.btcradar.engine.Venue
import org.junit.Assert.assertEquals
import org.junit.Test

class FeedHealthSummaryTest {
    private fun book(venue: Venue, valid: Boolean) = BookView(
        venue, valid,
        listOf(Level(60_000.0, 1.0)),
        listOf(Level(60_010.0, 2.0)),
        1, 1, 0, 0, 0, 0, if (valid) "" else "snapshot inválido",
    )

    @Test fun channelStateAndBookValidityAreReportedSeparately() {
        val state = TerminalState(
            statuses = listOf(
                StatusRow(Venue.BINANCE, "depth", ConnState.LIVE, 120, 50, 0, null),
                StatusRow(Venue.BYBIT, "orderbook", ConnState.DOWN, 20_000, 60, 2, "timeout"),
                StatusRow(Venue.OKX, "books", ConnState.RESYNCING, 400, 35, 1, "sequence gap"),
                StatusRow(Venue.BITGET, "books15", ConnState.SUBSCRIBED, 0, 0, 0, null),
            ),
            books = mapOf(
                Venue.BINANCE to book(Venue.BINANCE, true),
                Venue.BYBIT to book(Venue.BYBIT, false),
                Venue.OKX to book(Venue.OKX, true),
            ),
        )

        val health = feedHealthSnapshot(state)

        assertEquals(4, health.totalChannels)
        assertEquals(1, health.liveChannels)
        assertEquals(1, health.downChannels)
        assertEquals(1, health.resyncingChannels)
        assertEquals(1, health.pendingChannels)
        assertEquals(2, health.validCoreBooks)
        assertEquals(CORE_VENUES.size, health.totalCoreBooks)
        assertEquals(CORE_VENUES.filter { it != Venue.BINANCE && it != Venue.OKX }, health.invalidCoreBooks)
    }

    @Test fun emptySnapshotDoesNotPretendSourcesAreLive() {
        val health = feedHealthSnapshot(TerminalState())

        assertEquals(0, health.totalChannels)
        assertEquals(0, health.liveChannels)
        assertEquals(0, health.validCoreBooks)
        assertEquals(CORE_VENUES, health.invalidCoreBooks)
    }
}
