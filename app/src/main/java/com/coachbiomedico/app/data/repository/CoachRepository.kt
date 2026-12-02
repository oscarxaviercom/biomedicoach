package com.coachbiomedico.app.data.repository

import com.coachbiomedico.app.core.database.BodyMeasurementDao
import com.coachbiomedico.app.core.database.BodyMeasurementEntity
import com.coachbiomedico.app.core.database.ChatMessageDao
import com.coachbiomedico.app.core.database.ChatMessageEntity
import com.coachbiomedico.app.core.database.ChatSessionDao
import com.coachbiomedico.app.core.database.ChatSessionEntity
import com.coachbiomedico.app.core.database.DailyHealthMetricDao
import com.coachbiomedico.app.core.database.DailyHealthMetricEntity
import com.coachbiomedico.app.core.database.EffortTagDao
import com.coachbiomedico.app.core.database.EffortTagEntity
import com.coachbiomedico.app.core.database.HealthSyncDao
import com.coachbiomedico.app.core.database.HealthSyncSnapshotEntity
import com.coachbiomedico.app.core.database.LabMarkerDao
import com.coachbiomedico.app.core.database.LabMarkerEntity
import com.coachbiomedico.app.core.database.MealLogDao
import com.coachbiomedico.app.core.database.MealLogEntity
import com.coachbiomedico.app.core.database.MedicalHistoryDao
import com.coachbiomedico.app.core.database.MedicalHistoryEntity
import com.coachbiomedico.app.core.database.MedicationDao
import com.coachbiomedico.app.core.database.MedicationEntity
import com.coachbiomedico.app.core.database.MilestoneDao
import com.coachbiomedico.app.core.database.MilestoneEntity
import com.coachbiomedico.app.core.database.SymptomLogDao
import com.coachbiomedico.app.core.database.SymptomLogEntity
import com.coachbiomedico.app.core.database.UserProfileDao
import com.coachbiomedico.app.core.database.UserProfileEntity
import com.coachbiomedico.app.data.healthconnect.HealthConnectManager
import com.coachbiomedico.app.domain.model.BodyMeasurement
import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.ChatMessage
import com.coachbiomedico.app.domain.model.ChatRole
import com.coachbiomedico.app.domain.model.ChatSession
import com.coachbiomedico.app.domain.model.DailyHealthMetric
import com.coachbiomedico.app.domain.model.EffortTag
import com.coachbiomedico.app.domain.model.EffortType
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.LabMarker
import com.coachbiomedico.app.domain.model.MealLog
import com.coachbiomedico.app.domain.model.MedicalHistoryEntry
import com.coachbiomedico.app.domain.model.MedicalHistoryStatus
import com.coachbiomedico.app.domain.model.MedicalHistoryType
import com.coachbiomedico.app.domain.model.MedicationCategory
import com.coachbiomedico.app.domain.model.MedicationEntry
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.MilestoneArea
import com.coachbiomedico.app.domain.model.SymptomLog
import com.coachbiomedico.app.domain.model.SymptomStatus
import com.coachbiomedico.app.domain.model.UserProfile
import com.coachbiomedico.app.domain.usecase.EvaluateLabMarkersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoachRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
    private val labMarkerDao: LabMarkerDao,
    private val bodyMeasurementDao: BodyMeasurementDao,
    private val chatSessionDao: ChatSessionDao,
    private val chatMessageDao: ChatMessageDao,
    private val milestoneDao: MilestoneDao,
    private val effortTagDao: EffortTagDao,
    private val symptomLogDao: SymptomLogDao,
    private val mealLogDao: MealLogDao,
    private val medicalHistoryDao: MedicalHistoryDao,
    private val medicationDao: MedicationDao,
    private val dailyHealthMetricDao: DailyHealthMetricDao,
    private val healthSyncDao: HealthSyncDao,
    private val evaluateLabMarkersUseCase: EvaluateLabMarkersUseCase,
    private val healthConnectManager: HealthConnectManager
) {

    fun observeProfile(): Flow<UserProfile> = userProfileDao.observeProfile().map { entity ->
        entity?.toDomain() ?: UserProfile()
    }

    suspend fun saveProfile(profile: UserProfile) {
        userProfileDao.upsertProfile(profile.toEntity())
    }

    fun observeEvaluatedLabs(): Flow<List<EvaluatedLabMarker>> {
        return combine(
            labMarkerDao.observeAll(),
            observeProfile()
        ) { entities, profile ->
            val domainList = entities.map { it.toDomain() }
            evaluateLabMarkersUseCase.execute(
                markers = domainList,
                validDaysThreshold = profile.labValidDays,
                moderateDaysThreshold = profile.labModerateDays
            )
        }
    }

    suspend fun addLabMarker(
        name: String,
        value: Double,
        unit: String,
        date: LocalDate,
        referenceMin: Double? = null,
        referenceMax: Double? = null,
        notes: String = ""
    ) {
        val cleanName = name.trim()
        val entity = LabMarkerEntity(
            name = cleanName,
            normalizedKey = EvaluateLabMarkersUseCase.normalizeKey(cleanName),
            value = value,
            unit = unit.trim(),
            referenceMin = referenceMin,
            referenceMax = referenceMax,
            date = date,
            notes = notes.trim()
        )
        labMarkerDao.insert(entity)
    }

    suspend fun deleteLabMarker(id: Long) {
        labMarkerDao.deleteById(id)
    }

    fun observeBodyTrend(): Flow<BodyTrend> = bodyMeasurementDao.observeAll().map { entities ->
        val list = entities.map { it.toDomain() }
        val latest = list.firstOrNull()
        val previous = list.drop(1).firstOrNull { it.weightKg != null }
        val delta = if (latest?.weightKg != null && previous?.weightKg != null) {
            latest.weightKg - previous.weightKg
        } else null
        val days = if (latest != null && previous != null) {
            ChronoUnit.DAYS.between(previous.date, latest.date)
        } else null
        BodyTrend(
            latest = latest,
            previous = previous,
            weightDeltaKg = delta,
            daysBetween = days
        )
    }

    fun observeAllBodyMeasurements(): Flow<List<BodyMeasurement>> =
        bodyMeasurementDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun addBodyMeasurement(measurement: BodyMeasurement) {
        bodyMeasurementDao.insert(
            BodyMeasurementEntity(
                date = measurement.date,
                weightKg = measurement.weightKg,
                bodyFatPercent = measurement.bodyFatPercent,
                visceralFat = measurement.visceralFat,
                muscleMassKg = measurement.muscleMassKg,
                notes = measurement.notes.trim()
            )
        )
    }

    suspend fun deleteBodyMeasurement(id: Long) {
        bodyMeasurementDao.deleteById(id)
    }

    fun observeHealthSummary(): Flow<HealthSummary> = healthSyncDao.observeSnapshot().map { entity ->
        entity?.toDomain() ?: HealthSummary()
    }

    fun observeDailyHealthHistory(): Flow<List<DailyHealthMetric>> =
        dailyHealthMetricDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun syncHealthConnect(windowDays: Int = 14): Result<HealthSummary> {
        val result = healthConnectManager.syncLastDays(windowDays)
        result.onSuccess { summary ->
            healthSyncDao.upsertSnapshot(summary.toEntity())
            val dailyBuckets = healthConnectManager.readDailyBuckets(windowDays)
            if (dailyBuckets.isNotEmpty()) {
                dailyHealthMetricDao.upsertAll(dailyBuckets.map { it.toEntity() })
            }
        }
        return result
    }

    fun observeChatSessions(): Flow<List<ChatSession>> =
        chatSessionDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun createChatSession(title: String = "Nuevo chat"): Long {
        val now = Instant.now()
        return chatSessionDao.insert(
            ChatSessionEntity(
                title = title,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun renameChatSession(sessionId: Long, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty()) {
            chatSessionDao.updateTitleAndTime(sessionId, clean, Instant.now().toEpochMilli())
        }
    }

    suspend fun deleteChatSession(sessionId: Long) {
        chatMessageDao.clearSession(sessionId)
        chatSessionDao.deleteById(sessionId)
    }

    fun observeChatMessages(sessionId: Long = 1L): Flow<List<ChatMessage>> =
        chatMessageDao.observeMessages(sessionId).map { list -> list.map { it.toDomain() } }

    suspend fun saveChatMessage(
        role: ChatRole,
        content: String,
        sessionId: Long = 1L,
        contextSnapshot: String? = null
    ) {
        val now = Instant.now()
        val existingSession = chatSessionDao.getById(sessionId)
        if (existingSession == null) {
            val autoTitle = if (role == ChatRole.USER) buildAutoTitle(content) else "Chat principal"
            chatSessionDao.insert(
                ChatSessionEntity(
                    id = sessionId,
                    title = autoTitle,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else if (role == ChatRole.USER && existingSession.title == "Nuevo chat") {
            chatSessionDao.updateTitleAndTime(
                id = sessionId,
                title = buildAutoTitle(content),
                updatedAt = now.toEpochMilli()
            )
        } else {
            chatSessionDao.touch(sessionId, now.toEpochMilli())
        }

        chatMessageDao.insert(
            ChatMessageEntity(
                sessionId = sessionId,
                role = role,
                content = content,
                timestamp = now,
                contextSnapshot = contextSnapshot
            )
        )
    }

    suspend fun clearChat(sessionId: Long = 1L) {
        chatMessageDao.clearSession(sessionId)
    }

    fun observeMilestones(): Flow<List<Milestone>> =
        milestoneDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun addMilestone(milestone: Milestone) {
        milestoneDao.insert(
            MilestoneEntity(
                date = milestone.date,
                endDate = milestone.endDate,
                title = milestone.title.trim(),
                areasJoined = milestone.areas.joinToString(",") { it.name },
                notes = milestone.notes.trim()
            )
        )
    }

    suspend fun deleteMilestone(id: Long) {
        milestoneDao.deleteById(id)
    }

    fun observeEffortTags(): Flow<List<EffortTag>> =
        effortTagDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun addEffortTag(tag: EffortTag) {
        effortTagDao.insert(
            EffortTagEntity(
                date = tag.date,
                typeName = tag.type.name,
                notes = tag.notes.trim()
            )
        )
    }

    suspend fun deleteEffortTag(id: Long) {
        effortTagDao.deleteById(id)
    }

    fun observeSymptoms(): Flow<List<SymptomLog>> =
        symptomLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun upsertSymptom(symptom: SymptomLog) {
        val today = LocalDate.now()
        val clampedIntensity = symptom.intensity.coerceIn(0, 10)
        val effectiveStatus = if (clampedIntensity == 0) SymptomStatus.RESOLVED else symptom.status
        val effectiveIntensity = if (effectiveStatus == SymptomStatus.RESOLVED) 0 else clampedIntensity
        val resolvedDate = if (effectiveStatus == SymptomStatus.RESOLVED) {
            symptom.resolvedDate ?: today
        } else null
        val entry = "${today.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))}: $effectiveIntensity/10 (${effectiveStatus.label})"
        val updatedLog = if (symptom.evolutionLog.isBlank()) {
            entry
        } else {
            val parts = symptom.evolutionLog.split(" → ").toMutableList()
            if (parts.lastOrNull() != entry) {
                parts.add(entry)
            }
            parts.takeLast(8).joinToString(" → ")
        }
        symptomLogDao.insert(
            SymptomLogEntity(
                id = symptom.id,
                zoneOrTitle = symptom.zoneOrTitle.trim(),
                intensity = effectiveIntensity,
                startDate = symptom.startDate,
                lastUpdatedDate = today,
                resolvedDate = resolvedDate,
                statusName = effectiveStatus.name,
                possibleTrigger = symptom.possibleTrigger.trim(),
                notes = symptom.notes.trim(),
                evolutionLog = updatedLog
            )
        )
    }

    suspend fun deleteSymptom(id: Long) {
        symptomLogDao.deleteById(id)
    }

    fun observeMealLogs(): Flow<List<MealLog>> =
        mealLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun addMealLog(meal: MealLog) {
        mealLogDao.insert(
            MealLogEntity(
                timestamp = meal.timestamp,
                description = meal.description.trim(),
                estimatedKcal = meal.estimatedKcal,
                proteinG = meal.proteinG,
                carbsG = meal.carbsG,
                fatG = meal.fatG,
                notes = meal.notes.trim()
            )
        )
    }

    suspend fun deleteMealLog(id: Long) {
        mealLogDao.deleteById(id)
    }

    fun observeMedicalHistory(): Flow<List<MedicalHistoryEntry>> =
        medicalHistoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun upsertMedicalHistory(entry: MedicalHistoryEntry) {
        medicalHistoryDao.insert(
            MedicalHistoryEntity(
                id = entry.id,
                typeName = entry.type.name,
                title = entry.title.trim(),
                approximateDateLabel = entry.approximateDateLabel.trim(),
                eventDate = entry.eventDate,
                statusName = entry.status.name,
                impactNotes = entry.impactNotes.trim(),
                notes = entry.notes.trim()
            )
        )
    }

    suspend fun deleteMedicalHistory(id: Long) {
        medicalHistoryDao.deleteById(id)
    }

    fun observeMedications(): Flow<List<MedicationEntry>> =
        medicationDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun upsertMedication(entry: MedicationEntry) {
        medicationDao.insert(
            MedicationEntity(
                id = entry.id,
                name = entry.name.trim(),
                categoryName = entry.category.name,
                dosageSchedule = entry.dosageSchedule.trim(),
                isActive = entry.isActive,
                notes = entry.notes.trim()
            )
        )
    }

    suspend fun deleteMedication(id: Long) {
        medicationDao.deleteById(id)
    }

    private fun buildAutoTitle(text: String): String {
        val clean = text.trim().replace("\n", " ").replace("\\s+".toRegex(), " ")
        return if (clean.length <= 36) clean else "${clean.take(33)}..."
    }
}

private fun UserProfileEntity.toDomain() = UserProfile(
    displayName = displayName,
    birthDate = birthDate,
    heightCm = heightCm,
    goals = goals,
    activityLevel = activityLevel,
    dietaryRestrictions = dietaryRestrictions,
    labValidDays = labValidDays,
    labModerateDays = labModerateDays,
    customSystemPromptExtension = customSystemPromptExtension,
    shareHealthConnectWithAi = shareHealthConnectWithAi,
    shareLabsWithAi = shareLabsWithAi,
    shareBodyWithAi = shareBodyWithAi
)

private fun UserProfile.toEntity() = UserProfileEntity(
    id = 1,
    displayName = displayName,
    birthDate = birthDate,
    heightCm = heightCm,
    goals = goals,
    activityLevel = activityLevel,
    dietaryRestrictions = dietaryRestrictions,
    labValidDays = labValidDays,
    labModerateDays = labModerateDays,
    customSystemPromptExtension = customSystemPromptExtension,
    shareHealthConnectWithAi = shareHealthConnectWithAi,
    shareLabsWithAi = shareLabsWithAi,
    shareBodyWithAi = shareBodyWithAi
)

private fun LabMarkerEntity.toDomain() = LabMarker(
    id = id,
    name = name,
    normalizedKey = normalizedKey,
    value = value,
    unit = unit,
    referenceMin = referenceMin,
    referenceMax = referenceMax,
    date = date,
    notes = notes
)

private fun BodyMeasurementEntity.toDomain() = BodyMeasurement(
    id = id,
    date = date,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    visceralFat = visceralFat,
    muscleMassKg = muscleMassKg,
    notes = notes
)

private fun HealthSyncSnapshotEntity.toDomain() = HealthSummary(
    windowDays = windowDays,
    avgDailySteps = avgDailySteps,
    totalSteps = totalSteps,
    avgSleepMinutes = avgSleepMinutes,
    avgDeepSleepMinutes = avgDeepSleepMinutes,
    avgRemSleepMinutes = avgRemSleepMinutes,
    avgHeartRateBpm = avgHeartRateBpm,
    restingHeartRateBpm = restingHeartRateBpm,
    avgHrvRmssdMs = avgHrvRmssdMs,
    activeCaloriesTotal = activeCaloriesTotal,
    totalDistanceKm = totalDistanceKm,
    latestWeightKg = latestWeightKg,
    latestBodyFatPercent = latestBodyFatPercent,
    latestVo2Max = latestVo2Max,
    avgSpo2Percent = avgSpo2Percent,
    avgRespiratoryRateBpm = avgRespiratoryRateBpm,
    exerciseSessionsCount = exerciseSessionsCount,
    exerciseSummary = if (exerciseSummaryJoined.isBlank()) emptyList() else exerciseSummaryJoined.split(" || "),
    lastSyncAt = lastSyncAt,
    statusNote = statusNote
)

private fun HealthSummary.toEntity() = HealthSyncSnapshotEntity(
    id = 1,
    windowDays = windowDays,
    avgDailySteps = avgDailySteps,
    totalSteps = totalSteps,
    avgSleepMinutes = avgSleepMinutes,
    avgDeepSleepMinutes = avgDeepSleepMinutes,
    avgRemSleepMinutes = avgRemSleepMinutes,
    avgHeartRateBpm = avgHeartRateBpm,
    restingHeartRateBpm = restingHeartRateBpm,
    avgHrvRmssdMs = avgHrvRmssdMs,
    activeCaloriesTotal = activeCaloriesTotal,
    totalDistanceKm = totalDistanceKm,
    latestWeightKg = latestWeightKg,
    latestBodyFatPercent = latestBodyFatPercent,
    latestVo2Max = latestVo2Max,
    avgSpo2Percent = avgSpo2Percent,
    avgRespiratoryRateBpm = avgRespiratoryRateBpm,
    exerciseSessionsCount = exerciseSessionsCount,
    exerciseSummaryJoined = exerciseSummary.joinToString(" || "),
    lastSyncAt = lastSyncAt,
    statusNote = statusNote
)

private fun ChatSessionEntity.toDomain() = ChatSession(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun ChatMessageEntity.toDomain() = ChatMessage(
    id = id,
    sessionId = sessionId,
    role = role,
    content = content,
    timestamp = timestamp,
    contextSnapshot = contextSnapshot
)

private fun MilestoneEntity.toDomain() = Milestone(
    id = id,
    date = date,
    endDate = endDate,
    title = title,
    areas = areasJoined.split(",")
        .mapNotNull { runCatching { MilestoneArea.valueOf(it.trim()) }.getOrNull() }
        .toSet(),
    notes = notes
)

private fun EffortTagEntity.toDomain() = EffortTag(
    id = id,
    date = date,
    type = runCatching { EffortType.valueOf(typeName) }.getOrDefault(EffortType.DESCANSO),
    notes = notes
)

private fun DailyHealthMetricEntity.toDomain() = DailyHealthMetric(
    date = date,
    steps = steps,
    sleepMinutes = sleepMinutes,
    restingHrBpm = restingHrBpm,
    hrvRmssdMs = hrvRmssdMs,
    activeCalories = activeCalories,
    distanceKm = distanceKm
)

private fun DailyHealthMetric.toEntity() = DailyHealthMetricEntity(
    date = date,
    steps = steps,
    sleepMinutes = sleepMinutes,
    restingHrBpm = restingHrBpm,
    hrvRmssdMs = hrvRmssdMs,
    activeCalories = activeCalories,
    distanceKm = distanceKm
)

private fun SymptomLogEntity.toDomain() = SymptomLog(
    id = id,
    zoneOrTitle = zoneOrTitle,
    intensity = intensity,
    startDate = startDate,
    lastUpdatedDate = lastUpdatedDate,
    resolvedDate = resolvedDate,
    status = runCatching { SymptomStatus.valueOf(statusName) }.getOrDefault(SymptomStatus.ACTIVE),
    possibleTrigger = possibleTrigger,
    notes = notes,
    evolutionLog = evolutionLog
)

private fun MealLogEntity.toDomain() = MealLog(
    id = id,
    timestamp = timestamp,
    description = description,
    estimatedKcal = estimatedKcal,
    proteinG = proteinG,
    carbsG = carbsG,
    fatG = fatG,
    notes = notes
)

private fun MedicalHistoryEntity.toDomain() = MedicalHistoryEntry(
    id = id,
    type = runCatching { MedicalHistoryType.valueOf(typeName) }.getOrDefault(MedicalHistoryType.OTHER),
    title = title,
    approximateDateLabel = approximateDateLabel,
    eventDate = eventDate,
    status = runCatching { MedicalHistoryStatus.valueOf(statusName) }.getOrDefault(MedicalHistoryStatus.HISTORICAL),
    impactNotes = impactNotes,
    notes = notes
)

private fun MedicationEntity.toDomain() = MedicationEntry(
    id = id,
    name = name,
    category = runCatching { MedicationCategory.valueOf(categoryName) }.getOrDefault(MedicationCategory.HABITUAL),
    dosageSchedule = dosageSchedule,
    isActive = isActive,
    notes = notes
)
