package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.BodyMeasurement
import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.LabMarker
import com.coachbiomedico.app.domain.model.LabValidityStatus
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.MilestoneArea
import com.coachbiomedico.app.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MedicalReportBuilderTest {

    private val builder = MedicalReportBuilder()

    @Test
    fun `builds structured medical report with height labs and milestones`() {
        val report = builder.buildReport(
            profile = UserProfile(heightCm = 178.0, dietaryRestrictions = "Vegetariana"),
            bodyTrend = BodyTrend(
                latest = BodyMeasurement(date = LocalDate.of(2026, 12, 1), weightKg = 74.0)
            ),
            healthSummary = HealthSummary(),
            evaluatedLabs = listOf(
                EvaluatedLabMarker(
                    marker = LabMarker(
                        id = 1,
                        name = "Glucosa",
                        normalizedKey = "glucosa",
                        value = 89.0,
                        unit = "mg/dL",
                        date = LocalDate.of(2026, 11, 20)
                    ),
                    ageDays = 11,
                    validityStatus = LabValidityStatus.VIGENTE
                )
            ),
            milestones = listOf(
                Milestone(
                    date = LocalDate.of(2026, 11, 15),
                    title = "Inicio Vitamina D",
                    areas = setOf(MilestoneArea.SUPLEMENTACION)
                )
            ),
            today = LocalDate.of(2026, 12, 1)
        )

        assertTrue(report.contains("178 cm"))
        assertTrue(report.contains("Vegetariana"))
        assertTrue(report.contains("Glucosa: 89 mg/dL"))
        assertTrue(report.contains("Inicio Vitamina D"))
    }
}
