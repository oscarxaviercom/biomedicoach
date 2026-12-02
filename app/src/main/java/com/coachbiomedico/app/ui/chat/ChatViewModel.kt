package com.coachbiomedico.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coachbiomedico.app.core.security.SecureSettingsStore
import com.coachbiomedico.app.data.ai.AiProviderRouter
import com.coachbiomedico.app.data.ai.AiStreamEvent
import com.coachbiomedico.app.data.repository.CoachRepository
import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.ChatMessage
import com.coachbiomedico.app.domain.model.ChatRole
import com.coachbiomedico.app.domain.model.ChatSession
import com.coachbiomedico.app.domain.model.DailyCheckIn
import com.coachbiomedico.app.domain.model.DailyHealthMetric
import com.coachbiomedico.app.domain.model.EffortTag
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.MealLog
import com.coachbiomedico.app.domain.model.MedicalHistoryEntry
import com.coachbiomedico.app.domain.model.MedicationEntry
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.SymptomLog
import com.coachbiomedico.app.domain.model.SymptomStatus
import com.coachbiomedico.app.domain.model.UserProfile
import com.coachbiomedico.app.domain.usecase.ChatSaveProposal
import com.coachbiomedico.app.domain.usecase.ChatSaveProposalParser
import com.coachbiomedico.app.domain.usecase.CoachContextBuilder
import com.coachbiomedico.app.domain.usecase.MealDayUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: Long = 1L,
    val activeSessionTitle: String = "Chat principal",
    val messages: List<ChatMessage> = emptyList(),
    val streamingReply: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val checkIn: DailyCheckIn = DailyCheckIn(),
    val activeConfig: AiConfig = AiConfig(),
    val previewContext: String = "",
    val openSymptoms: List<SymptomLog> = emptyList(),
    val needsBaseProfile: Boolean = false,
    val pendingSaveProposals: List<ChatSaveProposal> = emptyList(),
    val shouldPromptCheckInToday: Boolean = false,
    val draftText: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val repository: CoachRepository,
    private val secureSettingsStore: SecureSettingsStore,
    private val contextBuilder: CoachContextBuilder,
    private val aiProviderRouter: AiProviderRouter
) : ViewModel() {

    private val activeSessionIdFlow = MutableStateFlow(1L)
    private val checkInFlow = MutableStateFlow(DailyCheckIn())
    private val streamingReplyFlow = MutableStateFlow("")
    private val isGeneratingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val pendingSaveProposalsFlow = MutableStateFlow<List<ChatSaveProposal>>(emptyList())
    private val draftTextFlow = MutableStateFlow("")

    private val messagesFlow = activeSessionIdFlow.flatMapLatest { sessionId ->
        repository.observeChatMessages(sessionId)
    }

    private val baseContextFlow = combine(
        repository.observeProfile(),
        repository.observeHealthSummary(),
        repository.observeBodyTrend(),
        repository.observeEvaluatedLabs(),
        checkInFlow
    ) { profile, health, body, labs, checkIn ->
        BaseContextBundle(profile, health, body, labs, checkIn)
    }

    private val extraPart1Flow = combine(
        repository.observeMilestones(),
        repository.observeEffortTags(),
        repository.observeSymptoms()
    ) { milestones, effortTags, symptoms ->
        Triple(milestones, effortTags, symptoms)
    }

    private val extraContextFlow = combine(
        extraPart1Flow,
        repository.observeMealLogs(),
        repository.observeDailyHealthHistory(),
        repository.observeMedicalHistory(),
        repository.observeMedications()
    ) { part1, meals, dailyHistory, medicalHistory, medications ->
        ExtraContextBundle(
            milestones = part1.first,
            effortTags = part1.second,
            symptoms = part1.third,
            meals = meals,
            dailyHistory = dailyHistory,
            medicalHistory = medicalHistory,
            medications = medications
        )
    }

    private val contextInputsFlow = combine(
        baseContextFlow,
        extraContextFlow
    ) { base, extra ->
        val sys = contextBuilder.buildSystemPrompt(base.profile)
        val ctx = contextBuilder.buildUserContext(
            profile = base.profile,
            healthSummary = base.health,
            bodyTrend = base.body,
            evaluatedLabs = base.labs,
            checkIn = base.checkIn,
            milestones = extra.milestones,
            effortTags = extra.effortTags,
            symptoms = extra.symptoms,
            meals = extra.meals,
            dailyHistory = extra.dailyHistory,
            medicalHistory = extra.medicalHistory,
            medications = extra.medications
        )
        val openSymptoms = extra.symptoms.filter {
            it.status != SymptomStatus.RESOLVED
        }
        val needsProfile = base.profile.birthDate == null || base.profile.heightCm == null
        Triple("$sys\n\n$ctx", openSymptoms, needsProfile)
    }

    private val chatSessionDataFlow = combine(
        repository.observeChatSessions(),
        activeSessionIdFlow,
        messagesFlow,
        streamingReplyFlow,
        isGeneratingFlow
    ) { sessions, activeId, messages, streaming, generating ->
        ChatSessionDataBundle(sessions, activeId, messages, streaming, generating)
    }

    private val chatUiExtrasFlow = combine(
        checkInFlow,
        secureSettingsStore.observeActiveConfig(),
        contextInputsFlow,
        pendingSaveProposalsFlow,
        errorFlow
    ) { checkIn, config, ctxTriple, proposals, err ->
        ChatUiExtrasBundle(checkIn, config, ctxTriple, proposals, err)
    }

    val uiState: StateFlow<ChatUiState> = combine(
        chatSessionDataFlow,
        chatUiExtrasFlow,
        secureSettingsStore.observeLastCheckInDate(),
        draftTextFlow
    ) { sessionData, extras, lastCheckInStr, draft ->
        val activeTitle = sessionData.sessions.firstOrNull { it.id == sessionData.activeId }?.title ?: "Chat principal"
        val logicalToday = MealDayUtils.logicalMealDate(java.time.Instant.now()).toString()
        ChatUiState(
            sessions = sessionData.sessions,
            activeSessionId = sessionData.activeId,
            activeSessionTitle = activeTitle,
            messages = sessionData.messages,
            streamingReply = sessionData.streaming,
            isGenerating = sessionData.generating,
            errorMessage = extras.error,
            checkIn = extras.checkIn,
            activeConfig = extras.config,
            previewContext = extras.ctxTriple.first,
            openSymptoms = extras.ctxTriple.second,
            needsBaseProfile = extras.ctxTriple.third,
            pendingSaveProposals = extras.proposals,
            shouldPromptCheckInToday = lastCheckInStr != logicalToday,
            draftText = draft
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChatUiState()
    )

    init {
        viewModelScope.launch {
            val sessions = repository.observeChatSessions().first()
            if (sessions.isNotEmpty()) {
                activeSessionIdFlow.value = sessions.first().id
            }
        }
    }

    fun selectSession(sessionId: Long) {
        if (isGeneratingFlow.value) return
        activeSessionIdFlow.value = sessionId
        errorFlow.value = null
    }

    fun createNewSession() {
        if (isGeneratingFlow.value) return
        viewModelScope.launch {
            val newId = repository.createChatSession("Nuevo chat")
            activeSessionIdFlow.value = newId
            errorFlow.value = null
        }
    }

    fun renameSession(sessionId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameChatSession(sessionId, newTitle)
        }
    }

    fun deleteSession(sessionId: Long) {
        if (isGeneratingFlow.value) return
        viewModelScope.launch {
            repository.deleteChatSession(sessionId)
            val remaining = repository.observeChatSessions().first()
            activeSessionIdFlow.value = remaining.firstOrNull()?.id ?: repository.createChatSession("Nuevo chat")
        }
    }

    fun updateEnergy(level: Int) {
        checkInFlow.update { it.copy(energyLevel = level.coerceIn(1, 5)) }
    }

    fun updateAvailableMinutes(minutes: Int) {
        checkInFlow.update { it.copy(availableMinutes = minutes) }
    }

    fun updateCheckInNote(note: String) {
        checkInFlow.update { it.copy(note = note) }
    }

    fun clearError() {
        errorFlow.value = null
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChat(activeSessionIdFlow.value)
        }
    }

    fun updateSymptomStatus(symptom: SymptomLog, newStatus: SymptomStatus) {
        viewModelScope.launch {
            val nextIntensity = if (newStatus == SymptomStatus.RESOLVED) 0 else symptom.intensity
            repository.upsertSymptom(symptom.copy(intensity = nextIntensity, status = newStatus))
        }
    }

    fun adjustSymptomIntensity(symptom: SymptomLog, delta: Int) {
        viewModelScope.launch {
            val next = (symptom.intensity + delta).coerceIn(0, 10)
            val nextStatus = when {
                next == 0 -> SymptomStatus.RESOLVED
                delta < 0 -> SymptomStatus.IMPROVING
                else -> SymptomStatus.WORSENING
            }
            repository.upsertSymptom(symptom.copy(intensity = next, status = nextStatus))
        }
    }

    fun confirmDailyCheckIn() {
        viewModelScope.launch {
            val logicalToday = MealDayUtils.logicalMealDate(java.time.Instant.now())
            secureSettingsStore.markCheckInConfirmed(logicalToday)
        }
    }

    fun updateDraftText(text: String) {
        draftTextFlow.value = text
    }

    fun confirmSaveProposal(proposal: ChatSaveProposal) {
        viewModelScope.launch {
            when (proposal) {
                is ChatSaveProposal.History -> {
                    repository.upsertMedicalHistory(
                        MedicalHistoryEntry(
                            type = proposal.type,
                            title = proposal.title,
                            approximateDateLabel = proposal.dateLabel,
                            status = proposal.status,
                            impactNotes = proposal.impactNotes
                        )
                    )
                }
                is ChatSaveProposal.Symptom -> {
                    val today = java.time.LocalDate.now()
                    repository.upsertSymptom(
                        SymptomLog(
                            zoneOrTitle = proposal.zoneOrTitle,
                            intensity = proposal.intensity,
                            startDate = today,
                            lastUpdatedDate = today,
                            status = SymptomStatus.ACTIVE,
                            possibleTrigger = proposal.possibleTrigger,
                            notes = proposal.notes
                        )
                    )
                }
            }
            pendingSaveProposalsFlow.update { list -> list.filterNot { it.key == proposal.key } }
        }
    }

    fun dismissSaveProposal(key: String) {
        pendingSaveProposalsFlow.update { list -> list.filterNot { it.key == key } }
    }

    fun sendMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || isGeneratingFlow.value) return

        viewModelScope.launch {
            errorFlow.value = null
            isGeneratingFlow.value = true
            streamingReplyFlow.value = ""
            secureSettingsStore.markCheckInConfirmed(MealDayUtils.logicalMealDate(java.time.Instant.now()))

            val sessionId = activeSessionIdFlow.value
            val profile = repository.observeProfile().first()
            val health = repository.observeHealthSummary().first()
            val body = repository.observeBodyTrend().first()
            val labs = repository.observeEvaluatedLabs().first()
            val milestones = repository.observeMilestones().first()
            val effortTags = repository.observeEffortTags().first()
            val symptoms = repository.observeSymptoms().first()
            val meals = repository.observeMealLogs().first()
            val dailyHistory = repository.observeDailyHealthHistory().first()
            val medicalHistory = repository.observeMedicalHistory().first()
            val medications = repository.observeMedications().first()
            val checkIn = checkInFlow.value
            val config = secureSettingsStore.observeActiveConfig().first()

            val systemPrompt = contextBuilder.buildSystemPrompt(profile)
            val realContext = contextBuilder.buildUserContext(
                profile = profile,
                healthSummary = health,
                bodyTrend = body,
                evaluatedLabs = labs,
                checkIn = checkIn,
                milestones = milestones,
                effortTags = effortTags,
                symptoms = symptoms,
                meals = meals,
                dailyHistory = dailyHistory,
                medicalHistory = medicalHistory,
                medications = medications
            )

            repository.saveChatMessage(
                role = ChatRole.USER,
                content = trimmed,
                sessionId = sessionId,
                contextSnapshot = realContext
            )

            val recentHistory = repository.observeChatMessages(sessionId).first()
                .takeLast(12)
                .dropLast(1)
            val turnMessage = ChatMessage(
                sessionId = sessionId,
                role = ChatRole.USER,
                content = "$realContext\n\n### MENSAJE DEL USUARIO:\n$trimmed"
            )
            val payloadMessages = recentHistory + turnMessage

            val buffer = StringBuilder()
            var streamFailed = false

            aiProviderRouter.streamChat(config, systemPrompt, payloadMessages).collect { event ->
                when (event) {
                    is AiStreamEvent.Delta -> {
                        buffer.append(event.text)
                        streamingReplyFlow.value = buffer.toString()
                    }
                    is AiStreamEvent.Error -> {
                        streamFailed = true
                        errorFlow.value = event.message
                    }
                    AiStreamEvent.Done -> Unit
                }
            }

            val parsed = ChatSaveProposalParser.parse(buffer.toString())
            if (parsed.visibleText.isNotEmpty()) {
                repository.saveChatMessage(
                    role = ChatRole.ASSISTANT,
                    content = parsed.visibleText,
                    sessionId = sessionId
                )
                if (parsed.proposals.isNotEmpty()) {
                    pendingSaveProposalsFlow.value = parsed.proposals
                }
            } else if (!streamFailed) {
                errorFlow.value = "El proveedor no devolvió texto."
            }

            streamingReplyFlow.value = ""
            isGeneratingFlow.value = false
        }
    }
}

private data class BaseContextBundle(
    val profile: UserProfile,
    val health: HealthSummary,
    val body: BodyTrend,
    val labs: List<EvaluatedLabMarker>,
    val checkIn: DailyCheckIn
)

private data class ChatSessionDataBundle(
    val sessions: List<ChatSession>,
    val activeId: Long,
    val messages: List<ChatMessage>,
    val streaming: String,
    val generating: Boolean
)

private data class ChatUiExtrasBundle(
    val checkIn: DailyCheckIn,
    val config: AiConfig,
    val ctxTriple: Triple<String, List<SymptomLog>, Boolean>,
    val proposals: List<ChatSaveProposal>,
    val error: String?
)

private data class ExtraContextBundle(
    val milestones: List<Milestone>,
    val effortTags: List<EffortTag>,
    val symptoms: List<SymptomLog>,
    val meals: List<MealLog>,
    val dailyHistory: List<DailyHealthMetric>,
    val medicalHistory: List<MedicalHistoryEntry>,
    val medications: List<MedicationEntry>
)
