package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.DivKind
import com.cunhac.btcradar.engine.LiqSide
import com.cunhac.btcradar.engine.MacroDir
import com.cunhac.btcradar.engine.OI_VENUES
import com.cunhac.btcradar.engine.Venue
import com.cunhac.btcradar.domain.StopLossZones
import java.util.Locale
import kotlin.math.abs

/**
 * Contexto consolidado e somente leitura para a inteligência de mercado do J.A.R.V.I.S.
 *
 * O builder lê os modelos já mantidos pelo aplicativo. Não abre WebSockets, REST ou conexões próprias.
 * Valores ausentes permanecem null; timestamps são preservados para que o raciocínio não trate
 * fontes com frequências diferentes como se fossem igualmente atuais.
 */
data class JarvisMarketSnapshot(
    val capturedAtMs: Long,
    val hubUpdatedAtMs: Long,
    val price: Double?,
    val priceChange5mPct: Double?,
    val priceChange1hPct: Double?,
    val priceChange4hPct: Double?,
    val openInterestBtc: Double?,
    val openInterestChange1hPct: Double?,
    val funding: List<JarvisFundingObservation>,
    val flow: List<JarvisFlowObservation>,
    val cvdChange1mBtc: Double?,
    val divergences: List<JarvisDivergenceObservation>,
    val liveBooks: Int,
    val totalBooks: Int,
    val bidDepthBtc1Pct: Double?,
    val askDepthBtc1Pct: Double?,
    val liquidations1h: JarvisLiquidationSummary,
    val magnetZones: Int,
    val stopLossZones: Int,
    val stopLossSnapshotAtMs: Long?,
    val etfLatestDate: String?,
    val etfLatestNetFlowMUsd: Double?,
    val etfNetFlow5dMUsd: Double?,
    val macroScore: Int?,
    val macroDirection: MacroDir?,
    val macroConfidence: Int?,
    val macroUpdatedAtMs: Long,
    val macroSourceCount: Int,
    val macroNewsCount: Int,
    val highImpactEvents: Int,
    val publicHistory: JarvisPublicHistoryState?,
    val evidence: List<Fact>,
    val unavailableDomains: List<String>,
)

data class JarvisFundingObservation(val venue: String, val rate: Double, val observedAtMs: Long)
data class JarvisFlowObservation(
    val windowMs: Long,
    val buyBtc: Double,
    val sellBtc: Double,
    val deltaBtc: Double,
    val volumeBtc: Double,
    val imbalance: Double,
    val trades: Int,
)
data class JarvisDivergenceObservation(
    val bullish: Boolean,
    val windowMs: Long,
    val detectedAtMs: Long,
    val description: String,
)
data class JarvisLiquidationSummary(
    val longUsd: Double,
    val shortUsd: Double,
    val eventCount: Int,
    val latestEventAtMs: Long?,
)

enum class JarvisMarketBias(val label: String) {
    BULLISH("altista"),
    BEARISH("baixista"),
    MIXED("misto / conflitante"),
    UNDETERMINED("indeterminado"),
}

enum class JarvisSignalDirection { BULLISH, BEARISH, NEUTRAL }

data class JarvisMarketSignal(
    val id: String,
    val title: String,
    val direction: JarvisSignalDirection,
    val explanation: String,
    val evidence: List<String>,
    val limitation: String,
    val domain: String,
)

data class JarvisMarketScenario(
    val bias: JarvisMarketBias,
    val thesis: String,
    val supportingEvidence: List<String>,
    val invalidatingEvidence: List<String>,
    val confirmationConditions: List<String>,
)

data class JarvisMarketReport(
    val generatedAtMs: Long,
    val snapshot: JarvisMarketSnapshot,
    val bias: JarvisMarketBias,
    val coverage: String,
    val signals: List<JarvisMarketSignal>,
    val bullishScenario: JarvisMarketScenario,
    val bearishScenario: JarvisMarketScenario,
    val neutralScenario: JarvisMarketScenario,
) {
    /** Fatos compactos e rastreáveis para o modelo de linguagem; o LLM não calcula nem inventa métricas. */
    fun toFacts(): List<Fact> {
        fun scenarioText(s: JarvisMarketScenario): String {
            val support = s.supportingEvidence.joinToString("; ").ifBlank { "sem evidência favorável suficiente" }
            val invalid = s.invalidatingEvidence.joinToString("; ").ifBlank { "nenhuma evidência contrária detectada no snapshot" }
            val conditions = s.confirmationConditions.joinToString("; ").ifBlank { "sem gatilhos adicionais definidos" }
            return "${s.thesis} Para confirmação: $conditions. Evidências: $support. Invalidação/contrapontos: $invalid."
        }
        val unavailable = snapshot.unavailableDomains.joinToString(", ").ifBlank { "nenhum domínio crítico ausente identificado" }
        val hubAgeSeconds = ((generatedAtMs - snapshot.hubUpdatedAtMs).coerceAtLeast(0L) / 1_000L)
        val macroAgeMinutes = if (snapshot.macroUpdatedAtMs > 0L) ((generatedAtMs - snapshot.macroUpdatedAtMs).coerceAtLeast(0L) / 60_000L) else null
        val stopLossAgeSeconds = snapshot.stopLossSnapshotAtMs?.let { ((generatedAtMs - it).coerceAtLeast(0L) / 1_000L) }
        val signalFacts = signals.take(12).map { signal ->
            val direction = when (signal.direction) {
                JarvisSignalDirection.BULLISH -> "altista"
                JarvisSignalDirection.BEARISH -> "baixista"
                JarvisSignalDirection.NEUTRAL -> "neutro"
            }
            val evidence = signal.evidence.joinToString("; ").ifBlank { "sem evidência adicional" }
            Fact(
                "${signal.title} (domínio ${signal.domain}; $direction): ${signal.explanation} Evidências: $evidence. Limitação: ${signal.limitation}",
                "Motor quantitativo / ${signal.id}",
            )
        }
        return buildList {
            add(Fact("Leitura quantitativa autônoma: viés ${bias.label}; cobertura ${coverage}; ${signals.size} sinais identificados. Viés direcional exige pelo menos dois domínios distintos; um sinal isolado não define direção. Não é previsão nem probabilidade.", "Motor de inteligência do J.A.R.V.I.S."))
            add(Fact("Qualidade temporal: Hub há ${hubAgeSeconds}s; Radar Macro há ${macroAgeMinutes?.let { "$it min" } ?: "sem timestamp"}; Stop Loss há ${stopLossAgeSeconds?.let { "$it s" } ?: "sem snapshot"}. ETF: última sessão ${snapshot.etfLatestDate ?: "sem data"}.", "Metadados do RadarBTC"))
            add(Fact("Metodologia: limiar de desequilíbrio de fluxo de 10% e variação de preço/OI de 0,05% em 1h são heurísticas iniciais, ainda não calibradas por backtest; o motor não calcula probabilidades.", "Regras do motor quantitativo"))
            if (signalFacts.isEmpty()) add(Fact("Nenhum sinal quantitativo suficiente foi confirmado.", "Motor quantitativo do J.A.R.V.I.S."))
            addAll(signalFacts)
            add(Fact("Cenário altista condicional: ${scenarioText(bullishScenario)}", "Motor de cenários do J.A.R.V.I.S."))
            add(Fact("Cenário baixista condicional: ${scenarioText(bearishScenario)}", "Motor de cenários do J.A.R.V.I.S."))
            add(Fact("Cenário neutro: ${scenarioText(neutralScenario)} Dados indisponíveis: $unavailable.", "Motor de cenários + qualidade dos dados"))
        }
    }
}

/** Constrói uma visão transversal a partir dos mesmos estados usados pelas telas do RadarBTC. */
object JarvisMarketSnapshotBuilder {
    private val USDT_BOOK_VENUES = setOf(Venue.BINANCE, Venue.BYBIT, Venue.OKX)

    val MARKET_TOPICS = setOf(
        Topic.PRICE, Topic.BOOK, Topic.WALLS, Topic.FLOW, Topic.LIQ, Topic.DERIV,
        Topic.ETF, Topic.MACRO, Topic.NEWS, Topic.CALENDAR, Topic.STATUS,
    )

    fun build(ctx: AppContext, nowMs: Long = System.currentTimeMillis()): JarvisMarketSnapshot {
        val hub = ctx.hub
        JarvisMarketHistory.observe(hub, ctx.db)
        val state = hub.stateFlow.value
        val map = ctx.map.state.value
        val etf = ctx.etf.state.value
        val macro = ctx.macro.state.value
        val stopSnapshot = StopLossZones.snapshot()

        val liveBooks = state.books.count { (venue, book) ->
            val statusLive = venue in USDT_BOOK_VENUES && state.statuses.any { it.venue == venue && it.state == ConnState.LIVE }
            val age = nowMs - book.lastUpdateMs
            book.valid && statusLive && age in 0L..15_000L
        }
        val depthBooks = state.books.filter { (venue, book) ->
            val live = venue in USDT_BOOK_VENUES && state.statuses.any { it.venue == venue && it.state == ConnState.LIVE }
            val age = nowMs - book.lastUpdateMs
            book.valid && live && age in 0L..15_000L
        }.values
        // Preço e profundidade usam BTCUSDT da Binance/Bybit/OKX; não misturam livros BTC-USD.
        val price = JarvisMarketHistory.currentPrice(state, nowMs)
        val openInterestBtc = JarvisMarketHistory.currentOpenInterest(state, nowMs)
        val priceChange5mPct = if (price != null) JarvisMarketHistory.priceChangePct(300_000L, nowMs) else null
        val priceChange1hPct = if (price != null) JarvisMarketHistory.priceChangePct(3_600_000L, nowMs) else null
        val priceChange4hPct = if (price != null) JarvisMarketHistory.priceChangePct(14_400_000L, nowMs) else null
        val openInterestChange1hPct = if (openInterestBtc != null) JarvisMarketHistory.openInterestChangePct(3_600_000L, nowMs) else null
        val bidDepth = price?.let { p -> depthBooks.sumOf { b -> b.bids.filter { it.price >= p * 0.99 }.sumOf { it.qtyBtc } } }
        val askDepth = price?.let { p -> depthBooks.sumOf { b -> b.asks.filter { it.price <= p * 1.01 }.sumOf { it.qtyBtc } } }

        val funding = state.tickers.mapNotNull { (venue, ticker) ->
            val age = nowMs - ticker.timeMs
            val rate = ticker.fundingRate
            if (rate != null && ticker.timeMs > 0 && age in 0L..60_000L)
                JarvisFundingObservation(venue.label, rate, ticker.timeMs)
            else null
        }

        val flows = state.flowAll.map { f ->
            JarvisFlowObservation(f.windowMs, f.buyBtc, f.sellBtc, f.deltaBtc, f.volumeBtc, f.imbalance, f.count)
        }
        val cvdSeries = hub.flow.cvdSeries(300_000L, nowMs)
        val cvdNow = cvdSeries.lastOrNull()?.takeIf { nowMs - it.first in 0L..15_000L }?.second?.sum()
        val cvdOneMinuteAgo = cvdSeries.lastOrNull { nowMs - it.first in 45_000L..75_000L }?.second?.sum()
        val cvdChange1mBtc = if (cvdNow != null && cvdOneMinuteAgo != null) cvdNow - cvdOneMinuteAgo else null
        val divergences = state.divergences.map { d ->
            JarvisDivergenceObservation(d.kind == DivKind.BULLISH, d.windowMs, d.detectedMs, d.text)
        }

        val liquidations = hub.liqs.since(nowMs - 3_600_000L)
        val liqSummary = JarvisLiquidationSummary(
            longUsd = liquidations.filter { it.side == LiqSide.LONG }.sumOf { it.qtyBtc * it.price },
            shortUsd = liquidations.filter { it.side == LiqSide.SHORT }.sumOf { it.qtyBtc * it.price },
            eventCount = liquidations.size,
            latestEventAtMs = liquidations.maxOfOrNull { it.recvMs },
        )

        val etfLatest = etf.latest
        val macroScore = macro.score
        val publicHistory = ctx.jarvisPublicHistory.value
        val publicPriceChange1h = JarvisPublicHistory.priceChangeOverHour(publicHistory.points, nowMs)
        val publicOiChange1h = JarvisPublicHistory.oiChangeOverHour(publicHistory.points, nowMs)
        val publicHistoryFact = if (publicHistory.points.isNotEmpty()) {
            Fact(
                "Arquivo p?blico OKX BTC-USDT-SWAP 1h: " +
                    publicHistory.points.size + " timestamps; candles v?lidos " + publicHistory.pricePoints +
                    "; pontos OI v?lidos " + publicHistory.openInterestPoints +
                    "; cobertura pre?o " + publicHistory.priceCoverage +
                    "; cobertura OI " + publicHistory.oiCoverage +
                    "; varia??o de fechamento 1h " + (publicPriceChange1h?.let { fmt(it) + "%" } ?: "indispon?vel") +
                    "; varia??o OI OKX 1h " + (publicOiChange1h?.let { fmt(it) + "%" } ?: "indispon?vel") +
                    ". Refer?ncia distinta do mid Binance BTCUSDT ao vivo e do OI agregado das venues do Hub.",
                "HistoryApi OKX public archive / SQLite jarvis_public_history",
            )
        } else null
        val priceFact = price?.let {
            val changes = listOfNotNull(
                priceChange5mPct?.let { value -> "5m ${fmt(value)}%" },
                priceChange1hPct?.let { value -> "1h ${fmt(value)}%" },
                priceChange4hPct?.let { value -> "4h ${fmt(value)}%" },
            ).joinToString(", ").ifBlank { "histórico local ainda sem janela completa" }
            Fact("Preço de referência BTCUSDT (mid Binance): ${fmt(it)} USDT; variações: $changes.", "Order Book Binance BTCUSDT + histórico local")
        }
        val evidence = listOfNotNull(priceFact, publicHistoryFact) + JarvisFacts.collect(ctx, MARKET_TOPICS - Topic.PRICE, limit = 96)
        val unavailable = buildList {
            if (publicHistory.points.isEmpty()) add("arquivo hist?rico p?blico OKX")
            if (publicHistory.error != null) add("sincroniza??o do arquivo OKX: " + publicHistory.error.take(80))
            if (publicPriceChange1h == null) add("refer?ncia hor?ria do candle OKX")
            if (publicOiChange1h == null) add("refer?ncia hor?ria do OI OKX")
            if (price == null) add("preço BTCUSDT Binance")
            if (price != null && priceChange1hPct == null) add("histórico de preço BTCUSDT 1h")
            if (openInterestBtc != null && openInterestChange1hPct == null) add("histórico de OI 1h")
            if (flows.none { it.windowMs == 300_000L && it.volumeBtc > 0.0 }) add("order flow 5m")
            if (cvdChange1mBtc == null) add("CVD 1m")
            if (openInterestBtc == null) add("OI agregado completo")
            if (funding.isEmpty()) add("funding recente")
            if (liveBooks == 0) add("order books vivos")
            // Nenhum evento de liquidação não significa indisponibilidade da fonte.
            if (etfLatest == null) add("fluxo ETF recente")
            if (macroScore?.score == null) add("score macro")
        }

        return JarvisMarketSnapshot(
            capturedAtMs = nowMs,
            hubUpdatedAtMs = state.now,
            price = price,
            priceChange5mPct = priceChange5mPct,
            priceChange1hPct = priceChange1hPct,
            priceChange4hPct = priceChange4hPct,
            openInterestBtc = openInterestBtc,
            openInterestChange1hPct = openInterestChange1hPct,
            funding = funding,
            flow = flows,
            cvdChange1mBtc = cvdChange1mBtc,
            divergences = divergences,
            liveBooks = liveBooks,
            totalBooks = USDT_BOOK_VENUES.size,
            bidDepthBtc1Pct = bidDepth,
            askDepthBtc1Pct = askDepth,
            liquidations1h = liqSummary,
            magnetZones = map.magnets.size,
            stopLossZones = stopSnapshot?.zones?.size ?: map.stopZones.size,
            stopLossSnapshotAtMs = stopSnapshot?.updatedAt,
            etfLatestDate = etfLatest?.date?.toString(),
            etfLatestNetFlowMUsd = etfLatest?.total,
            etfNetFlow5dMUsd = etf.days.takeIf { it.size >= 5 }?.take(5)?.sumOf { it.total },
            macroScore = macroScore?.score,
            macroDirection = macroScore?.state,
            macroConfidence = macroScore?.confidence,
            macroUpdatedAtMs = macro.updatedMs,
            macroSourceCount = macro.sources.count { it.ok },
            macroNewsCount = macro.news.size,
            highImpactEvents = macro.calendar.count { it.high && it.timeMs in nowMs..(nowMs + 86_400_000L) },
            publicHistory = publicHistory,
            evidence = evidence,
            unavailableDomains = unavailable,
        )
    }

    private fun fmt(value: Double): String = String.format(Locale.US, "%.2f", value)
}

/**
 * Motor determinístico de sinais e cenários. Sem inferência probabilística: cada sinal aponta
 * evidências observadas e uma limitação explícita. Regras simples são conservadoras e testáveis.
 */
object JarvisMarketAnalysisEngine {
    private const val FIFTEEN_MINUTES = 900_000L

    fun analyze(snapshot: JarvisMarketSnapshot): JarvisMarketReport {
        val signals = mutableListOf<JarvisMarketSignal>()

        val fiveMinuteFlow = snapshot.flow.firstOrNull { it.windowMs == 300_000L }
        if (fiveMinuteFlow != null && fiveMinuteFlow.volumeBtc > 0.0 && abs(fiveMinuteFlow.imbalance) >= 0.10) {
            val buyDominant = fiveMinuteFlow.imbalance > 0.0
            signals += JarvisMarketSignal(
                id = "aggressor-flow-5m",
                domain = "flow",
                title = if (buyDominant) "Agressão compradora dominante" else "Agressão vendedora dominante",
                direction = if (buyDominant) JarvisSignalDirection.BULLISH else JarvisSignalDirection.BEARISH,
                explanation = "Desequilíbrio de ${fmt(fiveMinuteFlow.imbalance * 100)}% em 5m, com delta de ${fmt(fiveMinuteFlow.deltaBtc)} BTC.",
                evidence = listOf("Compra ${fmt(fiveMinuteFlow.buyBtc)} BTC", "Venda ${fmt(fiveMinuteFlow.sellBtc)} BTC", "${fiveMinuteFlow.trades} negócios"),
                limitation = "Agressão identifica quem iniciou a execução; não prova abertura ou fechamento de posição.",
            )
        }

        val priceChange = snapshot.priceChange1hPct
        val oiChange = snapshot.openInterestChange1hPct
        if (priceChange != null && oiChange != null) {
            val priceUp = priceChange > 0.05
            val priceDown = priceChange < -0.05
            val oiUp = oiChange > 0.05
            val oiDown = oiChange < -0.05
            val pair = when {
                priceUp && oiUp -> Triple(JarvisSignalDirection.BULLISH, "Preço e OI em expansão", "Preço e OI avançaram juntos em 1h; configuração compatível com entrada de exposição.")
                priceDown && oiUp -> Triple(JarvisSignalDirection.BEARISH, "Preço cai com OI crescente", "Preço recuou enquanto OI aumentou em 1h; configuração compatível com expansão de exposição durante a queda.")
                priceUp && oiDown -> Triple(JarvisSignalDirection.BULLISH, "Preço sobe com OI em queda", "A alta ocorreu com redução do OI em 1h; fechamento de posições pode estar contribuindo.")
                priceDown && oiDown -> Triple(JarvisSignalDirection.NEUTRAL, "Preço e OI em redução", "Preço e OI recuaram juntos em 1h; pode haver desalavancagem, sem confirmar continuidade.")
                else -> null
            }
            if (pair != null) signals += JarvisMarketSignal(
                id = "price-open-interest-1h",
                domain = "price-derivatives",
                title = pair.second,
                direction = pair.first,
                explanation = pair.third,
                evidence = listOf("Preço 1h ${fmt(priceChange)}%", "OI 1h ${fmt(oiChange)}%"),
                limitation = "OI agregado não identifica se a exposição aberta é LONG ou SHORT; leitura é contextual, não prova intenção.",
            )
        }

        snapshot.cvdChange1mBtc?.takeIf { it != 0.0 }?.let { cvdDelta ->
            val buyDominant = cvdDelta > 0.0
            signals += JarvisMarketSignal(
                id = "cvd-1m",
                domain = "flow",
                title = if (buyDominant) "CVD comprador na última janela de 1m" else "CVD vendedor na última janela de 1m",
                direction = if (buyDominant) JarvisSignalDirection.BULLISH else JarvisSignalDirection.BEARISH,
                explanation = "Delta acumulado do CVD na última janela de 1m: ${fmt(cvdDelta)} BTC.",
                evidence = listOf("CVD consolidado das venues monitoradas"),
                limitation = "CVD mede agressão líquida executada; não identifica abertura/fechamento de posição nem a identidade do participante.",
            )
        }

        snapshot.divergences
            .filter { snapshot.capturedAtMs - it.detectedAtMs in 0L..FIFTEEN_MINUTES }
            .maxByOrNull { it.detectedAtMs }
            ?.let { d ->
                signals += JarvisMarketSignal(
                    id = "price-cvd-divergence",
                domain = "price-flow",
                    title = if (d.bullish) "Divergência altista preço × CVD" else "Divergência baixista preço × CVD",
                    direction = if (d.bullish) JarvisSignalDirection.BULLISH else JarvisSignalDirection.BEARISH,
                    explanation = d.description,
                    evidence = listOf("Janela ${d.windowMs / 60_000} min", "Detectada há ${(snapshot.capturedAtMs - d.detectedAtMs) / 60_000} min"),
                    limitation = "Divergência pode persistir ou falhar; não confirma reversão sozinha.",
                )
            }

        val macroScore = snapshot.macroScore
        if (macroScore != null && snapshot.macroDirection != null) {
            val dir = when (snapshot.macroDirection) {
                MacroDir.FAVORABLE -> JarvisSignalDirection.BULLISH
                MacroDir.UNFAVORABLE -> JarvisSignalDirection.BEARISH
                MacroDir.NEUTRAL, MacroDir.UNDETERMINED -> JarvisSignalDirection.NEUTRAL
            }
            signals += JarvisMarketSignal(
                id = "macro-regime",
                domain = "macro",
                title = "Regime macro do RadarBTC",
                direction = dir,
                explanation = "Score macro ${macroScore}; confiança informada pelo motor macro: ${snapshot.macroConfidence ?: 0}%.",
                evidence = listOf("Fontes macro ativas: ${snapshot.macroSourceCount}", "Última atualização macro: ${snapshot.macroUpdatedAtMs}"),
                limitation = "O score macro é um indicador agregado e pode estar defasado em relação ao fluxo intradiário do BTC.",
            )
        }

        val etfFlow = snapshot.etfNetFlow5dMUsd
        if (etfFlow != null && etfFlow != 0.0) {
            signals += JarvisMarketSignal(
                id = "spot-etf-flow-5d",
                domain = "etf",
                title = if (etfFlow > 0.0) "Fluxo líquido positivo em ETFs" else "Fluxo líquido negativo em ETFs",
                direction = if (etfFlow > 0.0) JarvisSignalDirection.BULLISH else JarvisSignalDirection.BEARISH,
                explanation = "Fluxo líquido acumulado em cinco sessões: US$ ${fmt(etfFlow)} milhões.",
                evidence = listOf("Última sessão disponível: ${snapshot.etfLatestDate ?: "data não informada"}"),
                limitation = "Fluxos de ETF são dados de periodicidade diária; não confirmam direção intradiária.",
            )
        }

        val longs = snapshot.liquidations1h.longUsd
        val shorts = snapshot.liquidations1h.shortUsd
        if (snapshot.liquidations1h.eventCount > 0 && (longs > 0.0 || shorts > 0.0)) {
            signals += JarvisMarketSignal(
                id = "liquidations-1h",
                domain = "liquidations",
                title = "Assimetria nas liquidações recentes",
                direction = JarvisSignalDirection.NEUTRAL,
                explanation = "Última hora: US$ ${fmt(longs)} em liquidações LONG e US$ ${fmt(shorts)} em SHORT.",
                evidence = listOf("${snapshot.liquidations1h.eventCount} eventos públicos observados"),
                limitation = "Feeds públicos de liquidação são incompletos; volume liquidado não determina sozinho o próximo movimento.",
            )
        }

        val fundingRates = snapshot.funding.map { it.rate }.sorted()
        val fundingMedian = when {
            fundingRates.isEmpty() -> null
            fundingRates.size % 2 == 1 -> fundingRates[fundingRates.size / 2]
            else -> (fundingRates[fundingRates.size / 2 - 1] + fundingRates[fundingRates.size / 2]) / 2.0
        }
        if (fundingMedian != null) {
            signals += JarvisMarketSignal(
                id = "funding-context",
                domain = "funding",
                title = when {
                    fundingMedian > 0.0 -> "Funding positivo nas exchanges observadas"
                    fundingMedian < 0.0 -> "Funding negativo nas exchanges observadas"
                    else -> "Funding próximo de zero"
                },
                direction = JarvisSignalDirection.NEUTRAL,
                explanation = "Mediana observada: ${fmt(fundingMedian * 100)}% em ${snapshot.funding.size} exchanges.",
                evidence = snapshot.funding.take(5).map { "${it.venue}: ${fmt(it.rate * 100)}%" },
                limitation = "A convenção e o intervalo de funding podem variar entre exchanges; o sinal isolado não mede posicionamento extremo.",
            )
        }

        val bidDepth = snapshot.bidDepthBtc1Pct
        val askDepth = snapshot.askDepthBtc1Pct
        if (bidDepth != null && askDepth != null && bidDepth + askDepth > 0.0) {
            val side = when {
                bidDepth > askDepth -> "bid"
                askDepth > bidDepth -> "ask"
                else -> "equilibrada"
            }
            signals += JarvisMarketSignal(
                id = "visible-book-depth",
                domain = "orderbook",
                title = "Profundidade visível do livro",
                direction = JarvisSignalDirection.NEUTRAL,
                explanation = "Profundidade em até 1% do preço: bid ${fmt(bidDepth)} BTC; ask ${fmt(askDepth)} BTC; assimetria para $side.",
                evidence = listOf("${snapshot.liveBooks} livros vivos de ${snapshot.totalBooks} snapshots válidos"),
                limitation = "Liquidez exibida pode ser cancelada, reposicionada ou fragmentada; não equivale a intenção executada.",
            )
        }

        if (snapshot.magnetZones > 0 || snapshot.stopLossZones > 0) {
            signals += JarvisMarketSignal(
                id = "liquidity-map-context",
                domain = "liquidity-map",
                title = "Mapa de liquidez e zonas estimadas",
                direction = JarvisSignalDirection.NEUTRAL,
                explanation = "${snapshot.magnetZones} regiões magnéticas e ${snapshot.stopLossZones} zonas estimadas de Stop Loss no snapshot.",
                evidence = listOf("Snapshot Stop Loss: ${snapshot.stopLossSnapshotAtMs ?: "sem timestamp"}"),
                limitation = "Zonas são estimativas derivadas de candles/livros; não são ordens stop observadas nem garantem reação do preço.",
            )
        }

        if (snapshot.macroNewsCount > 0 || snapshot.highImpactEvents > 0) {
            signals += JarvisMarketSignal(
                id = "macro-news-calendar",
                domain = "macro",
                title = "Contexto de notícias e agenda macro",
                direction = JarvisSignalDirection.NEUTRAL,
                explanation = "${snapshot.macroNewsCount} notícias armazenadas e ${snapshot.highImpactEvents} eventos de alto impacto nas próximas 24h.",
                evidence = listOf("${snapshot.macroSourceCount} fontes macro marcadas como ativas"),
                limitation = "Manchetes e eventos são contexto; impacto no BTC depende de surpresa, transmissão e reação observada do mercado.",
            )
        }

        val bullish = signals.filter { it.direction == JarvisSignalDirection.BULLISH }
        val bearish = signals.filter { it.direction == JarvisSignalDirection.BEARISH }
        val neutral = signals.filter { it.direction == JarvisSignalDirection.NEUTRAL }
        val bullishDomains = bullish.map { it.domain }.distinct()
        val bearishDomains = bearish.map { it.domain }.distinct()
        val bias = when {
            bullishDomains.isNotEmpty() && bearishDomains.isNotEmpty() -> JarvisMarketBias.MIXED
            bullishDomains.size >= 2 -> JarvisMarketBias.BULLISH
            bearishDomains.size >= 2 -> JarvisMarketBias.BEARISH
            else -> JarvisMarketBias.UNDETERMINED
        }
        val coverageDomains = listOf(
            snapshot.price != null,
            snapshot.flow.any { it.volumeBtc > 0.0 },
            snapshot.openInterestBtc != null || snapshot.funding.isNotEmpty(),
            snapshot.liveBooks > 0,
            snapshot.magnetZones > 0 || snapshot.stopLossZones > 0,
            snapshot.etfLatestDate != null,
            snapshot.macroScore != null || snapshot.macroSourceCount > 0,
            snapshot.macroNewsCount > 0,
        ).count { it }
        val coverage = when {
            coverageDomains >= 6 -> "ampla"
            coverageDomains >= 3 -> "parcial"
            else -> "limitada"
        }

        fun scenario(
            scenarioBias: JarvisMarketBias,
            thesis: String,
            support: List<JarvisMarketSignal>,
            invalidation: List<JarvisMarketSignal>,
            conditions: List<String>,
        ) = JarvisMarketScenario(
            bias = scenarioBias,
            thesis = thesis,
            supportingEvidence = support.map { "${it.title}: ${it.explanation}" },
            invalidatingEvidence = invalidation.map { "${it.title}: ${it.explanation}" },
            confirmationConditions = conditions,
        )

        return JarvisMarketReport(
            generatedAtMs = snapshot.capturedAtMs,
            snapshot = snapshot,
            bias = bias,
            coverage = coverage,
            signals = signals,
            bullishScenario = scenario(
                JarvisMarketBias.BULLISH,
                "A hipótese altista só ganha força se a pressão compradora persistir e for confirmada pelo comportamento do preço.",
                bullish, bearish,
                listOf("Fluxo comprador persistente em mais de uma janela", "Preço sustentando a estrutura após absorver ofertas", "Ausência de deterioração relevante no OI e no contexto macro"),
            ),
            bearishScenario = scenario(
                JarvisMarketBias.BEARISH,
                "A hipótese baixista só ganha força se a pressão vendedora persistir e o preço confirmar perda de estrutura.",
                bearish, bullish,
                listOf("Fluxo vendedor persistente em mais de uma janela", "Preço falhando em recuperar níveis relevantes", "Confirmação por liquidez/derivativos sem depender de um único indicador"),
            ),
            neutralScenario = scenario(
                JarvisMarketBias.MIXED,
                if (bias == JarvisMarketBias.UNDETERMINED) "Ainda não há evidências suficientes para definir direção." else "O conjunto atual contém sinais conflitantes ou sem direção suficiente.",
                neutral, emptyList(),
                listOf("Aguardar convergência entre preço, fluxo e derivativos", "Reavaliar quando fontes ausentes ou desatualizadas voltarem a publicar"),
            ),
        )
    }

    private fun fmt(value: Double): String = String.format(Locale.US, "%.3f", value)
}
