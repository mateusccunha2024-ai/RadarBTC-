package com.cunhac.btcradar.engine

import com.cunhac.btcradar.data.net.Net
import com.cunhac.btcradar.data.net.arr
import com.cunhac.btcradar.data.net.dbl
import com.cunhac.btcradar.data.net.lng
import com.cunhac.btcradar.data.net.o
import com.cunhac.btcradar.data.net.obj
import com.cunhac.btcradar.data.net.str
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * Atualização 21: mais corretoras com livro, trades e (quando há) open interest/funding. Canais públicos, sem chave.
 *  - Hyperliquid (perp on-chain): l2Book (20 níveis por lado, foto completa a cada envio), trades, activeAssetCtx.
 *  - Coinbase (spot BTC-USD, Advanced Trade): level2 com sequence_num (quebra = nova inscrição) e market_trades.
 *  - Bitget (USDT-M): books15 (foto de 15 níveis), trade e ticker (funding, mark, OI). As liquidações seguem no BitgetFeed.
 */
object MoreParse {
    fun levels(a: kotlinx.serialization.json.JsonArray, px: String, sz: String): List<Level> =
        a.mapNotNull { e -> val o = e.o; val p = o.dbl(px); val q = o.dbl(sz); if (p > 0) Level(p, q, o.str("n").toIntOrNull() ?: 0) else null }

    fun pairs(a: kotlinx.serialization.json.JsonArray): List<Level> =
        a.mapNotNull { e -> val x = e.jsonArray; val p = x[0].jsonPrimitive.content.toDoubleOrNull() ?: return@mapNotNull null
            Level(p, x[1].jsonPrimitive.content.toDoubleOrNull() ?: 0.0) }

    /** Hyperliquid: side "B" = agressor comprador (taker comprou), "A" = agressor vendedor. */
    fun hlTrades(j: JsonObject): List<TradeEvent> = j.arr("data").mapNotNull { e ->
        val o = e.o
        if (o.str("coin") != "BTC") return@mapNotNull null
        TradeEvent(Venue.HYPERLIQUID, o.dbl("px"), o.dbl("sz"), if (o.str("side") == "B") Aggressor.BUY else Aggressor.SELL, o.lng("time"))
    }

    /**
     * Coinbase Advanced Trade market_trades.side é o lado do MAKER.
     * O agressor (taker) é o lado oposto: maker BUY = agressor SELL; maker SELL = agressor BUY.
     * Eventos sem produto, lado, preço, quantidade ou timestamp válidos são descartados.
     */
    fun cbTrades(j: JsonObject): List<TradeEvent> = j.arr("events").flatMap { ev ->
        ev.o.arr("trades").mapNotNull { t ->
            val o = t.o
            if (o.str("product_id") != "BTC-USD") return@mapNotNull null
            val aggressor = when (o.str("side")) {
                "BUY" -> Aggressor.SELL
                "SELL" -> Aggressor.BUY
                else -> return@mapNotNull null
            }
            val ms = runCatching { java.time.Instant.parse(o.str("time")).toEpochMilli() }.getOrNull()
                ?: return@mapNotNull null
            val price = o.dbl("price")
            val size = o.dbl("size")
            if (!price.isFinite() || price <= 0.0 || !size.isFinite() || size <= 0.0) return@mapNotNull null
            TradeEvent(Venue.COINBASE, price, size, aggressor, ms)
        }
    }

    fun bitgetTrades(j: JsonObject): List<TradeEvent> = j.arr("data").map { e ->
        val o = e.o
        TradeEvent(Venue.BITGET, o.dbl("price"), o.dbl("size"), if (o.str("side") == "buy") Aggressor.BUY else Aggressor.SELL, o.lng("ts"))
    }
}

class HyperliquidFeed(private val sink: FeedSink, private val scope: CoroutineScope) {
    private val v = Venue.HYPERLIQUID
    private val book = sink.book(v)
    private lateinit var conn: WsConn

    fun start() {
        conn = WsConn("wss://api.hyperliquid.xyz/ws", sink.status(v, "Livro 20 níveis + trades + OI/funding/mark", role = SourceRole.MIXED), scope,
            { l, t -> sink.log(l, v, t) }, ping = """{"method":"ping"}""", pingEveryMs = 30_000,
            onOpen = {
                book.invalidate("aguardando snapshot")
                for (s in listOf("l2Book", "trades", "activeAssetCtx"))
                    it.send("""{"method":"subscribe","subscription":{"type":"$s","coin":"BTC"}}""")
            }, onText = ::onText,
            isMarketData = { text ->
                (text.contains("\"channel\":\"l2Book\"") ||
                    text.contains("\"channel\":\"trades\"") ||
                    text.contains("\"channel\":\"activeAssetCtx\"")) && text.contains("\"data\":")
            })
        conn.start()
    }

    fun stop() = conn.stop()

    private fun onText(text: String) {
        val j = Net.parse(text).o
        when (j.str("channel")) {
            "l2Book" -> j.obj("data")?.let { d ->
                val lv = d.arr("levels")
                if (lv.size < 2) return
                book.reset(MoreParse.levels(lv[0].jsonArray, "px", "sz"), MoreParse.levels(lv[1].jsonArray, "px", "sz"), d.lng("time"), d.lng("time"))
            }
            "trades" -> MoreParse.hlTrades(j).forEach(sink::onTrade)
            "activeAssetCtx" -> j.obj("data")?.obj("ctx")?.let { c ->
                sink.onTicker(v) { it.copy(oiBtc = c.dbl("openInterest"), fundingRate = c.dbl("funding"), markPrice = c.dbl("markPx"), timeMs = System.currentTimeMillis()) }
            }
            "error" -> sink.log(LogLevel.ERROR, v, "erro: ${text.take(160)}")
        }
    }
}

class CoinbaseFeed(private val sink: FeedSink, private val scope: CoroutineScope) {
    private val v = Venue.COINBASE
    private val book = sink.book(v)
    private lateinit var bookConn: WsConn
    private lateinit var tradeConn: WsConn
    @Volatile private var seq = -1L
    private val url = "wss://advanced-trade-ws.coinbase.com"
    private fun sub(ch: String) = """{"type":"subscribe","product_ids":["BTC-USD"],"channel":"$ch"}"""
    private fun unsub(ch: String) = """{"type":"unsubscribe","product_ids":["BTC-USD"],"channel":"$ch"}"""

    fun start() {
        // Conexão só do livro: sequence_num conta todas as mensagens da conexão; quebra de sequência = nova inscrição.
        bookConn = WsConn(url, sink.status(v, "Livro level2 (spot BTC-USD)", role = SourceRole.BOOK), scope, { l, t -> sink.log(l, v, t) },
            onOpen = { seq = -1L; book.invalidate("aguardando snapshot"); it.send(sub("level2")); it.send(sub("heartbeats")) },
            onText = ::onBook,
            isMarketData = { text ->
                text.contains("\"channel\":\"l2_data\"") && text.contains("\"events\":[") && !text.contains("\"events\":[]")
            })
        tradeConn = WsConn(url, sink.status(v, "Trades (market_trades)", role = SourceRole.MARKET), scope, { l, t -> sink.log(l, v, t) },
            onOpen = { it.send(sub("market_trades")); it.send(sub("heartbeats")) },
            onText = { text -> val j = Net.parse(text).o; if (j.str("channel") == "market_trades") MoreParse.cbTrades(j).forEach(sink::onTrade) },
            isMarketData = { text ->
                text.contains("\"channel\":\"market_trades\"") && text.contains("\"events\":[") && !text.contains("\"events\":[]")
            })
        bookConn.start(); tradeConn.start()
    }

    fun stop() { bookConn.stop(); tradeConn.stop() }

    private fun onBook(text: String) {
        val j = Net.parse(text).o
        val s = j.lng("sequence_num")
        if (seq >= 0 && s != seq + 1) {
            seq = -1L
            book.invalidate("quebra de sequência")
            sink.log(LogLevel.WARN, v, "level2: quebra de sequência, pedindo novo snapshot")
            bookConn.send(unsub("level2")); bookConn.send(sub("level2"))
            return
        }
        seq = s
        if (j.str("channel") != "l2_data") return
        // Hora do evento = "timestamp" da Coinbase (antes usava a hora local, e a latência virava a diferença de relógio do PC).
        val eventMs = runCatching { java.time.Instant.parse(j.str("timestamp")).toEpochMilli() }.getOrDefault(ExchangeClock.now())
        for (ev in j.arr("events")) {
            val e = ev.o
            val ups = e.arr("updates")
            val bids = ups.filter { it.o.str("side") == "bid" }.map { Level(it.o.dbl("price_level"), it.o.dbl("new_quantity")) }
            val asks = ups.filter { it.o.str("side") != "bid" }.map { Level(it.o.dbl("price_level"), it.o.dbl("new_quantity")) }
            if (e.str("type") == "snapshot") book.reset(bids, asks, s, eventMs) else book.apply(bids, asks, s, eventMs)
        }
    }
}

class BitgetBookFeed(private val sink: FeedSink, private val scope: CoroutineScope) {
    private val v = Venue.BITGET
    private val book = sink.book(v)
    private lateinit var conn: WsConn
    private fun arg(ch: String) = """{"instType":"USDT-FUTURES","channel":"$ch","instId":"BTCUSDT"}"""

    fun start() {
        conn = WsConn("wss://ws.bitget.com/v2/ws/public", sink.status(v, "Livro 15 níveis + trades + funding/mark/OI", role = SourceRole.MIXED), scope,
            { l, t -> sink.log(l, v, t) }, ping = "ping", pingEveryMs = 25_000,
            onOpen = {
                book.invalidate("aguardando snapshot")
                it.send("""{"op":"subscribe","args":[${arg("books15")},${arg("trade")},${arg("ticker")}]}""")
            }, onText = ::onText,
            isMarketData = { text ->
                if (text == "pong") false else {
                    (text.contains("\"channel\":\"books15\"") ||
                        text.contains("\"channel\":\"trade\"") ||
                        text.contains("\"channel\":\"ticker\"")) &&
                        text.contains("\"data\":[") && !text.contains("\"data\":[]")
                }
            })
        conn.start()
    }

    fun stop() = conn.stop()

    private fun onText(text: String) {
        if (text == "pong") return
        val j = Net.parse(text).o
        if (j.str("event") == "error") { sink.log(LogLevel.ERROR, v, "inscrição recusada: ${j.str("msg")}"); return }
        if (j["data"] == null) return
        when (j.obj("arg")?.str("channel")) {
            "books15" -> j.arr("data").firstOrNull()?.o?.let { d ->
                book.reset(MoreParse.pairs(d.arr("bids")), MoreParse.pairs(d.arr("asks")), d.lng("ts"), d.lng("ts"))
            }
            "trade" -> MoreParse.bitgetTrades(j).forEach(sink::onTrade)
            "ticker" -> j.arr("data").firstOrNull()?.o?.let { d ->
                sink.onTicker(v) { it.copy(markPrice = d.dbl("markPrice"), fundingRate = d.dbl("fundingRate"), oiBtc = d.dbl("holdingAmount"), timeMs = d.lng("ts")) }
            }
        }
    }
}
