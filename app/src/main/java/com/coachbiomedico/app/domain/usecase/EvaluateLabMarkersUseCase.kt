package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.LabMarker
import com.coachbiomedico.app.domain.model.LabValidityStatus
import java.text.Normalizer
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class EvaluateLabMarkersUseCase @Inject constructor() {

    fun execute(
        markers: List<LabMarker>,
        validDaysThreshold: Int = 90,
        moderateDaysThreshold: Int = 180,
        today: LocalDate = LocalDate.now()
    ): List<EvaluatedLabMarker> {
        val sortedDesc = markers.sortedWith(
            compareByDescending<LabMarker> { it.date }.thenByDescending { it.id }
        )

        return sortedDesc.mapIndexed { index, current ->
            val ageDays = ChronoUnit.DAYS.between(current.date, today).coerceAtLeast(0L)
            val validity = when {
                ageDays < validDaysThreshold -> LabValidityStatus.VIGENTE
                ageDays <= moderateDaysThreshold -> LabValidityStatus.MODERADA
                else -> LabValidityStatus.CADUCADA
            }

            val currentUnitNorm = current.unit.trim().lowercase()
            val previous = sortedDesc
                .drop(index + 1)
                .firstOrNull { candidate ->
                    candidate.normalizedKey == current.normalizedKey &&
                        candidate.unit.trim().lowercase() == currentUnitNorm &&
                        candidate.date.isBefore(current.date)
                }

            val deltaAbsolute = previous?.let { current.value - it.value }
            val deltaPercent = if (previous != null && previous.value != 0.0 && deltaAbsolute != null) {
                (deltaAbsolute / previous.value) * 100.0
            } else {
                null
            }
            val daysSincePrevious = previous?.let {
                ChronoUnit.DAYS.between(it.date, current.date)
            }

            EvaluatedLabMarker(
                marker = current,
                ageDays = ageDays,
                validityStatus = validity,
                deltaAbsolute = deltaAbsolute,
                deltaPercent = deltaPercent,
                daysSincePrevious = daysSincePrevious
            )
        }
    }

    companion object {
        fun normalizeKey(rawName: String): String {
            val decomposed = Normalizer.normalize(rawName.trim().lowercase(), Normalizer.Form.NFD)
            val withoutAccents = decomposed.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            return withoutAccents.replace("\\s+".toRegex(), " ")
        }
    }
}
