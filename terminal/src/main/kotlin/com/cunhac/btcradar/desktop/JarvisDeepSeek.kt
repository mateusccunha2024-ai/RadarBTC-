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
 * A chave é lida somente de DEEPSEEK_API_KEY (variável de ambiente):
 * nunca é gravada em Preferences, logs, arquivos do projeto ou no Git.
 *
 * O DeepSeek recebe somente a pergunta, o histórico curto e os fatos que o RadarBTC
 * já selecionou para responder. O roteamento de ferramentas, os cálculos e a validação
 * numérica continuam sob controle do app.
 */
object JarvisDeepSeek {
    private const val BASE_URL = "https://api.deepseek.com/chat/completions"
    const val MODEL = "deepseek-flash"
    private val media = "application/json; charset=utf-8".toMediaType()

    val enabled: Boolean
        get() = SettingsStore.b("jv.deepseek.enabled", true)

    val apiKey: String?
        get() = System.getenv("DEEPSEEK_API_KEY")?.trim()?.takeIf { it.length >= 20 }

    val configured: Boolean get() = enabled && apiKey != null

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
            "Chave ausente. Configure DEEPSEEK_API_KEY nas variáveis de ambiente do Windows e reinicie o RadarBTC."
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