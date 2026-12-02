package com.cunhac.btcradar.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cunhac.btcradar.domain.PositionRiskCalculator

/**
 * Simulador local de risco do Liquidity Map.
 * Não envia ordens, não altera posições e não presume limites de alavancagem da corretora.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PositionRiskPanel(
    marketPrice: Double,
    onMarkersChanged: (entryPrice: Double?, stopPrice: Double?) -> Unit,
) {
    val leverageOptions = listOf(1, 2, 3, 5, 10, 20, 25, 50, 75, 100, 125, 150, 200)
    var expanded by remember { mutableStateOf(false) }
    var leverageIndex by remember { mutableStateOf(4) }
    var sideIndex by remember { mutableStateOf(0) }
    var marginIndex by remember { mutableStateOf(0) }

    var capital by remember { mutableStateOf<Double?>(null) }
    var notional by remember { mutableStateOf<Double?>(null) }
    var entry by remember { mutableStateOf<Double?>(marketPrice) }
    var stop by remember { mutableStateOf<Double?>(null) }
    var target by remember { mutableStateOf<Double?>(null) }
    var feePct by remember { mutableStateOf<Double?>(null) }
    var maintenancePct by remember { mutableStateOf<Double?>(null) }
    var maintenanceAmount by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(entry, stop) { onMarkersChanged(entry, stop) }

    val side = if (sideIndex == 0) PositionRiskCalculator.Side.LONG else PositionRiskCalculator.Side.SHORT
    val marginMode = if (marginIndex == 0) PositionRiskCalculator.MarginMode.ISOLATED else PositionRiskCalculator.MarginMode.CROSS
    val ready = capital != null && notional != null && stop != null && entry?.let { it.isFinite() && it > 0.0 } == true
    val calculation = if (ready) runCatching {
        PositionRiskCalculator.calculate(
            PositionRiskCalculator.Input(
                capitalUsdt = requireNotNull(capital),
                positionNotionalUsdt = requireNotNull(notional),
                leverage = leverageOptions[leverageIndex].toDouble(),
                entryPrice = requireNotNull(entry),
                stopPrice = requireNotNull(stop),
                side = side,
                marginMode = marginMode,
                feeRate = (feePct ?: 0.0) / 100.0,
                maintenanceMarginRate = if (maintenanceAmount != null) maintenancePct?.div(100.0) else null,
                maintenanceAmountUsdt = maintenanceAmount ?: 0.0,
                takeProfitPrice = target,
            )
        )
    } else null

    Section("Position risk · simulador", Modifier) {
        OutlineButton(if (expanded) "Fechar simulador" else "Abrir simulador de risco", color = Q.Accent) { expanded = !expanded }
        if (expanded) Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            T("SIMULAÇÃO · NÃO ENVIA ORDENS · ALAVANCAGEM MÁXIMA DESTE CONTROLE: 200X", Q.Accent, 10, bold = true, wrap = true)
            Chips("Direção", listOf("LONG", "SHORT"), sideIndex) { sideIndex = it }
            Chips("Alavancagem", leverageOptions.map { "${it}x" }, leverageIndex) { leverageIndex = it }
            Chips("Margem", listOf("Isolada", "Cruzada"), marginIndex) { marginIndex = it }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                NumField("Capital USDT", capital, 88.dp) { capital = it }
                NumField("Exposição USDT", notional, 88.dp) { notional = it }
                NumField("Entrada", entry, 100.dp) { entry = it }
                NumField("Stop", stop, 100.dp) { stop = it }
                NumField("Alvo (opcional)", target, 100.dp) { target = it }
                NumField("Taxa por lado %", feePct, 76.dp) { feePct = it }
                NumField("Manutenção %", maintenancePct, 76.dp) { maintenancePct = it }
                NumField("Valor manutenção", maintenanceAmount, 88.dp) { maintenanceAmount = it }
            }
            T("Limite real de alavancagem varia por contrato. Taxa por lado em branco = 0% (não incluída). A liquidação isolada só é estimada com taxa e valor de manutenção preenchidos; informe dados oficiais do tier.", Q.Muted, 10, wrap = true)

            when {
                !ready -> T("Informe capital, exposição e preço de Stop para calcular o risco. A entrada começa no preço atual e pode ser editada.", Q.Muted, 11, wrap = true)
                calculation != null && calculation.isFailure -> T(calculation.exceptionOrNull()?.message ?: "Parâmetros inválidos.", Q.Sell, 11, wrap = true)
                calculation != null && calculation.isSuccess -> {
                    val result = calculation.getOrThrow()
                    KV("Quantidade", "${num(result.quantityBtc, 5)} BTC")
                    KV("Exposição", "${num(result.exposureUsdt, 2)} USDT")
                    KV("Margem inicial estimada", "${num(result.estimatedInitialMarginUsdt, 2)} USDT")
                    KV("Distância do stop", "${num(result.stopDistanceUsdt, 2)} USDT · ${pct(result.stopDistancePct, 2)}")
                    KV("Perda bruta", "${num(result.grossLossUsdt, 2)} USDT", Q.Sell)
                    KV("Taxas estimadas", "${num(result.estimatedFeesUsdt, 2)} USDT")
                    KV("Perda total estimada", "${num(result.estimatedLossUsdt, 2)} USDT", Q.Sell)
                    KV("Perda / capital", pct(result.lossPctOfCapital, 2), Q.Sell)
                    KV("Risco / retorno", result.rewardRiskRatio?.let { "${num(it, 2)}R" } ?: "—")
                    KV("Liquidação estimada", result.estimatedLiquidationPrice?.let { px(it) } ?: "Não calculada")
                    T(result.liquidationNote, Q.Muted, 10, wrap = true)
                }
            }
        } else {
            T("Simule tamanho, alavancagem, entrada e Stop sem enviar ordens. Os níveis EN/SL aparecem na escada de preços.", Q.Muted, 10, wrap = true)
        }
    }
}