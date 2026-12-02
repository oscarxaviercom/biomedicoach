package com.coachbiomedico.app.ui.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coachbiomedico.app.R
import com.coachbiomedico.app.data.healthconnect.HealthConnectAvailability
import com.coachbiomedico.app.data.nutrition.EstimatedMealDto
import com.coachbiomedico.app.domain.model.EffortType
import com.coachbiomedico.app.domain.model.MedicalHistoryEntry
import com.coachbiomedico.app.domain.model.MedicalHistoryStatus
import com.coachbiomedico.app.domain.model.MedicalHistoryType
import com.coachbiomedico.app.domain.model.MedicationCategory
import com.coachbiomedico.app.domain.model.MedicationEntry
import com.coachbiomedico.app.domain.model.MilestoneArea
import com.coachbiomedico.app.domain.model.SymptomLog
import com.coachbiomedico.app.domain.model.SymptomStatus
import com.coachbiomedico.app.domain.usecase.MealDayUtils
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class HealthSection(val label: String) {
    SUMMARY("Resumen"),
    DAILY("Día a día"),
    HISTORY("Historial")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HealthScreen(
    viewModel: HealthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedSection by remember { mutableStateOf(HealthSection.SUMMARY) }
    var showAddBodyDialog by remember { mutableStateOf(false) }
    var showAddMilestoneDialog by remember { mutableStateOf(false) }
    var symptomToEdit by remember { mutableStateOf<SymptomLog?>(null) }
    var showAddSymptomDialog by remember { mutableStateOf(false) }
    var historyToEdit by remember { mutableStateOf<MedicalHistoryEntry?>(null) }
    var showAddHistoryDialog by remember { mutableStateOf(false) }
    var medicationToEdit by remember { mutableStateOf<MedicationEntry?>(null) }
    var showAddMedicationDialog by remember { mutableStateOf(false) }
    var symptomsExpanded by rememberSaveable { mutableStateOf(false) }
    var effortExpanded by rememberSaveable { mutableStateOf(false) }
    var mealsExpanded by rememberSaveable { mutableStateOf(false) }

    val mealPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.onMealPhotoSelected(uri)
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshPermissions()
        viewModel.syncNow()
    }

    val activeSymptomsCount = state.symptoms.count { it.status != SymptomStatus.RESOLVED }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.title_health)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                HealthSection.entries.forEachIndexed { index, section ->
                    val label = if (section == HealthSection.DAILY && activeSymptomsCount > 0) {
                        "${section.label} ($activeSymptomsCount)"
                    } else {
                        section.label
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = HealthSection.entries.size
                        ),
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(2.dp)) }

                when (selectedSection) {
                    HealthSection.SUMMARY -> {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Health Connect (14 días)", style = MaterialTheme.typography.titleMedium)
                                        val syncTimeText = state.summary.lastSyncAt?.let {
                                            DateTimeFormatter.ofPattern("dd/MM HH:mm")
                                                .withZone(ZoneId.systemDefault())
                                                .format(it)
                                        } ?: "Nunca"
                                        Text(
                                            syncTimeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    when (state.availability) {
                                        HealthConnectAvailability.UNAVAILABLE -> {
                                            Text(
                                                "Health Connect no está disponible en este dispositivo.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        HealthConnectAvailability.UPDATE_REQUIRED -> {
                                            Text(
                                                "Es necesario instalar o actualizar Health Connect.",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            OutlinedButton(onClick = {
                                                runCatching {
                                                    context.startActivity(viewModel.healthConnectManager.createPlayStoreInstallIntent())
                                                }
                                            }) {
                                                Text("Abrir Play Store")
                                            }
                                        }
                                        HealthConnectAvailability.AVAILABLE -> {
                                            if (!state.hasPermissions) {
                                                Button(onClick = {
                                                    permissionsLauncher.launch(viewModel.healthConnectManager.requiredPermissions)
                                                }) {
                                                    Text("Conceder permisos")
                                                }
                                            } else {
                                                Button(
                                                    onClick = { viewModel.syncNow() },
                                                    enabled = !state.isSyncing
                                                ) {
                                                    Icon(Icons.Default.Sync, contentDescription = null)
                                                    Spacer(modifier = Modifier.padding(4.dp))
                                                    Text("Sincronizar ahora")
                                                }
                                            }
                                        }
                                    }

                                    if (state.isSyncing) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                    state.syncFeedback?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }

                                    // Rejilla 2x2 de KPIs principales
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KpiTile(
                                            icon = Icons.Default.DirectionsWalk,
                                            label = "Pasos / día",
                                            value = state.summary.avgDailySteps?.toString() ?: "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KpiTile(
                                            icon = Icons.Default.Bedtime,
                                            label = "Sueño / día",
                                            value = state.summary.avgSleepMinutes?.let { "${it / 60}h ${it % 60}m" } ?: "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KpiTile(
                                            icon = Icons.Default.Favorite,
                                            label = "FC reposo",
                                            value = state.summary.restingHeartRateBpm?.let { "$it lpm" } ?: "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KpiTile(
                                            icon = Icons.Default.MonitorHeart,
                                            label = "HRV (RMSSD)",
                                            value = state.summary.avgHrvRmssdMs?.let { String.format(Locale.US, "%.0f ms", it) } ?: "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    var showMoreHc by remember { mutableStateOf(false) }
                                    TextButton(onClick = { showMoreHc = !showMoreHc }) {
                                        Text(if (showMoreHc) "Ocultar detalle" else "Ver más métricas y sesiones")
                                    }
                                    AnimatedVisibility(visible = showMoreHc) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            state.summary.totalDistanceKm?.let {
                                                Text("Distancia total: ${String.format(Locale.US, "%.1f", it)} km", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (state.summary.avgDeepSleepMinutes != null || state.summary.avgRemSleepMinutes != null) {
                                                Text(
                                                    "Fases sueño: profundo ${state.summary.avgDeepSleepMinutes ?: "-"}m • REM ${state.summary.avgRemSleepMinutes ?: "-"}m",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            state.summary.avgHeartRateBpm?.let {
                                                Text("FC media: $it lpm", style = MaterialTheme.typography.bodySmall)
                                            }
                                            state.summary.avgSpo2Percent?.let {
                                                Text("SpO2 media: ${String.format(Locale.US, "%.1f", it)}%", style = MaterialTheme.typography.bodySmall)
                                            }
                                            state.summary.avgRespiratoryRateBpm?.let {
                                                Text("Frec. respiratoria: ${String.format(Locale.US, "%.1f", it)} rpm", style = MaterialTheme.typography.bodySmall)
                                            }
                                            state.summary.latestVo2Max?.let {
                                                Text("VO2 Max: ${String.format(Locale.US, "%.1f", it)} ml/kg/min", style = MaterialTheme.typography.bodySmall)
                                            }
                                            state.summary.activeCaloriesTotal?.let {
                                                Text("Calorías activas: ${String.format(Locale.US, "%.0f", it)} kcal", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (state.summary.exerciseSessionsCount > 0) {
                                                Text("Sesiones (${state.summary.exerciseSessionsCount}):", style = MaterialTheme.typography.labelMedium)
                                                state.summary.exerciseSummary.forEach { line ->
                                                    Text("• $line", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            HistoricalTrendsCard(
                                dailyHistory = state.dailyHistory,
                                bodyMeasurements = state.bodyMeasurements
                            )
                        }
                    }

                    HealthSection.DAILY -> {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { symptomsExpanded = !symptomsExpanded },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Healing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Molestias y síntomas ($activeSymptomsCount activas)",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            if (!symptomsExpanded && state.symptoms.isNotEmpty()) {
                                                Text(
                                                    "${state.symptoms.size} registradas • toca para desplegar",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        TextButton(onClick = { showAddSymptomDialog = true }) {
                                            Text("+ Molestia")
                                        }
                                        Icon(
                                            imageVector = if (symptomsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (symptomsExpanded) "Comprimir" else "Desplegar"
                                        )
                                    }
                                    AnimatedVisibility(visible = symptomsExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (state.symptoms.isEmpty()) {
                                                Text(
                                                    "Sin molestias registradas.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                state.symptoms.forEachIndexed { idx, sym ->
                                                    if (idx > 0) HorizontalDivider()
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    "${sym.zoneOrTitle} (${sym.intensity}/10)",
                                                                    style = MaterialTheme.typography.labelLarge
                                                                )
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                SymptomStatusBadge(sym.status)
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    "Inicio: ${sym.startDate} • Act.: ${sym.lastUpdatedDate}" +
                                                                        (sym.resolvedDate?.let { " • Resuelta: $it" } ?: ""),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                if (sym.evolutionLog.isNotBlank()) {
                                                                    Text(
                                                                        "Evolución: ${sym.evolutionLog}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.primary
                                                                    )
                                                                }
                                                                if (sym.possibleTrigger.isNotBlank()) {
                                                                    Text("Detonante: ${sym.possibleTrigger}", style = MaterialTheme.typography.bodySmall)
                                                                }
                                                            }
                                                            IconButton(onClick = {
                                                                symptomToEdit = sym
                                                                showAddSymptomDialog = true
                                                            }) { Icon(Icons.Default.Edit, contentDescription = "Editar") }
                                                            IconButton(onClick = { viewModel.deleteSymptom(sym.id) }) {
                                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                            }
                                                        }
                                                        if (sym.status != SymptomStatus.RESOLVED) {
                                                            FlowRow(
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                verticalArrangement = Arrangement.Center
                                                            ) {
                                                                OutlinedButton(
                                                                    onClick = {
                                                                        val next = (sym.intensity - 1).coerceAtLeast(0)
                                                                        val nextStatus = if (next == 0) SymptomStatus.RESOLVED else SymptomStatus.IMPROVING
                                                                        viewModel.upsertSymptom(sym.copy(intensity = next, status = nextStatus))
                                                                    }
                                                                ) { Text("−1") }
                                                                OutlinedButton(
                                                                    enabled = sym.intensity < 10,
                                                                    onClick = {
                                                                        val next = (sym.intensity + 1).coerceAtMost(10)
                                                                        viewModel.upsertSymptom(sym.copy(intensity = next, status = SymptomStatus.WORSENING))
                                                                    }
                                                                ) { Text("+1") }
                                                                OutlinedButton(onClick = {
                                                                    viewModel.upsertSymptom(sym.copy(intensity = 0, status = SymptomStatus.RESOLVED))
                                                                }) { Text("Resuelta") }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { effortExpanded = !effortExpanded },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Esfuerzo de hoy", style = MaterialTheme.typography.titleMedium)
                                            if (!effortExpanded) {
                                                val countText = if (state.effortTags.isEmpty()) "Sin etiquetas" else "${state.effortTags.size} etiquetas recientes"
                                                Text(
                                                    "$countText • toca para desplegar",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (effortExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (effortExpanded) "Comprimir" else "Desplegar"
                                        )
                                    }
                                    AnimatedVisibility(visible = effortExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                EffortType.entries.forEach { effortType ->
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = { viewModel.addEffortTag(LocalDate.now(), effortType, "") },
                                                        label = { Text("+ ${effortType.label}") }
                                                    )
                                                }
                                            }
                                            state.effortTags.take(6).forEach { tag ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("${tag.date}: ${tag.type.label}", style = MaterialTheme.typography.bodySmall)
                                                    IconButton(onClick = { viewModel.deleteEffortTag(tag.id) }) {
                                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val zone = ZoneId.systemDefault()
                            val logicalToday = MealDayUtils.logicalMealDate(Instant.now(), zone)
                            val todayTotals = MealDayUtils.totalsForDate(state.meals, logicalToday, zone)
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { mealsExpanded = !mealsExpanded },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Comidas (Foto IA)", style = MaterialTheme.typography.titleMedium)
                                            if (todayTotals.mealCount > 0) {
                                                val dayLabel = logicalToday.format(DateTimeFormatter.ofPattern("dd/MM"))
                                                Text(
                                                    "$dayLabel (hasta 03:00): ${todayTotals.totalKcal} kcal • P ${todayTotals.totalProteinG.toInt()}g • C ${todayTotals.totalCarbsG.toInt()}g • G ${todayTotals.totalFatG.toInt()}g",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            } else if (!mealsExpanded) {
                                                Text(
                                                    "${state.meals.size} registradas • toca para desplegar",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Button(
                                            enabled = !state.isAnalyzingMeal,
                                            onClick = { mealPhotoLauncher.launch("image/*") }
                                        ) { Text("Subir foto") }
                                        Icon(
                                            imageVector = if (mealsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (mealsExpanded) "Comprimir" else "Desplegar",
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                    if (state.isAnalyzingMeal) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    state.mealError?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    }
                                    AnimatedVisibility(visible = mealsExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (state.meals.isEmpty()) {
                                                Text(
                                                    "Sube una foto de tu plato para estimar kcal y macros con fecha y hora.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                val mealFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
                                                state.meals.take(10).forEach { meal ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text("${mealFormatter.format(meal.timestamp)} • ${meal.description}", style = MaterialTheme.typography.bodySmall)
                                                            val macros = listOfNotNull(
                                                                meal.estimatedKcal?.let { "$it kcal" },
                                                                meal.proteinG?.let { "P ${it.toInt()}g" },
                                                                meal.carbsG?.let { "C ${it.toInt()}g" },
                                                                meal.fatG?.let { "G ${it.toInt()}g" }
                                                            ).joinToString(" • ")
                                                            if (macros.isNotEmpty()) {
                                                                Text(macros, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                            }
                                                        }
                                                        IconButton(onClick = { viewModel.deleteMeal(meal.id) }) {
                                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HealthSection.HISTORY -> {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Composición corporal (${state.bodyMeasurements.size})", style = MaterialTheme.typography.titleMedium)
                                            state.bodyTrend.weightDeltaKg?.let { delta ->
                                                val sign = if (delta >= 0) "+" else ""
                                                Text(
                                                    "Tendencia: $sign${String.format(Locale.US, "%.1f", delta)} kg en ${state.bodyTrend.daysBetween ?: 0}d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        TextButton(onClick = { showAddBodyDialog = true }) { Text("+ Medida") }
                                    }
                                    if (state.bodyMeasurements.isEmpty()) {
                                        Text("Sin mediciones corporales.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        state.bodyMeasurements.forEach { m ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(m.date.toString(), style = MaterialTheme.typography.labelLarge)
                                                    val metrics = buildList {
                                                        m.weightKg?.let { add("Peso: $it kg") }
                                                        m.bodyFatPercent?.let { add("Grasa: $it%") }
                                                        m.visceralFat?.let { add("Visceral: $it") }
                                                        m.muscleMassKg?.let { add("Músculo: $it kg") }
                                                    }.joinToString(" • ")
                                                    Text(metrics.ifBlank { "Sin valores" }, style = MaterialTheme.typography.bodySmall)
                                                }
                                                IconButton(onClick = { viewModel.deleteBodyMeasurement(m.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Text("Hitos (${state.milestones.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { showAddMilestoneDialog = true }) { Text("+ Hito") }
                                    }
                                    if (state.milestones.isEmpty()) {
                                        Text("Sin hitos registrados.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        state.milestones.forEach { ms ->
                                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val range = ms.endDate?.let { "${ms.date} → $it" } ?: ms.date.toString()
                                                    Text("$range • ${ms.title}", style = MaterialTheme.typography.labelLarge)
                                                    if (ms.areas.isNotEmpty()) {
                                                        Text(ms.areas.joinToString(" • ") { it.label }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                                IconButton(onClick = { viewModel.deleteMilestone(ms.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val activeMedsCount = state.medications.count { it.isActive }
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Medication, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Text(
                                            "Medicación y suplementos ($activeMedsCount activos)",
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = {
                                            medicationToEdit = null
                                            showAddMedicationDialog = true
                                        }) { Text("+ Añadir") }
                                    }
                                    if (state.medications.isEmpty()) {
                                        Text(
                                            "Sin medicación o suplementos habituales registrados.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        state.medications.forEachIndexed { idx, med ->
                                            if (idx > 0) HorizontalDivider()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            "[${med.category.label}] ${med.name}",
                                                            style = MaterialTheme.typography.labelLarge
                                                        )
                                                        Surface(
                                                            shape = MaterialTheme.shapes.small,
                                                            color = if (med.isActive) {
                                                                MaterialTheme.colorScheme.primaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceVariant
                                                            },
                                                            modifier = Modifier.clickable {
                                                                viewModel.upsertMedication(med.copy(isActive = !med.isActive))
                                                            }
                                                        ) {
                                                            Text(
                                                                text = if (med.isActive) "Activa" else "Pausada",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (med.isActive) {
                                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                maxLines = 1,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    if (med.dosageSchedule.isNotBlank()) {
                                                        Text(
                                                            med.dosageSchedule,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    if (med.notes.isNotBlank()) {
                                                        Text(
                                                            med.notes,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = {
                                                    medicationToEdit = med
                                                    showAddMedicationDialog = true
                                                }) { Icon(Icons.Default.Edit, contentDescription = "Editar") }
                                                IconButton(onClick = { viewModel.deleteMedication(med.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.MedicalInformation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Text("Antecedentes y episodios (${state.medicalHistory.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { showAddHistoryDialog = true }) { Text("+ Antecedente") }
                                    }
                                    if (state.medicalHistory.isEmpty()) {
                                        Text("Sin antecedentes registrados.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        state.medicalHistory.forEachIndexed { idx, entry ->
                                            if (idx > 0) HorizontalDivider()
                                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val datePart = entry.eventDate?.toString()
                                                        ?: entry.approximateDateLabel.ifBlank { "sin fecha" }
                                                    Text("[${entry.type.label}] ${entry.title}", style = MaterialTheme.typography.labelLarge)
                                                    Text("$datePart • ${entry.status.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                    if (entry.impactNotes.isNotBlank()) {
                                                        Text("Impacto: ${entry.impactNotes}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                                IconButton(onClick = {
                                                    historyToEdit = entry
                                                    showAddHistoryDialog = true
                                                }) { Icon(Icons.Default.Edit, contentDescription = "Editar") }
                                                IconButton(onClick = { viewModel.deleteMedicalHistory(entry.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showAddBodyDialog) {
        AddBodyMeasurementDialog(
            onDismiss = { showAddBodyDialog = false },
            onSave = { date, weight, fat, visceral, muscle, notes ->
                viewModel.addBodyMeasurement(date, weight, fat, visceral, muscle, notes)
                showAddBodyDialog = false
            }
        )
    }

    if (showAddMilestoneDialog) {
        AddMilestoneDialog(
            onDismiss = { showAddMilestoneDialog = false },
            onSave = { date, endDate, title, areas, notes ->
                viewModel.addMilestone(date, endDate, title, areas, notes)
                showAddMilestoneDialog = false
            }
        )
    }

    if (showAddSymptomDialog) {
        AddSymptomDialog(
            initial = symptomToEdit,
            onDismiss = {
                showAddSymptomDialog = false
                symptomToEdit = null
            },
            onSave = { sym ->
                viewModel.upsertSymptom(sym)
                showAddSymptomDialog = false
                symptomToEdit = null
            }
        )
    }

    if (showAddHistoryDialog) {
        AddMedicalHistoryDialog(
            initial = historyToEdit,
            onDismiss = {
                showAddHistoryDialog = false
                historyToEdit = null
            },
            onSave = { entry ->
                viewModel.upsertMedicalHistory(entry)
                showAddHistoryDialog = false
                historyToEdit = null
            }
        )
    }

    if (showAddMedicationDialog) {
        AddMedicationDialog(
            initial = medicationToEdit,
            onDismiss = {
                showAddMedicationDialog = false
                medicationToEdit = null
            },
            onSave = { entry ->
                viewModel.upsertMedication(entry)
                showAddMedicationDialog = false
                medicationToEdit = null
            }
        )
    }

    if (state.pendingMealUri != null && state.proposedMeal == null) {
        PendingMealPhotoDialog(
            isAnalyzing = state.isAnalyzingMeal,
            error = state.mealError,
            onAnalyze = viewModel::analyzePendingMealPhoto,
            onDismiss = viewModel::dismissMealDialog
        )
    }

    state.proposedMeal?.let { dto ->
        ConfirmMealDialog(
            proposal = dto,
            isRecalculating = state.isAnalyzingMeal,
            error = state.mealError,
            onRecalculate = { note -> viewModel.recalculateMeal(dto, note) },
            onDismiss = viewModel::dismissMealDialog,
            onSave = { ts, desc, kcal, p, c, f, notes ->
                viewModel.saveMeal(ts, desc, kcal, p, c, f, notes)
            }
        )
    }
}

@Composable
private fun AddSymptomDialog(
    initial: SymptomLog? = null,
    onDismiss: () -> Unit,
    onSave: (SymptomLog) -> Unit
) {
    var zone by remember(initial) { mutableStateOf(initial?.zoneOrTitle.orEmpty()) }
    var intensityText by remember(initial) { mutableStateOf((initial?.intensity ?: 5).toString()) }
    var trigger by remember(initial) { mutableStateOf(initial?.possibleTrigger.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(if (initial == null) "Registrar molestia o síntoma" else "Editar molestia o síntoma") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = zone,
                    onValueChange = { zone = it },
                    label = { Text("Zona o síntoma (ej. hombro derecho, lumbar)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = intensityText,
                    onValueChange = { intensityText = it },
                    label = { Text("Intensidad (1 a 10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("Posible detonante (opcional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (opcional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val intensity = intensityText.toIntOrNull()?.coerceIn(1, 10)
                if (zone.isBlank() || intensity == null) {
                    errorText = "Introduce la zona y una intensidad de 1 a 10."
                    return@TextButton
                }
                val today = LocalDate.now()
                onSave(
                    SymptomLog(
                        id = initial?.id ?: 0,
                        zoneOrTitle = zone,
                        intensity = intensity,
                        startDate = initial?.startDate ?: today,
                        lastUpdatedDate = today,
                        resolvedDate = initial?.resolvedDate,
                        status = initial?.status ?: SymptomStatus.ACTIVE,
                        possibleTrigger = trigger,
                        notes = notes
                    )
                )
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}


@Composable
private fun PendingMealPhotoDialog(
    isAnalyzing: Boolean,
    error: String?,
    onAnalyze: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var preNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Analizar foto de comida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Puedes añadir detalles previos para mejorar la estimación (ej. gramos, aceite, tipo de leche o proteína).",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = preNote,
                    onValueChange = { preNote = it },
                    label = { Text("Aclaración opcional") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isAnalyzing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isAnalyzing,
                onClick = { onAnalyze(preNote) }
            ) { Text("Analizar") }
        },
        dismissButton = {
            TextButton(
                enabled = !isAnalyzing,
                onClick = onDismiss
            ) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ConfirmMealDialog(
    proposal: EstimatedMealDto,
    isRecalculating: Boolean,
    error: String?,
    onRecalculate: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Instant, String, Int?, Double?, Double?, Double?, String) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }
    var dateTimeText by remember {
        mutableStateOf(LocalDateTime.now().format(formatter))
    }
    var description by remember(proposal) { mutableStateOf(proposal.description) }
    var kcalText by remember(proposal) { mutableStateOf(proposal.estimatedKcal?.toString().orEmpty()) }
    var pText by remember(proposal) { mutableStateOf(proposal.proteinG?.toString().orEmpty()) }
    var cText by remember(proposal) { mutableStateOf(proposal.carbsG?.toString().orEmpty()) }
    var fText by remember(proposal) { mutableStateOf(proposal.fatG?.toString().orEmpty()) }
    var notes by remember(proposal) { mutableStateOf(proposal.notes) }
    var correctionNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Confirmar comida estimada") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = dateTimeText,
                    onValueChange = { dateTimeText = it },
                    label = { Text("Fecha y hora (AAAA-MM-DD HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcalText,
                        onValueChange = { kcalText = it },
                        label = { Text("Kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pText,
                        onValueChange = { pText = it },
                        label = { Text("Prot (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cText,
                        onValueChange = { cText = it },
                        label = { Text("Carb (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fText,
                        onValueChange = { fText = it },
                        label = { Text("Grasas (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                OutlinedTextField(
                    value = correctionNote,
                    onValueChange = { correctionNote = it },
                    label = { Text("¿Algo mal? Acláralo para recalcular") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isRecalculating) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    enabled = correctionNote.isNotBlank() && !isRecalculating,
                    onClick = { onRecalculate(correctionNote) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Recalcular con IA")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val ts = runCatching {
                    LocalDateTime.parse(dateTimeText.trim(), formatter)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                }.getOrElse { Instant.now() }
                onSave(
                    ts,
                    description.ifBlank { "Comida registrada" },
                    kcalText.toIntOrNull(),
                    pText.replace(',', '.').toDoubleOrNull(),
                    cText.replace(',', '.').toDoubleOrNull(),
                    fText.replace(',', '.').toDoubleOrNull(),
                    notes
                )
            }) {
                Text("Guardar comida")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}


private enum class TrendMetric(val label: String, val unit: String) {
    STEPS("Pasos", "pasos"),
    SLEEP("Sueño", "h"),
    RESTING_HR("FC reposo", "lpm"),
    WEIGHT("Peso", "kg")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoricalTrendsCard(
    dailyHistory: List<com.coachbiomedico.app.domain.model.DailyHealthMetric>,
    bodyMeasurements: List<com.coachbiomedico.app.domain.model.BodyMeasurement>
) {
    var selectedMetric by remember { mutableStateOf(TrendMetric.STEPS) }

    val points: List<Pair<LocalDate, Float>> = remember(selectedMetric, dailyHistory, bodyMeasurements) {
        when (selectedMetric) {
            TrendMetric.STEPS -> dailyHistory.mapNotNull { m -> m.steps?.let { m.date to it.toFloat() } }
            TrendMetric.SLEEP -> dailyHistory.mapNotNull { m -> m.sleepMinutes?.let { m.date to (it / 60f) } }
            TrendMetric.RESTING_HR -> dailyHistory.mapNotNull { m -> m.restingHrBpm?.let { m.date to it.toFloat() } }
            TrendMetric.WEIGHT -> bodyMeasurements
                .sortedBy { it.date }
                .mapNotNull { b -> b.weightKg?.let { b.date to it.toFloat() } }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Tendencias históricas (${points.size} registros)", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TrendMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = selectedMetric == metric,
                        onClick = { selectedMetric = metric },
                        label = { Text(metric.label) }
                    )
                }
            }

            if (points.size < 2) {
                Text(
                    "Sincroniza Health Connect o registra al menos 2 días para ver la gráfica de ${selectedMetric.label}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val minVal = points.minOf { it.second }
                val maxVal = points.maxOf { it.second }
                val midVal = (minVal + maxVal) / 2f
                val latestVal = points.last().second
                val lineColor = MaterialTheme.colorScheme.primary
                val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                val dateAxisFormatter = remember { DateTimeFormatter.ofPattern("dd/MM") }

                Text(
                    "Último: ${formatTrendVal(latestVal)} ${selectedMetric.unit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = lineColor
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Eje Y (Máx / Medio / Mín)
                    Column(
                        modifier = Modifier
                            .height(120.dp)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(formatTrendVal(maxVal), style = MaterialTheme.typography.labelSmall)
                        Text(formatTrendVal(midVal), style = MaterialTheme.typography.labelSmall)
                        Text(formatTrendVal(minVal), style = MaterialTheme.typography.labelSmall)
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(120.dp)
                            .padding(vertical = 6.dp)
                    ) {
                        // Líneas guía horizontales (eje Y)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val gy = size.height * frac
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.5f
                            )
                        }

                        val range = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f
                        val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width
                        val path = Path()
                        points.forEachIndexed { index, (_, value) ->
                            val x = index * stepX
                            val normY = (value - minVal) / range
                            val y = size.height - (normY * size.height)
                            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            drawCircle(color = lineColor, radius = 5f, center = Offset(x, y))
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }
                }

                // Eje X (fechas inicio / centro / fin)
                val midDate = points[points.size / 2].first
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(points.first().first.format(dateAxisFormatter), style = MaterialTheme.typography.labelSmall)
                    Text(midDate.format(dateAxisFormatter), style = MaterialTheme.typography.labelSmall)
                    Text(points.last().first.format(dateAxisFormatter), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun SymptomStatusBadge(status: SymptomStatus) {
    val (bg, fg) = when (status) {
        SymptomStatus.WORSENING -> Color(0xFFFFDAD6) to Color(0xFF8C1D18)
        SymptomStatus.ACTIVE -> Color(0xFFFFF0C7) to Color(0xFF7A4F01)
        SymptomStatus.IMPROVING -> Color(0xFFD7F5E3) to Color(0xFF0A5C30)
        SymptomStatus.RESOLVED -> Color(0xFFE2E2E2) to Color(0xFF444444)
    }
    Surface(color = bg, shape = MaterialTheme.shapes.small) {
        Text(
            text = status.label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ExpandableSectionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Contraer" else "Desplegar"
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    content()
                }
            }
        }
    }
}

private fun formatTrendVal(v: Float): String {
    return if (v >= 100f) v.toInt().toString()
    else String.format(Locale.US, "%.1f", v)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMilestoneDialog(
    onDismiss: () -> Unit,
    onSave: (LocalDate, LocalDate?, String, Set<MilestoneArea>, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var endDateText by remember { mutableStateOf("") }
    var selectedAreas by remember { mutableStateOf(setOf<MilestoneArea>()) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Nuevo hito") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ej. Inicio Creatina 5g, Viaje)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Inicio (AAAA-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDateText,
                        onValueChange = { endDateText = it },
                        label = { Text("Fin (opcional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Áreas afectadas", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MilestoneArea.entries.forEach { area ->
                        val selected = area in selectedAreas
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedAreas = if (selected) selectedAreas - area else selectedAreas + area
                            },
                            label = { Text(area.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (opcional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
                val parsedEnd = if (endDateText.isBlank()) null else runCatching { LocalDate.parse(endDateText.trim()) }.getOrNull()
                if (title.isBlank() || parsedDate == null || (endDateText.isNotBlank() && parsedEnd == null)) {
                    errorText = "Introduce un título y fechas válidas (AAAA-MM-DD)."
                    return@TextButton
                }
                onSave(parsedDate, parsedEnd, title, selectedAreas, notes)
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}


@Composable
private fun AddBodyMeasurementDialog(
    onDismiss: () -> Unit,
    onSave: (LocalDate, Double?, Double?, Double?, Double?, String) -> Unit
) {
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var weightText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var visceralText by remember { mutableStateOf("") }
    var muscleText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Nueva medida corporal") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Fecha (AAAA-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Peso (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text("% Graso") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = visceralText,
                        onValueChange = { visceralText = it },
                        label = { Text("Grasa visceral") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = muscleText,
                        onValueChange = { muscleText = it },
                        label = { Text("Músculo (kg)") },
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
                val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
                val w = weightText.replace(',', '.').toDoubleOrNull()
                val f = fatText.replace(',', '.').toDoubleOrNull()
                val v = visceralText.replace(',', '.').toDoubleOrNull()
                val m = muscleText.replace(',', '.').toDoubleOrNull()
                if (parsedDate == null || (w == null && f == null && v == null && m == null)) {
                    errorText = "Introduce una fecha válida y al menos una métrica."
                    return@TextButton
                }
                onSave(parsedDate, w, f, v, m, notes)
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMedicalHistoryDialog(
    initial: MedicalHistoryEntry? = null,
    onDismiss: () -> Unit,
    onSave: (MedicalHistoryEntry) -> Unit
) {
    var selectedType by remember(initial) { mutableStateOf(initial?.type ?: MedicalHistoryType.PAST_ILLNESS) }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var dateLabel by remember(initial) { mutableStateOf(initial?.approximateDateLabel.orEmpty()) }
    var selectedStatus by remember(initial) { mutableStateOf(initial?.status ?: MedicalHistoryStatus.RESOLVED) }
    var impactNotes by remember(initial) { mutableStateOf(initial?.impactNotes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(if (initial == null) "Nuevo antecedente o episodio" else "Editar antecedente") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tipo", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MedicalHistoryType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ej. Operación de sinusitis)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Fecha o aproximación (ej. Enero 2026)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MedicalHistoryStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = impactNotes,
                    onValueChange = { impactNotes = it },
                    label = { Text("Impacto en respiración, energía o entreno") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) {
                    errorText = "Introduce un título."
                    return@TextButton
                }
                onSave(
                    MedicalHistoryEntry(
                        id = initial?.id ?: 0,
                        type = selectedType,
                        title = title,
                        approximateDateLabel = dateLabel,
                        eventDate = initial?.eventDate,
                        status = selectedStatus,
                        impactNotes = impactNotes,
                        notes = initial?.notes.orEmpty()
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMedicationDialog(
    initial: MedicationEntry? = null,
    onDismiss: () -> Unit,
    onSave: (MedicationEntry) -> Unit
) {
    var selectedCategory by remember(initial) { mutableStateOf(initial?.category ?: MedicationCategory.HABITUAL) }
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var dosageSchedule by remember(initial) { mutableStateOf(initial?.dosageSchedule.orEmpty()) }
    var isActive by remember(initial) { mutableStateOf(initial?.isActive ?: true) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(if (initial == null) "Nueva medicación o suplemento" else "Editar medicación") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Categoría", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MedicationCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Magnesio bisglicinato)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosageSchedule,
                    onValueChange = { dosageSchedule = it },
                    label = { Text("Dosis y pauta (ej. 200 mg · noche)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = isActive,
                        onClick = { isActive = true },
                        label = { Text("Activa") }
                    )
                    FilterChip(
                        selected = !isActive,
                        onClick = { isActive = false },
                        label = { Text("Pausada / Finalizada") }
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (ej. en ayunas, motivo)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    errorText = "Introduce el nombre."
                    return@TextButton
                }
                onSave(
                    MedicationEntry(
                        id = initial?.id ?: 0,
                        name = name,
                        category = selectedCategory,
                        dosageSchedule = dosageSchedule,
                        isActive = isActive,
                        notes = notes
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
