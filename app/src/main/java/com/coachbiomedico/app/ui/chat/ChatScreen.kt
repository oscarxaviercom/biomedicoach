package com.coachbiomedico.app.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coachbiomedico.app.domain.model.ChatMessage
import com.coachbiomedico.app.domain.model.ChatRole
import com.coachbiomedico.app.domain.model.ChatSession
import com.coachbiomedico.app.domain.model.SymptomStatus
import com.coachbiomedico.app.domain.usecase.ChatSaveProposal
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    var showCheckIn by remember { mutableStateOf(false) }
    LaunchedEffect(state.shouldPromptCheckInToday) {
        showCheckIn = state.shouldPromptCheckInToday
    }
    var showContextDialog by remember { mutableStateOf(false) }
    var showThreadsDialog by remember { mutableStateOf(false) }
    var sessionToRename by remember { mutableStateOf<ChatSession?>(null) }
    var proposalToEdit by remember { mutableStateOf<ChatSaveProposal?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }
    LaunchedEffect(state.streamingReply) {
        if (state.streamingReply.isNotEmpty()) {
            listState.scrollToItem(state.messages.size)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column(modifier = Modifier.clickable { showThreadsDialog = true }) {
                    Text(
                        text = state.activeSessionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.activeConfig.provider.displayName} • ${state.activeConfig.model}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                IconButton(onClick = { showThreadsDialog = true }) {
                    Icon(Icons.Default.Forum, contentDescription = "Conversaciones")
                }
                IconButton(onClick = { viewModel.createNewSession() }) {
                    Icon(Icons.Default.AddComment, contentDescription = "Nuevo chat")
                }
                IconButton(onClick = { showContextDialog = true }) {
                    Icon(Icons.Default.Visibility, contentDescription = "Ver contexto")
                }
                IconButton(onClick = { viewModel.clearChat() }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Limpiar chat")
                }
            }
        )

        // Pre-chequeo rápido: barra fina cuando ya está confirmado, tarjeta completa al editar o al iniciar el día
        val symCount = state.openSymptoms.size
        val symText = if (symCount > 0) " • $symCount molestia(s)" else ""
        if (!showCheckIn) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .clickable { showCheckIn = true },
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estado hoy: ⚡ ${state.checkIn.energyLevel}/5 • ${state.checkIn.availableMinutes} min$symText",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Editar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estado hoy: Energía ${state.checkIn.energyLevel}/5 • ${state.checkIn.availableMinutes} min$symText",
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(onClick = { showCheckIn = false }) {
                            Icon(Icons.Default.ExpandLess, contentDescription = "Contraer")
                        }
                    }
                    Text("Energía (1–5)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { level ->
                            FilterChip(
                                selected = state.checkIn.energyLevel == level,
                                onClick = { viewModel.updateEnergy(level) },
                                label = { Text("$level") }
                            )
                        }
                    }
                    Text("Tiempo disponible", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = state.checkIn.availableMinutes == mins,
                                onClick = { viewModel.updateAvailableMinutes(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = state.checkIn.note,
                        onValueChange = viewModel::updateCheckInNote,
                        label = { Text("Nota rápida (opcional, ej. agujetas, mal sueño)") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.openSymptoms.isNotEmpty()) {
                        Text("Molestias activas (seguimiento diario):", style = MaterialTheme.typography.labelMedium)
                        state.openSymptoms.forEach { sym ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sym.zoneOrTitle} (${sym.intensity}/10 • ${sym.status.label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.adjustSymptomIntensity(sym, -1) }) {
                                    Text("−1")
                                }
                                TextButton(onClick = { viewModel.adjustSymptomIntensity(sym, +1) }) {
                                    Text("+1")
                                }
                                TextButton(onClick = { viewModel.updateSymptomStatus(sym, SymptomStatus.RESOLVED) }) {
                                    Text("Resuelta")
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            viewModel.confirmDailyCheckIn()
                            showCheckIn = false
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Confirmar estado hoy")
                    }
                }
            }
        }

        if (state.needsBaseProfile) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Text(
                    text = "Completa tu fecha de nacimiento y altura en Ajustes para personalizar tus cálculos.",
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (state.activeConfig.apiKey.isBlank()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = "Configura tu API Key en la pestaña Ajustes para empezar a chatear.",
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        state.errorMessage?.let { err ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = err,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = viewModel::clearError) {
                        Text("Cerrar")
                    }
                }
            }
        }

        if (state.isGenerating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }
            if (state.messages.isEmpty() && state.streamingReply.isEmpty()) {
                item {
                    Text(
                        text = "Pregunta por tu entrenamiento de hoy, nutrición o revisión de analíticas. El coach usará tus datos reales y respetará tus preferencias.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            items(state.messages, key = { it.id }) { msg ->
                ChatBubble(message = msg)
            }
            if (state.streamingReply.isNotEmpty()) {
                item {
                    ChatBubble(
                        message = ChatMessage(
                            role = ChatRole.ASSISTANT,
                            content = state.streamingReply
                        )
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(4.dp)) }
        }

        state.pendingSaveProposals.forEach { proposal ->
            val summaryText = when (proposal) {
                is ChatSaveProposal.History ->
                    "Antecedente (${proposal.type.label}): ${proposal.title}" +
                        (proposal.dateLabel.takeIf { it.isNotBlank() }?.let { " • $it" } ?: "")
                is ChatSaveProposal.Symptom ->
                    "Molestia nueva: ${proposal.zoneOrTitle} (${proposal.intensity}/10)"
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(summaryText, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.confirmSaveProposal(proposal) }) {
                            Text("Guardar en historial")
                        }
                        TextButton(onClick = { proposalToEdit = proposal }) {
                            Text("Editar")
                        }
                        TextButton(onClick = { viewModel.dismissSaveProposal(proposal.key) }) {
                            Text("Descartar")
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Escribe al Coach Biomédico...") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.weight(1f),
                maxLines = 4
            )
            IconButton(
                onClick = {
                    val text = inputText
                    inputText = ""
                    viewModel.sendMessage(text)
                },
                enabled = inputText.isNotBlank() && !state.isGenerating
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
            }
        }
    }

    if (showContextDialog) {
        AlertDialog(
            onDismissRequest = { showContextDialog = false },
            title = { Text("Contexto real enviado a la IA") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = state.previewContext,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showContextDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (showThreadsDialog) {
        val formatter = remember {
            DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
        }
        AlertDialog(
            onDismissRequest = { showThreadsDialog = false },
            title = { Text("Conversaciones") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.sessions.isEmpty()) {
                        Text(
                            "Aún no hay hilos guardados. Envía un mensaje para crear el primero.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        state.sessions.forEach { session ->
                            val isSelected = session.id == state.activeSessionId
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectSession(session.id)
                                        showThreadsDialog = false
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatter.format(session.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { sessionToRename = session }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Renombrar")
                                    }
                                    IconButton(onClick = { viewModel.deleteSession(session.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar hilo")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createNewSession()
                    showThreadsDialog = false
                }) {
                    Text("+ Nuevo chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showThreadsDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    sessionToRename?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { sessionToRename = null },
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text("Renombrar conversación") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameSession(target.id, newTitle)
                    sessionToRename = null
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToRename = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    proposalToEdit?.let { editing ->
        when (editing) {
            is ChatSaveProposal.History -> {
                var title by remember(editing) { mutableStateOf(editing.title) }
                var dateLabel by remember(editing) { mutableStateOf(editing.dateLabel) }
                var impact by remember(editing) { mutableStateOf(editing.impactNotes) }
                AlertDialog(
                    onDismissRequest = { proposalToEdit = null },
                    properties = DialogProperties(dismissOnClickOutside = false),
                    title = { Text("Editar antes de guardar") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Título") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = dateLabel,
                                onValueChange = { dateLabel = it },
                                label = { Text("Fecha o aproximación") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = impact,
                                onValueChange = { impact = it },
                                label = { Text("Impacto / notas") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.confirmSaveProposal(
                                editing.copy(title = title, dateLabel = dateLabel, impactNotes = impact)
                            )
                            proposalToEdit = null
                        }) { Text("Guardar en historial") }
                    },
                    dismissButton = {
                        TextButton(onClick = { proposalToEdit = null }) { Text("Cancelar") }
                    }
                )
            }
            is ChatSaveProposal.Symptom -> {
                var zone by remember(editing) { mutableStateOf(editing.zoneOrTitle) }
                var intensityText by remember(editing) { mutableStateOf(editing.intensity.toString()) }
                var trigger by remember(editing) { mutableStateOf(editing.possibleTrigger) }
                AlertDialog(
                    onDismissRequest = { proposalToEdit = null },
                    properties = DialogProperties(dismissOnClickOutside = false),
                    title = { Text("Editar molestia antes de guardar") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = zone,
                                onValueChange = { zone = it },
                                label = { Text("Zona / síntoma") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = intensityText,
                                onValueChange = { intensityText = it },
                                label = { Text("Intensidad (1–10)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = trigger,
                                onValueChange = { trigger = it },
                                label = { Text("Posible detonante") },
                                keyboardOptions = KeyboardCapitalization.Sentences.let { KeyboardOptions(capitalization = it) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.confirmSaveProposal(
                                editing.copy(
                                    zoneOrTitle = zone,
                                    intensity = intensityText.toIntOrNull()?.coerceIn(1, 10) ?: editing.intensity,
                                    possibleTrigger = trigger
                                )
                            )
                            proposalToEdit = null
                        }) { Text("Guardar en historial") }
                    },
                    dismissButton = {
                        TextButton(onClick = { proposalToEdit = null }) { Text("Cancelar") }
                    }
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            SelectionContainer {
                if (isUser) {
                    Text(
                        text = message.content,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    MarkdownText(
                        markdown = message.content,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
