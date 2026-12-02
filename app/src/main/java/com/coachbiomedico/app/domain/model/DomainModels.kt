package com.coachbiomedico.app.domain.model

import java.time.Instant
import java.time.LocalDate

enum class LabValidityStatus(val label: String) {
    VIGENTE("vigente"),
    MODERADA("moderada"),
    CADUCADA("caducada")
}

data class LabMarker(
    val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val value: Double,
    val unit: String,
    val referenceMin: Double? = null,
    val referenceMax: Double? = null,
    val date: LocalDate,
    val notes: String = ""
)

data class EvaluatedLabMarker(
    val marker: LabMarker,
    val ageDays: Long,
    val validityStatus: LabValidityStatus,
    val deltaAbsolute: Double? = null,
    val deltaPercent: Double? = null,
    val daysSincePrevious: Long? = null
)

data class BodyMeasurement(
    val id: Long = 0,
    val date: LocalDate,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val visceralFat: Double? = null,
    val muscleMassKg: Double? = null,
    val notes: String = ""
)

data class BodyTrend(
    val latest: BodyMeasurement? = null,
    val previous: BodyMeasurement? = null,
    val weightDeltaKg: Double? = null,
    val daysBetween: Long? = null
)

data class DailyHealthMetric(
    val date: LocalDate,
    val steps: Long? = null,
    val sleepMinutes: Long? = null,
    val restingHrBpm: Long? = null,
    val hrvRmssdMs: Double? = null,
    val activeCalories: Double? = null,
    val distanceKm: Double? = null
)

data class HealthSummary(
    val windowDays: Int = 14,
    val avgDailySteps: Long? = null,
    val totalSteps: Long? = null,
    val avgSleepMinutes: Long? = null,
    val avgDeepSleepMinutes: Long? = null,
    val avgRemSleepMinutes: Long? = null,
    val avgHeartRateBpm: Long? = null,
    val restingHeartRateBpm: Long? = null,
    val avgHrvRmssdMs: Double? = null,
    val activeCaloriesTotal: Double? = null,
    val totalDistanceKm: Double? = null,
    val latestWeightKg: Double? = null,
    val latestBodyFatPercent: Double? = null,
    val latestVo2Max: Double? = null,
    val avgSpo2Percent: Double? = null,
    val avgRespiratoryRateBpm: Double? = null,
    val exerciseSessionsCount: Int = 0,
    val exerciseSummary: List<String> = emptyList(),
    val lastSyncAt: Instant? = null,
    val statusNote: String = "Sin sincronizar"
)

data class DailyCheckIn(
    val energyLevel: Int = 3,
    val availableMinutes: Int = 45,
    val note: String = ""
)

data class UserProfile(
    val displayName: String = "",
    val birthDate: LocalDate? = null,
    val heightCm: Double? = null,
    val goals: String = "Mejorar bienestar general, composición corporal y energía diaria",
    val activityLevel: String = "Caminatas regulares y entrenamiento de fuerza moderado",
    val dietaryRestrictions: String = "Sin restricciones específicas",
    val labValidDays: Int = 90,
    val labModerateDays: Int = 180,
    val customSystemPromptExtension: String = "",
    val shareHealthConnectWithAi: Boolean = true,
    val shareLabsWithAi: Boolean = true,
    val shareBodyWithAi: Boolean = true
)

enum class SymptomStatus(val label: String) {
    ACTIVE("Activa"),
    IMPROVING("Mejorando"),
    WORSENING("Empeorando"),
    RESOLVED("Resuelta")
}

data class SymptomLog(
    val id: Long = 0,
    val zoneOrTitle: String,
    val intensity: Int = 5,
    val startDate: LocalDate,
    val lastUpdatedDate: LocalDate,
    val resolvedDate: LocalDate? = null,
    val status: SymptomStatus = SymptomStatus.ACTIVE,
    val possibleTrigger: String = "",
    val notes: String = "",
    val evolutionLog: String = ""
)

data class MealLog(
    val id: Long = 0,
    val timestamp: Instant,
    val description: String,
    val estimatedKcal: Int? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val notes: String = ""
)

enum class MedicalHistoryType(val label: String) {
    SURGERY("Cirugía"),
    PAST_ILLNESS("Episodio / Enfermedad"),
    CONDITION("Condición"),
    ALLERGY("Alergia / Intolerancia"),
    OTHER("Otro")
}

enum class MedicalHistoryStatus(val label: String) {
    RESOLVED("Resuelto"),
    ONGOING("En curso"),
    HISTORICAL("Histórico")
}

data class MedicalHistoryEntry(
    val id: Long = 0,
    val type: MedicalHistoryType = MedicalHistoryType.OTHER,
    val title: String,
    val approximateDateLabel: String = "",
    val eventDate: LocalDate? = null,
    val status: MedicalHistoryStatus = MedicalHistoryStatus.HISTORICAL,
    val impactNotes: String = "",
    val notes: String = ""
)

enum class MedicationCategory(val label: String) {
    HABITUAL("Medicación habitual"),
    SUPPLEMENT("Suplemento"),
    PRN("Ocasional")
}

data class MedicationEntry(
    val id: Long = 0,
    val name: String,
    val category: MedicationCategory = MedicationCategory.HABITUAL,
    val dosageSchedule: String = "",
    val isActive: Boolean = true,
    val notes: String = ""
)

enum class MilestoneArea(val label: String) {
    SUENO("Sueño"),
    ENTRENAMIENTO("Entrenamiento"),
    ALIMENTACION("Alimentación"),
    SUPLEMENTACION("Suplementación")
}

data class Milestone(
    val id: Long = 0,
    val date: LocalDate,
    val endDate: LocalDate? = null,
    val title: String,
    val areas: Set<MilestoneArea> = emptySet(),
    val notes: String = ""
)

enum class EffortType(val label: String) {
    FUERZA("Fuerza"),
    CAMINATA_LARGA("Caminata larga"),
    ACTIVIDAD_INTENSA("Actividad intensa"),
    CARDIO_MODERADO("Cardio moderado"),
    DESCANSO("Descanso")
}

data class EffortTag(
    val id: Long = 0,
    val date: LocalDate,
    val type: EffortType,
    val notes: String = ""
)

data class ChatSession(
    val id: Long = 0,
    val title: String,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)

enum class AppThemePalette(val displayName: String) {
    OCEAN_BLUE("Azul Océano"),
    BURGUNDY("Burdeos"),
    VIOLET("Violeta"),
    GRAPHITE("Grafito"),
    AMBER_TERRA("Terracota"),
    TEAL_CLINIC("Verde Clínico")
}

enum class AiProviderType(
    val displayName: String,
    val defaultModel: String,
    val defaultBaseUrl: String
) {
    GEMINI(
        displayName = "Gemini",
        defaultModel = "gemini-2.5-flash",
        defaultBaseUrl = "https://generativelanguage.googleapis.com"
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        defaultBaseUrl = "https://api.openai.com/v1"
    ),
    ANTHROPIC(
        displayName = "Anthropic (Claude)",
        defaultModel = "claude-sonnet-4-20250514",
        defaultBaseUrl = "https://api.anthropic.com/v1"
    ),
    OPENAI_COMPATIBLE(
        displayName = "OpenRouter / Compatible",
        defaultModel = "google/gemini-2.5-flash",
        defaultBaseUrl = "https://openrouter.ai/api/v1"
    )
}

data class AiConfig(
    val provider: AiProviderType = AiProviderType.GEMINI,
    val apiKey: String = "",
    val model: String = provider.defaultModel,
    val baseUrl: String = provider.defaultBaseUrl
)

enum class ChatRole {
    USER,
    ASSISTANT
}

data class ChatMessage(
    val id: Long = 0,
    val sessionId: Long = 1L,
    val role: ChatRole,
    val content: String,
    val timestamp: Instant = Instant.now(),
    val contextSnapshot: String? = null
)
