package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.engine.MacroDir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisMarketIntelligenceTest {
    private val now = 1_800_000L

    private fun snapshot(
        priceChange1hPct: Double? = null,
        openInterestChange1hPct: Double? = null,
        flow: List<JarvisFlowObservation> = emptyList(),
        cvdChange1mBtc: Double? = null,
        divergences: List<JarvisDivergenceObservation> = emptyList(),
        macroScore: Int? = null,
        macroDirection: MacroDir? = null,
        etfNetFlow5dMUsd: Double? = null,
        liquidations1h: JarvisLiquidationSummary = JarvisLiquidationSummary(0.0, 0.0, 0, null),
    ) = JarvisMarketSnapshot(
        capturedAtMs = now,
        hubUpdatedAtMs = now,
        price = 90_000.0,
        priceChange5mPct = null,
        priceChange1hPct = priceChange1hPct,
        priceChange4hPct = null,
        openInterestBtc = 100_000.0,
        openInterestChange1hPct = openInterestChange1hPct,
        funding = emptyList(),
        flow = flow,
        cvdChange1mBtc = cvdChange1mBtc,
        divergences = divergences,
        liveBooks = 0,
        totalBooks = 0,
        bidDepthBtc1Pct = null,
        askDepthBtc1Pct = null,
        liquidations1h = liquidations1h,
        magnetZones = 0,
        stopLossZones = 0,
        stopLossSnapshotAtMs = null,
        etfLatestDate = null,
        etfLatestNetFlowMUsd = null,
        etfNetFlow5dMUsd = etfNetFlow5dMUsd,
        macroScore = macroScore,
        macroDirection = macroDirection,
        macroConfidence = 70,
        macroUpdatedAtMs = now,
        macroSourceCount = 0,
        macroNewsCount = 0,
        highImpactEvents = 0,
        publicHistory = null,
        evidence = emptyList(),
        unavailableDomains = emptyList(),
    )

    private fun buyFlow() = JarvisFlowObservation(
        windowMs = 300_000L,
        buyBtc = 12.0,
        sellBtc = 4.0,
        deltaBtc = 8.0,
        volumeBtc = 16.0,
        imbalance = 0.5,
        trades = 40,
    )

    @Test
    fun combinesFlowPriceOiMacroAndEtfWithoutInventingProbability() {
        val report = JarvisMarketAnalysisEngine.analyze(
            snapshot(
                priceChange1hPct = 0.8,
                openInterestChange1hPct = 0.4,
                flow = listOf(buyFlow()),
                macroScore = 35,
                macroDirection = MacroDir.FAVORABLE,
                etfNetFlow5dMUsd = 420.0,
            )
        )

        assertEquals(JarvisMarketBias.BULLISH, report.bias)
        assertTrue(report.signals.any { it.id == "aggressor-flow-5m" })
        assertTrue(report.signals.any { it.id == "price-open-interest-1h" })
        assertTrue(report.signals.any { it.id == "macro-regime" })
        assertTrue(report.signals.any { it.id == "spot-etf-flow-5d" })
        assertTrue(report.toFacts().any { it.text.contains("Limitação:") })
        assertTrue(report.toFacts().any { it.source.contains("aggressor-flow-5m") })
        assertFalse(report.toFacts().any { it.text.contains("% de chance") || it.text.contains("probabilidade de") })
    }

    @Test
    fun conflictingBullishFlowAndBearishDivergenceProduceMixedBias() {
        val report = JarvisMarketAnalysisEngine.analyze(
            snapshot(
                flow = listOf(buyFlow()),
                divergences = listOf(
                    JarvisDivergenceObservation(
                        bullish = false,
                        windowMs = 900_000L,
                        detectedAtMs = now - 60_000L,
                        description = "Preço em topo mais alto e CVD em topo mais baixo.",
                    )
                ),
            )
        )

        assertEquals(JarvisMarketBias.MIXED, report.bias)
        assertTrue(report.signals.any { it.direction == JarvisSignalDirection.BULLISH })
        assertTrue(report.signals.any { it.direction == JarvisSignalDirection.BEARISH })
    }

    @Test
    fun staleDivergenceAndZeroVolumeDoNotCreateSignals() {
        val report = JarvisMarketAnalysisEngine.analyze(
            snapshot(
                flow = listOf(buyFlow().copy(volumeBtc = 0.0, imbalance = 0.9)),
                divergences = listOf(
                    JarvisDivergenceObservation(
                        bullish = true,
                        windowMs = 300_000L,
                        detectedAtMs = now - 20 * 60_000L,
                        description = "Divergência antiga.",
                    )
                ),
            )
        )

        assertEquals(JarvisMarketBias.UNDETERMINED, report.bias)
        assertTrue(report.signals.isEmpty())
    }

    @Test
    fun liquidationAsymmetryIsReportedAsNeutralEvidence() {
        val report = JarvisMarketAnalysisEngine.analyze(
            snapshot(liquidations1h = JarvisLiquidationSummary(500_000.0, 100_000.0, 12, now - 5_000L))
        )

        val signal = report.signals.single()
        assertEquals("liquidations-1h", signal.id)
        assertEquals(JarvisSignalDirection.NEUTRAL, signal.direction)
        assertEquals(JarvisMarketBias.UNDETERMINED, report.bias)
    }

    @Test
    fun fundingAndVisibleBookAreReportedWithoutDirectionalBias() {
        val report = JarvisMarketAnalysisEngine.analyze(
            snapshot().copy(
                funding = listOf(
                    JarvisFundingObservation("Binance", 0.0001, now),
                    JarvisFundingObservation("Bybit", 0.0002, now),
                ),
                bidDepthBtc1Pct = 12.0,
                askDepthBtc1Pct = 8.0,
                liveBooks = 2,
                totalBooks = 3,
            )
        )

        assertTrue(report.signals.any { it.id == "funding-context" })
        assertTrue(report.signals.any { it.id == "visible-book-depth" })
        assertEquals(JarvisMarketBias.UNDETERMINED, report.bias)
    }

    @Test
    fun priceHistoryRequiresCoverageAndRejectsLargeSamplingGaps() {
        val complete = (0..12).map { index ->
            JarvisMarketSample(
                timeMs = now - 60_000L + index * 5_000L,
                priceBtcUsdt = 100.0 + (10.0 * index / 12.0),
                openInterestBtc = null,
            )
        }
        val incomplete = listOf(
            JarvisMarketSample(timeMs = now - 20_000L, priceBtcUsdt = 100.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now, priceBtcUsdt = 110.0, openInterestBtc = null),
        )
        val largeGap = listOf(
            JarvisMarketSample(timeMs = now - 60_000L, priceBtcUsdt = 100.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 30_000L, priceBtcUsdt = 105.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now, priceBtcUsdt = 110.0, openInterestBtc = null),
        )

        assertEquals(10.0, JarvisMarketHistory.changePct(complete, 60_000L, now, 15_000L) { it.priceBtcUsdt }!!, 0.0001)
        assertEquals(null, JarvisMarketHistory.changePct(incomplete, 60_000L, now, 15_000L) { it.priceBtcUsdt })
        assertEquals(null, JarvisMarketHistory.changePct(largeGap, 60_000L, now, 15_000L) { it.priceBtcUsdt })
    }

    @Test
    fun cvdSlopeIsIncludedAsDirectionalEvidence() {
        val bullish = JarvisMarketAnalysisEngine.analyze(snapshot(cvdChange1mBtc = 2.5))
        val bearish = JarvisMarketAnalysisEngine.analyze(snapshot(cvdChange1mBtc = -1.7))

        assertEquals(JarvisMarketBias.UNDETERMINED, bullish.bias)
        assertTrue(bullish.signals.any { it.id == "cvd-1m" && it.direction == JarvisSignalDirection.BULLISH })
        assertEquals(JarvisMarketBias.UNDETERMINED, bearish.bias)
        assertTrue(bearish.signals.any { it.id == "cvd-1m" && it.direction == JarvisSignalDirection.BEARISH })
    }

    @Test
    fun twoSignalsFromTheSameDomainDoNotCreateDirectionalBias() {
        val report = JarvisMarketAnalysisEngine.analyze(
            snapshot(flow = listOf(buyFlow()), cvdChange1mBtc = 2.5)
        )

        assertTrue(report.signals.any { it.id == "aggressor-flow-5m" })
        assertTrue(report.signals.any { it.id == "cvd-1m" })
        assertEquals(JarvisMarketBias.UNDETERMINED, report.bias)
    }

    @Test
    fun noDataReturnsUndeterminedBiasAndExplicitConditionalScenarios() {
        val empty = snapshot().copy(
            price = null,
            openInterestBtc = null,
            liveBooks = 0,
            bidDepthBtc1Pct = null,
            askDepthBtc1Pct = null,
            magnetZones = 0,
            stopLossZones = 0,
            etfLatestDate = null,
            macroScore = null,
            macroDirection = null,
            macroSourceCount = 0,
            macroNewsCount = 0,
            flow = emptyList(),
            unavailableDomains = listOf("preço", "order flow", "OI"),
        )
        val report = JarvisMarketAnalysisEngine.analyze(empty)

        assertEquals(JarvisMarketBias.UNDETERMINED, report.bias)
        assertEquals("limitada", report.coverage)
        assertTrue(report.neutralScenario.thesis.contains("evidências suficientes"))
        assertTrue(report.toFacts().any { it.text.contains("Dados indisponíveis") })
    }
    @Test
    fun priceHistoryRejectsOutOfOrderSamples() {
        val outOfOrder = listOf(
            JarvisMarketSample(timeMs = now - 60_000L, priceBtcUsdt = 100.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 20_000L, priceBtcUsdt = 105.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 30_000L, priceBtcUsdt = 103.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now, priceBtcUsdt = 110.0, openInterestBtc = null),
        )

        assertEquals(null, JarvisMarketHistory.changePct(outOfOrder, 60_000L, now, 15_000L) { it.priceBtcUsdt })
    }

    @Test
    fun priceHistoryIgnoresSamplesWithMissingOrInvalidValues() {
        val samples = listOf(
            JarvisMarketSample(timeMs = now - 60_000L, priceBtcUsdt = 100.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 50_000L, priceBtcUsdt = 102.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 45_000L, priceBtcUsdt = null, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 40_000L, priceBtcUsdt = Double.NaN, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 35_000L, priceBtcUsdt = 104.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 30_000L, priceBtcUsdt = 105.0, openInterestBtc = null),
            JarvisMarketSample(timeMs = now - 15_000L, priceBtcUsdt = 107.5, openInterestBtc = null),
            JarvisMarketSample(timeMs = now, priceBtcUsdt = 110.0, openInterestBtc = null),
        )

        assertEquals(10.0, JarvisMarketHistory.changePct(samples, 60_000L, now, 15_000L) { it.priceBtcUsdt }!!, 0.0001)
    }

    @Test
    fun publicHistoryMergeKeepsOkxPriceAndOiOnTheirOwnTimestamps() {
        val candles = listOf(
            com.cunhac.btcradar.data.model.Candle(now - 3_600_000L, 100.0, 110.0, 95.0, 105.0),
            com.cunhac.btcradar.data.model.Candle(now, 105.0, 115.0, 100.0, 110.0),
        )
        val oi = listOf(
            com.cunhac.btcradar.engine.OiBtc(now - 3_600_000L, 50_000.0),
            com.cunhac.btcradar.engine.OiBtc(now, 52_500.0),
        )

        val merged = JarvisPublicHistory.merge(candles, oi)

        assertEquals(2, merged.size)
        assertEquals(110.0, merged.last().priceCloseOkx!!, 0.0001)
        assertEquals(52_500.0, merged.last().openInterestBtcOkx!!, 0.0001)
    }

    @Test
    fun publicHistoryDoesNotInventChangeWithoutHourlyReference() {
        val sparse = listOf(
            JarvisPublicMarketPoint(now - 20_000L, 100.0, 1_000.0),
            JarvisPublicMarketPoint(now, 110.0, 1_050.0),
        )

        assertEquals(null, JarvisPublicHistory.priceChangeOverHour(sparse, now))
        assertEquals(null, JarvisPublicHistory.oiChangeOverHour(sparse, now))
    }

    @Test
    fun publicHistoryCoverageReportsPriceAndOiIndependently() {
        val state = JarvisPublicHistoryState(
            points = listOf(
                JarvisPublicMarketPoint(now - 3_600_000L, 100.0, null),
                JarvisPublicMarketPoint(now, 110.0, 1_050.0),
            ),
            lastSyncAtMs = now - 60_000L,
        )

        assertEquals(2, state.pricePoints)
        assertEquals(1, state.openInterestPoints)
        assertEquals("2/2 (100%)", state.priceCoverage)
        assertEquals("1/1 (100%)", state.oiCoverage)
        assertTrue(JarvisPublicHistory.coverageText(state, now).contains("OKX 1h"))
    }

    @Test
    fun publicHistoryEvidenceDoesNotChangeDirectionalBiasByItself() {
        val empty = snapshot().copy(
            publicHistory = JarvisPublicHistoryState(
                points = listOf(JarvisPublicMarketPoint(now - 3_600_000L, 100.0, 1_000.0)),
                lastSyncAtMs = now,
            ),
            flow = emptyList(),
            cvdChange1mBtc = null,
            priceChange1hPct = null,
            openInterestChange1hPct = null,
            macroScore = null,
            macroDirection = null,
            etfNetFlow5dMUsd = null,
        )
        val report = JarvisMarketAnalysisEngine.analyze(empty)

        assertEquals(JarvisMarketBias.UNDETERMINED, report.bias)
        assertTrue(report.signals.isEmpty())
    }

    @Test
    fun publicHistoryComputesChangeOnlyWithHourlyReferenceAndFreshLatestPoint() {
        val points = listOf(
            JarvisPublicMarketPoint(now - 3_600_000L, 100.0, 1_000.0),
            JarvisPublicMarketPoint(now, 110.0, 1_050.0),
        )

        assertEquals(10.0, JarvisPublicHistory.priceChangeOverHour(points, now)!!, 0.0001)
        assertEquals(5.0, JarvisPublicHistory.oiChangeOverHour(points, now)!!, 0.0001)
        assertTrue(JarvisPublicHistory.priceChangeOverHour(points, now + 2L * 3_600_000L) == null)
    }

}
