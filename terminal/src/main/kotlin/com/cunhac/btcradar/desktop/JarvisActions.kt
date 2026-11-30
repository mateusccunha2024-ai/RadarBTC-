package com.cunhac.btcradar.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cunhac.btcradar.engine.CORE_VENUES

/**
 * Pedidos que o Jarvis (ou atalhos) fazem à interface. A tela observa estes valores e obedece:
 * trocar de aba, reler filtros salvos, abrir o menu de visualização e mostrar o "varredura" de confirmação.
 * Nenhuma ação envia ordens nem mexe em dinheiro: só muda o que aparece na tela.
 */
object AppControl {
    /** Aba pedida (id interno de [TABS]); a tela troca e limpa. */
    var tab by mutableStateOf<String?>(null)
    /** Muda quando um filtro salvo foi alterado por fora: as abas releem o SettingsStore. */
    var nonce by mutableIntStateOf(0); private set
    /** Momento da última ação (dispara a animação de varredura do HUD). */
    var actedAt by mutableLongStateOf(0L); private set
    var settingsRequest by mutableIntStateOf(0); private set

    /** Aba na tela agora (a tela atualiza). */
    var currentTab: String = ""
    var jarvisToggle by mutableIntStateOf(0); private set

    /** Frase do último pedido (sem acento): os painéis com páginas abrem a página cujo título aparece nela. Vale por 3 s. */
    var pageHint: String? = null; private set
    var pageHintAt by mutableLongStateOf(0L); private set
    fun hintPage(q: String) { pageHint = q; pageHintAt = System.currentTimeMillis() }
    /** Índice da página pedida entre [titles] (títulos das páginas), ou null. */
    fun pageFor(titles: List<String>): Int? {
        val h = pageHint ?: return null
        if (System.currentTimeMillis() - pageHintAt > 3_000) return null
        return titles.indexOfFirst { t -> t.split(" · ").any { p -> p.isNotBlank() && " ${JarvisText.fold(p)} " in h } }.takeIf { it >= 0 }
    }

    fun open(tabId: String) { tab = tabId; acted() }
    /** Próxima (+1) ou anterior (−1) aba visível, em volta. */
    fun step(d: Int) {
        val l = orderedVisibleTabs(); if (l.isEmpty()) return
        // Toques rápidos: parte da aba já pedida (a tela ainda não trocou), senão pulava abas.
        val i = l.indexOf(tab ?: currentTab).coerceAtLeast(0)
        open(l[(i + d + l.size) % l.size])
    }
    fun toggleJarvis() { jarvisToggle++ }
    fun filtersChanged() { nonce++; acted() }
    fun openSettings() { settingsRequest++; acted() }
    fun acted() { actedAt = System.currentTimeMillis() }
}

/** Abas visíveis na ordem da barra (atalhos Ctrl+1…9). */
fun orderedVisibleTabs(): List<String> = orderedTabs(TabPrefs.visible)

/**
 * Jarvis controlando o app por comando (texto ou voz), sem depender da IA local:
 * "abre o livro da Binance agrupado em 100", "vai para ETFs", "tema claro", "aumenta o zoom",
 * "grandes negócios acima de 5 BTC", "testa o alerta". Vários pedidos na mesma frase com "e" / "depois".
 */
object JarvisActions {
    /** Verbos de comando: sem um deles a frase é pergunta sobre dados ("como está o livro?"), não ação. */
    private val VERBS = listOf(
        "abre", "abra", "abrir", "abri", "mostra", "mostre", "mostrar", "exibe", "exiba", "vai para", "va para", "ir para", "vamos para", "leva", "leve",
        "muda", "mude", "mudar", "troca", "troque", "trocar", "coloca", "coloque", "poe", "ponha", "liga", "ligue", "ligar", "desliga", "desligue",
        "ativa", "ative", "desativa", "desative", "aumenta", "aumente", "diminui", "diminua", "reduz", "reduza", "amplia", "amplie",
        "agrupa", "agrupe", "agrupar", "filtra", "filtre", "testa", "teste", "testar", "pausa", "pausar", "silencia", "retoma", "retomar", "seleciona", "selecione", "usa", "use", "volta", "volte",
        // Inglês só em frases completas: "open" sozinho pegava "open interest" e virava comando.
        "open the", "show me", "show the", "go to", "switch to", "set the", "turn on", "turn off", "enable", "disable", "zoom in", "zoom out",
        "increase the", "decrease the", "test the", "select the",
    )

    /** Abas e os nomes que a pessoa usa para elas (já sem acento, minúsculas). Mais específicos primeiro. */
    private val TAB_ALIASES = listOf(
        "LIQUIDITY HISTORY" to listOf("historico de paredes", "historico das paredes", "wall history", "liquidity history"),
        "ORDERFLOW" to listOf("livro de ofertas", "livro", "order book", "orderbook", "book", "orderflow"),
        "FOOTPRINT" to listOf("footprint", "perfil de volume", "volume profile"),
        "LIQUIDITY WALLS" to listOf("paredes", "parede", "walls"),
        "MAGNET ZONES" to listOf("zonas ima", "zona ima", "zonas de atracao", "ima", "magnet"),
        "LONG & SHORT FLOW" to listOf("long short", "long/short", "long e short", "fluxo", "cvd", "flow"),
        "MARKET FLOW CORRELATION" to listOf("correlacao", "correlation"),
        "LARGE TRADES" to listOf("grandes negocios", "grandes trades", "large trades", "baleias", "whales"),
        "LIQUIDATION RADAR" to listOf("radar de liquidacoes", "liquidacoes", "heatmap", "mapa de calor", "radar"),
        "ETFs" to listOf("etfs", "etf"),
        "MACRO" to listOf("radar macro", "macro", "calendario", "agenda", "juros"),
        "ALERTAS" to listOf("alertas", "alerta", "avisos", "alerts"),
        "STATUS" to listOf("status", "conexoes", "diagnostico", "log"),
    )

    data class Result(val done: List<String>) { val text get() = done.joinToString(" · ") }

    private fun norm(q: String) = " " + JarvisText.fold(q).replace(Regex("[^\\p{L}\\p{N}.,/% ]"), " ").replace(Regex("\\s+"), " ").trim() + " "

    /** É um pedido de ação? (tem verbo de comando, ou é uma ordem curta de filtro/tema). */
    fun isCommand(q: String): Boolean {
        val f = norm(q)
        return VERBS.any { " $it " in f } || Regex(" (tema|modo) (claro|escuro) | (dark|light) (mode|theme) ").containsMatchIn(f)
    }

    /** Executa os pedidos da frase; null se não for comando (aí a pergunta segue para os dados). */
    fun handle(ctx: AppContext?, q: String): Result? {
        if (!isCommand(q)) return null
        AppControl.hintPage(norm(q))
        val done = ArrayList<String>()
        // "abre o livro da binance e depois vai para etfs" → partes independentes
        val parts = norm(q).split(Regex(" (e depois|depois|e entao|entao|and then|then|;) | e (?=(abre|abra|mostra|vai|muda|troca|coloca|liga|desliga|ativa|aumenta|diminui|testa|tema|modo|agrupa|filtra) )"))
        for (p in parts) done += step(ctx, " ${p.trim()} ")
        // Nada reconhecido: era pergunta com cara de comando ("mostra o funding") → segue para os dados.
        return if (done.isEmpty()) null else Result(done)
    }

    private fun num(f: String, rx: Regex) = rx.find(f)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()

    private fun step(ctx: AppContext?, f: String): List<String> {
        val out = ArrayList<String>()

        // Tema, zoom, fonte, notas
        when {
            Regex(" (tema|modo) claro | light (mode|theme) | claro ").containsMatchIn(f) && (" tema " in f || " modo " in f || " light " in f) -> { Look.useDark(false); AppControl.acted(); out += L("Tema claro") }
            Regex(" (tema|modo) escuro | dark (mode|theme) ").containsMatchIn(f) -> { Look.useDark(true); AppControl.acted(); out += L("Tema escuro") }
        }
        if (Regex(" (zoom|tela|interface|tamanho) ").containsMatchIn(f) || " zoom in " in f || " zoom out " in f) {
            when {
                Regex(" (aumenta|aumente|amplia|amplie|increase|zoom in|maior) ").containsMatchIn(f) -> { UiScale.inc(); AppControl.acted(); out += L("Zoom") + " ${(UiScale.scale * 100).toInt()}%" }
                Regex(" (diminui|diminua|reduz|reduza|decrease|zoom out|menor) ").containsMatchIn(f) -> { UiScale.dec(); AppControl.acted(); out += L("Zoom") + " ${(UiScale.scale * 100).toInt()}%" }
                Regex(" (normal|padrao|100) ").containsMatchIn(f) -> { UiScale.reset(); AppControl.acted(); out += L("Zoom") + " 100%" }
            }
        }
        if (Regex(" (fonte|letra|texto|font) ").containsMatchIn(f)) {
            val i = FONT_SIZES.indexOfFirst { it >= UiScale.font - 0.01f }.coerceAtLeast(0)
            when {
                Regex(" (maior|aumenta|aumente|increase|bigger) ").containsMatchIn(f) -> { UiScale.useFont(FONT_SIZES[(i + 1).coerceAtMost(FONT_SIZES.lastIndex)]); AppControl.acted(); out += L("Fonte") + " ${(UiScale.font * 100).toInt()}%" }
                Regex(" (menor|diminui|diminua|decrease|smaller) ").containsMatchIn(f) -> { UiScale.useFont(FONT_SIZES[(i - 1).coerceAtLeast(0)]); AppControl.acted(); out += L("Fonte") + " ${(UiScale.font * 100).toInt()}%" }
            }
        }
        if (Regex(" (notas|explicacoes|dicas|notes) ").containsMatchIn(f)) {
            val on = !Regex(" (desliga|desligue|esconde|esconda|oculta|tira|hide|off|disable|desativa) ").containsMatchIn(f)
            Look.useFootnotes(on); AppControl.acted(); out += if (on) L("Notas ligadas") else L("Notas desligadas")
        }
        if (Regex(" (daltonico|daltonismo|colorblind) ").containsMatchIn(f)) {
            val on = !Regex(" (desliga|desligue|desativa|off|disable) ").containsMatchIn(f)
            Look.useColorblind(on); AppControl.acted(); out += if (on) L("Cores para daltonismo") else L("Cores normais")
        }
        if (Regex(" (configuracoes|visualizacao|settings) ").containsMatchIn(f)) { AppControl.openSettings(); out += L("Abri ⚙ Visualização") }

        // Alerta de teste
        if (Regex(" (testa|teste|testar|test) (o |a |um |uma )?(alerta|aviso|notificacao|alert|notification) ").containsMatchIn(f)) {
            if (ctx != null) ctx.alerts.test() else runCatching { Platform.notify("StomperBTC · " + L("Teste"), L("Os alertas estão chegando neste aparelho.")) }
            AppControl.acted(); out += L("Alerta de teste enviado (resultado em Alertas › Avisos enviados)")
        }

        // Pausar / retomar alertas
        if (ctx != null && Regex(" (pausa|pause|pausar|silencia|silencie|silenciar|mute) (os |as )?(alertas|avisos|alerts) ").containsMatchIn(f)) {
            val h = num(f, Regex(" (\\d+) ?h(?:ora|oras)? ")) ?: 1.0
            ctx.alerts.pause((h * 60).toInt()); AppControl.acted(); out += L("Alertas pausados por") + " ${h.toInt()} h"
        }
        if (ctx != null && Regex(" (retoma|retome|retomar|reativa|reative|volta|volte|unmute|resume) (os |as )?(alertas|avisos|alerts) ").containsMatchIn(f)) {
            ctx.alerts.resume(); AppControl.acted(); out += L("Alertas retomados")
        }

        // Aba pedida
        val tab = TAB_ALIASES.firstOrNull { (_, names) -> names.any { " $it " in f } }?.first
        // Corretora do livro ("livro da binance", "só a okx", "consolidado")
        val venue = CORE_VENUES.indexOfFirst { " ${JarvisText.fold(it.label)} " in f }.takeIf { it >= 0 }
        val consolidated = " consolidado " in f || " todas " in f || " all venues " in f
        val gran = num(f, Regex(" (?:agrupa\\w*|agrupad\\w*|agrupamento|faixas? de|group\\w*)(?: em| de| por| by)? (\\d+(?:[.,]\\d+)?) "))
        val levels = num(f, Regex(" (\\d+) (?:niveis|levels) | (?:niveis|levels)(?: em| de)? (\\d+) ")) ?: Regex(" (?:niveis|levels)(?: em| de)? (\\d+) ").find(f)?.groupValues?.get(1)?.toDoubleOrNull()
        val minBtc = num(f, Regex(" (?:acima de|maior(?:es)? que|a partir de|minimo(?: de)?|min|above|over) (\\d+(?:[.,]\\d+)?) ?btc "))

        val bookish = tab == "ORDERFLOW" || (tab == null && (venue != null || consolidated || gran != null || levels != null) && " livro " in f)
        if (bookish || (tab == null && (gran != null || levels != null))) {
            if (venue != null || consolidated) { SettingsStore.put("of.venue", if (consolidated || venue == null) 0 else venue + 1); out += L("Livro") + ": " + (if (consolidated || venue == null) L("consolidado") else CORE_VENUES[venue].label) }
            gran?.let { g ->
                val opts = listOf(0.0, 1.0, 5.0, 10.0, 50.0, 100.0)
                val i = opts.indices.minByOrNull { kotlin.math.abs(opts[it] - g) } ?: 0
                SettingsStore.put("of.gran", i); out += L("Agrupar") + " " + (if (i == 0) L("exato") else opts[i].toInt().toString())
            }
            levels?.let { n ->
                val opts = listOf(25, 50, 100, 200, 500)
                val i = opts.indices.minByOrNull { kotlin.math.abs(opts[it] - n) } ?: 1
                SettingsStore.put("of.lev", i); out += L("Níveis") + " ${opts[i]}"
            }
            AppControl.filtersChanged()
            if (tab == null) { AppControl.open("ORDERFLOW") }
        }
        if (tab == "LARGE TRADES" && minBtc != null) {
            ctx?.hub?.large?.minBtc = minBtc; SettingsStore.put("lt.min", minBtc); AppControl.filtersChanged(); out += L("Mínimo") + " " + num(minBtc, 1) + " BTC"
        }
        if (tab != null && tab in TABS) {
            if (tab !in TabPrefs.visible) TabPrefs.toggle(tab)
            AppControl.open(tab); out.add(0, L("Abri") + " " + L(tabLabel(tab)))
        }
        return out
    }

    /** Lista curta para a ajuda e para a IA. */
    val EXAMPLES = listOf("abre o livro da Binance agrupado em 100", "vai para ETFs", "tema claro", "aumenta o zoom",
        "grandes negócios acima de 5 BTC", "liga as notas", "testa o alerta", "pausa os alertas por 1 hora")
}
