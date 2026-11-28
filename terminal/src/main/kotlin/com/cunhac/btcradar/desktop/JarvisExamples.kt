package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.data.net.Net
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Aprendizado diário gratuito (atualização 20): as respostas aprovadas com 👍, deste aparelho e de todos os aparelhos
 * ligados ao cérebro na nuvem, viram exemplos. Antes de cada resposta da IA, os 2 exemplos mais parecidos com a pergunta
 * entram no prompt como referência de estilo e de assunto (nunca de números: os números continuam vindo só dos dados).
 * Não treina pesos nem usa GPU: melhora a cada 👍 novo, sem custo.
 */
object JarvisExamples {
    @Volatile private var shared: List<Pair<String, String>> = emptyList()
    @Volatile private var localCache: List<Pair<String, String>>? = null

    fun setShared(list: List<Pair<String, String>>) { shared = list.filter { it.first.isNotBlank() && it.second.isNotBlank() }.take(300) }
    fun invalidate() { localCache = null }

    private fun local(): List<Pair<String, String>> = localCache ?: runCatching {
        val f = File(JarvisNative.modelsDir, "avaliacoes.jsonl")
        if (!f.exists()) emptyList() else f.readLines().takeLast(500).mapNotNull { l ->
            val o = runCatching { Net.parse(l).jsonObject }.getOrNull() ?: return@mapNotNull null
            if ((o["ok"] as? JsonPrimitive)?.booleanOrNull != true) return@mapNotNull null
            (o["q"]?.jsonPrimitive?.content ?: return@mapNotNull null) to (o["a"]?.jsonPrimitive?.content ?: return@mapNotNull null)
        }
    }.getOrDefault(emptyList()).also { localCache = it }

    val count: Int get() = (local() + shared).distinctBy { it.first }.size

    private fun words(s: String) = JarvisText.fold(s).split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()

    /** Os [n] exemplos mais parecidos (pelo menos 2 palavras em comum). */
    fun pick(q: String, n: Int = 2): List<Pair<String, String>> {
        val w = words(q)
        if (w.isEmpty()) return emptyList()
        return (local() + shared).distinctBy { it.first }
            .map { it to (words(it.first) intersect w).size }.filter { it.second >= 2 }
            .sortedByDescending { it.second }.take(n).map { it.first }
    }

    /** Texto para o prompt da IA (vazio se não houver exemplo parecido). */
    fun promptBlock(q: String): String {
        val ex = pick(q)
        if (ex.isEmpty()) return ""
        return "\nAPPROVED EXAMPLES (style and topic reference only; never copy their numbers, use only the FACTS):\n" +
            ex.joinToString("\n") { (eq, ea) -> "Q: ${eq.take(200)}\nA: ${ea.take(400)}" } + "\n"
    }
}
