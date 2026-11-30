package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.data.net.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Provedor opcional de IA remota para o chat do Jarvis.
 * A chave é fornecida no campo do chat e armazenada cifrada pelo Windows DPAPI (CurrentUser).
 * Nunca é gravada em texto puro, logs, arquivos do projeto ou no Git.
 *
 * O DeepSeek recebe somente a pergunta, o histórico curto e os fatos que o RadarBTC
 * já selecionou para responder. O roteamento de ferramentas, os cálculos e a validação
 * numérica continuam sob controle do app.
 */
object JarvisDeepSeek {
    private const val BASE_URL = "https://api.deepseek.com/chat/completions"
    const val MODEL = "deepseek-flash"
    private val media = "application/json; charset=utf-8".toMediaType()

    val enabled: Boolean get() = true

    /**
     * A chave fica cifrada com Windows DPAPI (CurrentUser) antes de ser gravada
     * nas Preferences do usuário. O texto puro nunca vai para disco, logs ou Git.
     */
    val apiKey: String?
        get() = runCatching {
            val encoded = SettingsStore.s("jv.deepseek.key.dpapi", "")
            if (encoded.isBlank() || !System.getProperty("os.name", "").contains("win", true)) return@runCatching null
            val encrypted = java.util.Base64.getDecoder().decode(encoded)
            com.sun.jna.platform.win32.Crypt32Util.cryptUnprotectData(encrypted).toString(Charsets.UTF_8)
                .trim().takeIf { it.length >= 20 }
        }.getOrNull()

    val configured: Boolean get() = enabled && apiKey != null

    fun saveApiKey(value: String): Boolean {
        val clean = value.trim()
        if (clean.length !in 20..300 || !clean.startsWith("sk-")) return false
        if (!System.getProperty("os.name", "").contains("win", true)) return false
        return runCatching {
            val encrypted = com.sun.jna.platform.win32.Crypt32Util.cryptProtectData(clean.toByteArray(Charsets.UTF_8))
            SettingsStore.put("jv.deepseek.key.dpapi", java.util.Base64.getEncoder().encodeToString(encrypted))
            apiKey == clean
        }.getOrDefault(false)
    }

    fun clearApiKey() {
        SettingsStore.put("jv.deepseek.key.dpapi", "")
    }

    fun useEnabled(value: Boolean) {
        SettingsStore.put("jv.deepseek.enabled", value)
    }

    suspend fun complete(
        system: String,
        messages: List<Pair<String, String>>,
        maxTokens: Int,
        temperature: Double,
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey ?: throw IOException(
            "Cole sua chave da DeepSeek no campo abaixo da conversa do Jarvis."
        )
        val payload = buildJsonObject {
            put("model", MODEL)
            put("stream", false)
            put("max_tokens", maxTokens.coerceIn(16, 600))
            put("temperature", temperature.coerceIn(0.0, 2.0))
            put("thinking", buildJsonObject { put("type", "disabled") })
            put("messages", buildJsonArray {
                add(buildJsonObject { put("role", "system"); put("content", system) })
                messages.takeLast(6).forEach { (role, text) ->
                    add(buildJsonObject {
                        put("role", if (role == "assistant") "assistant" else "user")
                        put("content", text.take(1800))
                    })
                }
            })
        }.toString()

        val client = Net.client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(75, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder()
            .url(BASE_URL)
            .header("Authorization", "Bearer $key")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(media))
            .build()

        val raw = client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val reason = when (response.code) {
                    401 -> "Chave DeepSeek inválida (HTTP 401)."
                    402 -> "Saldo da API DeepSeek insuficiente (HTTP 402)."
                    429 -> "Limite temporário da API DeepSeek (HTTP 429). Tente novamente."
                    else -> "DeepSeek HTTP ${response.code}: ${body.take(180)}"
                }
                throw IOException(reason)
            }
            body
        }
        val answer = Net.parse(raw).jsonObject["choices"]?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")
            ?.jsonPrimitive?.contentOrNull.orEmpty().trim()
        if (answer.isBlank()) throw IOException("DeepSeek retornou uma resposta vazia.")
        answer
    }
}

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]