package com.cunhac.btcradar.domain

import com.cunhac.btcradar.data.model.Candle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopLossZonesTest {
    private fun candle(t: Long, high: Double, low: Double, close: Double = (high + low) / 2) =
        Candle(t, close, high, low, close)

    @Test fun equalHighsProduceEstimatedBuySideZoneWithoutInventedQuantity() {
        val candles = listOf(
            candle(1, 101.0, 99.0), candle(2, 110.0, 100.0), candle(3, 102.0, 99.0),
            candle(4, 110.1, 100.0), candle(5, 103.0, 99.0), candle(6, 104.0, 100.0),
            candle(7, 105.0, 101.0)
        )
        val zones = StopLossZones.estimate(candles, emptyList(), 105.0, 0.10)
        assertTrue(zones.any { it.side == StopLossZones.Side.BUY_SIDE && it.evidenceCount >= 2 })
    }

    @Test fun insufficientHistoryDoesNotInventZones() {
        val zones = StopLossZones.estimate(listOf(candle(1, 101.0, 99.0)), emptyList(), 100.0, 0.05)
        assertTrue(zones.isEmpty())
    }

    @Test fun sweepCandidateIsExplicitlyNotFlowConfirmed() {
        val candles = listOf(candle(1, 108.0, 104.0, 106.0), candle(2, 112.0, 105.0, 107.0))
        val zone = StopLossZones.Zone(109.0, 110.0, StopLossZones.Side.BUY_SIDE, .8, 3,
            StopLossZones.Confidence.MEDIUM, 1.0, false)
        val events = StopLossZones.detectSweeps(candles, listOf(zone))
        assertTrue(events.any { it.kind == StopLossZones.SweepKind.BUY_SIDE_SWEEP && !it.confirmedByFlow })
        assertFalse(events.any { it.confirmedByFlow })
    }
}
