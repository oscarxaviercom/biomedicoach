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
class OpenAiCompatibleProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) : CoachAiProvider {

    override suspend fun testConnection(config: AiConfig): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce una API Key."))
        }
        val url = "${config.baseUrl.trimEnd('/')}/chat/completions"
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(config.model.trim()))
            put("max_tokens", JsonPrimitive(16))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", JsonPrimitive("Responde únicamente: OK"))
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError(config.provider.displayName, response.code, extractError(raw)))
                }
                val content = runCatching {
                    val root = json.parseToJsonElement(raw).jsonObject
                    val choices = root["choices"] as? JsonArray
                    choices?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                }.getOrNull().orEmpty()
                "Conexión correcta (${config.model}): ${content.ifBlank { "OK" }}"
            }
        }
    }

    override suspend fun listModels(config: AiConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce una API Key para cargar modelos."))
        }
        val url = "${config.baseUrl.trimEnd('/')}/models"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .get()
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request, maxRetries = 1).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError(config.provider.displayName, response.code, extractError(raw)))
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
            return@withContext Result.failure(IllegalArgumentException("Falta configurar la API Key."))
        }
        val url = "${config.baseUrl.trimEnd('/')}/chat/completions"
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(config.model.trim()))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", JsonPrimitive("text"))
                            put("text", JsonPrimitive(prompt))
                        })
                        add(buildJsonObject {
                            put("type", JsonPrimitive("image_url"))
                            put("image_url", buildJsonObject {
                                put("url", JsonPrimitive("data:$mimeType;base64,$imageBase64"))
                            })
                        })
                    })
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError(config.provider.displayName, response.code, extractError(raw)))
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val choices = root["choices"] as? JsonArray
                choices?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content.orEmpty()
            }
        }
    }

    override fun streamChat(
        config: AiConfig,
        systemPrompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent> = flow {
        if (config.apiKey.isBlank()) {
            emit(AiStreamEvent.Error("Falta configurar la API Key en Ajustes."))
            return@flow
        }

        val url = "${config.baseUrl.trimEnd('/')}/chat/completions"
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(config.model.trim()))
            put("stream", JsonPrimitive(true))
            put("temperature", JsonPrimitive(0.4))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("system"))
                    put("content", JsonPrimitive(systemPrompt))
                })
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
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    emit(AiStreamEvent.Error(formatHttpError(config.provider.displayName, response.code, extractError(err))))
                    return@flow
                }
                val source = response.body?.source()
                if (source == null) {
                    emit(AiStreamEvent.Error("Respuesta vacía del proveedor."))
                    return@flow
                }
                while (currentCoroutineContext().isActive && !source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val payload = line.removePrefix("data:").trim()
                        if (payload == "[DONE]") break
                        if (payload.isNotEmpty()) {
                            val deltaText = extractStreamDelta(payload)
                            if (deltaText.isNotEmpty()) {
                                emit(AiStreamEvent.Delta(deltaText))
                            }
                        }
                    }
                }
                emit(AiStreamEvent.Done)
            }
        } catch (e: Exception) {
            emit(AiStreamEvent.Error("Error de red: ${e.message ?: "desconocido"}"))
        }
    }.flowOn(Dispatchers.IO)

    private fun extractStreamDelta(rawJson: String): String {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val choices = root["choices"] as? JsonArray ?: return ""
            val first = choices.firstOrNull()?.jsonObject ?: return ""
            val delta = first["delta"] as? JsonObject ?: return ""
            delta["content"]?.jsonPrimitive?.content.orEmpty()
        }.getOrDefault("")
    }

    private fun extractError(rawJson: String): String {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull() ?: rawJson.take(200)
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
