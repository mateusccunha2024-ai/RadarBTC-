package com.cunhac.btcradar.domain

import com.cunhac.btcradar.data.model.Candle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class StopLossZonesTest {
    private fun candle(t: Long, high: Double, low: Double, close: Double = (high + low) / 2, volumeBtc: Double = 0.0) =
        Candle(t, close, high, low, close, volumeBtc)
    @Test fun equalHighsProduceEstimatedBuySideZoneWithoutInventedQuantity() {
        val c = listOf(candle(1,101.0,99.0), candle(2,110.0,100.0), candle(3,102.0,99.0),
            candle(4,110.1,100.0), candle(5,103.0,99.0), candle(6,104.0,100.0), candle(7,105.0,101.0))
        val z = StopLossZones.estimate(c, emptyList(), 105.0, 0.10)
        assertTrue(z.any { it.side == StopLossZones.Side.BUY_SIDE && it.evidenceCount >= 2 })
        assertTrue(z.filter { it.side == StopLossZones.Side.BUY_SIDE }.all { it.low > 105.0 })
    }
    @Test fun insufficientHistoryDoesNotInventZones() {
        assertTrue(StopLossZones.estimate(listOf(candle(1,101.0,99.0)), emptyList(), 100.0, 0.05).isEmpty())
    }
    @Test fun sweepCandidateWithoutVolumeIsNotConfirmed() {
        val c = listOf(candle(1,108.0,104.0,106.0), candle(2,112.0,105.0,107.0))
        val z = StopLossZones.Zone(109.0,110.0,StopLossZones.Side.BUY_SIDE,.8,3,StopLossZones.Confidence.MEDIUM,1.0,false)
        val e = StopLossZones.detectSweeps(c, listOf(z)).single()
        assertTrue(e.kind == StopLossZones.SweepKind.BUY_SIDE_SWEEP)
        assertFalse(e.confirmedByVolume); assertFalse(e.confirmedByFlow)
    }
    @Test fun volumeSpikeConfirmsSweepParticipationButNotAggressorFlow() {
        val c = (1L..6L).map { candle(it,108.0,104.0,106.0,10.0) } + candle(7,112.0,105.0,107.0,40.0)
        val z = StopLossZones.Zone(109.0,110.0,StopLossZones.Side.BUY_SIDE,.8,3,StopLossZones.Confidence.MEDIUM,1.0,false)
        val e = StopLossZones.detectSweeps(c, listOf(z)).single()
        assertTrue(e.confirmedByVolume); assertTrue(e.volumeRatio >= 1.5); assertFalse(e.confirmedByFlow)
    }
    @Test fun breakoutIsConfirmedOnlyWhenRelativeVolumeIsHigh() {
        val c = (1L..6L).map { candle(it,108.0,104.0,106.0,10.0) } + candle(7,113.0,109.0,111.0,35.0)
        val z = StopLossZones.Zone(109.0,110.0,StopLossZones.Side.BUY_SIDE,.8,3,StopLossZones.Confidence.MEDIUM,1.0,false)
        val e = StopLossZones.detectSweeps(c, listOf(z)).single()
        assertTrue(e.kind == StopLossZones.SweepKind.BREAKOUT_CONFIRMED)
        assertTrue(e.confirmedByVolume); assertFalse(e.confirmedByFlow)
    }
}
