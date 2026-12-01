package com.cunhac.btcradar.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cunhac.btcradar.engine.CORE_VENUES
import com.cunhac.btcradar.engine.LiqSide
import kotlin.math.abs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Resumo mobile de leitura: consome snapshots do Hub e do MapModel existentes.
 * Não abre conexões, não altera modelos e não estima posições individuais.
 */
@Composable
fun MobileDashboard(ctx: AppContext, s: TerminalState, onOpenJarvis: () -> Unit) {
    val mapState by ctx.map.state.collectAsState()
    val flow = s.flowAll.firstOrNull { it.windowMs == 60_000L }
    val validBooks = s.books.values.filter { it.valid }
    val bidBtc = validBooks.sumOf { book -> book.bids.sumOf { it.qtyBtc } }
    val askBtc = validBooks.sumOf { book -> book.asks.sumOf { it.qtyBtc } }
    val depth = bidBtc + askBtc
    val bookImbalance = if (depth > 0.0) (bidBtc - askBtc) / depth else 0.0
    val flowColor = when {
        flow == null || flow.volumeBtc <= 0.0 -> Q.Muted
        flow.imbalance > 0.03 -> Q.Buy
        flow.imbalance < -0.03 -> Q.Sell
        else -> Q.Warn
    }
    val flowLabel = when {
        flow == null || flow.volumeBtc <= 0.0 -> "Aguardando execuções"
        flow.imbalance > 0.03 -> "Pressão compradora"
        flow.imbalance < -0.03 -> "Pressão vendedora"
        else -> "Fluxo equilibrado"
    }
    val liqSnapshot = remember(s.tick / 4) {
        ctx.hub.liqs.totals(3_600_000L) to ctx.hub.liqs.top(3_600_000L, null, 3)
    }
    val liqTotals = liqSnapshot.first
    val topLiquidations = liqSnapshot.second
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val change24h = mapState.stats?.change24hPct
    val nearestMagnets = mapState.magnets.sortedBy { abs(it.distancePct) }.take(2)

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Section("Mercado · BTC/USDT") {
            Column {
                T("PREÇO AO VIVO", Q.Muted, 10, bold = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(s.price?.let { px(it) } ?: "—", Q.Text, 28, bold = true, monoFont = true)
                    Spacer(Modifier.width(8.dp))
                    if (change24h != null) {
                        T(pct(change24h), if (change24h >= 0.0) Q.Buy else Q.Sell, 13, bold = true, monoFont = true,
                            modifier = Modifier.padding(bottom = 4.dp))
                    } else {
                        T("24h —", Q.Muted, 11, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        T("EXCHANGES AO VIVO", Q.Muted, 9, bold = true)
                        T("${s.liveCount()}/${CORE_VENUES.size}", if (s.liveCount() == CORE_VENUES.size) Q.Buy else Q.Warn, 16, bold = true, monoFont = true)
                    }
                    Column(Modifier.weight(1f)) {
                        T("MENSAGENS / SEG.", Q.Muted, 9, bold = true)
                        T(num(s.msgsPerSec, 0), Q.Text, 16, bold = true, monoFont = true)
                    }
                    Column(Modifier.weight(1f)) {
                        T("TRADES RECEBIDOS", Q.Muted, 9, bold = true)
                        T(num(s.tradesTotal.toDouble(), 0), Q.Text, 16, bold = true, monoFont = true)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Fluxo agressor · 1 min", Modifier.weight(1f)) {
                Column {
                    T(flowLabel, flowColor, 13, bold = true, wrap = true)
                    Spacer(Modifier.height(4.dp))
                    T(if (flow != null) "${num(flow.volumeBtc, 3)} BTC" else "—", Q.Text, 17, bold = true, monoFont = true)
                    T("Delta: ${if (flow != null) num(flow.deltaBtc, 3) + " BTC" else "—"}", flowColor, 11, monoFont = true)
                    T("Desequilíbrio: ${if (flow != null) pct(flow.imbalance * 100, 1) else "—"}", Q.Muted, 10)
                }
            }
            Section("Livro consolidado", Modifier.weight(1f)) {
                Column {
                    T("BID · COMPRA", Q.Buy, 10, bold = true)
                    T("${num(bidBtc, 2)} BTC", Q.Text, 15, bold = true, monoFont = true)
                    T("ASK · VENDA", Q.Sell, 10, bold = true, modifier = Modifier.padding(top = 5.dp))
                    T("${num(askBtc, 2)} BTC", Q.Text, 15, bold = true, monoFont = true)
                    T("Imbalance: ${pct(bookImbalance * 100, 1)}", if (depth <= 0.0) Q.Muted else if (bookImbalance >= 0) Q.Buy else Q.Sell, 10)
                    T("${validBooks.size} livros válidos", Q.Muted, 9)
                }
            }
        }

        Section("Zonas de liquidez · estimativas do mapa") {
            Column {
                if (nearestMagnets.isEmpty()) {
                    T("Aguardando candles, open interest e livros válidos para formar as zonas.", Q.Muted, 11, wrap = true)
                } else {
                    nearestMagnets.forEach { m ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            T((if (m.above) "▲ " else "▼ ") + px(m.bin.mid),
                                if (m.above) Q.Sell else Q.Buy, 12, bold = true, monoFont = true)
                            T("${pct(m.distancePct, 2)} · ${num(m.bin.bookUsd / (s.price ?: 1.0), 3)} BTC eq.",
                                Q.Muted, 10, monoFont = true, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                T("Zonas calculadas; não representam ordens confirmadas nem stops individuais.", Q.Muted, 9, wrap = true)
            }
        }

        Section("Liquidações reais · última hora") {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        T("LONGS", Q.LiqLong, 10, bold = true)
                        T("${num(liqTotals.longBtc, 3)} BTC", Q.Text, 14, bold = true, monoFont = true)
                        T("${liqTotals.longCount} eventos", Q.Muted, 9)
                    }
                    Column(Modifier.weight(1f)) {
                        T("SHORTS", Q.LiqShort, 10, bold = true)
                        T("${num(liqTotals.shortBtc, 3)} BTC", Q.Text, 14, bold = true, monoFont = true)
                        T("${liqTotals.shortCount} eventos", Q.Muted, 9)
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (topLiquidations.isEmpty()) {
                    T("Nenhum evento recebido nesta janela.", Q.Muted, 11)
                } else {
                    topLiquidations.forEach { event ->
                        val color = if (event.side == LiqSide.LONG) Q.LiqLong else Q.LiqShort
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            T("${event.side.name} · ${event.venue.label}", color, 10, bold = true)
                            T("${px(event.price)} · ${num(event.qtyBtc, 3)} BTC", Q.Text, 10, monoFont = true,
                                modifier = Modifier.padding(start = 6.dp))
                        }
                        T(timeFormat.format(Date(event.timeMs)), Q.Muted, 9)
                    }
                }
                T("Eventos publicados pelas corretoras; não identificam posições individuais.", Q.Muted, 9, wrap = true)
            }
        }

        Section("Alertas do mercado") {
            Column {
                if (s.alerts.isEmpty()) {
                    T("Sem alertas recentes do Hub.", Q.Muted, 11)
                } else {
                    s.alerts.take(3).forEach { alert ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            T(timeFormat.format(Date(alert.timeMs)), Q.Muted, 9, monoFont = true,
                                modifier = Modifier.padding(end = 8.dp))
                            T(alert.detail, if (alert.strong) Q.Warn else Q.Text, 11, wrap = true,
                                modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Section("J.A.R.V.I.S. · inteligência de mercado") {
            Column {
                T("Consulte o cenário, o fluxo, as zonas de risco e os dados ao vivo do terminal.", Q.Muted, 11, wrap = true)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlineButton("Abrir assistente") { onOpenJarvis() }
                }
            }
        }
        Footnote("O volume exibido é o fluxo agressor agregado da janela de 1 minuto. Profundidade usa somente livros válidos. Liquidações são eventos reais recebidos; zonas são estimativas.")
    }
}
