package com.coachbiomedico.app.data.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.coachbiomedico.app.data.ai.AiProviderRouter
import com.coachbiomedico.app.data.ai.AiStreamEvent
import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.ChatMessage
import com.coachbiomedico.app.domain.model.ChatRole
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Serializable
data class ProposedLabMarkerDto(
    val name: String,
    val value: Double? = null,
    val unit: String? = null,
    val date: String? = null,
    val referenceMin: Double? = null,
    val referenceMax: Double? = null
)

data class ProposedLabItem(
    val name: String,
    val value: Double,
    val unit: String,
    val date: LocalDate,
    val referenceMin: Double?,
    val referenceMax: Double?,
    val selected: Boolean = true
)

@Singleton
class LabTextExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val aiProviderRouter: AiProviderRouter,
    private val json: Json
) {

    suspend fun extractTextFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.equals("application/pdf", ignoreCase = true) || uri.toString().lowercase().endsWith(".pdf")) {
            extractTextFromPdf(uri)
        } else {
            extractTextFromImage(uri)
        }
    }

    private suspend fun extractTextFromPdf(uri: Uri): Result<String> = runCatching {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("No se pudo abrir el PDF.")
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val pageCount = renderer.pageCount.coerceAtMost(8)
                val sb = StringBuilder()
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    for (i in 0 until pageCount) {
                        renderer.openPage(i).use { page ->
                            val scale = 2
                            val bitmap = Bitmap.createBitmap(
                                page.width * scale,
                                page.height * scale,
                                Bitmap.Config.ARGB_8888
                            )
                            try {
                                Canvas(bitmap).drawColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val pageText = recognizeBitmap(recognizer, bitmap)
                                if (pageText.isNotBlank()) {
                                    sb.appendLine("--- Página ${i + 1} ---")
                                    sb.appendLine(pageText)
                                }
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                } finally {
                    recognizer.close()
                }
                sb.toString().trim()
            }
        }
    }

    suspend fun extractTextFromImage(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                suspendCancellableCoroutine { cont ->
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            cont.resume(visionText.text)
                        }
                        .addOnFailureListener { exc ->
                            cont.resumeWithException(exc)
                        }
                }
            } finally {
                recognizer.close()
            }
        }
    }

    private suspend fun recognizeBitmap(
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
        bitmap: Bitmap
    ): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText -> cont.resume(visionText.text) }
                .addOnFailureListener { exc -> cont.resumeWithException(exc) }
        }
    }

    suspend fun proposeMarkersFromText(
        rawText: String,
        config: AiConfig,
        defaultDate: LocalDate = LocalDate.now()
    ): Result<List<ProposedLabItem>> = withContext(Dispatchers.IO) {
        if (rawText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("El texto de la analítica está vacío."))
        }
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Configura tu API Key en Ajustes para usar la extracción asistida."))
        }

        val systemPrompt = """
            Eres un extractor estructurado de marcadores analíticos de laboratorio.
            Devuelve ÚNICAMENTE un array JSON válido (sin markdown, sin explicaciones) con este formato exacto:
            [{"name":"Glucosa","value":92.0,"unit":"mg/dL","date":"YYYY-MM-DD","referenceMin":70.0,"referenceMax":99.0}]
            Reglas:
            - Extrae solo marcadores numéricos reales presentes en el texto.
            - Si no aparece fecha en el informe, usa null en "date".
            - Si no aparecen límites de referencia, usa null en "referenceMin"/"referenceMax".
        """.trimIndent()

        val userMsg = ChatMessage(
            role = ChatRole.USER,
            content = "Extrae los marcadores de este texto:\n\n$rawText"
        )

        val buffer = StringBuilder()
        var streamError: String? = null
        aiProviderRouter.streamChat(config, systemPrompt, listOf(userMsg)).collect { event ->
            when (event) {
                is AiStreamEvent.Delta -> buffer.append(event.text)
                is AiStreamEvent.Error -> streamError = event.message
                AiStreamEvent.Done -> Unit
            }
        }

        if (streamError != null) {
            return@withContext Result.failure(IllegalStateException(streamError))
        }

        val cleaned = buffer.toString()
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIdx = cleaned.indexOf('[')
        val endIdx = cleaned.lastIndexOf(']')
        if (startIdx == -1 || endIdx <= startIdx) {
            return@withContext Result.failure(IllegalStateException("La IA no devolvió un JSON válido de marcadores."))
        }

        val jsonSlice = cleaned.substring(startIdx, endIdx + 1)
        runCatching {
            val dtos = json.decodeFromString<List<ProposedLabMarkerDto>>(jsonSlice)
            dtos.mapNotNull { dto ->
                val v = dto.value ?: return@mapNotNull null
                val parsedDate = dto.date?.let { runCatching { LocalDate.parse(it.trim()) }.getOrNull() } ?: defaultDate
                ProposedLabItem(
                    name = dto.name.trim(),
                    value = v,
                    unit = dto.unit?.trim()?.takeIf { it.isNotEmpty() } ?: "u",
                    date = parsedDate,
                    referenceMin = dto.referenceMin,
                    referenceMax = dto.referenceMax
                )
            }
        }
    }
}
