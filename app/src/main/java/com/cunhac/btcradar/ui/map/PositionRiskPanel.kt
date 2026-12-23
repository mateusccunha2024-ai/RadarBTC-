package com.cunhac.btcradar.ui.map

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cunhac.btcradar.domain.PositionRiskCalculator
import com.cunhac.btcradar.ui.components.Chips
import com.cunhac.btcradar.ui.components.Label
import com.cunhac.btcradar.ui.components.fmtUsd
import com.cunhac.btcradar.ui.theme.C
import java.util.Locale

@Composable
fun PositionRiskPanel(
    marketPrice: Double,
    onMarkersChanged: (entryPrice: Double?, stopPrice: Double?) -> Unit,
) {
    val leverages = listOf(1, 2, 3, 5, 10, 20, 25, 50, 75, 100, 125, 150, 200)
    var expanded by remember { mutableStateOf(false) }
    var leverageIndex by remember { mutableStateOf(4) }
    var sideIndex by remember { mutableStateOf(0) }
    var marginIndex by remember { mutableStateOf(0) }
    var capital by remember { mutableStateOf("") }
    var notional by remember { mutableStateOf("") }
    var entry by remember { mutableStateOf("") }
    var entryManuallyEdited by remember { mutableStateOf(false) }
    var stop by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var feePct by remember { mutableStateOf("") }
    var maintenancePct by remember { mutableStateOf("") }
    var maintenanceAmount by remember { mutableStateOf("") }

    fun parse(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()
    val capitalValue = parse(capital)
    val notionalValue = parse(notional)
    val entryValue = parse(entry)
    val stopValue = parse(stop)
    val targetValue = parse(target)
    val feeValue = parse(feePct)
    val mmrValue = parse(maintenancePct)
    val maintenanceValue = parse(maintenanceAmount)
    val malformedRequired = (capital.isNotBlank() && capitalValue == null) ||
        (notional.isNotBlank() && notionalValue == null) ||
        (entry.isNotBlank() && entryValue == null) ||
        (stop.isNotBlank() && stopValue == null)
    val malformedOptional = (feePct.isNotBlank() && feeValue == null) ||
        (target.isNotBlank() && targetValue == null) ||
        (maintenancePct.isNotBlank() && mmrValue == null) ||
        (maintenanceAmount.isNotBlank() && maintenanceValue == null)
    val inputError = when {
        malformedRequired -> "Capital, exposição, entrada e Stop Loss precisam conter números válidos."
        malformedOptional -> "Há um campo opcional com número inválido. Confira taxa, alvo e parâmetros de manutenção."
        else -> null
    }
    val maintenancePairIncomplete = marginIndex == 0 &&
        (maintenancePct.isNotBlank() != maintenanceAmount.isNotBlank())

    LaunchedEffect(marketPrice, entryManuallyEdited) {
        if (!entryManuallyEdited && marketPrice.isFinite() && marketPrice > 0.0) {
            entry = String.format(Locale.US, "%.2f", marketPrice)
        }
    }
    LaunchedEffect(entryValue, stopValue) { onMarkersChanged(entryValue, stopValue) }

    val ready = inputError == null && capitalValue != null && notionalValue != null &&
        entryValue != null && stopValue != null
    val attempt = if (ready) runCatching {
        PositionRiskCalculator.calculate(
            PositionRiskCalculator.Input(
                capitalUsdt = requireNotNull(capitalValue),
                positionNotionalUsdt = requireNotNull(notionalValue),
                leverage = leverages[leverageIndex].toDouble(),
                entryPrice = requireNotNull(entryValue),
                stopPrice = requireNotNull(stopValue),
                side = if (sideIndex == 0) PositionRiskCalculator.Side.LONG else PositionRiskCalculator.Side.SHORT,
                marginMode = if (marginIndex == 0) PositionRiskCalculator.MarginMode.ISOLATED else PositionRiskCalculator.MarginMode.CROSS,
                feeRate = (feeValue ?: 0.0) / 100.0,
                maintenanceMarginRate = mmrValue?.div(100.0),
                maintenanceAmountUsdt = maintenanceValue,
                takeProfitPrice = targetValue,
            )
        )
    } else null
    val result = attempt?.getOrNull()
    val error = attempt?.exceptionOrNull()?.message

    Column(
        Modifier.fillMaxWidth().background(C.Surface, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Label("Simulador de risco · sem ordens reais")
        Button(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
            Text(if (expanded) "Fechar simulador" else "Configurar Stop Loss e alavancagem")
        }
        if (expanded) {
            Chips(listOf("LONG", "SHORT"), sideIndex) { sideIndex = it }
            Chips(listOf("Isolada", "Cruzada"), marginIndex) { marginIndex = it }
            Text("Alavancagem", color = C.Muted, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Chips(leverages.map { "${it}x" }, leverageIndex) { leverageIndex = it }
            }
            RiskField("Capital (USDT)", capital, { capital = it })
            RiskField("Exposição / posição (USDT)", notional, { notional = it })
            RiskField("Preço de entrada", entry, { entry = it; entryManuallyEdited = true })
            RiskField("Preço do Stop Loss", stop, { stop = it })
            RiskField("Alvo (opcional)", target, { target = it })
            RiskField("Taxa por lado (%) · vazio = 0", feePct, { feePct = it })
            RiskField("Margem de manutenção (%)", maintenancePct, { maintenancePct = it })
            RiskField("Valor de manutenção (USDT)", maintenanceAmount, { maintenanceAmount = it })
            if (inputError != null) Text(inputError, color = C.Down, fontSize = 12.sp)
            if (error != null) Text(error, color = C.Down, fontSize = 12.sp)
            if (maintenancePairIncomplete) Text(
                "Para estimar a liquidação isolada, preencha a taxa e o valor de manutenção do mesmo tier. Com apenas um dos campos, a liquidação não será estimada.",
                color = C.Muted, fontSize = 10.sp,
            )
            if (result != null) {
                Spacer(Modifier.height(4.dp))
                Label("Resultado estimado")
                RiskResult("Quantidade", String.format(Locale.US, "%.6f BTC", result.quantityBtc))
                RiskResult("Exposição", fmtUsd(result.exposureUsdt))
                RiskResult("Margem inicial", fmtUsd(result.estimatedInitialMarginUsdt))
                RiskResult("Distância do stop", String.format(Locale.US, "%.2f%%", result.stopDistancePct))
                RiskResult("Perda bruta", fmtUsd(result.grossLossUsdt))
                RiskResult("Taxas estimadas", fmtUsd(result.estimatedFeesUsdt))
                RiskResult("Perda total estimada", fmtUsd(result.estimatedLossUsdt))
                RiskResult("% do capital", String.format(Locale.US, "%.2f%%", result.lossPctOfCapital))
                result.rewardRiskRatio?.let { RiskResult("Risco / retorno", String.format(Locale.US, "1 : %.2f", it)) }
                result.estimatedLiquidationPrice?.let { RiskResult("Liquidação estimada", fmtUsd(it)) }
                Text(result.liquidationNote, color = C.Muted, fontSize = 10.sp)
            } else if (error == null && inputError == null) {
                Text("Informe capital, exposição, entrada e stop para calcular.", color = C.Muted, fontSize = 11.sp)
            }
            Text("A alavancagem altera a margem estimada, não o prejuízo de uma exposição fixa. Liquidação cruzada depende do saldo e das demais posições; não é estimada aqui.",
                color = C.Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun RiskField(label: String, value: String, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RiskResult(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = C.Muted, fontSize = 11.sp)
        Text(value, color = C.Text, fontSize = 12.sp)
    }
}
