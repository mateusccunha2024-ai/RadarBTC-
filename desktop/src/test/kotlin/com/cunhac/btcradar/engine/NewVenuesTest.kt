package com.cunhac.btcradar.engine

import com.cunhac.btcradar.data.net.Net
import com.cunhac.btcradar.data.net.o
import org.junit.Assert.assertEquals
import org.junit.Test

/** Corretoras novas (Bitget, Hyperliquid, Coinbase) não podem estourar vetores indexados por corretora. */
class NewVenuesTest {
    private val news = listOf(Venue.BITGET, Venue.HYPERLIQUID, Venue.COINBASE)

    @Test fun footprintAcceptsEveryCoreVenue() {
        val fp = FootprintStore()
        val t = System.currentTimeMillis() / 60_000 * 60_000 + 1_000
        news.forEachIndexed { i, v -> fp.add(TradeEvent(v, 60_003.0, 1.0 + i, Aggressor.BUY, t, t + i)) }
        val c = fp.candles(60_000, 10.0, 1, CORE_VENUES.toSet(), t + 10).single()
        assertEquals(6.0, c.buy, 1e-9)
    }

    @Test fun consolidatedBookAcceptsEveryCoreVenue() {
        fun view(v: Venue) = BookView(v, true, listOf(Level(59_000.0, 1.0)), listOf(Level(59_010.0, 2.0)), 1, 1, 0, 0, 0, 0, "")
        val c = Consolidate.build(news.map { view(it) }, null, 1.0, 10, 0.0, Venue.entries.toSet(), false)
        assertEquals(3.0, c.bids.sumOf { it.total }, 1e-9)
        assertEquals(6.0, c.asks.sumOf { it.total }, 1e-9)
    }

    @Test fun flowAcceptsEveryCoreVenue() {
        val f = FlowEngine()
        val t = System.currentTimeMillis()
        news.forEach { f.add(TradeEvent(it, 60_000.0, 1.0, Aggressor.SELL, t, t)) }
    }
}


    @Test fun coinbaseMarketTradesSideIsMakerAndAggressorIsOpposite() {
        val payload = Net.parse("""{"channel":"market_trades","events":[{"trades":[
            {"product_id":"BTC-USD","side":"BUY","price":"62000.0","size":"0.25","time":"2026-12-23T14:00:00Z"},
            {"product_id":"BTC-USD","side":"SELL","price":"62001.0","size":"0.40","time":"2026-12-23T14:00:01Z"}
        ]}]}""").o
        val trades = MoreParse.cbTrades(payload)
        assertEquals(2, trades.size)
        assertEquals(Aggressor.SELL, trades[0].aggressor)
        assertEquals(Aggressor.BUY, trades[1].aggressor)
        assertEquals(0.25, trades[0].qtyBtc, 1e-9)
        assertEquals(0.40, trades[1].qtyBtc, 1e-9)
        assertEquals(java.time.Instant.parse("2026-12-23T14:00:00Z").toEpochMilli(), trades[0].timeMs)
    }

    @Test fun coinbaseMarketTradesDropsUnknownSideAndInvalidTimestamp() {
        val payload = Net.parse("""{"events":[{"trades":[
            {"product_id":"BTC-USD","side":"BUY","price":"62000.0","size":"0.25","time":"invalid"},
            {"product_id":"BTC-USD","side":"UNKNOWN","price":"62001.0","size":"0.40","time":"2026-12-23T14:00:01Z"},
            {"product_id":"ETH-USD","side":"SELL","price":"2000.0","size":"1.0","time":"2026-12-23T14:00:02Z"}
        ]}]}""").o
        assertEquals(0, MoreParse.cbTrades(payload).size)
    }
