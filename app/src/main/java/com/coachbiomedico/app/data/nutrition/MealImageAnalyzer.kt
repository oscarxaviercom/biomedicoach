package com.coachbiomedico.app.data.nutrition

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.coachbiomedico.app.data.ai.AiProviderRouter
import com.coachbiomedico.app.data.ai.AiStreamEvent
import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.ChatMessage
import com.coachbiomedico.app.domain.model.ChatRole
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class EstimatedMealDto(
    val description: String,
    val estimatedKcal: Int? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val notes: String = ""
)

@Singleton
class MealImageAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val aiProviderRouter: AiProviderRouter,
    private val json: Json
) {

    suspend fun analyzeMealUri(
        uri: Uri,
        config: AiConfig,
        userNote: String = ""
    ): Result<EstimatedMealDto> = withContext(Dispatchers.IO) {
        val base64 = encodeResizedJpeg(uri)
            ?: return@withContext Result.failure(IllegalArgumentException("No se pudo leer la imagen seleccionada."))

        val noteBlock = if (userNote.isNotBlank()) {
            "\nAclaración importante del usuario sobre ingredientes o cantidades: ${userNote.trim()}"
        } else ""

        val prompt = """
            Analiza esta imagen de comida y estima de forma realista las calorías y macronutrientes totales de la ración visible.$noteBlock
            Devuelve ÚNICAMENTE un objeto JSON válido (sin markdown, sin texto extra) con este formato exacto:
            {"description":"Plato breve descriptivo","estimatedKcal":520,"proteinG":28.0,"carbsG":45.0,"fatG":22.0,"notes":"Observación breve si hay ingredientes ocultos o aceite"}
        """.trimIndent()

        aiProviderRouter.analyzeImage(config, prompt, base64, "image/jpeg").mapCatching { raw ->
            parseMealJson(raw)
        }
    }

    suspend fun recalculateMeal(
        uri: Uri?,
        previous: EstimatedMealDto,
        correctionNote: String,
        config: AiConfig
    ): Result<EstimatedMealDto> = withContext(Dispatchers.IO) {
        if (correctionNote.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Escribe qué quieres corregir o aclarar."))
        }
        val prompt = """
            Estimación previa de la comida:
            - Descripción: ${previous.description}
            - Kcal: ${previous.estimatedKcal ?: 0}
            - Proteínas: ${previous.proteinG ?: 0.0} g
            - Carbohidratos: ${previous.carbsG ?: 0.0} g
            - Grasas: ${previous.fatG ?: 0.0} g

            Corrección o aclaración del usuario: ${correctionNote.trim()}

            Recalcula de forma realista la descripción, kcal y macronutrientes aplicando esa corrección.
            Devuelve ÚNICAMENTE un objeto JSON válido (sin markdown, sin texto extra) con este formato exacto:
            {"description":"Plato breve descriptivo","estimatedKcal":520,"proteinG":28.0,"carbsG":45.0,"fatG":22.0,"notes":"Observación breve"}
        """.trimIndent()

        val base64 = uri?.let { encodeResizedJpeg(it) }
        if (base64 != null) {
            aiProviderRouter.analyzeImage(config, prompt, base64, "image/jpeg").mapCatching { raw ->
                parseMealJson(raw)
            }
        } else {
            val buffer = StringBuilder()
            var streamErr: String? = null
            aiProviderRouter.streamChat(
                config = config,
                systemPrompt = "Eres un asistente nutricional preciso. Devuelve solo JSON.",
                history = listOf(ChatMessage(role = ChatRole.USER, content = prompt))
            ).collect { ev ->
                when (ev) {
                    is AiStreamEvent.Delta -> buffer.append(ev.text)
                    is AiStreamEvent.Error -> streamErr = ev.message
                    AiStreamEvent.Done -> Unit
                }
            }
            if (streamErr != null) {
                Result.failure(IllegalStateException(streamErr))
            } else {
                runCatching { parseMealJson(buffer.toString()) }
            }
        }
    }

    private fun parseMealJson(raw: String): EstimatedMealDto {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start == -1 || end <= start) {
            throw IllegalStateException("La IA no devolvió un JSON válido de nutrición.")
        }
        return json.decodeFromString(cleaned.substring(start, end + 1))
    }

    private fun encodeResizedJpeg(uri: Uri): String? {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val maxDim = 1024
            val scaled = if (original.width > maxDim || original.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height)
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            if (scaled !== original) scaled.recycle()
            original.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }
}
