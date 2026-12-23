package com.cunhac.btcradar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PositionRiskCalculatorTest {
    @Test fun leverageChangesMarginNotExposureOrStopLoss() {
        val input = PositionRiskCalculator.Input(1_000.0, 10_000.0, 10.0, 100_000.0, 99_000.0,
            PositionRiskCalculator.Side.LONG)
        val ten = PositionRiskCalculator.calculate(input)
        val fifty = PositionRiskCalculator.calculate(input.copy(leverage = 50.0))
        assertEquals(0.1, ten.quantityBtc, 1e-10)
        assertEquals(10_000.0, ten.exposureUsdt, 1e-8)
        assertEquals(1_000.0, ten.estimatedInitialMarginUsdt, 1e-8)
        assertEquals(200.0, fifty.estimatedInitialMarginUsdt, 1e-8)
        assertEquals(100.0, ten.grossLossUsdt, 1e-8)
        assertEquals(ten.grossLossUsdt, fifty.grossLossUsdt, 1e-8)
    }

    @Test fun shortStopAndRewardRiskAreCalculated() {
        val result = PositionRiskCalculator.calculate(PositionRiskCalculator.Input(
            2_000.0, 5_000.0, 5.0, 100_000.0, 102_000.0,
            PositionRiskCalculator.Side.SHORT, takeProfitPrice = 96_000.0))
        assertEquals(2.0, result.stopDistancePct, 1e-8)
        assertEquals(100.0, result.grossLossUsdt, 1e-8)
        assertEquals(2.0, result.rewardRiskRatio!!, 1e-8)
    }

    @Test fun feesAreIncludedInEstimatedLoss() {
        val result = PositionRiskCalculator.calculate(PositionRiskCalculator.Input(
            1_000.0, 10_000.0, 10.0, 100_000.0, 99_000.0,
            PositionRiskCalculator.Side.LONG, feeRate = 0.001))
        assertEquals(19.9, result.estimatedFeesUsdt, 1e-8)
        assertEquals(119.9, result.estimatedLossUsdt, 1e-8)
    }

    @Test fun isolatedLiquidationRequiresMaintenanceTierAndCrossIsOmitted() {
        val input = PositionRiskCalculator.Input(2_000.0, 10_000.0, 10.0, 100_000.0, 99_000.0,
            PositionRiskCalculator.Side.LONG, maintenanceMarginRate = 0.005, maintenanceAmountUsdt = 0.0)
        val isolated = PositionRiskCalculator.calculate(input)
        assertEquals(90_452.2613065, isolated.estimatedLiquidationPrice!!, 1e-5)
        val cross = PositionRiskCalculator.calculate(input.copy(marginMode = PositionRiskCalculator.MarginMode.CROSS))
        assertNull(cross.estimatedLiquidationPrice)
    }

    @Test fun isolatedLiquidationIsOmittedWhenEitherMaintenanceInputIsMissing() {
        val base = PositionRiskCalculator.Input(
            2_000.0, 10_000.0, 10.0, 100_000.0, 99_000.0,
            PositionRiskCalculator.Side.LONG,
        )
        val missingRate = PositionRiskCalculator.calculate(base.copy(maintenanceAmountUsdt = 0.0))
        val missingAmount = PositionRiskCalculator.calculate(base.copy(maintenanceMarginRate = 0.005))
        assertNull(missingRate.estimatedLiquidationPrice)
        assertNull(missingAmount.estimatedLiquidationPrice)
        assertEquals(
            "Não estimado: informe taxa e valor de manutenção do tier da exchange.",
            missingAmount.liquidationNote,
        )
    }

    @Test fun rejectsInvalidLeverageStopAndExchangeLimit() {
        val input = PositionRiskCalculator.Input(1_000.0, 1_000.0, 1.0, 100_000.0, 99_000.0,
            PositionRiskCalculator.Side.LONG)
        assertThrows(IllegalArgumentException::class.java) {
            PositionRiskCalculator.calculate(input.copy(leverage = 201.0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PositionRiskCalculator.calculate(input.copy(stopPrice = 101_000.0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PositionRiskCalculator.calculate(input.copy(leverage = 50.0, maxAllowedLeverage = 25.0))
        }
    }
}
