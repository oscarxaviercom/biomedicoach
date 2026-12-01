package com.coachbiomedico.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coachbiomedico.app.core.security.SecureSettingsStore
import com.coachbiomedico.app.core.security.WebDavConfig
import com.coachbiomedico.app.data.ai.AiProviderRouter
import com.coachbiomedico.app.data.backup.BackupManager
import com.coachbiomedico.app.data.backup.CoachBackupEnvelope
import com.coachbiomedico.app.data.repository.CoachRepository
import com.coachbiomedico.app.data.update.AppUpdateInfo
import com.coachbiomedico.app.data.update.GitHubUpdateManager
import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.AiProviderType
import com.coachbiomedico.app.domain.model.AppThemePalette
import com.coachbiomedico.app.domain.model.UserProfile
import com.coachbiomedico.app.domain.usecase.MedicalReportBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val profile: UserProfile = UserProfile(),
    val aiConfig: AiConfig = AiConfig(),
    val availableModels: List<String> = emptyList(),
    val isLoadingModels: Boolean = false,
    val isTestingConnection: Boolean = false,
    val testResultMessage: String? = null,
    val saveMessage: String? = null,
    val pendingRestoreEnvelope: CoachBackupEnvelope? = null,
    val medicalReportText: String? = null,
    val webDavConfig: WebDavConfig = WebDavConfig(),
    val isWebDavBusy: Boolean = false,
    val themePalette: AppThemePalette = AppThemePalette.OCEAN_BLUE,
    val updateInfo: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateStatusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: CoachRepository,
    private val secureSettingsStore: SecureSettingsStore,
    private val aiProviderRouter: AiProviderRouter,
    private val backupManager: BackupManager,
    private val medicalReportBuilder: MedicalReportBuilder,
    private val gitHubUpdateManager: GitHubUpdateManager
) : ViewModel() {

    private val availableModelsFlow = MutableStateFlow<List<String>>(emptyList())
    private val isLoadingModelsFlow = MutableStateFlow(false)
    private val isTestingFlow = MutableStateFlow(false)
    private val testResultFlow = MutableStateFlow<String?>(null)
    private val saveMessageFlow = MutableStateFlow<String?>(null)
    private val pendingRestoreFlow = MutableStateFlow<CoachBackupEnvelope?>(null)
    private val medicalReportFlow = MutableStateFlow<String?>(null)
    private val isWebDavBusyFlow = MutableStateFlow(false)
    private val updateInfoFlow = MutableStateFlow<AppUpdateInfo?>(null)
    private val isCheckingUpdateFlow = MutableStateFlow(false)
    private val isDownloadingUpdateFlow = MutableStateFlow(false)
    private val updateStatusMessageFlow = MutableStateFlow<String?>(null)

    private val aiStatusFlow = combine(
        availableModelsFlow,
        isLoadingModelsFlow,
        isTestingFlow,
        testResultFlow,
        saveMessageFlow
    ) { models, loadingModels, testing, testRes, saveMsg ->
        SettingsAiStatusBundle(models, loadingModels, testing, testRes, saveMsg)
    }

    private val dialogExtrasFlow = combine(
        pendingRestoreFlow,
        medicalReportFlow,
        secureSettingsStore.observeWebDavConfig(),
        isWebDavBusyFlow,
        secureSettingsStore.observeThemePalette()
    ) { restore, report, webDav, busy, palette ->
        SettingsExtrasBundle(restore, report, webDav, busy, palette)
    }

    private val updateBundleFlow = combine(
        updateInfoFlow,
        isCheckingUpdateFlow,
        isDownloadingUpdateFlow,
        updateStatusMessageFlow
    ) { info, checking, downloading, statusMsg -> UpdateBundle(info, checking, downloading, statusMsg) }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeProfile(),
        secureSettingsStore.observeActiveConfig(),
        aiStatusFlow,
        dialogExtrasFlow,
        updateBundleFlow
    ) { profile, aiConfig, aiStatus, extras, update ->
        SettingsUiState(
            profile = profile,
            aiConfig = aiConfig,
            availableModels = aiStatus.models,
            isLoadingModels = aiStatus.loadingModels,
            isTestingConnection = aiStatus.testing,
            testResultMessage = aiStatus.testResult,
            saveMessage = aiStatus.saveMessage,
            pendingRestoreEnvelope = extras.restore,
            medicalReportText = extras.report,
            webDavConfig = extras.webDav,
            isWebDavBusy = extras.webDavBusy,
            themePalette = extras.palette,
            updateInfo = update.info,
            isCheckingUpdate = update.checking,
            isDownloadingUpdate = update.downloading,
            updateStatusMessage = update.statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun selectProvider(provider: AiProviderType) {
        viewModelScope.launch {
            secureSettingsStore.setActiveProvider(provider)
            availableModelsFlow.value = emptyList()
            testResultFlow.value = null
            saveMessageFlow.value = null
        }
    }

    fun loadModels(config: AiConfig) {
        viewModelScope.launch {
            isLoadingModelsFlow.value = true
            testResultFlow.value = null
            val result = aiProviderRouter.listModels(config)
            result.fold(
                onSuccess = { models ->
                    availableModelsFlow.value = models
                    saveMessageFlow.value = "Cargados ${models.size} modelos de ${config.provider.displayName}."
                },
                onFailure = { err ->
                    testResultFlow.value = "Error al cargar modelos: ${err.message ?: "desconocido"}"
                }
            )
            isLoadingModelsFlow.value = false
        }
    }

    suspend fun loadConfigFor(provider: AiProviderType): AiConfig {
        return secureSettingsStore.observeConfigFor(provider).first()
    }

    fun saveAiConfig(config: AiConfig) {
        viewModelScope.launch {
            secureSettingsStore.saveProviderConfig(config)
            saveMessageFlow.value = "Credenciales cifradas y guardadas (${config.provider.displayName})."
        }
    }

    fun testConnection(config: AiConfig) {
        viewModelScope.launch {
            isTestingFlow.value = true
            testResultFlow.value = null
            secureSettingsStore.saveProviderConfig(config)
            val result = aiProviderRouter.testConnection(config)
            testResultFlow.value = result.fold(
                onSuccess = { it },
                onFailure = { "Error: ${it.message ?: "No se pudo conectar"}" }
            )
            isTestingFlow.value = false
        }
    }

    fun saveProfile(profile: UserProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            saveMessageFlow.value = "Perfil y reglas guardados."
        }
    }

    fun clearMessages() {
        testResultFlow.value = null
        saveMessageFlow.value = null
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportToUri(uri)
            saveMessageFlow.value = result.fold(
                onSuccess = { c ->
                    "Copia exportada (${c.labs} analíticas, ${c.bodyMeasurements} medidas, ${c.milestones} hitos, ${c.chatSessions} chats)."
                },
                onFailure = { "Error al exportar: ${it.message ?: "desconocido"}" }
            )
        }
    }

    fun prepareRestore(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.readPreviewFromUri(uri)
            result.fold(
                onSuccess = { envelope -> pendingRestoreFlow.value = envelope },
                onFailure = { saveMessageFlow.value = "Archivo inválido: ${it.message ?: "desconocido"}" }
            )
        }
    }

    fun confirmRestore() {
        val envelope = pendingRestoreFlow.value ?: return
        viewModelScope.launch {
            val result = backupManager.restoreEnvelope(envelope)
            pendingRestoreFlow.value = null
            saveMessageFlow.value = result.fold(
                onSuccess = { "Copia restaurada correctamente (las API Keys se mantienen en este dispositivo)." },
                onFailure = { "Error al restaurar: ${it.message ?: "desconocido"}" }
            )
        }
    }

    fun dismissRestorePreview() {
        pendingRestoreFlow.value = null
    }

    fun generateMedicalReport() {
        viewModelScope.launch {
            val profile = repository.observeProfile().first()
            val body = repository.observeBodyTrend().first()
            val health = repository.observeHealthSummary().first()
            val labs = repository.observeEvaluatedLabs().first()
            val milestones = repository.observeMilestones().first()
            val medicalHistory = repository.observeMedicalHistory().first()
            medicalReportFlow.value = medicalReportBuilder.buildReport(
                profile = profile,
                bodyTrend = body,
                healthSummary = health,
                evaluatedLabs = labs,
                milestones = milestones,
                medicalHistory = medicalHistory
            )
        }
    }

    fun dismissMedicalReport() {
        medicalReportFlow.value = null
    }

    fun saveWebDavConfig(config: WebDavConfig) {
        viewModelScope.launch {
            secureSettingsStore.saveWebDavConfig(config)
            saveMessageFlow.value = "Configuración WebDAV guardada (contraseña cifrada con Keystore)."
        }
    }

    fun uploadBackupToWebDav(config: WebDavConfig) {
        viewModelScope.launch {
            isWebDavBusyFlow.value = true
            secureSettingsStore.saveWebDavConfig(config)
            val result = backupManager.uploadToWebDav(config)
            saveMessageFlow.value = result.fold(
                onSuccess = { c ->
                    "Copia subida a WebDAV (${c.labs} analíticas, ${c.bodyMeasurements} medidas, ${c.chatSessions} chats)."
                },
                onFailure = { "Error WebDAV: ${it.message ?: "desconocido"}" }
            )
            isWebDavBusyFlow.value = false
        }
    }

    fun prepareRestoreFromWebDav(config: WebDavConfig) {
        viewModelScope.launch {
            isWebDavBusyFlow.value = true
            secureSettingsStore.saveWebDavConfig(config)
            val result = backupManager.downloadPreviewFromWebDav(config)
            result.fold(
                onSuccess = { envelope -> pendingRestoreFlow.value = envelope },
                onFailure = { saveMessageFlow.value = "Error WebDAV: ${it.message ?: "desconocido"}" }
            )
            isWebDavBusyFlow.value = false
        }
    }

    fun selectThemePalette(palette: AppThemePalette) {
        viewModelScope.launch {
            secureSettingsStore.setThemePalette(palette)
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            isCheckingUpdateFlow.value = true
            updateStatusMessageFlow.value = null
            val result = gitHubUpdateManager.checkLatestRelease()
            result.fold(
                onSuccess = { info ->
                    updateInfoFlow.value = info
                    if (!info.isUpdateAvailable) {
                        updateStatusMessageFlow.value = "Ya tienes la última versión (${info.currentVersion})."
                    }
                },
                onFailure = { err ->
                    updateStatusMessageFlow.value = "Error buscando actualización: ${err.message ?: "desconocido"}"
                }
            )
            isCheckingUpdateFlow.value = false
        }
    }

    fun installUpdate(downloadUrl: String) {
        viewModelScope.launch {
            isDownloadingUpdateFlow.value = true
            updateStatusMessageFlow.value = null
            val result = gitHubUpdateManager.downloadAndLaunchInstaller(downloadUrl)
            result.onFailure { err ->
                updateStatusMessageFlow.value = "Error descargando APK: ${err.message ?: "desconocido"}"
            }
            isDownloadingUpdateFlow.value = false
        }
    }
}

private data class UpdateBundle(
    val info: AppUpdateInfo?,
    val checking: Boolean,
    val downloading: Boolean,
    val statusMsg: String?
)

private data class SettingsAiStatusBundle(
    val models: List<String>,
    val loadingModels: Boolean,
    val testing: Boolean,
    val testResult: String?,
    val saveMessage: String?
)

private data class SettingsExtrasBundle(
    val restore: CoachBackupEnvelope?,
    val report: String?,
    val webDav: WebDavConfig,
    val webDavBusy: Boolean,
    val palette: AppThemePalette
)
