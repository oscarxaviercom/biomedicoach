package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.LabMarker
import com.coachbiomedico.app.domain.model.LabValidityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class EvaluateLabMarkersUseCaseTest {

    private val useCase = EvaluateLabMarkersUseCase()
    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun `assigns validity status according to thresholds`() {
        val markers = listOf(
            LabMarker(
                id = 1,
                name = "Glucosa",
                normalizedKey = "glucosa",
                value = 92.0,
                unit = "mg/dL",
                date = today.minusDays(30)
            ),
            LabMarker(
                id = 2,
                name = "Vitamina D",
                normalizedKey = "vitamina d",
                value = 28.0,
                unit = "ng/mL",
                date = today.minusDays(120)
            ),
            LabMarker(
                id = 3,
                name = "Ferritina",
                normalizedKey = "ferritina",
                value = 60.0,
                unit = "ng/mL",
                date = today.minusDays(210)
            )
        )

        val result = useCase.execute(markers, validDaysThreshold = 90, moderateDaysThreshold = 180, today = today)

        assertEquals(LabValidityStatus.VIGENTE, result[0].validityStatus)
        assertEquals(30L, result[0].ageDays)
        assertEquals(LabValidityStatus.MODERADA, result[1].validityStatus)
        assertEquals(120L, result[1].ageDays)
        assertEquals(LabValidityStatus.CADUCADA, result[2].validityStatus)
        assertEquals(210L, result[2].ageDays)
    }

    @Test
    fun `computes absolute and percent delta only when unit matches`() {
        val markers = listOf(
            LabMarker(
                id = 1,
                name = "Ácido úrico",
                normalizedKey = EvaluateLabMarkersUseCase.normalizeKey("Ácido úrico"),
                value = 5.0,
                unit = "mg/dL",
                date = today.minusDays(100)
            ),
            LabMarker(
                id = 2,
                name = "Acido Urico",
                normalizedKey = EvaluateLabMarkersUseCase.normalizeKey("Acido Urico"),
                value = 6.0,
                unit = "mg/dL",
                date = today.minusDays(10)
            ),
            LabMarker(
                id = 3,
                name = "Glucosa",
                normalizedKey = "glucosa",
                value = 5.1,
                unit = "mmol/L",
                date = today.minusDays(5)
            ),
            LabMarker(
                id = 4,
                name = "Glucosa",
                normalizedKey = "glucosa",
                value = 90.0,
                unit = "mg/dL",
                date = today.minusDays(50)
            )
        )

        val result = useCase.execute(markers, today = today)
        val latestUric = result.first { it.marker.id == 2L }
        val latestGlucose = result.first { it.marker.id == 3L }

        assertEquals(1.0, latestUric.deltaAbsolute!!, 0.001)
        assertEquals(20.0, latestUric.deltaPercent!!, 0.001)
        assertEquals(90L, latestUric.daysSincePrevious)

        // Different units must not be compared
        assertNull(latestGlucose.deltaAbsolute)
        assertNull(latestGlucose.deltaPercent)
    }
}
