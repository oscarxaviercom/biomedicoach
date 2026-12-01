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
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeminiAiProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) : CoachAiProvider {

    override suspend fun testConnection(config: AiConfig): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce una API Key de Gemini."))
        }
        val base = config.baseUrl.trimEnd('/')
        val url = "$base/v1beta/models/${config.model.trim()}:generateContent"
        val bodyJson = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive("Responde únicamente: OK")) })
                    })
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", config.apiKey.trim())
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError("Gemini", response.code, extractError(raw)))
                }
                val text = extractTextFromResponse(raw)
                "Conexión correcta (${config.model}): ${text.ifBlank { "OK" }}"
            }
        }
    }

    override suspend fun listModels(config: AiConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce una API Key de Gemini para cargar modelos."))
        }
        val base = config.baseUrl.trimEnd('/')
        val url = "$base/v1beta/models"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", config.apiKey.trim())
            .get()
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request, maxRetries = 1).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError("Gemini", response.code, extractError(raw)))
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val modelsArr = root["models"] as? JsonArray ?: return@use emptyList()
                modelsArr.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val methods = (obj["supportedGenerationMethods"] as? JsonArray)
                        ?.mapNotNull { it.jsonPrimitive.content }
                        .orEmpty()
                    if ("generateContent" in methods) {
                        obj["name"]?.jsonPrimitive?.content?.removePrefix("models/")
                    } else null
                }.sorted()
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
            return@withContext Result.failure(IllegalArgumentException("Falta configurar la API Key de Gemini."))
        }
        val base = config.baseUrl.trimEnd('/')
        val url = "$base/v1beta/models/${config.model.trim()}:generateContent"
        val bodyJson = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(prompt)) })
                        add(buildJsonObject {
                            put("inlineData", buildJsonObject {
                                put("mimeType", JsonPrimitive(mimeType))
                                put("data", JsonPrimitive(imageBase64))
                            })
                        })
                    })
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", config.apiKey.trim())
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHttpError("Gemini", response.code, extractError(raw)))
                }
                extractTextFromResponse(raw)
            }
        }
    }

    override fun streamChat(
        config: AiConfig,
        systemPrompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent> = flow {
        if (config.apiKey.isBlank()) {
            emit(AiStreamEvent.Error("Falta configurar la API Key de Gemini en Ajustes."))
            return@flow
        }

        val base = config.baseUrl.trimEnd('/')
        val url = "$base/v1beta/models/${config.model.trim()}:streamGenerateContent?alt=sse"

        val bodyJson = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", JsonPrimitive(systemPrompt)) })
                })
            })
            put("contents", buildJsonArray {
                history.forEach { msg ->
                    add(buildJsonObject {
                        put("role", JsonPrimitive(if (msg.role == ChatRole.USER) "user" else "model"))
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", JsonPrimitive(msg.content)) })
                        })
                    })
                }
            })
            put("generationConfig", buildJsonObject {
                put("temperature", JsonPrimitive(0.4))
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", config.apiKey.trim())
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            executeWithTransientRetry(okHttpClient, request).use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    emit(AiStreamEvent.Error(formatHttpError("Gemini", response.code, extractError(err))))
                    return@flow
                }
                val source = response.body?.source()
                if (source == null) {
                    emit(AiStreamEvent.Error("Respuesta vacía de Gemini."))
                    return@flow
                }
                while (currentCoroutineContext().isActive && !source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val payload = line.removePrefix("data:").trim()
                        if (payload.isNotEmpty() && payload != "[DONE]") {
                            val chunkText = extractTextFromResponse(payload)
                            if (chunkText.isNotEmpty()) {
                                emit(AiStreamEvent.Delta(chunkText))
                            }
                        }
                    }
                }
                emit(AiStreamEvent.Done)
            }
        } catch (e: Exception) {
            emit(AiStreamEvent.Error("Error de red con Gemini: ${e.message ?: "desconocido"}"))
        }
    }.flowOn(Dispatchers.IO)

    private fun extractTextFromResponse(rawJson: String): String {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val candidates = root["candidates"] as? JsonArray ?: return ""
            val first = candidates.firstOrNull()?.jsonObject ?: return ""
            val content = first["content"] as? JsonObject ?: return ""
            val parts = content["parts"] as? JsonArray ?: return ""
            parts.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }.joinToString("")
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
