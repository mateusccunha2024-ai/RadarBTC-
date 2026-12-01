package com.cunhac.btcradar.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Teste de ponta a ponta do Jarvis no aparelho (só na versão de teste, usado pelo emulador do CI):
 * baixa a IA leve, a voz e o microfone leve, exige respostas e testa o fallback após a queda simulada.
 * Qualquer download, resposta, voz ou microfone que falhar encerra o autoteste com "fim com erro".
 */
object JarvisSelfTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start(ctx: AppContext) = scope.launch {
        fun log(s: String) = runCatching { FileLog.info("selftest: $s") }

        suspend fun askAndCheck(q: String, tag: String, requireLocal: Boolean = false) {
            val n = Jarvis.messages.size
            Jarvis.ask(ctx, q)
            var w = 0
            while ((Jarvis.busy || Jarvis.messages.size < n + 2) && w < 240) {
                delay(1_000)
                w++
            }
            if (Jarvis.busy || Jarvis.messages.size < n + 2) {
                error("$tag: timeout esperando resposta para '$q'")
            }
            val r = Jarvis.messages.lastOrNull()
            if (r == null || r.user || r.text.isBlank()) {
                error("$tag: resposta vazia para '$q'")
            }
            if (requireLocal && r.engine != "IA local") {
                error("$tag: resposta não usou a IA nativa (motor=${r.engine})")
            }
            log("$tag '$q': ${w}s motor=${r.engine} cérebro=${Jarvis.brain} erro=${Jarvis.brainError?.take(200)} resposta=${r.text.take(160).replace('\n', ' ')}")
        }

        try {
            log("inicio (memória livre ${JarvisNative.freeRamMb()} MB)")
            JarvisSettings.useLlm(JarvisModels.LLM_LIGHT.id)
            JarvisSettings.useMic(JarvisModels.MIC_TINY.id)

            for (i in listOf(JarvisModels.LLM_LIGHT, JarvisModels.VOICE, JarvisModels.MIC_TINY)) {
                val t0 = System.currentTimeMillis()
                val ok = JarvisModels.installed(i) || JarvisModels.download(i)
                log("download ${i.id}: ${if (ok) "ok" else "falhou " + JarvisModels.errors[i.id]} em ${(System.currentTimeMillis() - t0) / 1000} s")
                if (!ok) error("download falhou: ${i.id}")
            }

            Jarvis.prepare().join()
            log("prepare: cérebro=${Jarvis.brain} voz=${Jarvis.voiceReady} mic=${Jarvis.micReady} desligados=${Jarvis.crashedList}")
            val localReady = Jarvis.ensureBrain()
            log("IA local carregada: $localReady estado=${Jarvis.brain} erro=${Jarvis.brainError?.take(200)}")
            if (!localReady || Jarvis.brain != BrainState.READY) {
                error("IA local não carregou: estado=${Jarvis.brain}, erro=${Jarvis.brainError}")
            }
            delay(8_000) // dá tempo para os dados ao vivo chegarem

            askAndCheck("Como está o BTC agora?", "pergunta inicial", requireLocal = true)
            askAndCheck("Plano de trade BTC", "pergunta de trade")
            askAndCheck("Onde estão as paredes?", "pergunta de liquidez")
            if (Jarvis.brain != BrainState.READY) {
                error("IA local não ficou pronta; estado=${Jarvis.brain}, erro=${Jarvis.brainError}")
            }

            // A IA cai no meio: o app deve continuar e responder com os dados do terminal.
            JarvisNative.crashLlmForTest()
            delay(2_000)
            askAndCheck("Como está o BTC agora?", "depois da queda simulada")

            Jarvis.retryCrashed()
            delay(2_000)
            askAndCheck("Onde estão as paredes?", "depois de Tentar de novo", requireLocal = true)

            val v = Jarvis.ensureVoice()
            log("voz carregou: $v")
            if (!v) error("modelo de voz não carregou")
            val speech = runCatching {
                JarvisNative.speak("Teste de voz do Jarvis.", JarvisSettings.voice!!.sid, 1f)
                "ok"
            }.getOrElse { "erro: ${it.message}" }
            log("voz falou: $speech")
            if (speech != "ok") error("síntese de voz falhou: $speech")

            val mic = Jarvis.ensureMic()
            log("microfone carregou: $mic")
            if (!mic) error("modelo de microfone não carregou")

            log("fim ok (memória livre ${JarvisNative.freeRamMb()} MB)")
        } catch (e: Throwable) {
            log("fim com erro: $e")
        }
    }
}
