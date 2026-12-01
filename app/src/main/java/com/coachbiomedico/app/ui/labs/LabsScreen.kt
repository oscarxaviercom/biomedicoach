package com.coachbiomedico.app.ui.labs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coachbiomedico.app.R
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.LabValidityStatus
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabsScreen(
    viewModel: LabsViewModel = hiltViewModel()
) {
    val labs by viewModel.labs.collectAsStateWithLifecycle()
    val quickRead by viewModel.quickReadState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.extractTextFromFile(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_labs)) },
                actions = {
                    IconButton(onClick = { viewModel.openQuickRead() }) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = "Lectura rápida")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Añadir marcador")
            }
        }
    ) { padding ->
        if (labs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No hay analíticas registradas.\nPulsa + para añadir marcadores como Glucosa, Vitamina D, Ácido úrico o Ferritina.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val groupedByDate = remember(labs) {
                labs.groupBy { it.marker.date }
                    .toSortedMap(compareByDescending { it })
            }
            val dateDisplayFormatter = remember { java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy") }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                groupedByDate.forEach { (date, dateMarkers) ->
                    item(key = "date_$date") {
                        var expanded by remember(date) { mutableStateOf(false) }
                        val rep = dateMarkers.first()
                        val (badgeBg, badgeFg) = validityColors(rep.validityStatus)
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expanded = !expanded },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${date.format(dateDisplayFormatter)} (${dateMarkers.size} marcadores)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Surface(color = badgeBg, shape = MaterialTheme.shapes.small) {
                                        Text(
                                            text = "${rep.validityStatus.label.uppercase()} (${rep.ageDays}d)",
                                            color = badgeFg,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (expanded) "Contraer" else "Desplegar",
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        dateMarkers.forEach { item ->
                                            LabMarkerCard(
                                                item = item,
                                                onDelete = { viewModel.deleteMarker(item.marker.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddLabMarkerDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, value, unit, date, refMin, refMax, notes ->
                viewModel.addMarker(name, value, unit, date, refMin, refMax, notes)
                showAddDialog = false
            }
        )
    }

    if (quickRead.isOpen) {
        QuickReadDialog(
            state = quickRead,
            onPickImage = { filePickerLauncher.launch(arrayOf("image/*", "application/pdf")) },
            onTextChange = viewModel::updateQuickReadText,
            onAnalyze = viewModel::analyzeQuickReadText,
            onToggleItem = viewModel::toggleProposedItem,
            onUpdateItemValue = viewModel::updateProposedItemValue,
            onConfirmSave = viewModel::confirmAndSaveProposed,
            onDismiss = viewModel::closeQuickRead
        )
    }
}

@Composable
private fun QuickReadDialog(
    state: QuickReadState,
    onPickImage: () -> Unit,
    onTextChange: (String) -> Unit,
    onAnalyze: () -> Unit,
    onToggleItem: (Int) -> Unit,
    onUpdateItemValue: (Int, Double) -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Lectura rápida de analítica") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.proposedItems.isEmpty()) {
                    Text(
                        "1. Pega el texto del informe o extráelo de una imagen o PDF con OCR local (puedes borrar datos personales antes de analizar).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = onPickImage,
                        enabled = !state.isProcessing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elegir imagen o PDF (OCR local)")
                    }
                    OutlinedTextField(
                        value = state.rawText,
                        onValueChange = onTextChange,
                        label = { Text("Texto del informe") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.isProcessing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Button(
                        onClick = onAnalyze,
                        enabled = state.rawText.isNotBlank() && !state.isProcessing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Extraer marcadores con IA")
                    }
                } else {
                    Text(
                        "Revisión manual obligatoria: verifica y marca los valores antes de guardar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    state.proposedItems.forEachIndexed { idx, item ->
                        var valText by remember(idx, item.value) { mutableStateOf(formatVal(item.value)) }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { onToggleItem(idx) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.name} (${item.date})", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = valText,
                                            onValueChange = { txt ->
                                                valText = txt
                                                txt.replace(',', '.').toDoubleOrNull()?.let {
                                                    onUpdateItemValue(idx, it)
                                                }
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(item.unit, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
                state.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (state.proposedItems.isNotEmpty()) {
                TextButton(onClick = onConfirmSave) {
                    Text("Confirmar y guardar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun validityColors(status: LabValidityStatus): Pair<Color, Color> = when (status) {
    LabValidityStatus.VIGENTE -> Color(0xFFD7F5E3) to Color(0xFF0A5C30)
    LabValidityStatus.MODERADA -> Color(0xFFFFF0C7) to Color(0xFF7A4F01)
    LabValidityStatus.CADUCADA -> Color(0xFFFFDAD6) to Color(0xFF8C1D18)
}

@Composable
private fun LabMarkerCard(
    item: EvaluatedLabMarker,
    onDelete: () -> Unit
) {
    val marker = item.marker
    val (badgeBg, badgeFg) = validityColors(item.validityStatus)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = marker.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = badgeBg,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "${item.validityStatus.label.uppercase()} (${item.ageDays}d)",
                        color = badgeFg,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                }
            }
            Text(
                text = "${formatVal(marker.value)} ${marker.unit}  •  Fecha: ${marker.date}",
                style = MaterialTheme.typography.bodyLarge
            )
            if (marker.referenceMin != null || marker.referenceMax != null) {
                Text(
                    text = "Referencia: ${marker.referenceMin?.let(::formatVal) ?: "?"} – ${marker.referenceMax?.let(::formatVal) ?: "?"} ${marker.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.deltaAbsolute != null && item.daysSincePrevious != null) {
                val sign = if (item.deltaAbsolute >= 0) "+" else ""
                val pct = item.deltaPercent?.let { " (${sign}${formatVal(it)}%)" } ?: ""
                Text(
                    text = "Variación previa: $sign${formatVal(item.deltaAbsolute)} ${marker.unit}$pct en ${item.daysSincePrevious} días",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (marker.notes.isNotBlank()) {
                Text(
                    text = marker.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddLabMarkerDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, String, LocalDate, Double?, Double?, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("mg/dL") }
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var refMinText by remember { mutableStateOf("") }
    var refMaxText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Nuevo marcador analítico") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Marcador (ej. Glucosa, Vitamina D)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text("Valor") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unidad") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Fecha (AAAA-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = refMinText,
                        onValueChange = { refMinText = it },
                        label = { Text("Ref. mín") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = refMaxText,
                        onValueChange = { refMaxText = it },
                        label = { Text("Ref. máx") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedValue = valueText.replace(',', '.').toDoubleOrNull()
                val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
                if (name.isBlank() || parsedValue == null || unit.isBlank() || parsedDate == null) {
                    errorText = "Revisa nombre, valor numérico, unidad y fecha (AAAA-MM-DD)."
                    return@TextButton
                }
                onSave(
                    name,
                    parsedValue,
                    unit,
                    parsedDate,
                    refMinText.replace(',', '.').toDoubleOrNull(),
                    refMaxText.replace(',', '.').toDoubleOrNull(),
                    notes
                )
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun formatVal(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
