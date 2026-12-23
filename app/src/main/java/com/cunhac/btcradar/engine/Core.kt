package com.cunhac.btcradar.engine

/** Textos para a tela sempre no padrão brasileiro (vírgula decimal), seja qual for o idioma do aparelho. */
/** Formato de números do app (segue o idioma escolhido; padrão pt-BR). */
object NumLocale { @Volatile var current: java.util.Locale = java.util.Locale.forLanguageTag("pt-BR") }
val PT_BR: java.util.Locale get() = NumLocale.current

/**
 * Corretoras suportadas (perpétuos de BTC).
 * core = livro, trades e open interest completos. As demais entram só com liquidações reais.
 */
/** [liq] = tem feed de liquidações reais no app; HTX e Kraken entram só no mapa estimado (histórico de open interest). */
/** [deep] = livro incremental profundo (entra no rastreador de paredes). Livros de foto curta (Hyperliquid, Bitget 15 níveis)
 *  entram no livro consolidado, no fluxo e no OI, mas não geram eventos de parede (seriam falsos "sumiu" a cada movimento). */
enum class Venue(val label: String, val instrument: String, val core: Boolean = true, val liq: Boolean = true, val deep: Boolean = true,
                 /** Mercado à vista: sem open interest nem funding. */ val spot: Boolean = false) {
    BINANCE("Binance", "BTCUSDT perp (USD-M)"),
    BYBIT("Bybit", "BTCUSDT linear"),
    OKX("OKX", "BTC-USDT-SWAP"),
    GATE("Gate", "BTC_USDT perp", core = false),
    BITGET("Bitget", "BTCUSDT perp (USDT-M)", deep = false),
    DERIBIT("Deribit", "BTC-PERPETUAL (inverso, USD)", core = false),
    HTX("HTX", "BTC-USDT perp (só open interest)", core = false, liq = false),
    KRAKEN("Kraken", "PF_XBTUSD perp (só open interest)", core = false, liq = false),
    HYPERLIQUID("Hyperliquid", "BTC perp on-chain", liq = false, deep = false),
    COINBASE("Coinbase", "BTC-USD spot", liq = false, spot = true),
}

/** Corretoras com liquidações reais (feeds ao vivo). */
val LIQ_VENUES: List<Venue> = Venue.entries.filter { it.liq }

/** Corretoras com histórico PÚBLICO de open interest, usadas no mapa de liquidações estimadas. */
val HEAT_VENUES: List<Venue> = listOf(Venue.BINANCE, Venue.BYBIT, Venue.OKX, Venue.GATE, Venue.HTX, Venue.KRAKEN)

/** Corretoras com livro de ofertas, trades e open interest. */
val CORE_VENUES: List<Venue> = Venue.entries.filter { it.core }
/** Corretoras principais com contratos perpétuos (têm open interest e funding). */
val OI_VENUES: List<Venue> = CORE_VENUES.filter { !it.spot }

/** Quem iniciou a execução (lado agressor / taker). */
enum class Aggressor { BUY, SELL }

/** Lado da POSIÇÃO liquidada. */
enum class LiqSide { LONG, SHORT }

data class TradeEvent(
    val venue: Venue,
    val price: Double,
    val qtyBtc: Double,
    val aggressor: Aggressor,
    val timeMs: Long,
    val recvMs: Long = System.currentTimeMillis(),
)

/** Liquidação reportada pela corretora. origQty/origUnit preservam o valor recebido. */
data class LiqEvent(
    val venue: Venue,
    val symbol: String,
    val price: Double,
    val qtyBtc: Double,
    val origQty: Double,
    val origUnit: String,
    val side: LiqSide,
    val timeMs: Long,
    val source: String,
    val recvMs: Long = System.currentTimeMillis(),
)

/** Dados de derivativos por corretora (campos nulos = ainda não recebidos). */
data class DerivTicker(
    val markPrice: Double? = null,
    val indexPrice: Double? = null,
    val fundingRate: Double? = null,
    val oiBtc: Double? = null,
    val timeMs: Long = 0,
)

enum class ConnState { CONNECTING, SUBSCRIBED, LIVE, STALE, RESYNCING, DOWN }

/** Papel do canal para que um feed de trades não faça um livro stale parecer LIVE. */
enum class SourceRole { BOOK, MIXED, MARKET, EVENTS }

/**
 * Saúde observável de um canal.
 * Mensagens de transporte (ACK/pong/heartbeat) não provam que chegaram dados de mercado.
 * [staleAfterMs] é nulo para canais orientados a eventos raros, como liquidações.
 */
class SourceStatus(
    val venue: Venue,
    val channel: String,
    val staleAfterMs: Long? = 15_000L,
    val role: SourceRole = SourceRole.MARKET,
) {
    @Volatile var state: ConnState = ConnState.CONNECTING
    @Volatile var connectedAtMs: Long = 0
    @Volatile var lastMsgMs: Long = 0
    @Volatile var lastDataMs: Long = 0
    @Volatile var messages: Long = 0
    @Volatile var dataMessages: Long = 0
    @Volatile var reconnects: Int = 0
    @Volatile var lastError: String? = null

    /** Registra a abertura de uma nova sessão; dados da conexão anterior não a tornam LIVE. */
    fun onConnected(nowMs: Long = System.currentTimeMillis()) {
        connectedAtMs = nowMs
        state = ConnState.SUBSCRIBED
    }

    /** Registra qualquer frame recebido, inclusive ACK, pong e heartbeat. */
    fun onMessage(nowMs: Long = System.currentTimeMillis()) {
        messages++
        lastMsgMs = nowMs
    }

    /** Registra somente payload de mercado reconhecido e processado sem exceção. */
    fun onMarketData(nowMs: Long = System.currentTimeMillis()) {
        dataMessages++
        lastDataMs = nowMs
        state = ConnState.LIVE
    }

    /** Canais silenciosos por natureza permanecem inscritos; não são falsamente marcados como LIVE. */
    fun effectiveState(now: Long = System.currentTimeMillis()): ConnState = when (state) {
        ConnState.CONNECTING, ConnState.RESYNCING, ConnState.DOWN -> state
        else -> when {
            lastDataMs <= 0L || lastDataMs < connectedAtMs -> ConnState.SUBSCRIBED
            staleAfterMs == null -> ConnState.SUBSCRIBED
            now - lastDataMs > staleAfterMs -> ConnState.STALE
            else -> ConnState.LIVE
        }
    }
}

enum class LogLevel { INFO, WARN, ERROR }
data class LogLine(val timeMs: Long, val level: LogLevel, val venue: Venue?, val text: String)
