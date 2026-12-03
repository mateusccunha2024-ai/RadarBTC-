package com.cunhac.btcradar.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cunhac.btcradar.data.model.PriceBin
import com.cunhac.btcradar.domain.StopLossZones
import com.cunhac.btcradar.ui.components.Chips
import com.cunhac.btcradar.ui.components.Label
import com.cunhac.btcradar.ui.components.LoadingOrError
import com.cunhac.btcradar.ui.components.Stat
import com.cunhac.btcradar.ui.components.fmtPct
import com.cunhac.btcradar.ui.components.fmtPrice
import com.cunhac.btcradar.ui.components.fmtUsd
import com.cunhac.btcradar.ui.theme.C
import com.cunhac.btcradar.ui.theme.Mono

@Composable
fun MapScreen(vm: MapViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val stats = s.stats
    var riskEntryMarker by remember { mutableStateOf<Double?>(null) }
    var riskStopMarker by remember { mutableStateOf<Double?>(null) }
    val mapStopZones = if (s.showStopLoss) s.stopZones.filter { z ->
        (z.side == StopLossZones.Side.BUY_SIDE && s.showBuySide) || (z.side == StopLossZones.Side.SELL_SIDE && s.showSellSide)
    }.filter { z -> when (s.confidenceIndex) { 1 -> z.confidence != StopLossZones.Confidence.LOW; 2 -> z.confidence == StopLossZones.Confidence.HIGH; else -> true } } else emptyList()
    if (stats == null) { LoadingOrError(s.loading, s.error) { vm.start() }; return }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Label("BTC/USDT perpétuo")
        Row(verticalAlignment = Alignment.Bottom) {
            Text(fmtPrice(stats.price), color = C.Text, fontSize = 30.sp)
            Spacer(Modifier.width(8.dp))
            Text(fmtPct(stats.change24hPct), color = if (stats.change24hPct >= 0) C.Up else C.Down, fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 5.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Stat("Funding", fmtPct(stats.fundingRate * 100, 4), if (stats.fundingRate >= 0) C.Up else C.Down)
            Stat("OI Binance", fmtUsd(stats.openInterestBtc * stats.price))
        }

        Spacer(Modifier.height(12.dp))
        Label("Zonas de atração · liquidações estimadas")
        s.magnets.forEach { m ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (m.above) "▲ ${fmtPrice(m.bin.mid)}" else "▼ ${fmtPrice(m.bin.mid)}",
                    color = if (m.above) C.Up else C.Down, style = Mono, fontSize = 13.sp)
                Text("${fmtPct(m.distancePct, 1)} · ${fmtUsd(m.bin.liqUsd)}", color = C.Muted, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        PositionRiskPanel(marketPrice = stats.price) { entry, stop ->
            riskEntryMarker = entry
            riskStopMarker = stop
        }
        Label("Período de análise")
        Chips(listOf("15m", "1h", "4h"), s.intervalIndex) { vm.setInterval(it) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()) {
            Label("Stop Loss provável · estimativa")
            Text(if (s.showStopLoss) "ATIVO" else "OCULTO", color = C.Muted, fontSize = 10.sp)
        }
        Text("BUY-SIDE acima: vermelho · SELL-SIDE abaixo: verde · stops estimados, não ordens confirmadas", color = C.Muted, fontSize = 10.sp)
        Chips(listOf("Stop Loss ON", "Stop Loss OFF"), if (s.showStopLoss) 0 else 1) {
            vm.setStopLossVisible(it == 0)
        }
        if (s.showStopLoss) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chips(listOf("BUY-SIDE ON", "BUY-SIDE OFF"), if (s.showBuySide) 0 else 1) {
                    vm.setBuySideVisible(it == 0)
                }
                Chips(listOf("SELL-SIDE ON", "SELL-SIDE OFF"), if (s.showSellSide) 0 else 1) {
                    vm.setSellSideVisible(it == 0)
                }
            }
            Chips(listOf("Sensibilidade baixa", "Normal", "Alta"), s.sensitivityIndex) { vm.setSensitivity(it) }
            Spacer(Modifier.height(4.dp))
            Chips(listOf("Confiança: todas", "Média+", "Alta"), s.confidenceIndex) { vm.setConfidence(it) }
            Chips(listOf("Sweeps ON", "Sweeps OFF"), if (s.showSweeps) 0 else 1) { vm.setSweepsVisible(it == 0) }
            val visibleZones = s.stopZones.filter {
                (it.side == StopLossZones.Side.BUY_SIDE && s.showBuySide) ||
                    (it.side == StopLossZones.Side.SELL_SIDE && s.showSellSide)
            }.filter { z -> when (s.confidenceIndex) { 1 -> z.confidence != StopLossZones.Confidence.LOW; 2 -> z.confidence == StopLossZones.Confidence.HIGH; else -> true } }.take(4)
            if (visibleZones.isEmpty()) {
                Text("Evidência insuficiente nesta faixa de preço.", color = C.Muted, fontSize = 11.sp)
            } else visibleZones.forEach { z ->
                val above = z.side == StopLossZones.Side.BUY_SIDE
                val color = if (above) C.Down else C.Up
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text((if (above) "BUY-SIDE" else "SELL-SIDE") + "  ${fmtPrice(z.low)}–${fmtPrice(z.high)}",
                            color = color, style = Mono, fontSize = 11.sp)
                        Text("${z.confidence.name} · ${z.evidenceCount} evidências · ${(z.intensity * 100).toInt()}% intensidade",
                            color = C.Muted, fontSize = 10.sp)
                    }
                    Text(fmtPct(z.distancePct, 2), color = color, fontSize = 11.sp)
                }
            }
            if (s.showSweeps) s.sweeps.takeLast(2).forEach { e ->
                val label = when (e.kind) {
                    StopLossZones.SweepKind.BUY_SIDE_SWEEP -> "Possível sweep BUY-SIDE"
                    StopLossZones.SweepKind.SELL_SIDE_SWEEP -> "Possível sweep SELL-SIDE"
                    StopLossZones.SweepKind.BREAKOUT_UNCONFIRMED -> "Rompimento sem confirmação"
                    StopLossZones.SweepKind.BREAKOUT_CONFIRMED -> "Rompimento com volume confirmado"
                }
                    val confirmation = if (e.confirmedByVolume) "volume x" + "%.1f".format(e.volumeRatio) + " · fluxo não confirmado" else "volume/fluxo sem confirmação"
                    Text(label + " · " + fmtPrice(e.price) + " · " + confirmation, color = C.Muted, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        Label("Faixa de preço personalizada")
        Text("${fmtPrice(stats.price * (1.0 - s.rangePct))} — ${fmtPrice(stats.price * (1.0 + s.rangePct))}",
            color = C.Text, style = Mono, fontSize = 13.sp)
        Slider(
            value = s.rangePct.toFloat(),
            onValueChange = { vm.setRangePct(it.toDouble()) },
            valueRange = 0.02f..0.30f,
            steps = 27,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("±${(s.rangePct * 100).toInt()}% do preço atual · ajuste de 1% até ±30%",
            color = C.Muted, fontSize = 10.sp)
        Spacer(Modifier.height(8.dp))
        Row {
            Text("SL", color = C.Muted, fontSize = 11.sp, modifier = Modifier.width(24.dp))
            Text("Preço", color = C.Muted, fontSize = 11.sp, modifier = Modifier.width(64.dp))
            Text("Liquidações est.", color = C.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("Book (${s.booksOk.joinToString { it.label }})", color = C.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
        }
        Ladder(s.bins, stats.price, mapStopZones, riskEntryMarker, riskStopMarker)
    }
}

@Composable
private fun Ladder(bins: List<PriceBin>, price: Double, zones: List<StopLossZones.Zone>, entryPrice: Double?, stopPrice: Double?) {
    val maxLiq = (bins.maxOfOrNull { it.liqUsd } ?: 0.0).coerceAtLeast(1.0)
    val maxBook = (bins.maxOfOrNull { it.bookUsd } ?: 0.0).coerceAtLeast(1.0)
    Column(Modifier.fillMaxWidth()) {
        bins.forEach { b ->
            val isNow = b.contains(price)
            val stopZone = zones.firstOrNull { b.mid >= it.low && b.mid <= it.high }
            val isStop = stopPrice?.let { b.contains(it) } == true
            val isEntry = entryPrice?.let { b.contains(it) } == true
            Row(
                Modifier.fillMaxWidth().height(18.dp).background(if (isNow) C.Line else C.Bg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(when { isStop -> "SL"; isEntry -> "EN"; stopZone != null -> "●"; else -> "" },
                    color = when { isStop -> C.Down; isEntry -> C.Accent; stopZone?.side == StopLossZones.Side.BUY_SIDE -> C.Down; else -> C.Up },
                    fontSize = 9.sp, modifier = Modifier.width(24.dp))
                Text(fmtPrice(b.low), style = Mono, fontSize = 11.sp,
                    color = if (isNow) C.Accent else C.Muted, modifier = Modifier.width(64.dp))
                Bar((b.liqUsd / maxLiq).toFloat(), if (b.low >= price) C.Up else C.Down, Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Bar((b.bookUsd / maxBook).toFloat(), if (b.askUsd >= b.bidUsd) C.Up.copy(alpha = .45f) else C.Down.copy(alpha = .45f), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color, modifier: Modifier) {
    Box(modifier.fillMaxHeight().padding(vertical = 3.dp)) {
        if (fraction > 0.005f) Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(color))
    }
}
