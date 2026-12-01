package com.coachbiomedico.app.data.ai

import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.ChatMessage
import com.coachbiomedico.app.domain.model.ChatRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnthropicAiProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) : CoachAiProvider {

    override suspend fun testConnection(config: AiConfig): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce una API Key de Anthropic."))
        }
        val url = "${config.baseUrl.trimEnd('/')}/messages"
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(config.model.trim()))
            put("max_tokens", JsonPrimitive(64))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", JsonPrimitive("Responde únicamente: OK"))
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError("Anthropic", response.code, extractError(raw)))
                }
                val text = runCatching {
                    val root = json.parseToJsonElement(raw).jsonObject
                    val content = root["content"] as? JsonArray
                    content?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                }.getOrNull().orEmpty()
                "Conexión correcta (${config.model}): ${text.ifBlank { "OK" }}"
            }
        }
    }

    override suspend fun listModels(config: AiConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce una API Key de Anthropic."))
        }
        val url = "${config.baseUrl.trimEnd('/')}/models"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .get()
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request, maxRetries = 1).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError("Anthropic", response.code, extractError(raw)))
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val dataArr = root["data"] as? JsonArray ?: return@use emptyList()
                dataArr.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content }.sorted()
            }
        }
    }

    override suspend fun analyzeImage(
        config: AiConfig,
        prompt: String,
        imageBase64: String,
        mimeType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Falta configurar la API Key de Anthropic."))
        }
        val url = "${config.baseUrl.trimEnd('/')}/messages"
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(config.model.trim()))
            put("max_tokens", JsonPrimitive(512))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", JsonPrimitive("image"))
                            put("source", buildJsonObject {
                                put("type", JsonPrimitive("base64"))
                                put("media_type", JsonPrimitive(mimeType))
                                put("data", JsonPrimitive(imageBase64))
                            })
                        })
                        add(buildJsonObject {
                            put("type", JsonPrimitive("text"))
                            put("text", JsonPrimitive(prompt))
                        })
                    })
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError("Anthropic", response.code, extractError(raw)))
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val content = root["content"] as? JsonArray
                content?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content.orEmpty()
            }
        }
    }

    override fun streamChat(
        config: AiConfig,
        systemPrompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent> = flow {
        if (config.apiKey.isBlank()) {
            emit(AiStreamEvent.Error("Falta configurar la API Key de Anthropic en Ajustes."))
            return@flow
        }

        val url = "${config.baseUrl.trimEnd('/')}/messages"
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(config.model.trim()))
            put("max_tokens", JsonPrimitive(2048))
            put("stream", JsonPrimitive(true))
            put("system", JsonPrimitive(systemPrompt))
            put("messages", buildJsonArray {
                history.forEach { msg ->
                    add(buildJsonObject {
                        put("role", JsonPrimitive(if (msg.role == ChatRole.USER) "user" else "assistant"))
                        put("content", JsonPrimitive(msg.content))
                    })
                }
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    emit(AiStreamEvent.Error(formatHttpError("Anthropic", response.code, extractError(err))))
                    return@flow
                }
                val source = response.body?.source()
                if (source == null) {
                    emit(AiStreamEvent.Error("Respuesta vacía de Anthropic."))
                    return@flow
                }
                while (currentCoroutineContext().isActive && !source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val payload = line.removePrefix("data:").trim()
                        if (payload.isNotEmpty()) {
                            val delta = extractStreamDelta(payload)
                            if (delta.isNotEmpty()) {
                                emit(AiStreamEvent.Delta(delta))
                            }
                        }
                    }
                }
                emit(AiStreamEvent.Done)
            }
        } catch (e: Exception) {
            emit(AiStreamEvent.Error("Error de red con Anthropic: ${e.message ?: "desconocido"}"))
        }
    }.flowOn(Dispatchers.IO)

    private fun extractStreamDelta(rawJson: String): String {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            if (root["type"]?.jsonPrimitive?.content == "content_block_delta") {
                val delta = root["delta"] as? JsonObject ?: return ""
                delta["text"]?.jsonPrimitive?.content.orEmpty()
            } else {
                ""
            }
        }.getOrDefault("")
    }

    private fun extractError(rawJson: String): String {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull() ?: rawJson.take(200)
    }

    private companion object {
        const val ANTHROPIC_VERSION = "2023-06-01"
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
