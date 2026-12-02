package com.coachbiomedico.app.ui.health

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coachbiomedico.app.core.security.SecureSettingsStore
import com.coachbiomedico.app.data.healthconnect.HealthConnectAvailability
import com.coachbiomedico.app.data.healthconnect.HealthConnectManager
import com.coachbiomedico.app.data.nutrition.EstimatedMealDto
import com.coachbiomedico.app.data.nutrition.MealImageAnalyzer
import com.coachbiomedico.app.data.repository.CoachRepository
import com.coachbiomedico.app.domain.model.BodyMeasurement
import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.DailyHealthMetric
import com.coachbiomedico.app.domain.model.EffortTag
import com.coachbiomedico.app.domain.model.EffortType
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.MealLog
import com.coachbiomedico.app.domain.model.MedicalHistoryEntry
import com.coachbiomedico.app.domain.model.MedicationEntry
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.MilestoneArea
import com.coachbiomedico.app.domain.model.SymptomLog
import com.coachbiomedico.app.domain.model.SymptomStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

data class HealthUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val hasPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val syncFeedback: String? = null,
    val summary: HealthSummary = HealthSummary(),
    val bodyTrend: BodyTrend = BodyTrend(),
    val bodyMeasurements: List<BodyMeasurement> = emptyList(),
    val milestones: List<Milestone> = emptyList(),
    val effortTags: List<EffortTag> = emptyList(),
    val dailyHistory: List<DailyHealthMetric> = emptyList(),
    val symptoms: List<SymptomLog> = emptyList(),
    val meals: List<MealLog> = emptyList(),
    val medicalHistory: List<MedicalHistoryEntry> = emptyList(),
    val medications: List<MedicationEntry> = emptyList(),
    val pendingMealUri: Uri? = null,
    val isAnalyzingMeal: Boolean = false,
    val proposedMeal: EstimatedMealDto? = null,
    val mealError: String? = null
)

@HiltViewModel
class HealthViewModel @Inject constructor(
    private val repository: CoachRepository,
    val healthConnectManager: HealthConnectManager,
    private val mealImageAnalyzer: MealImageAnalyzer,
    private val secureSettingsStore: SecureSettingsStore
) : ViewModel() {

    private val hasPermissionsFlow = MutableStateFlow(false)
    private val isSyncingFlow = MutableStateFlow(false)
    private val syncFeedbackFlow = MutableStateFlow<String?>(null)
    private val pendingMealUriFlow = MutableStateFlow<Uri?>(null)
    private val isAnalyzingMealFlow = MutableStateFlow(false)
    private val proposedMealFlow = MutableStateFlow<EstimatedMealDto?>(null)
    private val mealErrorFlow = MutableStateFlow<String?>(null)

    private val trackingPart1Flow = combine(
        repository.observeMilestones(),
        repository.observeEffortTags(),
        repository.observeDailyHealthHistory()
    ) { milestones, effortTags, dailyHistory ->
        Triple(milestones, effortTags, dailyHistory)
    }

    private val trackingExtrasFlow = combine(
        trackingPart1Flow,
        repository.observeSymptoms(),
        repository.observeMealLogs(),
        repository.observeMedicalHistory(),
        repository.observeMedications()
    ) { part1, symptoms, meals, medicalHistory, medications ->
        HealthTrackingExtras(
            milestones = part1.first,
            effortTags = part1.second,
            dailyHistory = part1.third,
            symptoms = symptoms,
            meals = meals,
            medicalHistory = medicalHistory,
            medications = medications
        )
    }

    private val syncStatusFlow = combine(
        hasPermissionsFlow,
        isSyncingFlow,
        syncFeedbackFlow
    ) { hasPerms, syncing, feedback -> Triple(hasPerms, syncing, feedback) }

    private val healthDataFlow = combine(
        repository.observeHealthSummary(),
        repository.observeBodyTrend(),
        repository.observeAllBodyMeasurements()
    ) { summary, trend, measurements -> Triple(summary, trend, measurements) }

    private val mealUiFlow = combine(
        pendingMealUriFlow,
        isAnalyzingMealFlow,
        proposedMealFlow,
        mealErrorFlow
    ) { pendingUri, analyzing, proposed, err -> MealUiBundle(pendingUri, analyzing, proposed, err) }

    val uiState: StateFlow<HealthUiState> = combine(
        syncStatusFlow,
        healthDataFlow,
        trackingExtrasFlow,
        mealUiFlow
    ) { syncStatus, healthData, extras, mealUi ->
        HealthUiState(
            availability = healthConnectManager.getAvailability(),
            hasPermissions = syncStatus.first,
            isSyncing = syncStatus.second,
            syncFeedback = syncStatus.third,
            summary = healthData.first,
            bodyTrend = healthData.second,
            bodyMeasurements = healthData.third,
            milestones = extras.milestones,
            effortTags = extras.effortTags,
            dailyHistory = extras.dailyHistory,
            symptoms = extras.symptoms,
            meals = extras.meals,
            medicalHistory = extras.medicalHistory,
            medications = extras.medications,
            pendingMealUri = mealUi.pendingUri,
            isAnalyzingMeal = mealUi.analyzing,
            proposedMeal = mealUi.proposed,
            mealError = mealUi.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HealthUiState(availability = healthConnectManager.getAvailability())
    )

    init {
        refreshPermissions()
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            hasPermissionsFlow.value = healthConnectManager.hasAllPermissions()
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            syncFeedbackFlow.value = null
            val result = repository.syncHealthConnect(windowDays = 14)
            syncFeedbackFlow.value = result.fold(
                onSuccess = { "Sincronizado: ${it.exerciseSessionsCount} sesiones en 14 días." },
                onFailure = { it.message ?: "Error al sincronizar Health Connect." }
            )
            hasPermissionsFlow.value = healthConnectManager.hasAllPermissions()
            isSyncingFlow.value = false
        }
    }

    fun addBodyMeasurement(
        date: LocalDate,
        weightKg: Double?,
        bodyFatPercent: Double?,
        visceralFat: Double?,
        muscleMassKg: Double?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addBodyMeasurement(
                BodyMeasurement(
                    date = date,
                    weightKg = weightKg,
                    bodyFatPercent = bodyFatPercent,
                    visceralFat = visceralFat,
                    muscleMassKg = muscleMassKg,
                    notes = notes
                )
            )
        }
    }

    fun deleteBodyMeasurement(id: Long) {
        viewModelScope.launch {
            repository.deleteBodyMeasurement(id)
        }
    }

    fun addMilestone(
        date: LocalDate,
        endDate: LocalDate?,
        title: String,
        areas: Set<MilestoneArea>,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addMilestone(
                Milestone(
                    date = date,
                    endDate = endDate,
                    title = title,
                    areas = areas,
                    notes = notes
                )
            )
        }
    }

    fun deleteMilestone(id: Long) {
        viewModelScope.launch {
            repository.deleteMilestone(id)
        }
    }

    fun addEffortTag(date: LocalDate, type: EffortType, notes: String) {
        viewModelScope.launch {
            repository.addEffortTag(
                EffortTag(
                    date = date,
                    type = type,
                    notes = notes
                )
            )
        }
    }

    fun deleteEffortTag(id: Long) {
        viewModelScope.launch {
            repository.deleteEffortTag(id)
        }
    }

    fun upsertSymptom(symptom: SymptomLog) {
        viewModelScope.launch {
            repository.upsertSymptom(symptom)
        }
    }

    fun deleteSymptom(id: Long) {
        viewModelScope.launch {
            repository.deleteSymptom(id)
        }
    }

    fun onMealPhotoSelected(uri: Uri) {
        pendingMealUriFlow.value = uri
        mealErrorFlow.value = null
    }

    fun analyzePendingMealPhoto(userNote: String) {
        val uri = pendingMealUriFlow.value ?: return
        viewModelScope.launch {
            isAnalyzingMealFlow.value = true
            mealErrorFlow.value = null
            val config = secureSettingsStore.observeActiveConfig().first()
            val result = mealImageAnalyzer.analyzeMealUri(uri, config, userNote)
            result.fold(
                onSuccess = { dto -> proposedMealFlow.value = dto },
                onFailure = { err ->
                    mealErrorFlow.value = err.message ?: "Error al analizar la comida"
                    pendingMealUriFlow.value = null
                }
            )
            isAnalyzingMealFlow.value = false
        }
    }

    fun recalculateMeal(previous: EstimatedMealDto, correctionNote: String) {
        viewModelScope.launch {
            isAnalyzingMealFlow.value = true
            mealErrorFlow.value = null
            val config = secureSettingsStore.observeActiveConfig().first()
            val result = mealImageAnalyzer.recalculateMeal(
                uri = pendingMealUriFlow.value,
                previous = previous,
                correctionNote = correctionNote,
                config = config
            )
            result.fold(
                onSuccess = { dto -> proposedMealFlow.value = dto },
                onFailure = { err -> mealErrorFlow.value = err.message ?: "Error al recalcular" }
            )
            isAnalyzingMealFlow.value = false
        }
    }

    fun dismissMealDialog() {
        pendingMealUriFlow.value = null
        proposedMealFlow.value = null
        mealErrorFlow.value = null
    }

    fun saveMeal(
        timestamp: Instant,
        description: String,
        kcal: Int?,
        proteinG: Double?,
        carbsG: Double?,
        fatG: Double?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addMealLog(
                MealLog(
                    timestamp = timestamp,
                    description = description,
                    estimatedKcal = kcal,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatG = fatG,
                    notes = notes
                )
            )
            proposedMealFlow.value = null
            pendingMealUriFlow.value = null
        }
    }

    fun deleteMeal(id: Long) {
        viewModelScope.launch {
            repository.deleteMealLog(id)
        }
    }

    fun upsertMedicalHistory(entry: MedicalHistoryEntry) {
        viewModelScope.launch {
            repository.upsertMedicalHistory(entry)
        }
    }

    fun deleteMedicalHistory(id: Long) {
        viewModelScope.launch {
            repository.deleteMedicalHistory(id)
        }
    }

    fun upsertMedication(entry: MedicationEntry) {
        viewModelScope.launch {
            repository.upsertMedication(entry)
        }
    }

    fun deleteMedication(id: Long) {
        viewModelScope.launch {
            repository.deleteMedication(id)
        }
    }
}

private data class MealUiBundle(
    val pendingUri: Uri?,
    val analyzing: Boolean,
    val proposed: EstimatedMealDto?,
    val error: String?
)

private data class HealthTrackingExtras(
    val milestones: List<Milestone>,
    val effortTags: List<EffortTag>,
    val dailyHistory: List<DailyHealthMetric>,
    val symptoms: List<SymptomLog>,
    val meals: List<MealLog>,
    val medicalHistory: List<MedicalHistoryEntry>,
    val medications: List<MedicationEntry>
)
