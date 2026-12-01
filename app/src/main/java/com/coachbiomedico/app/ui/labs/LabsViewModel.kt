package com.coachbiomedico.app.ui.labs

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coachbiomedico.app.core.security.SecureSettingsStore
import com.coachbiomedico.app.data.ocr.LabTextExtractor
import com.coachbiomedico.app.data.ocr.ProposedLabItem
import com.coachbiomedico.app.data.repository.CoachRepository
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class QuickReadState(
    val isOpen: Boolean = false,
    val rawText: String = "",
    val isProcessing: Boolean = false,
    val error: String? = null,
    val proposedItems: List<ProposedLabItem> = emptyList()
)

@HiltViewModel
class LabsViewModel @Inject constructor(
    private val repository: CoachRepository,
    private val labTextExtractor: LabTextExtractor,
    private val secureSettingsStore: SecureSettingsStore
) : ViewModel() {

    private val quickReadFlow = MutableStateFlow(QuickReadState())

    val labs: StateFlow<List<EvaluatedLabMarker>> = repository.observeEvaluatedLabs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val quickReadState: StateFlow<QuickReadState> = quickReadFlow

    fun openQuickRead() {
        quickReadFlow.value = QuickReadState(isOpen = true)
    }

    fun closeQuickRead() {
        quickReadFlow.value = QuickReadState(isOpen = false)
    }

    fun updateQuickReadText(text: String) {
        quickReadFlow.update { it.copy(rawText = text, error = null) }
    }

    fun extractTextFromFile(uri: Uri) {
        viewModelScope.launch {
            quickReadFlow.update { it.copy(isProcessing = true, error = null) }
            val result = labTextExtractor.extractTextFromUri(uri)
            quickReadFlow.update { state ->
                result.fold(
                    onSuccess = { extracted ->
                        state.copy(isProcessing = false, rawText = extracted)
                    },
                    onFailure = { err ->
                        state.copy(isProcessing = false, error = "Error OCR: ${err.message ?: "desconocido"}")
                    }
                )
            }
        }
    }

    fun analyzeQuickReadText() {
        val text = quickReadFlow.value.rawText
        viewModelScope.launch {
            quickReadFlow.update { it.copy(isProcessing = true, error = null) }
            val config = secureSettingsStore.observeActiveConfig().first()
            val result = labTextExtractor.proposeMarkersFromText(text, config)
            quickReadFlow.update { state ->
                result.fold(
                    onSuccess = { items ->
                        state.copy(isProcessing = false, proposedItems = items)
                    },
                    onFailure = { err ->
                        state.copy(isProcessing = false, error = err.message ?: "Error al analizar texto")
                    }
                )
            }
        }
    }

    fun toggleProposedItem(index: Int) {
        quickReadFlow.update { state ->
            val updated = state.proposedItems.mapIndexed { i, item ->
                if (i == index) item.copy(selected = !item.selected) else item
            }
            state.copy(proposedItems = updated)
        }
    }

    fun updateProposedItemValue(index: Int, newValue: Double) {
        quickReadFlow.update { state ->
            val updated = state.proposedItems.mapIndexed { i, item ->
                if (i == index) item.copy(value = newValue) else item
            }
            state.copy(proposedItems = updated)
        }
    }

    fun confirmAndSaveProposed() {
        val selected = quickReadFlow.value.proposedItems.filter { it.selected }
        if (selected.isEmpty()) {
            quickReadFlow.update { it.copy(error = "Selecciona al menos un marcador para guardar.") }
            return
        }
        viewModelScope.launch {
            selected.forEach { item ->
                repository.addLabMarker(
                    name = item.name,
                    value = item.value,
                    unit = item.unit,
                    date = item.date,
                    referenceMin = item.referenceMin,
                    referenceMax = item.referenceMax,
                    notes = "Lectura rápida confirmada"
                )
            }
            quickReadFlow.value = QuickReadState(isOpen = false)
        }
    }

    fun addMarker(
        name: String,
        value: Double,
        unit: String,
        date: LocalDate,
        refMin: Double?,
        refMax: Double?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addLabMarker(
                name = name,
                value = value,
                unit = unit,
                date = date,
                referenceMin = refMin,
                referenceMax = refMax,
                notes = notes
            )
        }
    }

    fun deleteMarker(id: Long) {
        viewModelScope.launch {
            repository.deleteLabMarker(id)
        }
    }
}
