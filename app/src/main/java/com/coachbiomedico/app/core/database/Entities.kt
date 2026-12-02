package com.coachbiomedico.app.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.coachbiomedico.app.domain.model.ChatRole
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val birthDate: LocalDate? = null,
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

@Entity(
    tableName = "lab_markers",
    indices = [Index(value = ["normalizedKey", "date"])]
)
data class LabMarkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val value: Double,
    val unit: String,
    val referenceMin: Double? = null,
    val referenceMax: Double? = null,
    val date: LocalDate,
    val notes: String = "",
    val createdAt: Instant = Instant.now()
)

@Entity(
    tableName = "body_measurements",
    indices = [Index(value = ["date"])]
)
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val visceralFat: Double? = null,
    val muscleMassKg: Double? = null,
    val notes: String = ""
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["sessionId", "timestamp"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long = 1L,
    val role: ChatRole,
    val content: String,
    val timestamp: Instant = Instant.now(),
    val contextSnapshot: String? = null
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)

@Entity(
    tableName = "milestones",
    indices = [Index(value = ["date"])]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val endDate: LocalDate? = null,
    val title: String,
    val areasJoined: String = "",
    val notes: String = ""
)

@Entity(
    tableName = "effort_tags",
    indices = [Index(value = ["date"])]
)
data class EffortTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val typeName: String,
    val notes: String = ""
)

@Entity(
    tableName = "symptom_logs",
    indices = [Index(value = ["statusName", "lastUpdatedDate"])]
)
data class SymptomLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val zoneOrTitle: String,
    val intensity: Int,
    val startDate: LocalDate,
    val lastUpdatedDate: LocalDate,
    val resolvedDate: LocalDate? = null,
    val statusName: String,
    val possibleTrigger: String = "",
    val notes: String = "",
    val evolutionLog: String = ""
)

@Entity(
    tableName = "meal_logs",
    indices = [Index(value = ["timestamp"])]
)
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Instant,
    val description: String,
    val estimatedKcal: Int? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val notes: String = ""
)

@Entity(
    tableName = "medical_history_entries",
    indices = [Index(value = ["typeName", "statusName"])]
)
data class MedicalHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val typeName: String,
    val title: String,
    val approximateDateLabel: String = "",
    val eventDate: LocalDate? = null,
    val statusName: String,
    val impactNotes: String = "",
    val notes: String = ""
)

@Entity(tableName = "medication_entries")
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryName: String,
    val dosageSchedule: String = "",
    val isActive: Boolean = true,
    val notes: String = ""
)

@Entity(tableName = "daily_health_metrics")
data class DailyHealthMetricEntity(
    @PrimaryKey val date: LocalDate,
    val steps: Long? = null,
    val sleepMinutes: Long? = null,
    val restingHrBpm: Long? = null,
    val hrvRmssdMs: Double? = null,
    val activeCalories: Double? = null,
    val distanceKm: Double? = null
)

@Entity(tableName = "health_sync_snapshot")
data class HealthSyncSnapshotEntity(
    @PrimaryKey val id: Int = 1,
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
    val exerciseSummaryJoined: String = "",
    val lastSyncAt: Instant? = null,
    val statusNote: String = "Sin sincronizar"
)
