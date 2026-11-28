package com.cunhac.btcradar.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Autoajuste diário (atualização 18): o Jarvis usa o que já mede para ficar melhor a cada dia, no próprio aparelho,
 * sem internet extra e sem custo. Uma vez a cada 20 h:
 *  1. confere os planos de trade dos dias encerrados (placar);
 *  2. recalibra a chance de alvo do Time Machine pelo que aconteceu de verdade (só com 10+ planos; quanto mais planos,
 *     mais peso tem o ajuste);
 *  3. marca os ativos em que os planos vêm batendo muito no stop (aviso nas respostas);
 *  4. refaz a parte fixa da prova (roteamento) e guarda a evolução e as perguntas que errou.
 */
object JarvisTune {
    /** Ajuste linear y = a + b·p, misturado com a identidade pelo peso [w] (0 = sem ajuste). */
    data class Calib(val a: Double, val b: Double, val w: Double, val n: Int) {
        fun apply(p: Double): Double = ((1 - w) * p + w * (a + b * p)).coerceIn(0.01, 0.99)
    }

    const val MIN_PLANS = 10
    const val WEAK_MIN = 8
    const val WEAK_STOP_RATE = 0.7

    /** Mínimos quadrados de "bateu o alvo" (0/1) contra a chance prevista. Sem dados suficientes, devolve null. */
    fun fit(pairs: List<Pair<Double, Boolean>>): Calib? {
        val n = pairs.size
        if (n < MIN_PLANS) return null
        val mx = pairs.sumOf { it.first } / n
        val my = pairs.count { it.second }.toDouble() / n
        val sxx = pairs.sumOf { (it.first - mx) * (it.first - mx) }
        val b = if (sxx < 1e-6) 0.0 else (pairs.sumOf { (it.first - mx) * ((if (it.second) 1.0 else 0.0) - my) } / sxx).coerceIn(0.0, 2.0)
        val a = my - b * mx
        return Calib(a, b, n / (n + 20.0), n)
    }

    /** Ativos com [WEAK_MIN]+ planos disparados e [WEAK_STOP_RATE]+ deles no stop. */
    fun weak(entries: List<ScoreEntry>): List<String> =
        entries.filter { it.outcome != null && it.outcome != "no_trigger" }.groupBy { it.symbol }
            .filter { (_, l) -> l.size >= WEAK_MIN && l.count { it.outcome == "stop" } >= WEAK_STOP_RATE * l.size }.keys.sorted()

    var calib by mutableStateOf(load()); private set
    var weakSymbols by mutableStateOf(SettingsStore.s("jv.tune.weak", "").split(',').filter { it.isNotBlank() }); private set
    var lastMs by mutableLongStateOf(SettingsStore.s("jv.tune.last", "0").toLongOrNull() ?: 0L); private set
    var days by mutableIntStateOf(SettingsStore.i("jv.tune.days", 0)); private set
    var routingMiss by mutableStateOf(SettingsStore.s("jv.tune.miss", "").split('|').filter { it.isNotBlank() }); private set
    val routingHist: List<Int> get() = SettingsStore.s("jv.tune.rhist", "").split(',').mapNotNull { it.toIntOrNull() }
    var running by mutableStateOf(false); private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun load(): Calib? {
        val n = SettingsStore.i("jv.tune.n", 0)
        if (n < MIN_PLANS) return null
        val a = SettingsStore.s("jv.tune.a", "").toDoubleOrNull() ?: return null
        val b = SettingsStore.s("jv.tune.b", "").toDoubleOrNull() ?: return null
        return Calib(a, b, n / (n + 20.0), n)
    }

    /** Chance de alvo corrigida pelo placar (ou a original, se ainda não há planos suficientes). */
    fun adjust(p: Double): Double = calib?.apply(p) ?: p

    fun isWeak(symbol: String) = symbol in weakSymbols

    /** Roda o ajuste se já passou o intervalo (em segundo plano; seguro chamar sempre). */
    fun dailyIfDue() {
        if (running || System.currentTimeMillis() - lastMs < 20 * 3_600_000L) return
        scope.launch { runCatching { run() }.onFailure { e -> runCatching { FileLog.info("jarvis: autoajuste falhou: ${e.message}") } } }
    }

    suspend fun run() {
        if (running) return
        running = true
        try {
            runCatching { ScoreBook.resolve() }
            val all = ScoreBook.all()
            val pairs = all.filter { it.outcome != null && it.outcome != "no_trigger" && it.pTarget != null }.map { it.pTarget!! to (it.outcome == "target") }
            fit(pairs)?.let { c ->
                calib = c
                SettingsStore.put("jv.tune.a", c.a.toString()); SettingsStore.put("jv.tune.b", c.b.toString()); SettingsStore.put("jv.tune.n", c.n)
            }
            weakSymbols = weak(all); SettingsStore.put("jv.tune.weak", weakSymbols.joinToString(","))

            val (ok, total) = JarvisEval.routing()
            val pct = ok * 100 / total.coerceAtLeast(1)
            SettingsStore.put("jv.tune.rhist", (routingHist + pct).takeLast(30).joinToString(","))
            routingMiss = JarvisEval.CASES.filter { c ->
                val r = Jarvis.route(c.q)
                !(r.kind == c.route && (c.topic == null || c.topic in r.topics || (c.route != "facts" && r.kind == c.route)) && (c.symbol == null || r.symbol == c.symbol))
            }.map { it.q }
            SettingsStore.put("jv.tune.miss", routingMiss.joinToString("|"))

            days++; SettingsStore.put("jv.tune.days", days)
            lastMs = System.currentTimeMillis(); SettingsStore.put("jv.tune.last", lastMs.toString())
            runCatching { FileLog.info("jarvis: autoajuste dia $days — planos ${pairs.size}, roteamento $pct%, ativos fracos ${weakSymbols.size}") }
        } finally { running = false }
    }
}
