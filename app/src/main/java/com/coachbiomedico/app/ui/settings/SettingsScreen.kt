package com.coachbiomedico.app.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coachbiomedico.app.BuildConfig
import com.coachbiomedico.app.R
import com.coachbiomedico.app.core.security.WebDavConfig
import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.AiProviderType
import com.coachbiomedico.app.domain.model.AppThemePalette
import com.coachbiomedico.app.ui.chat.MarkdownText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.prepareRestore(uri)
    }

    var displayName by remember { mutableStateOf(state.profile.displayName) }
    var selectedBirthDate by remember { mutableStateOf(state.profile.birthDate) }
    var showBirthDatePicker by remember { mutableStateOf(false) }
    var heightCmText by remember { mutableStateOf(state.profile.heightCm?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()) }
    var goals by remember { mutableStateOf(state.profile.goals) }
    var activityLevel by remember { mutableStateOf(state.profile.activityLevel) }
    var dietary by remember { mutableStateOf(state.profile.dietaryRestrictions) }
    var validDays by remember { mutableStateOf(state.profile.labValidDays.toString()) }
    var moderateDays by remember { mutableStateOf(state.profile.labModerateDays.toString()) }
    var promptExt by remember { mutableStateOf(state.profile.customSystemPromptExtension) }
    var shareHealth by remember { mutableStateOf(state.profile.shareHealthConnectWithAi) }
    var shareLabs by remember { mutableStateOf(state.profile.shareLabsWithAi) }
    var shareBody by remember { mutableStateOf(state.profile.shareBodyWithAi) }

    var selectedProvider by remember { mutableStateOf(state.aiConfig.provider) }
    var apiKey by remember { mutableStateOf(state.aiConfig.apiKey) }
    var model by remember { mutableStateOf(state.aiConfig.model) }
    var baseUrl by remember { mutableStateOf(state.aiConfig.baseUrl) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelsMenuExpanded by remember { mutableStateOf(false) }
    var webDavUrl by remember { mutableStateOf(state.webDavConfig.fileUrl) }
    var webDavUser by remember { mutableStateOf(state.webDavConfig.username) }
    var webDavPass by remember { mutableStateOf(state.webDavConfig.password) }
    var showWebDavPass by remember { mutableStateOf(false) }

    LaunchedEffect(state.profile) {
        displayName = state.profile.displayName
        selectedBirthDate = state.profile.birthDate
        heightCmText = state.profile.heightCm?.let {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
        }.orEmpty()
        goals = state.profile.goals
        activityLevel = state.profile.activityLevel
        dietary = state.profile.dietaryRestrictions
        validDays = state.profile.labValidDays.toString()
        moderateDays = state.profile.labModerateDays.toString()
        promptExt = state.profile.customSystemPromptExtension
        shareHealth = state.profile.shareHealthConnectWithAi
        shareLabs = state.profile.shareLabsWithAi
        shareBody = state.profile.shareBodyWithAi
    }

    LaunchedEffect(state.aiConfig) {
        selectedProvider = state.aiConfig.provider
        apiKey = state.aiConfig.apiKey
        model = state.aiConfig.model
        baseUrl = state.aiConfig.baseUrl
    }

    LaunchedEffect(state.webDavConfig) {
        webDavUrl = state.webDavConfig.fileUrl
        webDavUser = state.webDavConfig.username
        webDavPass = state.webDavConfig.password
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.title_settings)) }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.saveMessage?.let { msg ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.theme_color_title), style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppThemePalette.entries.forEach { palette ->
                            val swatch = when (palette) {
                                AppThemePalette.OCEAN_BLUE -> Color(0xFF1565C0)
                                AppThemePalette.BURGUNDY -> Color(0xFFAD1457)
                                AppThemePalette.VIOLET -> Color(0xFF6A1B9A)
                                AppThemePalette.GRAPHITE -> Color(0xFF37474F)
                                AppThemePalette.AMBER_TERRA -> Color(0xFF9C4221)
                                AppThemePalette.TEAL_CLINIC -> Color(0xFF006A60)
                            }
                            val selected = state.themePalette == palette
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .then(
                                        if (selected) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { viewModel.selectThemePalette(palette) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = palette.displayName,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sección Motor IA
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Motor IA (BYOK cifrado con Keystore)", style = MaterialTheme.typography.titleMedium)

                    val providerRows = listOf(
                        listOf(AiProviderType.GEMINI to "Gemini", AiProviderType.ANTHROPIC to "Anthropic"),
                        listOf(AiProviderType.OPENAI to "OpenAI", AiProviderType.OPENAI_COMPATIBLE to "OpenRouter")
                    )
                    providerRows.forEach { rowProviders ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowProviders.forEach { (provider, shortLabel) ->
                                FilterChip(
                                    selected = selectedProvider == provider,
                                    onClick = { viewModel.selectProvider(provider) },
                                    label = { Text(shortLabel, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key (${selectedProvider.displayName})") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar/ocultar clave"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = modelsMenuExpanded && state.availableModels.isNotEmpty(),
                            onExpandedChange = {
                                if (state.availableModels.isNotEmpty()) {
                                    modelsMenuExpanded = !modelsMenuExpanded
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it },
                                label = { Text("Modelo") },
                                singleLine = true,
                                trailingIcon = {
                                    if (state.availableModels.isNotEmpty()) {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelsMenuExpanded)
                                    }
                                },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = modelsMenuExpanded && state.availableModels.isNotEmpty(),
                                onDismissRequest = { modelsMenuExpanded = false }
                            ) {
                                state.availableModels.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, style = MaterialTheme.typography.bodySmall) },
                                        onClick = {
                                            model = option
                                            modelsMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            enabled = !state.isLoadingModels && apiKey.isNotBlank(),
                            onClick = {
                                viewModel.loadModels(
                                    AiConfig(
                                        provider = selectedProvider,
                                        apiKey = apiKey,
                                        model = model,
                                        baseUrl = baseUrl
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Cargar modelos")
                        }
                    }

                    if (state.isLoadingModels) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.isTestingConnection) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    state.testResultMessage?.let { res ->
                        Text(
                            text = res,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (res.startsWith("Error")) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            viewModel.saveAiConfig(
                                AiConfig(
                                    provider = selectedProvider,
                                    apiKey = apiKey,
                                    model = model,
                                    baseUrl = baseUrl
                                )
                            )
                        }) {
                            Text("Guardar IA")
                        }
                        OutlinedButton(
                            enabled = !state.isTestingConnection,
                            onClick = {
                                viewModel.testConnection(
                                    AiConfig(
                                        provider = selectedProvider,
                                        apiKey = apiKey,
                                        model = model,
                                        baseUrl = baseUrl
                                    )
                                )
                            }
                        ) {
                            Text("Probar conexión")
                        }
                    }
                }
            }

            // Sección Perfil y Reglas
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Perfil Base y Preferencias del Coach", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Tu nombre (para que el coach te llame por él)") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val birthDisplayFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = selectedBirthDate?.format(birthDisplayFormatter).orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Nacimiento (dd/mm/aaaa)") },
                            trailingIcon = {
                                IconButton(onClick = { showBirthDatePicker = true }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Elegir fecha")
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = heightCmText,
                            onValueChange = { heightCmText = it },
                            label = { Text("Altura (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    OutlinedTextField(
                        value = goals,
                        onValueChange = { goals = it },
                        label = { Text("Objetivos generales") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = activityLevel,
                        onValueChange = { activityLevel = it },
                        label = { Text("Actividad habitual") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dietary,
                        onValueChange = { dietary = it },
                        label = { Text("Preferencias / restricciones alimentarias") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = validDays,
                            onValueChange = { validDays = it },
                            label = { Text("Vigente < días") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = moderateDays,
                            onValueChange = { moderateDays = it },
                            label = { Text("Moderada <= días") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = promptExt,
                        onValueChange = { promptExt = it },
                        label = { Text("Ampliación del System Prompt (el núcleo de seguridad se mantiene)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Privacidad: datos compartidos con la IA", style = MaterialTheme.typography.labelLarge)
                    PrivacySwitchRow("Incluir Health Connect", shareHealth) { shareHealth = it }
                    PrivacySwitchRow("Incluir Analíticas", shareLabs) { shareLabs = it }
                    PrivacySwitchRow("Incluir Composición Corporal", shareBody) { shareBody = it }

                    Button(onClick = {
                        val parsedHeight = heightCmText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
                        val vDays = validDays.toIntOrNull()?.coerceAtLeast(1) ?: 90
                        val mDays = moderateDays.toIntOrNull()?.coerceAtLeast(vDays) ?: 180
                        viewModel.saveProfile(
                            state.profile.copy(
                                displayName = displayName.trim(),
                                birthDate = selectedBirthDate,
                                heightCm = parsedHeight,
                                goals = goals,
                                activityLevel = activityLevel,
                                dietaryRestrictions = dietary,
                                labValidDays = vDays,
                                labModerateDays = mDays,
                                customSystemPromptExtension = promptExt,
                                shareHealthConnectWithAi = shareHealth,
                                shareLabsWithAi = shareLabs,
                                shareBodyWithAi = shareBody
                            )
                        )
                    }) {
                        Text("Guardar perfil")
                    }
                }
            }

            // Sección Copias de seguridad (Móvil SAF vs Servidor propio WebDAV) e Informe médico
            var backupModeWebDav by remember { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Copias de seguridad e Informe médico", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !backupModeWebDav,
                            onClick = { backupModeWebDav = false },
                            label = { Text("Móvil / Nube (SAF)", maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = backupModeWebDav,
                            onClick = { backupModeWebDav = true },
                            label = { Text("Servidor propio", maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!backupModeWebDav) {
                        Text(
                            "Exporta o restaura tus datos en el móvil o nube vía Android SAF (sin incluir API Keys).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { exportLauncher.launch("coach_biomedico_backup.json") }) {
                                Text("Exportar JSON")
                            }
                            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }) {
                                Text("Restaurar JSON")
                            }
                        }
                    } else {
                        Text(
                            "Compatible con QNAP, Synology, Nextcloud o cualquier servidor WebDAV en red local o VPN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = webDavUrl,
                            onValueChange = { webDavUrl = it },
                            label = { Text("URL archivo WebDAV (ej. https://nas/coach/backup.json)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = webDavUser,
                            onValueChange = { webDavUser = it },
                            label = { Text("Usuario") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = webDavPass,
                            onValueChange = { webDavPass = it },
                            label = { Text("Contraseña") },
                            singleLine = true,
                            visualTransformation = if (showWebDavPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showWebDavPass = !showWebDavPass }) {
                                    Icon(
                                        if (showWebDavPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Mostrar/ocultar contraseña"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (state.isWebDavBusy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = !state.isWebDavBusy,
                                onClick = {
                                    viewModel.saveWebDavConfig(WebDavConfig(webDavUrl, webDavUser, webDavPass))
                                }
                            ) {
                                Text("Guardar")
                            }
                            Button(
                                enabled = !state.isWebDavBusy && webDavUrl.isNotBlank(),
                                onClick = {
                                    viewModel.uploadBackupToWebDav(WebDavConfig(webDavUrl, webDavUser, webDavPass))
                                }
                            ) {
                                Text("Subir a servidor")
                            }
                            OutlinedButton(
                                enabled = !state.isWebDavBusy && webDavUrl.isNotBlank(),
                                onClick = {
                                    viewModel.prepareRestoreFromWebDav(WebDavConfig(webDavUrl, webDavUser, webDavPass))
                                }
                            ) {
                                Text("Restaurar desde servidor")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.generateMedicalReport() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generar informe para consulta médica")
                    }
                }
            }

            // Sección Actualizaciones desde GitHub
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.updates_github_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.current_version_label, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.isCheckingUpdate || state.isDownloadingUpdate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    state.updateStatusMessage?.let { statusMsg ->
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (statusMsg.startsWith("Error")) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    state.updateInfo?.let { info ->
                        if (info.isUpdateAvailable && info.apkDownloadUrl != null) {
                            Text(
                                text = stringResource(R.string.new_version_available, info.latestVersion),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (info.releaseNotes.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    MarkdownText(
                                        markdown = info.releaseNotes,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Button(
                                enabled = !state.isDownloadingUpdate,
                                onClick = { viewModel.installUpdate(info.apkDownloadUrl) }
                            ) {
                                Text(stringResource(R.string.download_and_install))
                            }
                        }
                    }
                    OutlinedButton(
                        enabled = !state.isCheckingUpdate && !state.isDownloadingUpdate,
                        onClick = { viewModel.checkForUpdates() }
                    ) {
                        Text(stringResource(R.string.check_updates_btn))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    state.pendingRestoreEnvelope?.let { env ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRestorePreview,
            title = { Text("Confirmar restauración") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Fecha copia: ${env.exportedAt}", style = MaterialTheme.typography.bodySmall)
                    Text("Versión esquema: v${env.schemaVersion}", style = MaterialTheme.typography.bodySmall)
                    Text("• Analíticas: ${env.counts.labs}")
                    Text("• Medidas corporales: ${env.counts.bodyMeasurements}")
                    Text("• Hitos: ${env.counts.milestones}")
                    Text("• Etiquetas esfuerzo: ${env.counts.effortTags}")
                    Text("• Conversaciones: ${env.counts.chatSessions} (${env.counts.chatMessages} mensajes)")
                    Text(
                        "\nAl restaurar se reemplazarán los datos locales actuales (tus API Keys cifradas no se sobrescriben).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRestore) {
                    Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestorePreview) {
                    Text("Cancelar")
                }
            }
        )
    }

    state.medicalReportText?.let { report ->
        AlertDialog(
            onDismissRequest = viewModel::dismissMedicalReport,
            title = { Text("Informe para consulta médica") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(report, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Informe de seguimiento biomédico")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir informe"))
                }) {
                    Text("Compartir")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissMedicalReport) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (showBirthDatePicker) {
        val initialMillis = selectedBirthDate
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showBirthDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedBirthDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    showBirthDatePicker = false
                }) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBirthDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
