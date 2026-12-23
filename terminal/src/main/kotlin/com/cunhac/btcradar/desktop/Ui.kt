package com.cunhac.btcradar.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.WallStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Preferências de visualização (salvas entre sessões). Ler estes valores numa tela faz ela redesenhar ao mudar. */
object Look {
    var dark by mutableStateOf(SettingsStore.b("ui.dark", true)); private set
    var themeId by mutableStateOf(SettingsStore.s("ui.theme", "obsidian").takeIf { RadarPalettes.find(it) != null } ?: "obsidian"); private set
    var colorblind by mutableStateOf(SettingsStore.b("ui.cb", false)); private set
    /** Notas explicativas ficam escondidas por padrão; o botão ⓘ da barra do topo mostra/esconde. */
    var footnotes by mutableStateOf(SettingsStore.b("ui.notes", false)); private set
    var compact by mutableStateOf(SettingsStore.b("ui.compact", false)); private set
    fun useDark(v: Boolean) { dark = v; SettingsStore.put("ui.dark", v) }
    fun useTheme(id: String) { if (RadarPalettes.find(id) != null) { themeId = id; SettingsStore.put("ui.theme", id) } }
    fun useColorblind(v: Boolean) { colorblind = v; SettingsStore.put("ui.cb", v) }
    fun useFootnotes(v: Boolean) { footnotes = v; SettingsStore.put("ui.notes", v) }
    fun useCompact(v: Boolean) { compact = v; SettingsStore.put("ui.compact", v) }
    /** Movimento reduzido: desliga as animações do HUD (núcleo do Jarvis, varredura, piscar do preço). */
    var reducedMotion by mutableStateOf(SettingsStore.b("ui.still", false)); private set
    fun useReducedMotion(v: Boolean) { reducedMotion = v; SettingsStore.put("ui.still", v) }
}

/**
 * Paleta HUD holográfica: azul profundo, ciano de alta legibilidade e superfícies translúcidas —
 * fundo, superfície, superfície 2, elevado (opção escolhida), linha, linha forte, tinta, tinta suave
 * e um acento ciano, usado para foco, navegação e ações principais.
 * Os neutros puxam levemente para o acento (decisão, não cinza herdado).
 * Compra/venda têm variante para daltonismo (azul/laranja). Contraste de texto ≥ 4,5:1 nos dois temas.
 */
object Q {
    private val palette get() = RadarPalettes.find(Look.themeId)!!
    private val colors get() = if (Look.dark) palette.dark else palette.light
    val Bg get() = Color(colors.bg)
    val Panel get() = Color(colors.panel)
    val Panel2 get() = Color(colors.panel2)
    val Raised get() = Color(colors.raised)
    val Line get() = Color(colors.line)
    val LineStrong get() = Color(colors.lineStrong)
    val Text get() = Color(colors.text)
    val Muted get() = Color(colors.muted)
    val Buy get() = Color(if (Look.colorblind) {
        if (Look.dark) 0xFF4EA1FF else 0xFF1A64C8
    } else {
        if (Look.dark) 0xFF22C38E else 0xFF07875A
    })
    val Sell get() = Color(if (Look.colorblind) {
        if (Look.dark) 0xFFFFA13A else 0xFFB35E00
    } else {
        if (Look.dark) 0xFFF0525C else 0xFFC4202B
    })
    val LiqLong get() = Buy
    val LiqShort get() = Sell
    val Accent get() = Color(colors.accent)
    val Warn get() = Color(colors.warn)
    val HeatLow get() = Color(colors.heatLow)
    val HeatHigh get() = Color(colors.heatHigh)
    val Tip get() = Panel.copy(alpha = 0.96f)
}

/** Cantos: painel 8 dp, controle 6 dp, etiqueta 4 dp. */
object Shapes {
    val panel = RoundedCornerShape(8.dp)
    val control = RoundedCornerShape(6.dp)
    val tag = RoundedCornerShape(4.dp)
}

/**
 * Dupla tipográfica embutida no app: Inter (texto) e JetBrains Mono (preços e números em tabela), ambas OFL
 * (licenças em resources/fonts). Se um arquivo faltar, usa a fonte do sistema.
 */
object Fonts {
    private fun family(vararg files: Pair<String, FontWeight>, fallback: FontFamily): FontFamily {
        val fonts = files.mapNotNull { (f, w) -> loadFont(f, w) }
        return if (fonts.size == files.size) FontFamily(fonts) else fallback
    }
    val ui: FontFamily by lazy { family("Inter-Regular.ttf" to FontWeight.Normal, "Inter-SemiBold.ttf" to FontWeight.SemiBold, fallback = FontFamily.Default) }
    val mono: FontFamily by lazy { family("JetBrainsMono-Regular.ttf" to FontWeight.Normal, "JetBrainsMono-SemiBold.ttf" to FontWeight.SemiBold, fallback = FontFamily.Monospace) }
}

/** Números alinhados em coluna (dígitos de largura fixa) em todo texto do app. */
private val TabularNums: TextStyle get() = TextStyle(fontFeatureSettings = "tnum", fontFamily = Fonts.ui)

/** Tamanho da interface (Ctrl + / Ctrl - / Ctrl 0), salvo entre sessões. */
object UiScale {
    var scale by mutableFloatStateOf(SettingsStore.d("ui.scale", 1.0).toFloat().coerceIn(0.7f, 1.8f))
        private set
    fun set(v: Float) { scale = ((v * 100).roundToInt() / 100f).coerceIn(0.7f, 1.8f); SettingsStore.put("ui.scale", scale.toDouble()) }
    fun inc() = set((scale + 0.1f).coerceAtMost(1.8f))
    fun dec() = set((scale - 0.1f).coerceAtLeast(0.7f))
    fun reset() = set(1.0f)

    /**
     * Tamanho da fonte, separado do zoom: só o texto cresce. As larguras mínimas de painéis e colunas
     * acompanham este fator, e o layout passa painéis para páginas quando eles não cabem mais lado a lado.
     */
    var font by mutableFloatStateOf(SettingsStore.d("ui.font", 1.0).toFloat().coerceIn(0.8f, 1.6f))
        private set
    fun useFont(v: Float) { font = ((v * 100).roundToInt() / 100f).coerceIn(0.8f, 1.6f); SettingsStore.put("ui.font", font.toDouble()) }
}

/** Opções de tamanho da fonte no menu Visualização. */
val FONT_SIZES = listOf(0.85f, 1.0f, 1.15f, 1.3f, 1.5f)

/** Largura que acompanha o tamanho da fonte (colunas de tabela, painéis laterais). */
val Dp.f: Dp get() = this * UiScale.font

/** Formato de números: segue o idioma do app (I18n). */
val BR: Locale get() = com.cunhac.btcradar.engine.NumLocale.current
/** JetBrains Mono é ~9% mais larga que a mono do sistema: aperta o espaçamento para as colunas fixas das tabelas caberem. */
val MONO_TRACK = (-0.05).em

val mono: TextStyle get() = TextStyle(fontFamily = Fonts.mono, fontSize = 13.sp, letterSpacing = MONO_TRACK, color = Q.Text)
fun btc(v: Double, d: Int = 2) = String.format(BR, "%,.${d}f BTC", v)
fun num(v: Double, d: Int = 2) = String.format(BR, "%,.${d}f", v)
/** Quantidade de livro: valores menores que 0,001 BTC aparecem como <0,001 em vez de 0,000. */
fun qty(v: Double) = if (v > 0 && v < 0.001) "<0,001" else num(v, 3)
fun signed(v: Double, d: Int = 2) = String.format(BR, "%+.${d}f", v)
fun px(v: Double?) = if (v == null) "—" else String.format(BR, "%,.1f", v)
fun pct(v: Double?, d: Int = 2) = if (v == null) "—" else String.format(BR, "%+.${d}f%%", v)
fun usdM(v: Double) = String.format(BR, "US$ %,.2f mi", v / 1e6)
private val hms = SimpleDateFormat("HH:mm:ss")
fun hhmmss(ms: Long) = hms.format(Date(ms))
fun ago(ms: Long) = when { ms < 0 -> "nunca"; ms < 1000 -> "${ms} ms"; ms < 60_000 -> "${ms / 1000} s"; else -> "${ms / 60_000} min" }

/** Rótulos em português para a tela (os nomes internos do código não mudam). */
fun WallStatus.pt() = when (this) {
    WallStatus.NEW -> "Nova"; WallStatus.ACTIVE -> "Ativa"; WallStatus.INCREASED -> "Aumentou"; WallStatus.REDUCED -> "Reduziu"
    WallStatus.DISAPPEARED -> "Saiu"; WallStatus.POSSIBLY_EXECUTED -> "Talvez executada"; WallStatus.EXECUTION_CORROBORATED -> "Executada (confirmada)"
}
fun wallStatusPt(name: String) = WallStatus.entries.firstOrNull { it.name == name }?.pt() ?: name
fun ConnState.pt() = when (this) {
    ConnState.CONNECTING -> "Conectando"; ConnState.SUBSCRIBED -> "Inscrito"; ConnState.LIVE -> "Ao vivo"
    ConnState.RESYNCING -> "Ressincronizando"; ConnState.DOWN -> "Fora do ar"
}

/** Motivo curto para cartões; o detalhe completo fica na aba STATUS. */
fun shortReason(note: String) = when {
    note.contains("451") -> "BLOQUEADO NA REGIÃO (HTTP 451)"
    note.contains("snapshot", true) && note.contains("indispon") -> "SNAPSHOT INDISPONÍVEL"
    note.contains("sequência") -> "RECONSTRUINDO (quebra de sequência)"
    note.contains("aguardando") -> "AGUARDANDO SNAPSHOT"
    else -> note.take(42).uppercase()
}

/**
 * Escala mínima de leitura: rótulos nunca abaixo de 12 sp e números (fonte mono) e texto corrido
 * com pelo menos 13 sp. Tamanhos maiores (títulos, preço, sinais) passam como estão.
 */
fun readable(size: Int, monoFont: Boolean = false) = when {
    monoFont && size <= 12 -> 13
    size <= 11 -> 12
    size == 12 -> 13
    else -> size
}

@Composable
fun T(text: String, color: Color = Q.Text, size: Int = 12, bold: Boolean = false, monoFont: Boolean = false,
      modifier: Modifier = Modifier, wrap: Boolean = false, align: TextAlign? = null, tr: Boolean = true) {
    val fs = readable(size, monoFont)
    Text(if (tr) L(text) else text, style = TabularNums, color = color, fontSize = fs.sp, lineHeight = (fs + 3).sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        fontFamily = if (monoFont) Fonts.mono else Fonts.ui, letterSpacing = if (monoFont) MONO_TRACK else TextUnit.Unspecified, modifier = modifier,
        maxLines = if (wrap) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis, softWrap = wrap, textAlign = align)
}

// ---------------------------------------------------------------------
// Layout adaptável: o mesmo código serve ao PC (painéis lado a lado) e ao celular
// (painéis empilhados numa coluna com rolagem; tabelas largas rolam para o lado).
// ---------------------------------------------------------------------

/** true em telas estreitas (celular em pé). */
val LocalCompact = staticCompositionLocalOf { false }
val compact: Boolean @Composable get() = LocalCompact.current
/** Tablet: aparelho móvel com tela larga (760 dp ou mais). Usa menu lateral e áreas de toque maiores. */
val LocalTablet = staticCompositionLocalOf { false }
val tablet: Boolean @Composable get() = LocalTablet.current
/** Tablet deitado (1100 dp ou mais): o Jarvis cabe ao lado do conteúdo. */
val LocalTabletWide = staticCompositionLocalOf { false }

/**
 * Um painel de [Panes]: peso no PC, altura fixa no celular (null = altura do conteúdo), [title] = nome do
 * botão de página e [minWidth] = largura abaixo da qual o conteúdo começaria a cortar (cresce com a fonte).
 */
class Pane(val weight: Float, val mobileHeight: Dp? = null, val title: String = "", val minWidth: Dp = 320.dp,
           val content: @Composable (Modifier) -> Unit)

/** Botões de página (mesmo visual dos filtros). A escolha fica salva em [key]. */
@Composable
fun PageBar(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Q.Panel, Shapes.panel).border(1.dp, Q.Line, Shapes.panel).padding(horizontal = 8.dp, vertical = 5.dp)) {
        Chips("Página", titles, selected, onSelect)
    }
}

/**
 * Layout auto ajustável. Os painéis ficam lado a lado enquanto cabem com a largura mínima de cada um
 * (painel nenhum fica espremido abaixo dela). Quando não cabem, viram páginas: cada página leva os painéis
 * seguidos que cabem juntos, e botões no topo trocam de página — nenhum dado fica escondido pelo layout.
 * No celular cada painel com título é uma página.
 */
@Composable
fun Panes(modifier: Modifier = Modifier, vararg panes: Pane) {
    val gap = 8.dp
    val titled = panes.size > 1 && panes.all { it.title.isNotEmpty() }
    val key = "pg." + panes.joinToString("|") { it.title }.hashCode()
    if (compact) {
        if (!titled) {
            Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
                panes.forEach { p -> p.content(if (p.mobileHeight != null) Modifier.fillMaxWidth().height(p.mobileHeight) else Modifier.fillMaxWidth()) }
            }
            return
        }
        var sel by remember(key) { mutableIntStateOf(SettingsStore.i(key + ".m", 0).coerceIn(0, panes.size - 1)) }
        // Pedido do Jarvis ("paredes de compra", "resumo"…) escolhe a página.
        LaunchedEffect(AppControl.pageHintAt) { AppControl.pageFor(panes.map { it.title })?.let { sel = it; SettingsStore.put(key + ".m", it) } }
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
            PageBar(panes.map { it.title }, sel) { sel = it; SettingsStore.put(key + ".m", it) }
            val p = panes[sel]
            p.content(if (p.mobileHeight != null) Modifier.fillMaxWidth().height(p.mobileHeight) else Modifier.fillMaxWidth())
        }
        return
    }
    BoxWithConstraints(modifier) {
        val avail = maxWidth
        val mins = panes.map { it.minWidth.f }
        // Agrupa os painéis em páginas: cada página leva os painéis seguidos que cabem lado a lado.
        val pages = ArrayList<List<Int>>()
        var cur = ArrayList<Int>()
        var used = 0.dp
        panes.indices.forEach { i ->
            val add = mins[i] + if (cur.isEmpty()) 0.dp else gap
            if (cur.isNotEmpty() && used + add > avail) { pages += cur; cur = arrayListOf(i); used = mins[i] }
            else { cur += i; used += add }
        }
        pages += cur
        if (pages.size == 1 || !titled) PaneRow(panes.toList(), mins, avail, gap, Modifier.fillMaxSize())
        else {
            val sig = key + "." + pages.size
            var sel by remember(sig) { mutableIntStateOf(SettingsStore.i(sig, 0).coerceIn(0, pages.size - 1)) }
            LaunchedEffect(AppControl.pageHintAt) { AppControl.pageFor(pages.map { pg -> pg.joinToString(" · ") { panes[it].title } })?.let { sel = it; SettingsStore.put(sig, it) } }
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                PageBar(pages.map { pg -> pg.joinToString(" · ") { panes[it].title } }, sel) { sel = it; SettingsStore.put(sig, it) }
                val pg = pages[sel]
                PaneRow(pg.map { panes[it] }, pg.map { mins[it] }, avail, gap, Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}

/** Distribui a largura pelos pesos sem deixar nenhum painel abaixo da largura mínima. */
@Composable
private fun PaneRow(ps: List<Pane>, mins: List<Dp>, avail: Dp, gap: Dp, modifier: Modifier) {
    val free = (avail - gap * (ps.size - 1)).coerceAtLeast(0.dp)
    val widths: List<Dp> = if (ps.size == 1) listOf(free) else {
        val fixed = BooleanArray(ps.size)
        var ws: List<Dp>
        while (true) {
            val rest = free - ps.indices.filter { fixed[it] }.fold(0.dp) { a, i -> a + mins[i] }
            val tw = ps.indices.filter { !fixed[it] }.sumOf { ps[it].weight.toDouble() }.toFloat()
            ws = ps.indices.map { if (fixed[it] || tw <= 0f) mins[it] else (rest * (ps[it].weight / tw)).coerceAtLeast(0.dp) }
            val newly = ps.indices.filter { !fixed[it] && ws[it] < mins[it] }
            if (newly.isEmpty() || tw <= 0f) break
            newly.forEach { fixed[it] = true }
        }
        ws
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
        ps.forEachIndexed { i, p -> p.content(Modifier.width(widths[i]).fillMaxHeight()) }
    }
}

/** Ocupa o resto da coluna no PC; no celular usa altura fixa (a tela inteira rola). */
@Composable
fun ColumnScope.grow(weight: Float = 1f, mobile: Dp? = null): Modifier =
    if (compact) (if (mobile != null) Modifier.height(mobile) else Modifier) else Modifier.weight(weight)

/**
 * Painel com título. [minWidth]: largura mínima do conteúdo (tabelas); em telas menores
 * o conteúdo rola para o lado em vez de espremer as colunas.
 */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, minWidth: Dp? = null, content: @Composable () -> Unit) {
    // No tema escuro, cantos de mira (HUD) discretos no ciano holográfico.
    Column(modifier.background(Q.Panel, Shapes.panel).border(1.dp, Q.Line, Shapes.panel)
        .then(if (Look.dark) Modifier.hudCorners(Q.Accent.copy(alpha = 0.45f), 9.dp, 1.dp) else Modifier).padding(if (Look.compact) 6.dp else 9.dp)) {
        // Título de painel = único texto em caixa alta; o resto da tela usa caixa normal.
        // Pequeno, espaçado (0,08 em) e com um traço do acento: marca o painel sem competir com os dados.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(3.dp).height(11.dp).background(Q.Accent.copy(alpha = 0.85f), Shapes.tag))
            Text(L(title).uppercase(BR), color = Q.Muted, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.08.em, modifier = Modifier.padding(start = 7.dp))
        }
        if (minWidth == null) Box(Modifier.padding(top = 6.dp)) { content() }
        else BoxWithConstraints(Modifier.padding(top = 6.dp)) {
            val visible = maxWidth
            val minWidth = minWidth.f
            if (visible >= minWidth) content()
            else Column {
                // A dica de deslizar só faz sentido no toque (celular); no PC a barra de rolagem já aparece.
                if (compact) T("◂ ▸ deslize para o lado para ver todas as colunas", Q.Muted, 10, modifier = Modifier.padding(bottom = 4.dp))
                CompositionLocalProvider(LocalViewport provides visible) {
                    Box(Modifier.horizontalScroll(rememberScrollState())) { Box(Modifier.width(minWidth)) { content() } }
                }
            }
        }
    }
}

/**
 * Filtros secundários recolhidos por padrão em desktop e mobile para priorizar os dados.
 * [summary] resume os valores escolhidos; nenhuma opção é removida.
 */
@Composable
fun MoreFilters(summary: String, content: @Composable () -> Unit) {
    // Filtros secundários começam recolhidos em desktop e mobile; nenhuma opção é removida.
    var open by remember { mutableStateOf(false) }
    OutlineButton(if (open) "Ocultar filtros ▴" else "Filtros · $summary ▾", color = Q.Text, border = Q.Line, size = 12) { open = !open }
    if (open) content()
}

/** Linha de controles que quebra linha quando não cabe (zoom alto ou celular). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Controls(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier.background(Q.Panel, Shapes.panel).border(1.dp, Q.Line, Shapes.panel).padding(horizontal = 9.dp, vertical = 6.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

/** Largura visível quando a tabela rola para o lado (o estado vazio fica dentro da área visível). */
val LocalViewport = staticCompositionLocalOf<Dp?> { null }

/** Estado vazio: diz o que está acontecendo e o que esperar. */
@Composable
fun Empty(title: String, hint: String? = null) {
    val vp = LocalViewport.current
    Column((if (vp != null) Modifier.width(vp - 4.dp) else Modifier.fillMaxWidth()).padding(vertical = 16.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T(title, Q.Text, 13, wrap = true, align = TextAlign.Center)
        if (hint != null) T(hint, Q.Muted, 11, wrap = true, align = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun Badge(text: String, color: Color) =
    Text(L(text), color = color, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1,
        modifier = Modifier.background(color.copy(alpha = 0.10f), Shapes.tag).border(1.dp, color.copy(alpha = 0.45f), Shapes.tag)
            .padding(horizontal = 6.dp, vertical = 1.dp))

@Composable
fun Footnote(text: String, modifier: Modifier = Modifier) { if (Look.footnotes) T(text, Q.Muted, 11, wrap = true, modifier = modifier) }

/**
 * Área de toque: no celular tem pelo menos 48 × 48 dp (padrão do Android) em volta do visual,
 * sem mudar o desenho do botão; no PC é o próprio visual.
 */
@Composable
fun Tap(onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (compact) Box(Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center) { content() }
    else Box(Modifier.clickable(enabled = enabled, onClick = onClick)) { content() }
}

/** Botão com contorno (ações como Atualizar, Tentar de novo). */
@Composable
fun OutlineButton(label: String, color: Color = Q.Accent, border: Color = color, enabled: Boolean = true, size: Int = 12, onClick: () -> Unit) =
    Tap(onClick, enabled) {
        Text(L(label), color = if (enabled) color else Q.Muted, fontSize = size.sp, lineHeight = (size + 4).sp, maxLines = 1,
            modifier = Modifier.background(Q.Panel2.copy(alpha = if (enabled) 0.38f else 0.16f), Shapes.control)
                .padding(horizontal = if (compact) 14.dp else 11.dp, vertical = if (compact) 9.dp else 5.dp))
    }

@Composable
private fun ChipItem(s: String, on: Boolean, tr: Boolean = true, onClick: () -> Unit) = Tap(onClick) {
    // Opção ativa recebe destaque discreto; opções restantes usam apenas texto, sem contorno.
    Text(if (tr) L(s) else s, style = TabularNums, color = if (on) Q.Text else Q.Muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1,
        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.background(if (on) Q.Raised else Color.Transparent, Shapes.control)
            .padding(horizontal = if (compact) 11.dp else 7.dp, vertical = if (compact) 8.dp else 3.dp))
}

/** Grupo de opções; quebra linha sozinho quando não cabe (celular). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(label: String?, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = compact
    FlowRow(horizontalArrangement = Arrangement.spacedBy(if (c) 2.dp else 3.dp), verticalArrangement = Arrangement.spacedBy(if (c) 0.dp else 3.dp)) {
        if (label != null) {
            if (c) Box(Modifier.heightIn(min = 48.dp).padding(end = 4.dp), contentAlignment = Alignment.CenterStart) { T(label, Q.Muted, 11) }
            else T(label, Q.Muted, 11, modifier = Modifier.padding(end = 2.dp, top = 4.dp))
        }
        options.forEachIndexed { i, s -> ChipItem(s, i == selected) { onSelect(i) } }
    }
}

@Composable
fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) = ChipItem((if (on) "■ " else "□ ") + L(label), on, tr = false) { onChange(!on) }

/** Campo numérico; aplica o valor quando o texto vira um número válido (aceita vírgula). */
@Composable
fun NumField(label: String, value: Double?, width: Dp = 90.dp, onValue: (Double?) -> Unit) {
    var text by remember(value) { mutableStateOf(value?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString().replace(".", ",") } ?: "") }
    Row(Modifier.then(if (compact) Modifier.heightIn(min = 48.dp) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        T(label, Q.Muted, 11, modifier = Modifier.padding(end = 4.dp))
        BasicTextField(
            value = text,
            onValueChange = { t ->
                text = t
                val v = (if (t.contains(',')) t.replace(".", "").replace(",", ".") else t).trim()
                if (v.isEmpty()) onValue(null) else v.toDoubleOrNull()?.let(onValue)
            },
            singleLine = true,
            textStyle = mono.copy(fontSize = 12.sp),
            cursorBrush = SolidColor(Q.Accent),
            modifier = Modifier.width(width).background(Q.Panel2, Shapes.control).border(1.dp, Q.Line, Shapes.control).padding(horizontal = 6.dp, vertical = if (compact) 11.dp else 4.dp),
        )
    }
}

/** Linha rótulo/valor; o valor nunca vaza do painel (corta com reticências). */
@Composable
fun KV(k: String, v: String, color: Color = Q.Text) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        // Rótulo e valor quebram linha em vez de cortar.
        T(k, Q.Muted, 11, wrap = true, modifier = Modifier.weight(1f))
        T(v, color, 12, monoFont = true, wrap = true, align = TextAlign.End, modifier = Modifier.padding(start = 12.dp))
    }
}

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]