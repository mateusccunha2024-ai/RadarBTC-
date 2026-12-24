package com.cunhac.btcradar.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cunhac.btcradar.data.net.Net
import kotlinx.coroutines.delay
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Configuração remota segura: recebe apenas parâmetros e textos conhecidos pelo app.
 * Nunca baixa nem executa código. Cache last-known-good preserva funcionamento offline.
 */
object RemoteConfig {
    private const val URL = "https://raw.githubusercontent.com/mateusccunha2024-ai/RadarBTC-/main/remote-config/radarbtc.json"
    private const val CACHE_KEY = "remote.config.last_good"
    private const val REFRESH_MS = 5 * 60_000L

    var announcement by mutableStateOf("")
        private set
    var serverVersion by mutableStateOf(0)
        private set
    var lastSuccessMs by mutableStateOf<Long?>(null)
        private set
    var status by mutableStateOf("Carregando configuração remota…")
        private set

    private var initialized = false

    /** Carrega o último estado válido antes de tentar a rede. */
    fun initialize() {
        if (initialized) return
        initialized = true
        val cached = SettingsStore.s(CACHE_KEY, "")
        if (cached.isNotBlank()) runCatching { apply(cached, persist = false) }
    }

    suspend fun run() {
        initialize()
        while (true) {
            runCatching {
                val raw = Net.getJson(URL).toString()
                apply(raw, persist = true)
            }.onSuccess {
                status = "Configuração remota sincronizada"
            }.onFailure {
                status = if (lastSuccessMs == null) "Offline — usando configuração padrão" else "Offline — mantendo última configuração válida"
            }
            delay(REFRESH_MS)
        }
    }

    private fun apply(raw: String, persist: Boolean) {
        val root = Net.parse(raw).jsonObject
        val schema = root["schemaVersion"]?.jsonPrimitive?.content?.toIntOrNull()
            ?: error("schemaVersion ausente")
        require(schema == 1) { "Schema remoto incompatível: $schema" }

        val version = root["version"]?.jsonPrimitive?.content?.toIntOrNull()
            ?: error("version ausente")
        require(version >= 1) { "Versão de configuração inválida" }

        val message = root["announcement"]?.jsonPrimitive?.content ?: ""
        require(message.length <= 180) { "Aviso remoto excede 180 caracteres" }

        val refresh = root["refreshMs"]?.jsonPrimitive?.content?.toIntOrNull() ?: 1_000
        require(refresh in 250..5_000) { "refreshMs fora do intervalo permitido" }

        // Validação completa antes de alterar qualquer estado (aplicação atômica).
        announcement = message
        serverVersion = version
        AppRuntimeConfig.refreshMs = refresh
        lastSuccessMs = System.currentTimeMillis()
        if (persist) SettingsStore.put(CACHE_KEY, raw)
    }
}

/** Parâmetros aplicados em runtime sem reiniciar conexões ou instalar outro APK/MSI. */
object AppRuntimeConfig {
    var refreshMs by mutableStateOf(1_000)
        private set

    fun applyTo(ctx: AppContext) {
        ctx.hub.refreshMs = refreshMs
    }
}
