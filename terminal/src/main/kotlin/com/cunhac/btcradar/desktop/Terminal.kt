package com.cunhac.btcradar.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cunhac.btcradar.engine.CORE_VENUES
import com.cunhac.btcradar.engine.ConnState
import com.cunhac.btcradar.engine.Hub
import com.cunhac.btcradar.engine.LIQ_VENUES
import com.cunhac.btcradar.engine.TerminalState
import com.cunhac.btcradar.engine.Venue
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay

class AppContext(val hub: Hub, val db: SqliteHistory, val map: MapModel,
                 val heat: HeatLoader = HeatLoader(CoroutineScope(SupervisorJob() + Dispatchers.Default)),
                 val alerts: AlertEngine = AlertEngine(hub, heat)) {
    /** Fluxos dos ETFs spot de BTC: tambem alimentam a leitura consolidada do J.A.R.V.I.S. */
    val etf: EtfModel by lazy { EtfModel(CoroutineScope(SupervisorJob() + Dispatchers.IO)) }
    /** Radar macro-geopolitico: coleta em segundo plano (start() no inicio do app). */
    val macro: MacroEngine by lazy { MacroEngine(hub) { etf } }

    /** Ultima leitura deterministica, atualizada automaticamente sem chamar o LLM a cada ciclo. */
    val jarvisMarketReport = MutableStateFlow<JarvisMarketReport?>(null)
    val jarvisMonitorError = MutableStateFlow<String?>(null)
    val jarvisPublicHistory = MutableStateFlow(JarvisPublicHistoryState(loading = true))

    init {
        JarvisMarketHistory.observe(hub, db)
        hub.scope.launch(Dispatchers.IO) {
            val initialFrom = System.currentTimeMillis() - JarvisPublicHistory.RETENTION_MS
            val cached = runCatching { db.loadJarvisPublicHistory(initialFrom) }.getOrDefault(emptyList())
            jarvisPublicHistory.value = JarvisPublicHistoryState(cached, db.lastJarvisPublicHistorySyncMs(), loading = false)
            while (isActive) {
                val last = db.lastJarvisPublicHistorySyncMs()
                val now = System.currentTimeMillis()
                if (last == null || now - last >= JarvisPublicHistory.REFRESH_MS || jarvisPublicHistory.value.points.isEmpty()) {
                    jarvisPublicHistory.value = jarvisPublicHistory.value.copy(loading = true, error = null)
                    runCatching {
                        val fromMs = if (last == null) {
                            now - JarvisPublicHistory.RETENTION_MS
                        } else {
                            maxOf(now - JarvisPublicHistory.RETENTION_MS, last - 2L * JarvisPublicHistory.INTERVAL_MS)
                        }
                        val candles = com.cunhac.btcradar.engine.HistoryApi.candles(JarvisPublicHistory.INTERVAL_MS, fromMs)
                        val oi = com.cunhac.btcradar.engine.HistoryApi.oiOkx(JarvisPublicHistory.INTERVAL_MS, fromMs)
                        val merged = JarvisPublicHistory.merge(candles, oi)
                        check(merged.isNotEmpty()) { "A OKX n?o retornou hist?rico p?blico para a janela solicitada" }
                        db.saveJarvisPublicHistory(merged, now)
                        db.awaitPendingWrites()
                        val persisted = db.loadJarvisPublicHistory(fromMs)
                        check(persisted.isNotEmpty()) { "O hist?rico p?blico n?o foi confirmado no SQLite ap?s grava??o" }
                        jarvisPublicHistory.value = JarvisPublicHistoryState(persisted, db.lastJarvisPublicHistorySyncMs(), loading = false)
                    }.onFailure { failure ->
                        jarvisPublicHistory.value = jarvisPublicHistory.value.copy(
                            loading = false,
                            error = failure.message ?: "Falha desconhecida ao sincronizar hist?rico p?blico",
                        )
                    }
                }
                delay(15L * 60_000L)
            }
        }
        hub.scope.launch {
            var lastAnalysisAtMs = 0L
            hub.stateFlow.collect { state ->
                val nowMs = state.now.takeIf { it > 0L } ?: System.currentTimeMillis()
                if (lastAnalysisAtMs == 0L || nowMs - lastAnalysisAtMs >= 15_000L) {
                    lastAnalysisAtMs = nowMs
                    runCatching {
                        JarvisMarketAnalysisEngine.analyze(JarvisMarketSnapshotBuilder.build(this@AppContext, nowMs))
                    }.onSuccess {
                        jarvisMarketReport.value = it
                        jarvisMonitorError.value = null
                    }.onFailure {
                        jarvisMonitorError.value = it.message ?: "Falha desconhecida na leitura de mercado"
                    }
                }
            }
        }
    }
}

val TABS = listOf(
    "ORDERFLOW", "FOOTPRINT", "LIQUIDITY WALLS", "LIQUIDITY HISTORY", "MAGNET ZONES", "LONG & SHORT FLOW",
    "MARKET FLOW CORRELATION", "LARGE TRADES", "LIQUIDATION RADAR", "ETFs", "ALERTAS", "STATUS",
    "MACRO",
)

/** Nome de cada aba na tela, em português (o id interno não muda: continua salvo nas preferências). */
val TAB_LABELS = mapOf(
    "ORDERFLOW" to "Livro de ofertas", "FOOTPRINT" to "Footprint", "LIQUIDITY WALLS" to "Paredes",
    "LIQUIDITY HISTORY" to "Histórico de paredes", "MAGNET ZONES" to "Zonas ímã", "LONG & SHORT FLOW" to "Long/short",
    "MARKET FLOW CORRELATION" to "Correlação", "LARGE TRADES" to "Grandes negócios",
    "LIQUIDATION RADAR" to "Radar", "ETFs" to "ETFs", "ALERTAS" to "Alertas", "STATUS" to "Status",
    "MACRO" to "Radar macro",
)
fun tabLabel(id: String) = TAB_LABELS[id] ?: id

/** Abas agrupadas por assunto (barra do PC e lista do celular). */
val TAB_GROUPS = listOf(
    "Livro" to listOf("ORDERFLOW", "FOOTPRINT", "LIQUIDITY WALLS", "LIQUIDITY HISTORY"),
    "Fluxo" to listOf("LONG & SHORT FLOW", "MARKET FLOW CORRELATION", "LARGE TRADES"),
    "Liquidações" to listOf("LIQUIDATION RADAR", "MAGNET ZONES"),
    "Macro" to listOf("MACRO", "ETFs"),
    "Mais" to listOf("ALERTAS", "STATUS"),
)

/** Abas que o usuário escondeu no menu de visualização (STATUS nunca some). */
object TabPrefs {
    var hidden by mutableStateOf(SettingsStore.s("ui.hidden", "").split('|').filter { it.isNotBlank() }.toSet()); private set
    fun toggle(name: String) {
        if (name == "STATUS") return
        hidden = if (name in hidden) hidden - name else hidden + name
        SettingsStore.put("ui.hidden", hidden.joinToString("|"))
    }
    val visible: List<String> get() = TABS.filter { it !in hidden }
}

@Composable
fun Terminal(ctx: AppContext, initialTab: Int? = null, showSettings: Boolean = false, showTabs: Boolean = false, showJarvis: Boolean = false) {
    val base = LocalDensity.current
    // Zoom da interface: multiplica a densidade (tudo cresce junto, sem quebrar o layout).
    // Tamanho da fonte: multiplica só a escala do texto (o resto do layout se reorganiza para caber).
    CompositionLocalProvider(LocalDensity provides Density(base.density * UiScale.scale, base.fontScale * UiScale.font),
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Fonts.ui, fontFeatureSettings = "tnum")) {
        // Abaixo de 760 dp (celular em pé, já contando o zoom) o layout vira coluna única; com fonte maior
        // o limite sobe junto, para o texto maior não ser espremido em colunas.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val narrow = maxWidth < 760.dp * UiScale.font
            CompositionLocalProvider(LocalCompact provides narrow, LocalTablet provides (Platform.isMobile && !narrow),
                LocalTabletWide provides (Platform.isMobile && maxWidth >= 1100.dp * UiScale.font)) {
                TerminalBody(ctx, initialTab, showSettings, showTabs, showJarvis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TerminalBody(ctx: AppContext, initialTab: Int?, showSettings: Boolean, showTabs: Boolean, showJarvis: Boolean) {
    val s by ctx.hub.stateFlow.collectAsState()
    var tabName by remember { mutableStateOf(initialTab?.let { TABS.getOrNull(it) } ?: SettingsStore.s("tab.name", TABS[0])) }
    var settingsOpen by remember { mutableStateOf(showSettings) }
    var tabsOpen by remember { mutableStateOf(showTabs) }
    var learningOpen by remember { mutableStateOf(false) }
    // Assistente (Jarvis): painel ao lado no PC, tela cheia no celular.
    var jarvisOpen by remember { mutableStateOf(showJarvis) }
    fun pick(t: String) { tabName = t; SettingsStore.put("tab.name", t); tabsOpen = false }
    // Configuração remota: atualiza parâmetros permitidos sem reiniciar o app.
    LaunchedEffect(Unit) { RemoteConfig.initialize(); RemoteConfig.run() }
    LaunchedEffect(RemoteConfig.refreshMs) { ctx.hub.refreshMs = RemoteConfig.refreshMs }
    // Pedidos de fora (Jarvis, atalhos): troca de aba e abre o menu de visualização.
    LaunchedEffect(AppControl.tab) { AppControl.tab?.let { pick(it); AppControl.tab = null } }
    LaunchedEffect(AppControl.settingsRequest) { if (AppControl.settingsRequest > 0) settingsOpen = true }
    LaunchedEffect(AppControl.jarvisToggle) { if (AppControl.jarvisToggle > 0) jarvisOpen = !jarvisOpen }
    val tabs = TabPrefs.visible
    val current = if (tabName in tabs) tabName else tabs.first()
    AppControl.currentTab = current
    Box(Modifier.fillMaxSize().background(Q.Bg)) {
        val sideJarvis = !compact && (!tablet || LocalTabletWide.current)
        Row(Modifier.fillMaxSize()) {
        if (tablet) TabletRail(current, tabs) { pick(it) }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (compact) CompactTopBar(s, ctx.map.state.collectAsState().value.stats?.change24hPct,
                onSettings = { settingsOpen = !settingsOpen }, onHelp = { learningOpen = true })
            else TopBar(s, ctx.map.state.collectAsState().value.stats?.change24hPct, onSettings = { settingsOpen = !settingsOpen },
                jarvisOpen = jarvisOpen, onJarvis = { jarvisOpen = !jarvisOpen }, onHelp = { learningOpen = true })
            UpdateBar() // Atualizador de binário (quando uma mudança exigir novo APK/MSI).
            if (RemoteConfig.announcement.isNotBlank()) {
                Row(
                    Modifier.fillMaxWidth().background(Q.Panel2).padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    T("AVISO", Q.Accent, 10, bold = true, tr = false)
                    Spacer(Modifier.width(10.dp))
                    T(RemoteConfig.announcement, Q.Text, 12, wrap = true, tr = false, modifier = Modifier.weight(1f))
                    T("CFG ${RemoteConfig.serverVersion}", Q.Muted, 10, tr = false)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
            }
            // PC: as abas quebram linha quando não cabem (nenhuma fica escondida fora da tela); cada grupo fica junto.
            if (!compact && !tablet) FlowRow(Modifier.fillMaxWidth().background(Q.Panel).padding(horizontal = 8.dp)) {
                TAB_GROUPS.forEachIndexed { gi, (group, ids) ->
                    val shown = ids.filter { it in tabs }
                    if (shown.isEmpty()) return@forEachIndexed
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    if (gi > 0) Box(Modifier.padding(horizontal = 8.dp).width(1.dp).height(20.dp).background(Q.Line))
                    T(L(group).uppercase(BR), Q.Muted, 10, bold = true, tr = false, modifier = Modifier.padding(start = 4.dp, end = 2.dp))
                    shown.forEach { t ->
                        val on = t == current
                        Text(L(tabLabel(t)), color = if (on) Q.Text else Q.Muted, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier
                                .background(if (on) Q.Panel2 else Q.Panel)
                                .drawBehind { if (on) drawRect(Q.Accent, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx())) }
                                .clickable { pick(t) }
                                .padding(horizontal = 9.dp, vertical = 8.dp))
                    }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
            val scroll = rememberScrollState()
            Box(Modifier.weight(1f).fillMaxWidth().then(if (compact) Modifier.verticalScroll(scroll) else Modifier).padding(if (tablet) 12.dp else if (Look.compact) 4.dp else 8.dp)) {
                // As abas só leem o hub: trocar de aba não reinicia nenhuma conexão. Troca com esmaecer curto (HUD).
                androidx.compose.animation.Crossfade(current, animationSpec = androidx.compose.animation.core.tween(if (Look.reducedMotion) 0 else 200), label = "tab") { cur ->
                when (cur) {
                    "ORDERFLOW" -> OrderflowTab(ctx, s)
                    "FOOTPRINT" -> FootprintTab(ctx, s)
                    "LIQUIDITY WALLS" -> WallsTab(ctx, s)
                    "LIQUIDITY HISTORY" -> LiquidityHistoryTab(ctx, s)
                    "MAGNET ZONES" -> MagnetTab(ctx.map)
                    "LONG & SHORT FLOW" -> FlowTab(ctx, s)
                    "MARKET FLOW CORRELATION" -> CorrelationTab(ctx, s)
                    "LARGE TRADES" -> LargeTradesTab(ctx, s)
                    "LIQUIDATION RADAR" -> LiqTab(ctx, s)
                    "ETFs" -> EtfTab(ctx)
                    "MACRO" -> MacroTab(ctx)
                    "ALERTAS" -> AlertsTab(ctx, s)
                    else -> StatusTab(ctx, s)
                }
                }
            }
            if (compact) MobileBottomNav(current, tabs, onPick = { pick(it) }, onMore = { tabsOpen = true })
        }
        // Painel do Jarvis desliza da direita ao abrir.
        androidx.compose.animation.AnimatedVisibility(jarvisOpen && sideJarvis,
            enter = androidx.compose.animation.slideInHorizontally { it } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutHorizontally { it } + androidx.compose.animation.fadeOut()) {
            JarvisPanel(ctx, onClose = { jarvisOpen = false }, modifier = Modifier.width((if (tablet) 380.dp else 420.dp).f).fillMaxHeight())
        }
        }
        if (tabsOpen && compact) {
            Box(Modifier.fillMaxSize().background(Q.Bg.copy(alpha = 0.55f))
                .clickable(remember { MutableInteractionSource() }, null) { tabsOpen = false })
            TabSheet(current, orderedTabs(tabs), onPick = { pick(it) }, onClose = { tabsOpen = false })
        }
        if (jarvisOpen && !sideJarvis) JarvisPanel(ctx, onClose = { jarvisOpen = false }, modifier = Modifier.fillMaxSize())
        if (learningOpen) LearningSheet(current, onClose = { learningOpen = false })
        if (settingsOpen) {
            // Véu: clicar fora fecha o menu.
            Box(Modifier.fillMaxSize().background(Q.Bg.copy(alpha = 0.35f))
                .clickable(remember { MutableInteractionSource() }, null) { settingsOpen = false })
            Box(Modifier.fillMaxSize().padding(top = 44.dp, end = if (compact) 0.dp else 10.dp), contentAlignment = Alignment.TopEnd) {
                ViewSettingsPanel(ctx) { settingsOpen = false }
            }
        }
        // Varredura holográfica quando o Jarvis mexe na tela (não bloqueia cliques).
        ActionSweep()
    }
}

/** Menu lateral do tablet: grupos de abas com áreas de toque de 48 dp e a aba atual marcada. */
@Composable
private fun TabletRail(current: String, tabs: List<String>, onPick: (String) -> Unit) {
    val wide = LocalTabletWide.current
    Column(Modifier.width(if (wide) 196.dp else 164.dp).fillMaxHeight().background(Q.Panel).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        TAB_GROUPS.forEach { (group, ids) ->
            val shown = ids.filter { it in tabs }
            if (shown.isEmpty()) return@forEach
            T(L(group).uppercase(BR), Q.Muted, 11, bold = true, tr = false, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp))
            shown.forEach { t ->
                val on = t == current
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(if (on) Q.Panel2 else Q.Panel)
                    .drawBehind { if (on) drawRect(Q.Accent, Offset.Zero, Size(3.dp.toPx(), size.height)) }
                    .clickable { onPick(t) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(L(tabLabel(t)), color = if (on) Q.Text else Q.Muted, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
        tabs.filter { t -> TAB_GROUPS.none { t in it.second } }.forEach { t ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(t) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(L(tabLabel(t)), color = if (t == current) Q.Text else Q.Muted, fontSize = 14.sp)
            }
        }
    }
    Box(Modifier.width(1.dp).fillMaxHeight().background(Q.Line))
}

@Composable
private fun SmallButton(label: String, on: Boolean = false, onClick: () -> Unit) = Tap(onClick) {
    Text(L(label), color = if (on) Q.Text else Q.Muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1,
        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.background(if (on) Q.Panel2 else Q.Bg, Shapes.control)
            .padding(horizontal = if (compact) 12.dp else 10.dp, vertical = if (compact) 8.dp else 4.dp))
}

/** Abas visíveis na ordem dos grupos. */
internal fun orderedTabs(tabs: List<String>) = TAB_GROUPS.flatMap { it.second }.filter { it in tabs } + tabs.filter { t -> TAB_GROUPS.none { t in it.second } }

/** O que cada aba mostra (lista de abas do celular). */
private val TAB_HINTS = mapOf(
    "ORDERFLOW" to "Livro de ofertas consolidado e por corretora",
    "FOOTPRINT" to "Compra × venda agressora por faixa de preço",
    "LIQUIDITY WALLS" to "Paredes grandes no livro agora",
    "LIQUIDITY HISTORY" to "Onde as paredes estiveram e como terminaram",
    "MAGNET ZONES" to "Mapa estimado de zonas de liquidação",
    "LONG & SHORT FLOW" to "Fluxo agressor, CVD e sinal",
    "MARKET FLOW CORRELATION" to "Preço, CVD, OI e liquidações por minuto",
    "LARGE TRADES" to "Maiores execuções e sequências",
    "LIQUIDATION RADAR" to "Heatmap e liquidações reais",
    "ETFs" to "Fluxo diário dos ETFs spot de BTC",
    "MACRO" to "Juros, dólar, inflação, notícias e o score macro do BTC",
    "ALERTAS" to "Avisos no celular, Telegram e e-mail",
    "STATUS" to "Conexões, livros e log",
)

/** Celular: a aba atual vira um botão que abre a lista de todas as abas. */
@Composable
private fun TabPickerBar(current: String, tabs: List<String>, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Q.Panel).clickable(onClick = onOpen).heightIn(min = 52.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(22.dp).background(Q.Accent))
        Spacer(Modifier.width(10.dp))
        T(tabLabel(current), Q.Text, 15, bold = true, modifier = Modifier.weight(1f))
        T("${tabs.indexOf(current) + 1} de ${tabs.size}", Q.Muted, 11, modifier = Modifier.padding(end = 10.dp))
        Text(L("Abas") + " ▾", color = Q.Accent, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1,
            modifier = Modifier.border(1.dp, Q.Accent, Shapes.control).padding(horizontal = 12.dp, vertical = 7.dp))
    }
}

@Composable
private fun MobileBottomNav(
    current: String,
    tabs: List<String>,
    onPick: (String) -> Unit,
    onMore: () -> Unit,
) {
    val destinations = listOf(
        "ORDERFLOW" to "Livro",
        "LONG & SHORT FLOW" to "Fluxo",
        "LIQUIDATION RADAR" to "Radar",
    ).filter { it.first in tabs }
    Row(
        Modifier.fillMaxWidth().background(Q.Panel).drawBehind {
            drawLine(Q.Line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
        }.heightIn(min = 62.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        destinations.forEach { (id, label) ->
            val selected = current == id
            Column(
                Modifier.weight(1f).heightIn(min = 62.dp).clickable { onPick(id) }.padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(if (selected) "●" else "○", color = if (selected) Q.Accent else Q.Muted, fontSize = 12.sp)
                T(label, if (selected) Q.Text else Q.Muted, 11, bold = selected)
            }
        }
        val moreSelected = destinations.none { it.first == current }
        Column(
            Modifier.weight(1f).heightIn(min = 62.dp).clickable(onClick = onMore).padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            T("⋯", if (moreSelected) Q.Accent else Q.Muted, 20, bold = true, tr = false)
            T("Mais", if (moreSelected) Q.Text else Q.Muted, 11, bold = moreSelected)
        }
    }
}

@Composable
private fun TabSheet(current: String, tabs: List<String>, onPick: (String) -> Unit, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().fillMaxHeight(0.94f).background(Q.Panel).border(1.dp, Q.Line)
        .clickable(remember { MutableInteractionSource() }, null) {}
        .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("Escolher aba", Q.Text, 15, bold = true, modifier = Modifier.weight(1f))
            SmallButton("Fechar ✕", onClick = onClose)
        }
        Spacer(Modifier.height(6.dp))
        tabs.forEach { t ->
            val firstOf = TAB_GROUPS.firstOrNull { (_, ids) -> ids.firstOrNull { it in tabs } == t }?.first
            if (firstOf != null) T(L(firstOf).uppercase(BR), Q.Muted, 11, bold = true, tr = false, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            val on = t == current
            Row(Modifier.fillMaxWidth().background(if (on) Q.Panel2 else Q.Panel).clickable { onPick(t) }.heightIn(min = 56.dp)
                .drawBehind { if (on) drawRect(Q.Accent, Offset(0f, 0f), Size(3.dp.toPx(), size.height)) }
                .padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(tabLabel(t), if (on) Q.Accent else Q.Text, 14, bold = true)
                    TAB_HINTS[t]?.let { T(it, Q.Muted, 11) }
                }
                if (on) T("atual", Q.Accent, 11)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
        }
        Footnote("Para esconder abas desta lista, use ⚙ → Abas visíveis.", Modifier.padding(top = 8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopBar(s: TerminalState, change24: Double?, onSettings: () -> Unit, jarvisOpen: Boolean, onJarvis: () -> Unit, onHelp: () -> Unit) {
    // Blocos que quebram linha quando a janela fica estreita ou a fonte cresce (em vez de cortar com "…").
    FlowRow(Modifier.fillMaxWidth().background(Q.Bg).padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        // Marca: um losango no dourado do acento — um dos poucos lugares onde ele aparece.
        Box(Modifier.size(10.dp).rotate(45f).background(Q.Accent, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        T("StomperBTC", Q.Text, 15, bold = true)
        Spacer(Modifier.width(22.dp))
        // O preço é o dado mais importante do app: o maior texto da tela, com a variação de 24 h ao lado.
        T(px(s.price), flashColor(s.price, Q.Text, Q.Buy, Q.Sell), 28, bold = true, monoFont = true)
        if (change24 != null) {
            val up = change24 >= 0
            Text(pct(change24), color = if (up) Q.Buy else Q.Sell, fontSize = 13.sp, lineHeight = 17.sp, fontFamily = Fonts.mono,
                fontWeight = FontWeight.SemiBold, maxLines = 1,
                modifier = Modifier.padding(start = 10.dp).background((if (up) Q.Buy else Q.Sell).copy(alpha = 0.12f), Shapes.tag)
                    .padding(horizontal = 6.dp, vertical = 2.dp))
            T("24h", Q.Muted, 11, modifier = Modifier.padding(start = 5.dp))
        }
        }
        // Saúde das conexões: só bolinhas (verde ao vivo, laranja instável, vermelho fora); nomes e detalhes na aba Status.
        Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        val live = s.liveCount()
        val nBooks = CORE_VENUES.size
        T("$live/$nBooks", if (live == nBooks) Q.Buy else if (live > 0) Q.Warn else Q.Sell, 12, bold = true, monoFont = true)
        T("livros", Q.Muted, 11, modifier = Modifier.padding(start = 4.dp, end = 8.dp))
        CORE_VENUES.forEach { v ->
            val ok = s.books[v]?.valid == true && s.statuses.any { it.venue == v && it.state == ConnState.LIVE }
            val down = s.statuses.filter { it.venue == v }.let { l -> l.isNotEmpty() && l.all { it.state == ConnState.DOWN } }
            Box(Modifier.padding(end = 5.dp).size(7.dp).background(if (ok) Q.Buy else if (down) Q.Sell else Q.Warn, RoundedCornerShape(50)))
        }
        T("liq.", Q.Muted, 11, modifier = Modifier.padding(start = 8.dp, end = 6.dp))
        LIQ_VENUES.filter { !it.core }.forEach { v -> Box(Modifier.padding(end = 5.dp).size(7.dp).background(venueDot(s, v), RoundedCornerShape(50))) }
        // Contadores detalhados (trades, liquidações) ficam na aba Status; aqui só o ritmo de mensagens.
        T(String.format(BR, "%,.0f msg/s", s.msgsPerSec), Q.Muted, 11, monoFont = true, modifier = Modifier.padding(start = 8.dp))
        }
        Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        SmallButton("ⓘ", on = Look.footnotes) { Look.useFootnotes(!Look.footnotes) }
        SmallButton("?", onClick = onHelp)
        Spacer(Modifier.width(6.dp))
        SmallButton("A−") { UiScale.dec() }
        T("${(UiScale.scale * 100).roundToInt()}%", Q.Muted, 11, monoFont = true, modifier = Modifier.padding(horizontal = 5.dp))
        SmallButton("A+") { UiScale.inc() }
        Spacer(Modifier.width(6.dp))
        SmallButton(if (Look.dark) "☾" else "☀") { Look.useDark(!Look.dark) }
        Spacer(Modifier.width(6.dp))
        SmallButton("⚙", onClick = onSettings)
        Spacer(Modifier.width(8.dp))
        JarvisButton(jarvisOpen, onClick = onJarvis)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
}

/** Barra do celular: nome, preço, fontes e o menu; detalhes numa segunda linha que rola para o lado. */
@Composable
private fun CompactTopBar(s: TerminalState, change24: Double?, onSettings: () -> Unit, onHelp: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val roomy = maxWidth >= 380.dp * UiScale.font
        Column(Modifier.fillMaxWidth().background(Q.Bg).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (roomy) {
                    T("RadarBTC", Q.Text, 14, bold = true)
                    Spacer(Modifier.width(10.dp))
                }
                T(px(s.price), Q.Text, 19, bold = true, monoFont = true)
                if (change24 != null) {
                    val up = change24 >= 0
                    Text(pct(change24), color = if (up) Q.Buy else Q.Sell, fontSize = 11.sp,
                        fontFamily = Fonts.mono, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 7.dp).background((if (up) Q.Buy else Q.Sell).copy(alpha = 0.12f), Shapes.tag)
                            .padding(horizontal = 6.dp, vertical = 3.dp))
                }
                Spacer(Modifier.weight(1f))
                val live = s.liveCount()
                T("$live/${CORE_VENUES.size} livros", if (live == CORE_VENUES.size) Q.Buy else if (live > 0) Q.Warn else Q.Sell,
                    11, bold = true, modifier = Modifier.padding(end = 8.dp))
                SmallButton("?", onClick = onHelp)
                SmallButton("⚙", onClick = onSettings)
            }
            Row(Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                T("Fontes:", Q.Muted, 10, modifier = Modifier.padding(end = 5.dp))
                CORE_VENUES.forEach { v ->
                    val ok = s.books[v]?.valid == true && s.statuses.any { it.venue == v && it.state == ConnState.LIVE }
                    T("● ${v.label}", if (ok) Q.Buy else Q.Warn, 10, modifier = Modifier.padding(end = 7.dp))
                }
                Spacer(Modifier.weight(1f))
                T(String.format(BR, "%,.0f msg/s", s.msgsPerSec), Q.Muted, 10)
            }
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                T("Liquidações:", Q.Muted, 10, modifier = Modifier.padding(end = 5.dp))
                LIQ_VENUES.filter { !it.core }.forEach { v ->
                    T("● ${v.label}", venueDot(s, v), 10, modifier = Modifier.padding(end = 6.dp))
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
}

private fun venueDot(s: TerminalState, v: Venue) = s.statuses.filter { it.venue == v }.let { l ->
    when { l.any { it.state == ConnState.LIVE } -> Q.Buy; l.isNotEmpty() && l.all { it.state == ConnState.DOWN } -> Q.Sell; else -> Q.Warn }
}

private val REFRESH = listOf(500L, 1_000L, 1_500L, 3_000L)
private val SCALES = listOf(0.8f, 0.9f, 1.0f, 1.1f, 1.25f, 1.5f)

/** Menu de configurações de visualização: tema, cores, tamanho, densidade, atualização e abas. */
@Composable
private fun ViewSettingsPanel(ctx: AppContext, onClose: () -> Unit) {
    var refresh by remember { mutableStateOf(ctx.hub.refreshMs) }
    Column((if (compact) Modifier.fillMaxWidth() else Modifier.width(440.dp.f)).fillMaxHeight(0.92f).background(Q.Panel).border(1.dp, Q.Line)
        .clickable(remember { MutableInteractionSource() }, null) {}  // não fecha ao clicar dentro
        .verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T(if (compact) "Visualização" else "Configurações de visualização", Q.Text, 15, bold = true, wrap = true, modifier = Modifier.weight(1f))
            SmallButton("Fechar ✕", onClick = onClose)
        }
        SettingGroup("Tema") {
            Chips(null, listOf("Escuro", "Claro"), if (Look.dark) 0 else 1) { Look.useDark(it == 0) }
        }
        SettingGroup("Paleta de cores") {
            Chips(null, RadarPalettes.all.map { it.name }, RadarPalettes.all.indexOfFirst { it.id == Look.themeId }) {
                Look.useTheme(RadarPalettes.all[it].id)
            }
            Footnote("Cada paleta altera superfícies, contraste e cor de destaque. Verde/vermelho (ou azul/laranja) continua reservado à leitura do mercado.")
        }
        SettingGroup("Animações do HUD") {
            Chips(null, listOf("Ligadas", "Movimento reduzido"), if (Look.reducedMotion) 1 else 0) { Look.useReducedMotion(it == 1) }
            Footnote("Movimento reduzido deixa parados o núcleo do Jarvis, a varredura de ação e o piscar do preço.")
        }
        SettingGroup("Cores de compra e venda") {
            Chips(null, listOf("Verde / vermelho", "Azul / laranja"), if (Look.colorblind) 1 else 0) { Look.useColorblind(it == 1) }
            Footnote("Azul / laranja é a opção para daltonismo (vermelho e verde se confundem).")
        }
        SettingGroup("Tamanho da interface · ${(UiScale.scale * 100).roundToInt()}%") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallButton("A− diminuir") { UiScale.dec() }
                SmallButton("A+ aumentar") { UiScale.inc() }
                SmallButton("Restaurar 100%") { UiScale.reset() }
            }
            Spacer(Modifier.height(6.dp))
            Chips(null, SCALES.map { "${(it * 100).roundToInt()}%" }, SCALES.indexOfFirst { kotlin.math.abs(it - UiScale.scale) < 0.01f }) { UiScale.set(SCALES[it]) }
            if (!Platform.isMobile) Footnote("Atalhos: Ctrl + e Ctrl − ajustam, Ctrl 0 volta a 100%. Ctrl 1…9 abre as abas, Ctrl Tab passa para a próxima e Ctrl J abre o Jarvis.")
        }
        SettingGroup(I18n.LANG_TITLE) {
            Chips(null, I18n.LANGS.map { it.label }, I18n.LANGS.indexOf(I18n.lang)) { I18n.use(I18n.LANGS[it].code) }
            Footnote("Traduz abas, menus, alertas e notícias. Textos montados na hora e manchetes usam tradução automática " +
                "na primeira vez (precisa de internet) e ficam guardados no aparelho.")
        }
        SettingGroup("Tamanho da fonte · ${(UiScale.font * 100).roundToInt()}%") {
            Chips(null, FONT_SIZES.map { "${(it * 100).roundToInt()}%" }, FONT_SIZES.indexOfFirst { kotlin.math.abs(it - UiScale.font) < 0.01f }) { UiScale.useFont(FONT_SIZES[it]) }
            Footnote("Só o texto muda de tamanho. Quando os painéis não cabem mais lado a lado, eles viram páginas com botões no topo " +
                "(nada fica cortado). Para aumentar tudo junto, use o tamanho da interface.")
        }
        SettingGroup("Densidade") {
            Chips(null, listOf("Confortável", "Compacta"), if (Look.compact) 1 else 0) { Look.useCompact(it == 1) }
            Footnote("Compacta reduz margens e espaçamento entre linhas das tabelas para caber mais dados.")
        }
        SettingGroup("Atualização da tela") {
            Chips(null, REFRESH.map { if (it < 1000) "$it ms" else String.format(BR, "%.1f s", it / 1000.0) }, REFRESH.indexOf(refresh)) {
                refresh = REFRESH[it]; ctx.hub.refreshMs = refresh; SettingsStore.put("ui.refresh", refresh.toInt())
            }
            Footnote("Os dados chegam em tempo real de qualquer forma; isto muda só a frequência de redesenho (menor = mais CPU).")
        }
        SettingGroup("Textos explicativos") {
            Toggle("Mostrar notas de rodapé", Look.footnotes) { Look.useFootnotes(it) }
            if (Platform.isMobile) {
                var eco by remember { mutableStateOf(SettingsStore.b("eco.auto", true)) }
                Toggle("Economia de bateria automática", eco) { eco = it; SettingsStore.put("eco.auto", it) }
                Footnote("Em segundo plano, com bateria em 20% ou menos ou com a economia de energia do Android ligada: pausa Hyperliquid, Coinbase e o livro da Bitget e atualiza a tela a cada 5 s. Binance, Bybit, OKX, liquidações e alertas continuam.")
            }
            if (!compact) T("Também pelo botão Notas na barra do topo.", Q.Muted, 11, modifier = Modifier.padding(top = 4.dp))
        }
        SettingGroup("Abas visíveis") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TABS.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { t -> Box(Modifier.width(if (compact) 168.dp else 196.dp)) { Toggle(tabLabel(t), t !in TabPrefs.hidden) { TabPrefs.toggle(t) } } }
                    }
                }
            }
            Footnote("Status fica sempre visível. Esconder uma aba não para a coleta de dados dela.")
        }
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        T(L(title).uppercase(BR), Q.Muted, 11, bold = true, tr = false, modifier = Modifier.padding(bottom = 6.dp))
        content()
    }
}
