package com.coachbiomedico.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.coachbiomedico.app.core.database.BodyMeasurementEntity
import com.coachbiomedico.app.core.database.ChatMessageEntity
import com.coachbiomedico.app.core.database.ChatSessionEntity
import com.coachbiomedico.app.core.database.CoachDatabase
import com.coachbiomedico.app.core.database.DailyHealthMetricEntity
import com.coachbiomedico.app.core.database.EffortTagEntity
import com.coachbiomedico.app.core.database.LabMarkerEntity
import com.coachbiomedico.app.core.database.MealLogEntity
import com.coachbiomedico.app.core.database.MedicalHistoryEntity
import com.coachbiomedico.app.core.database.MedicationEntity
import com.coachbiomedico.app.core.database.MilestoneEntity
import com.coachbiomedico.app.core.database.SymptomLogEntity
import com.coachbiomedico.app.core.database.UserProfileEntity
import com.coachbiomedico.app.core.security.WebDavConfig
import com.coachbiomedico.app.domain.model.ChatRole
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupCounts(
    val labs: Int,
    val bodyMeasurements: Int,
    val milestones: Int,
    val effortTags: Int,
    val chatSessions: Int,
    val chatMessages: Int,
    val medicalHistory: Int = 0,
    val medications: Int = 0,
    val symptoms: Int = 0,
    val meals: Int = 0
)

@Serializable
data class BackupProfileDto(
    val displayName: String = "",
    val birthDate: String? = null,
    val heightCm: Double? = null,
    val goals: String,
    val activityLevel: String,
    val dietaryRestrictions: String,
    val labValidDays: Int = 90,
    val labModerateDays: Int = 180,
    val customSystemPromptExtension: String = "",
    val shareHealthConnectWithAi: Boolean = true,
    val shareLabsWithAi: Boolean = true,
    val shareBodyWithAi: Boolean = true
)

@Serializable
data class BackupLabDto(
    val id: Long,
    val name: String,
    val normalizedKey: String,
    val value: Double,
    val unit: String,
    val referenceMin: Double? = null,
    val referenceMax: Double? = null,
    val date: String,
    val notes: String = ""
)

@Serializable
data class BackupBodyDto(
    val id: Long,
    val date: String,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val visceralFat: Double? = null,
    val muscleMassKg: Double? = null,
    val notes: String = ""
)

@Serializable
data class BackupMilestoneDto(
    val id: Long,
    val date: String,
    val endDate: String? = null,
    val title: String,
    val areasJoined: String = "",
    val notes: String = ""
)

@Serializable
data class BackupEffortTagDto(
    val id: Long,
    val date: String,
    val typeName: String,
    val notes: String = ""
)

@Serializable
data class BackupChatSessionDto(
    val id: Long,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupChatMessageDto(
    val id: Long,
    val sessionId: Long,
    val role: String,
    val content: String,
    val timestamp: Long
)

@Serializable
data class BackupDailyHealthDto(
    val date: String,
    val steps: Long? = null,
    val sleepMinutes: Long? = null,
    val restingHrBpm: Long? = null,
    val hrvRmssdMs: Double? = null,
    val activeCalories: Double? = null,
    val distanceKm: Double? = null
)

@Serializable
data class BackupMedicalHistoryDto(
    val id: Long,
    val typeName: String,
    val title: String,
    val approximateDateLabel: String = "",
    val eventDate: String? = null,
    val statusName: String,
    val impactNotes: String = "",
    val notes: String = ""
)

@Serializable
data class BackupMedicationDto(
    val id: Long,
    val name: String,
    val categoryName: String,
    val dosageSchedule: String = "",
    val isActive: Boolean = true,
    val notes: String = ""
)

@Serializable
data class BackupSymptomDto(
    val id: Long,
    val zoneOrTitle: String,
    val intensity: Int,
    val startDate: String,
    val lastUpdatedDate: String,
    val resolvedDate: String? = null,
    val statusName: String,
    val possibleTrigger: String = "",
    val notes: String = "",
    val evolutionLog: String = ""
)

@Serializable
data class BackupMealDto(
    val id: Long,
    val timestamp: Long,
    val description: String,
    val estimatedKcal: Int? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val notes: String = ""
)

@Serializable
data class CoachBackupEnvelope(
    val schemaVersion: Int = 9,
    val exportedAt: String,
    val counts: BackupCounts,
    val profile: BackupProfileDto? = null,
    val labs: List<BackupLabDto> = emptyList(),
    val bodyMeasurements: List<BackupBodyDto> = emptyList(),
    val milestones: List<BackupMilestoneDto> = emptyList(),
    val effortTags: List<BackupEffortTagDto> = emptyList(),
    val chatSessions: List<BackupChatSessionDto> = emptyList(),
    val chatMessages: List<BackupChatMessageDto> = emptyList(),
    val dailyHealthMetrics: List<BackupDailyHealthDto> = emptyList(),
    val medicalHistory: List<BackupMedicalHistoryDto> = emptyList(),
    val medications: List<BackupMedicationDto> = emptyList(),
    val symptoms: List<BackupSymptomDto> = emptyList(),
    val meals: List<BackupMealDto> = emptyList()
)

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: CoachDatabase,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val prettyJson = Json(json) { prettyPrint = true }

    suspend fun uploadToWebDav(config: WebDavConfig): Result<BackupCounts> = withContext(Dispatchers.IO) {
        if (config.fileUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce la URL del archivo WebDAV (ej. https://nas/backup/coach.json)."))
        }
        runCatching {
            val envelope = buildEnvelope()
            val serialized = prettyJson.encodeToString(envelope)
            val builder = Request.Builder()
                .url(config.fileUrl.trim())
                .put(serialized.toRequestBody("application/json; charset=utf-8".toMediaType()))
            if (config.username.isNotBlank()) {
                builder.addHeader("Authorization", Credentials.basic(config.username.trim(), config.password))
            }
            okHttpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Error WebDAV HTTP ${response.code}: ${response.message}")
                }
            }
            envelope.counts
        }
    }

    suspend fun downloadPreviewFromWebDav(config: WebDavConfig): Result<CoachBackupEnvelope> = withContext(Dispatchers.IO) {
        if (config.fileUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Introduce la URL del archivo WebDAV."))
        }
        runCatching {
            val builder = Request.Builder()
                .url(config.fileUrl.trim())
                .get()
            if (config.username.isNotBlank()) {
                builder.addHeader("Authorization", Credentials.basic(config.username.trim(), config.password))
            }
            okHttpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Error WebDAV HTTP ${response.code}: ${response.message}")
                }
                val text = response.body?.string().orEmpty()
                val envelope = json.decodeFromString<CoachBackupEnvelope>(text)
                if (envelope.schemaVersion > CURRENT_SCHEMA_VERSION) {
                    throw IllegalStateException("Versión de copia (v${envelope.schemaVersion}) más nueva que la app (v$CURRENT_SCHEMA_VERSION). Actualiza la app primero.")
                }
                envelope
            }
        }
    }

    suspend fun exportToUri(uri: Uri): Result<BackupCounts> = withContext(Dispatchers.IO) {
        runCatching {
            val envelope = buildEnvelope()
            val serialized = prettyJson.encodeToString(envelope)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("No se pudo abrir el archivo de destino.")
            envelope.counts
        }
    }

    suspend fun readPreviewFromUri(uri: Uri): Result<CoachBackupEnvelope> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
            val envelope = json.decodeFromString<CoachBackupEnvelope>(text)
            if (envelope.schemaVersion > CURRENT_SCHEMA_VERSION) {
                throw IllegalStateException("Versión de copia (v${envelope.schemaVersion}) más nueva que la app (v$CURRENT_SCHEMA_VERSION). Actualiza la app primero.")
            }
            envelope
        }
    }

    private companion object {
        const val CURRENT_SCHEMA_VERSION = 8
    }

    suspend fun restoreEnvelope(envelope: CoachBackupEnvelope): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            database.withTransaction {
                database.clearAllTables()
                envelope.profile?.let { p ->
                    database.userProfileDao().upsertProfile(
                        UserProfileEntity(
                            id = 1,
                            displayName = p.displayName,
                            birthDate = p.birthDate?.let { LocalDate.parse(it) },
                            heightCm = p.heightCm,
                            goals = p.goals,
                            activityLevel = p.activityLevel,
                            dietaryRestrictions = p.dietaryRestrictions,
                            labValidDays = p.labValidDays,
                            labModerateDays = p.labModerateDays,
                            customSystemPromptExtension = p.customSystemPromptExtension,
                            shareHealthConnectWithAi = p.shareHealthConnectWithAi,
                            shareLabsWithAi = p.shareLabsWithAi,
                            shareBodyWithAi = p.shareBodyWithAi
                        )
                    )
                }
                envelope.labs.forEach { l ->
                    database.labMarkerDao().insert(
                        LabMarkerEntity(
                            id = l.id,
                            name = l.name,
                            normalizedKey = l.normalizedKey,
                            value = l.value,
                            unit = l.unit,
                            referenceMin = l.referenceMin,
                            referenceMax = l.referenceMax,
                            date = LocalDate.parse(l.date),
                            notes = l.notes
                        )
                    )
                }
                envelope.bodyMeasurements.forEach { b ->
                    database.bodyMeasurementDao().insert(
                        BodyMeasurementEntity(
                            id = b.id,
                            date = LocalDate.parse(b.date),
                            weightKg = b.weightKg,
                            bodyFatPercent = b.bodyFatPercent,
                            visceralFat = b.visceralFat,
                            muscleMassKg = b.muscleMassKg,
                            notes = b.notes
                        )
                    )
                }
                envelope.milestones.forEach { m ->
                    database.milestoneDao().insert(
                        MilestoneEntity(
                            id = m.id,
                            date = LocalDate.parse(m.date),
                            endDate = m.endDate?.let { LocalDate.parse(it) },
                            title = m.title,
                            areasJoined = m.areasJoined,
                            notes = m.notes
                        )
                    )
                }
                envelope.effortTags.forEach { e ->
                    database.effortTagDao().insert(
                        EffortTagEntity(
                            id = e.id,
                            date = LocalDate.parse(e.date),
                            typeName = e.typeName,
                            notes = e.notes
                        )
                    )
                }
                envelope.chatSessions.forEach { s ->
                    database.chatSessionDao().insert(
                        ChatSessionEntity(
                            id = s.id,
                            title = s.title,
                            createdAt = Instant.ofEpochMilli(s.createdAt),
                            updatedAt = Instant.ofEpochMilli(s.updatedAt)
                        )
                    )
                }
                envelope.chatMessages.forEach { msg ->
                    database.chatMessageDao().insert(
                        ChatMessageEntity(
                            id = msg.id,
                            sessionId = msg.sessionId,
                            role = runCatching { ChatRole.valueOf(msg.role) }.getOrDefault(ChatRole.USER),
                            content = msg.content,
                            timestamp = Instant.ofEpochMilli(msg.timestamp)
                        )
                    )
                }
                if (envelope.dailyHealthMetrics.isNotEmpty()) {
                    database.dailyHealthMetricDao().upsertAll(
                        envelope.dailyHealthMetrics.map { d ->
                            DailyHealthMetricEntity(
                                date = LocalDate.parse(d.date),
                                steps = d.steps,
                                sleepMinutes = d.sleepMinutes,
                                restingHrBpm = d.restingHrBpm,
                                hrvRmssdMs = d.hrvRmssdMs,
                                activeCalories = d.activeCalories,
                                distanceKm = d.distanceKm
                            )
                        }
                    )
                }
                envelope.medicalHistory.forEach { h ->
                    database.medicalHistoryDao().insert(
                        MedicalHistoryEntity(
                            id = h.id,
                            typeName = h.typeName,
                            title = h.title,
                            approximateDateLabel = h.approximateDateLabel,
                            eventDate = h.eventDate?.let { LocalDate.parse(it) },
                            statusName = h.statusName,
                            impactNotes = h.impactNotes,
                            notes = h.notes
                        )
                    )
                }
                envelope.medications.forEach { med ->
                    database.medicationDao().insert(
                        MedicationEntity(
                            id = med.id,
                            name = med.name,
                            categoryName = med.categoryName,
                            dosageSchedule = med.dosageSchedule,
                            isActive = med.isActive,
                            notes = med.notes
                        )
                    )
                }
                envelope.symptoms.forEach { s ->
                    database.symptomLogDao().insert(
                        SymptomLogEntity(
                            id = s.id,
                            zoneOrTitle = s.zoneOrTitle,
                            intensity = s.intensity,
                            startDate = LocalDate.parse(s.startDate),
                            lastUpdatedDate = LocalDate.parse(s.lastUpdatedDate),
                            resolvedDate = s.resolvedDate?.let { LocalDate.parse(it) },
                            statusName = s.statusName,
                            possibleTrigger = s.possibleTrigger,
                            notes = s.notes,
                            evolutionLog = s.evolutionLog
                        )
                    )
                }
                envelope.meals.forEach { m ->
                    database.mealLogDao().insert(
                        MealLogEntity(
                            id = m.id,
                            timestamp = Instant.ofEpochMilli(m.timestamp),
                            description = m.description,
                            estimatedKcal = m.estimatedKcal,
                            proteinG = m.proteinG,
                            carbsG = m.carbsG,
                            fatG = m.fatG,
                            notes = m.notes
                        )
                    )
                }
            }
        }
    }

    internal suspend fun buildEnvelope(): CoachBackupEnvelope {
        val profile = database.userProfileDao().observeProfile().first()
        val labs = database.labMarkerDao().observeAll().first()
        val body = database.bodyMeasurementDao().observeAll().first()
        val milestones = database.milestoneDao().observeAll().first()
        val effort = database.effortTagDao().observeAll().first()
        val sessions = database.chatSessionDao().observeAll().first()
        val messages = sessions.flatMap { s ->
            database.chatMessageDao().observeMessages(s.id).first()
        }
        val dailyHealth = database.dailyHealthMetricDao().observeAll().first()
        val medicalHistory = database.medicalHistoryDao().observeAll().first()
        val medications = database.medicationDao().observeAll().first()
        val symptoms = database.symptomLogDao().observeAll().first()
        val meals = database.mealLogDao().observeAll().first()

        return CoachBackupEnvelope(
            schemaVersion = 9,
            exportedAt = Instant.now().toString(),
            counts = BackupCounts(
                labs = labs.size,
                bodyMeasurements = body.size,
                milestones = milestones.size,
                effortTags = effort.size,
                chatSessions = sessions.size,
                chatMessages = messages.size,
                medicalHistory = medicalHistory.size,
                medications = medications.size,
                symptoms = symptoms.size,
                meals = meals.size
            ),
            profile = profile?.let {
                BackupProfileDto(
                    displayName = it.displayName,
                    birthDate = it.birthDate?.toString(),
                    heightCm = it.heightCm,
                    goals = it.goals,
                    activityLevel = it.activityLevel,
                    dietaryRestrictions = it.dietaryRestrictions,
                    labValidDays = it.labValidDays,
                    labModerateDays = it.labModerateDays,
                    customSystemPromptExtension = it.customSystemPromptExtension,
                    shareHealthConnectWithAi = it.shareHealthConnectWithAi,
                    shareLabsWithAi = it.shareLabsWithAi,
                    shareBodyWithAi = it.shareBodyWithAi
                )
            },
            labs = labs.map {
                BackupLabDto(
                    id = it.id,
                    name = it.name,
                    normalizedKey = it.normalizedKey,
                    value = it.value,
                    unit = it.unit,
                    referenceMin = it.referenceMin,
                    referenceMax = it.referenceMax,
                    date = it.date.toString(),
                    notes = it.notes
                )
            },
            bodyMeasurements = body.map {
                BackupBodyDto(
                    id = it.id,
                    date = it.date.toString(),
                    weightKg = it.weightKg,
                    bodyFatPercent = it.bodyFatPercent,
                    visceralFat = it.visceralFat,
                    muscleMassKg = it.muscleMassKg,
                    notes = it.notes
                )
            },
            milestones = milestones.map {
                BackupMilestoneDto(
                    id = it.id,
                    date = it.date.toString(),
                    endDate = it.endDate?.toString(),
                    title = it.title,
                    areasJoined = it.areasJoined,
                    notes = it.notes
                )
            },
            effortTags = effort.map {
                BackupEffortTagDto(
                    id = it.id,
                    date = it.date.toString(),
                    typeName = it.typeName,
                    notes = it.notes
                )
            },
            chatSessions = sessions.map {
                BackupChatSessionDto(
                    id = it.id,
                    title = it.title,
                    createdAt = it.createdAt.toEpochMilli(),
                    updatedAt = it.updatedAt.toEpochMilli()
                )
            },
            chatMessages = messages.map {
                BackupChatMessageDto(
                    id = it.id,
                    sessionId = it.sessionId,
                    role = it.role.name,
                    content = it.content,
                    timestamp = it.timestamp.toEpochMilli()
                )
            },
            dailyHealthMetrics = dailyHealth.map {
                BackupDailyHealthDto(
                    date = it.date.toString(),
                    steps = it.steps,
                    sleepMinutes = it.sleepMinutes,
                    restingHrBpm = it.restingHrBpm,
                    hrvRmssdMs = it.hrvRmssdMs,
                    activeCalories = it.activeCalories,
                    distanceKm = it.distanceKm
                )
            },
            medicalHistory = medicalHistory.map {
                BackupMedicalHistoryDto(
                    id = it.id,
                    typeName = it.typeName,
                    title = it.title,
                    approximateDateLabel = it.approximateDateLabel,
                    eventDate = it.eventDate?.toString(),
                    statusName = it.statusName,
                    impactNotes = it.impactNotes,
                    notes = it.notes
                )
            },
            medications = medications.map {
                BackupMedicationDto(
                    id = it.id,
                    name = it.name,
                    categoryName = it.categoryName,
                    dosageSchedule = it.dosageSchedule,
                    isActive = it.isActive,
                    notes = it.notes
                )
            },
            symptoms = symptoms.map {
                BackupSymptomDto(
                    id = it.id,
                    zoneOrTitle = it.zoneOrTitle,
                    intensity = it.intensity,
                    startDate = it.startDate.toString(),
                    lastUpdatedDate = it.lastUpdatedDate.toString(),
                    resolvedDate = it.resolvedDate?.toString(),
                    statusName = it.statusName,
                    possibleTrigger = it.possibleTrigger,
                    notes = it.notes,
                    evolutionLog = it.evolutionLog
                )
            },
            meals = meals.map {
                BackupMealDto(
                    id = it.id,
                    timestamp = it.timestamp.toEpochMilli(),
                    description = it.description,
                    estimatedKcal = it.estimatedKcal,
                    proteinG = it.proteinG,
                    carbsG = it.carbsG,
                    fatG = it.fatG,
                    notes = it.notes
                )
            }
        )
    }
}
