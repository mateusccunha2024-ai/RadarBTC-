package com.cunhac.btcradar.domain

import kotlin.math.abs

/** Pure simulation math. Notional is exposure; leverage changes initial margin, not PnL. */
object PositionRiskCalculator {
    enum class Side { LONG, SHORT }
    enum class MarginMode { ISOLATED, CROSS }

    data class Input(
        val capitalUsdt: Double,
        val positionNotionalUsdt: Double,
        val leverage: Double,
        val entryPrice: Double,
        val stopPrice: Double,
        val side: Side,
        val marginMode: MarginMode = MarginMode.ISOLATED,
        /** Fee per execution side; 0.0005 = 0.05%. Zero means not supplied. */
        val feeRate: Double = 0.0,
        /** Exchange/contract-tier maintenance margin rate, if known. */
        val maintenanceMarginRate: Double? = null,
        val maintenanceAmountUsdt: Double? = null,
        val takeProfitPrice: Double? = null,
        /** Verified maximum for the selected exchange and contract, if known. */
        val maxAllowedLeverage: Double? = null,
    )

    data class Result(
        val quantityBtc: Double,
        val exposureUsdt: Double,
        val estimatedInitialMarginUsdt: Double,
        val stopDistanceUsdt: Double,
        val stopDistancePct: Double,
        val grossLossUsdt: Double,
        val estimatedFeesUsdt: Double,
        val estimatedLossUsdt: Double,
        val lossPctOfCapital: Double,
        val rewardRiskRatio: Double?,
        val estimatedLiquidationPrice: Double?,
        val liquidationNote: String,
    )

    fun calculate(input: Input): Result {
        positive(input.capitalUsdt, "capitalUsdt")
        positive(input.positionNotionalUsdt, "positionNotionalUsdt")
        positive(input.entryPrice, "entryPrice")
        positive(input.stopPrice, "stopPrice")
        require(input.leverage.isFinite() && input.leverage in 1.0..200.0) {
            "A alavancagem deve estar entre 1x e 200x."
        }
        input.maxAllowedLeverage?.let {
            require(it.isFinite() && it > 0.0) { "Limite de alavancagem inválido." }
            require(input.leverage <= it) { "Alavancagem acima do limite informado para esta exchange/contrato." }
        }
        require(input.feeRate.isFinite() && input.feeRate in 0.0..0.05) { "Taxa inválida." }
        input.maintenanceMarginRate?.let {
            require(it.isFinite() && it in 0.0..0.2) { "Taxa de manutenção inválida." }
        }
        input.maintenanceAmountUsdt?.let {
            require(it.isFinite() && it >= 0.0) { "Valor de manutenção inválido." }
        }
        val validStop = when (input.side) {
            Side.LONG -> input.stopPrice < input.entryPrice
            Side.SHORT -> input.stopPrice > input.entryPrice
        }
        require(validStop) { "O Stop Loss está no lado incorreto para a direção selecionada." }

        input.takeProfitPrice?.let { target ->
            positive(target, "takeProfitPrice")
            val validTarget = when (input.side) {
                Side.LONG -> target > input.entryPrice
                Side.SHORT -> target < input.entryPrice
            }
            require(validTarget) { "O preço-alvo está no lado incorreto para a direção selecionada." }
        }

        val quantity = input.positionNotionalUsdt / input.entryPrice
        val stopDistance = abs(input.entryPrice - input.stopPrice)
        val stopPct = stopDistance / input.entryPrice * 100.0
        val grossLoss = quantity * stopDistance
        val exitNotional = quantity * input.stopPrice
        val fees = (input.positionNotionalUsdt + exitNotional) * input.feeRate
        val totalLoss = grossLoss + fees
        val rewardRisk = input.takeProfitPrice?.let {
            quantity * abs(it - input.entryPrice) / grossLoss
        }

        // Cross liquidation depends on wallet equity, other positions, funding and account-wide tiers.
        // It is intentionally omitted rather than approximated from incomplete isolated-position data.
        val maintenanceRate = input.maintenanceMarginRate
        val maintenanceAmount = input.maintenanceAmountUsdt
        val liquidation = if (input.marginMode == MarginMode.ISOLATED &&
            maintenanceRate != null && maintenanceAmount != null) {
            val mmr = maintenanceRate
            when (input.side) {
                Side.LONG -> (input.entryPrice * quantity -
                    input.positionNotionalUsdt / input.leverage + maintenanceAmount) /
                    (quantity * (1.0 - mmr))
                Side.SHORT -> (input.entryPrice * quantity +
                    input.positionNotionalUsdt / input.leverage - maintenanceAmount) /
                    (quantity * (1.0 + mmr))
            }.takeIf { it.isFinite() && it > 0.0 }
        } else null

        return Result(
            quantityBtc = quantity,
            exposureUsdt = input.positionNotionalUsdt,
            estimatedInitialMarginUsdt = input.positionNotionalUsdt / input.leverage,
            stopDistanceUsdt = stopDistance,
            stopDistancePct = stopPct,
            grossLossUsdt = grossLoss,
            estimatedFeesUsdt = fees,
            estimatedLossUsdt = totalLoss,
            lossPctOfCapital = totalLoss / input.capitalUsdt * 100.0,
            rewardRiskRatio = rewardRisk,
            estimatedLiquidationPrice = liquidation,
            liquidationNote = when {
                input.marginMode == MarginMode.CROSS -> "Não estimado: margem cruzada depende do saldo e das demais posições."
                input.maintenanceMarginRate == null || input.maintenanceAmountUsdt == null ->
                    "Não estimado: informe taxa e valor de manutenção do tier da exchange."
                liquidation == null -> "Não disponível: parâmetros de manutenção insuficientes."
                else -> "Estimativa isolada; não substitui a fórmula/tier oficial da exchange."
            },
        )
    }

    private fun positive(value: Double, field: String) {
        require(value.isFinite() && value > 0.0) { "$field deve ser positivo e finito." }
    }
}
