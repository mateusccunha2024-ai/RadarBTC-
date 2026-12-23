package com.cunhac.btcradar.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cunhac.btcradar.data.model.PriceBin
import com.cunhac.btcradar.domain.StopLossZones

/** Vermelho escuro (pouca liquidez estimada) até vermelho vivo (muita). */
fun heat(f: Float): Color = lerp(Q.HeatLow, Q.HeatHigh, f.coerceIn(0f, 1f))

private fun magnetReason(err: String?): String = when {
    err == null -> "Motivo desconhecido."
    err.contains("451") -> "A Binance recusou o acesso nesta região (HTTP 451). As outras abas não dependem disso."
    else -> err
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MagnetTab(m: MapModel) {
    val s by m.state.collectAsState()
    val stats = s.stats
    if (stats == null) {
        Section("Zonas ímã · mapa estimado de liquidações", if (compact) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(top = if (compact) 24.dp else 80.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (s.loading) {
                    T("Calculando o mapa a partir do histórico de posições…", Q.Text, 14, wrap = true, align = TextAlign.Center)
                    T("Leva alguns segundos: velas de 15 min + open interest dos últimos 5 dias.", Q.Muted, 12, modifier = Modifier.padding(top = 6.dp))
                } else {
                    T("Mapa indisponível no momento", Q.HeatHigh, 16, bold = true)
                    T(magnetReason(s.error), Q.Text, 12, wrap = true, align = TextAlign.Center, modifier = Modifier.padding(top = 10.dp).widthIn(max = 620.dp))
                    T("O mapa estimado usa velas e histórico de open interest da Binance (REST).", Q.Muted, 11, wrap = true,
                        align = TextAlign.Center, modifier = Modifier.padding(top = 6.dp).widthIn(max = 620.dp))
                    Box(Modifier.padding(top = 18.dp)) { OutlineButton("Tentar de novo", Q.HeatHigh) { m.start() } }
                }
            }
        }
        return
    }
    val price = stats.price
    var riskEntryMarker by remember { mutableStateOf<Double?>(null) }
    var riskStopMarker by remember { mutableStateOf<Double?>(null) }
    val visibleZones = if (s.showStopLoss) s.stopZones.filter { z ->
        (z.side == StopLossZones.Side.BUY_SIDE && s.showBuySide) || (z.side == StopLossZones.Side.SELL_SIDE && s.showSellSide)
    }.filter { z -> when (s.confidenceIndex) { 1 -> z.confidence != StopLossZones.Confidence.LOW; 2 -> z.confidence == StopLossZones.Confidence.HIGH; else -> true } } else emptyList()
    Panes(Modifier.fillMaxSize(), Pane(0.4f, null, "Mercado e zonas", 380.dp) { pm ->
        Column(pm, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Mercado (Binance perp)", Modifier.fillMaxWidth()) {
                Column {
                    KV("Preço", px(price))
                    KV("Variação 24h", pct(stats.change24hPct), if (stats.change24hPct >= 0) Q.Buy else Q.Sell)
                    KV("Funding", pct(stats.fundingRate * 100, 4))
                    KV("Open interest", btc(stats.openInterestBtc, 0))
                }
            }
            Section("Zonas de atração", Modifier.fillMaxWidth()) {
                Column {
                    if (s.magnets.isEmpty()) Empty("Nenhum aglomerado relevante nesta faixa", "Amplie a faixa para ±10%")
                    s.magnets.forEach { mg ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(if (mg.above) "▲" else "▼", Q.HeatHigh, 14, modifier = Modifier.width(20.dp))
                            Column(Modifier.weight(1f)) {
                                T(px(mg.bin.mid), Q.Text, 16, bold = true, monoFont = true)
                                T((if (mg.above) "acima" else "abaixo") + " · " + pct(mg.distancePct, 2) + " do preço", Q.Muted, 11)
                            }
                            T(btc(mg.bin.liqUsd / price, 1), Q.HeatHigh, 13, bold = true, monoFont = true)
                        }
                    }
                }
            }
            Section("Stop Loss provável", Modifier.fillMaxWidth()) {
                Column {
                    if (!s.showStopLoss || visibleZones.isEmpty()) Empty("Evidência insuficiente", "São zonas estimadas, não ordens Stop observadas.")
                    visibleZones.take(5).forEach { z ->
                        val buySide = z.side == StopLossZones.Side.BUY_SIDE
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(if (buySide) "▲" else "▼", if (buySide) Q.Sell else Q.Buy, 13, modifier = Modifier.width(18.dp))
                            Column(Modifier.weight(1f)) {
                                T("${px(z.low)}–${px(z.high)}", Q.Text, 13, bold = true, monoFont = true)
                                T("${z.confidence.name} · ${z.evidenceCount} evidências · ${(z.intensity * 100).toInt()}% intensidade · ${pct(z.distancePct, 2)} do preço", Q.Muted, 10)
                            }
                            T(pct(z.distancePct, 2), if (buySide) Q.Sell else Q.Buy, 11, monoFont = true)
                        }
                    }
                    if (s.showSweeps) s.sweeps.takeLast(2).forEach { event ->
                        val label = when (event.kind) {
                            StopLossZones.SweepKind.BUY_SIDE_SWEEP -> "Possível sweep BUY-SIDE"
                            StopLossZones.SweepKind.SELL_SIDE_SWEEP -> "Possível sweep SELL-SIDE"
                            StopLossZones.SweepKind.BREAKOUT_UNCONFIRMED -> "Rompimento sem confirmação"
                            StopLossZones.SweepKind.BREAKOUT_CONFIRMED -> "Rompimento com volume confirmado"
                        }
                            val confirmation = if (event.confirmedByVolume) "volume x" + "%.1f".format(event.volumeRatio) + " · fluxo não confirmado" else "volume/fluxo sem confirmação"
                            T(label + " · " + px(event.price) + " · " + confirmation, Q.Muted, 10, wrap = true)
                    }
                }
            }
            // Só com as notas (ⓘ) ligadas: sem elas o painel ficava só com o título.
            if (Look.footnotes) Section("Como ler", Modifier.fillMaxWidth()) {
                Footnote("Estimativa, como no CoinGlass: quando o open interest sobe, simulamos posições 10x/25x/50x/100x e marcamos onde seriam liquidadas; " +
                    "níveis que o preço já atravessou saem do mapa. Quanto mais vivo o vermelho, mais BTC estimado no nível. Liquidações reais ficam na aba Radar.")
            }
        }
    }, Pane(1f, 620.dp, "Mapa estimado", 480.dp) { m2 ->
        Section("Mapa de liquidações estimadas", m2) {
            Column {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chips("Período", listOf("15m", "1h", "4h"), s.intervalIndex) { m.setInterval(it) }
                    Column(Modifier.width(if (compact) 220.dp else 280.dp)) {
                        T("Faixa personalizada · ±${(s.rangePct * 100).toInt()}%", Q.Text, 11, bold = true)
                        T("${px(price * (1.0 - s.rangePct))} — ${px(price * (1.0 + s.rangePct))}", Q.Muted, 10, monoFont = true)
                        Slider(
                            value = s.rangePct.toFloat(),
                            onValueChange = { m.setRangePct(it.toDouble()) },
                            valueRange = 0.02f..0.30f,
                            steps = 27,
                        )
                    }
                    Chips("Stops", listOf("ON", "OFF"), if (s.showStopLoss) 0 else 1) { m.setStopLossVisible(it == 0) }
                    Chips("BUY-SIDE", listOf("ON", "OFF"), if (s.showBuySide) 0 else 1) { m.setBuySideVisible(it == 0) }
                    Chips("SELL-SIDE", listOf("ON", "OFF"), if (s.showSellSide) 0 else 1) { m.setSellSideVisible(it == 0) }
                    Chips("Sensibilidade", listOf("Baixa", "Normal", "Alta"), s.sensitivityIndex) { m.setSensitivity(it) }
                    Chips("Confiança", listOf("Todas", "Média+", "Alta"), s.confidenceIndex) { m.setConfidence(it) }
                    Chips("Sweeps", listOf("ON", "OFF"), if (s.showSweeps) 0 else 1) { m.setSweepsVisible(it == 0) }
                    T("BUY-SIDE acima: vermelho · SELL-SIDE abaixo: verde · stops estimados, não ordens confirmadas", Q.Muted, 10, wrap = true)
                    LegendSwatch(Q.HeatHigh, "Liq. estimadas (OI)")
                    LegendSwatch(Q.Sell, "BUY-SIDE estimado")
                    LegendSwatch(Q.Buy, "SELL-SIDE estimado")
                    LegendSwatch(Q.Sell.copy(alpha = 0.35f), "Ask visível")
                    LegendSwatch(Q.Buy.copy(alpha = 0.35f), "Bid visível")
                    T("Liquidações reais confirmadas: aba Radar. Fundo dos stops = intensidade estimada.", Q.Muted, 10, wrap = true)
                    T("menos", Q.Muted, 11)
                    Row { (0..5).forEach { Box(Modifier.width(18.dp).height(10.dp).background(heat(it / 5f))) } }
                    T("mais BTC estimado", Q.Muted, 11)
                    T("Book: " + s.booksOk.joinToString { it.label }, Q.Muted, 11)
                }
                PositionRiskPanel(marketPrice = price) { entry, stop ->
                    riskEntryMarker = entry
                    riskStopMarker = stop
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                    T("SL", Q.Muted, 10, modifier = Modifier.width(20.dp.f))
                    T("Preço", Q.Muted, 10, modifier = Modifier.width(96.dp.f))
                    T("Liquidações estimadas", Q.Muted, 10, modifier = Modifier.weight(1.4f))
                    T("BTC", Q.Muted, 10, modifier = Modifier.width(78.dp.f))
                    T("Paredes do livro", Q.Muted, 10, modifier = Modifier.weight(1f))
                    T("BTC", Q.Muted, 10, modifier = Modifier.width(70.dp.f))
                }
                MagnetLadder(s.bins, price, visibleZones, riskEntryMarker, riskStopMarker)
            }
        }
    })
}

@Composable
private fun LegendSwatch(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(9.dp).height(9.dp).background(color))
        Spacer(Modifier.width(5.dp))
        T(label, Q.Muted, 10)
    }
}

@Composable
private fun MagnetLadder(
    bins: List<PriceBin>, price: Double, zones: List<StopLossZones.Zone>,
    entryMarker: Double?, stopMarker: Double?,
) {
    val maxLiq = (bins.maxOfOrNull { it.liqUsd } ?: 0.0).coerceAtLeast(1.0)
    val maxBook = (bins.maxOfOrNull { it.bookUsd } ?: 0.0).coerceAtLeast(1.0)
    val current = bins.indexOfFirst { it.contains(price) }
    val list = rememberLazyListState()
    LaunchedEffect(current, bins.size) { if (current > 14) list.scrollToItem(current - 14) }
    LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
        items(bins, key = { it.low }) { b ->
            val now = b.contains(price)
            val isStop = stopMarker?.let { b.contains(it) } == true
            val isEntry = entryMarker?.let { b.contains(it) } == true
            val stopZone = zones.firstOrNull { b.mid >= it.low && b.mid <= it.high }
            val f = (b.liqUsd / maxLiq).toFloat()
            val zoneBackground = stopZone?.let { zone ->
                val color = if (zone.side == StopLossZones.Side.BUY_SIDE) Q.Sell else Q.Buy
                color.copy(alpha = 0.08f + 0.22f * zone.intensity.toFloat().coerceIn(0f, 1f))
            } ?: if (now) Q.Panel2 else Q.Panel
            val rowBackground = when {
                isStop -> Q.Sell.copy(alpha = 0.22f)
                isEntry -> Q.Accent.copy(alpha = 0.16f)
                else -> zoneBackground
            }
            Row(Modifier.fillMaxWidth().height(20.dp).background(rowBackground), verticalAlignment = Alignment.CenterVertically) {
                val marker = when { isStop -> "SL"; isEntry -> "EN"; stopZone != null -> "●"; else -> "" }
                val markerColor = when { isStop -> Q.Sell; isEntry -> Q.Accent; stopZone?.side == StopLossZones.Side.BUY_SIDE -> Q.Sell; else -> Q.Buy }
                T(marker, markerColor, 9, bold = isStop || isEntry, modifier = Modifier.width(20.dp.f))
                T((if (now) "▶ " else "") + px(b.low), if (now) Q.Accent else Q.Muted, 11, monoFont = true, modifier = Modifier.width(96.dp.f))
                Box(Modifier.weight(1.4f).fillMaxHeight().padding(vertical = 2.dp)) {
                    if (f > 0.004f) Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(heat(0.15f + 0.85f * f)))
                }
                T(if (b.liqUsd > 0) num(b.liqUsd / price, 1) else "·", if (f > 0.5f) Q.HeatHigh else Q.Muted, 11, monoFont = true,
                    modifier = Modifier.width(78.dp.f).padding(start = 6.dp))
                Box(Modifier.weight(1f).fillMaxHeight().padding(vertical = 5.dp)) {
                    val fb = (b.bookUsd / maxBook).toFloat()
                    if (fb > 0.004f) Box(Modifier.fillMaxHeight().fillMaxWidth(fb).background(Q.Sell.copy(alpha = 0.35f)))
                }
                T(if (b.bookUsd > 0) num(b.bookUsd / price, 1) else "·", Q.Muted, 11, monoFont = true, modifier = Modifier.width(70.dp.f).padding(start = 6.dp))
            }
        }
    }
}