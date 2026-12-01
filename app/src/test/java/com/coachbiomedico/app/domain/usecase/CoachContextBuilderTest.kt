package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.BodyMeasurement
import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.DailyCheckIn
import com.coachbiomedico.app.domain.model.EffortTag
import com.coachbiomedico.app.domain.model.EffortType
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.LabMarker
import com.coachbiomedico.app.domain.model.LabValidityStatus
import com.coachbiomedico.app.domain.model.MealLog
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.MilestoneArea
import com.coachbiomedico.app.domain.model.SymptomLog
import com.coachbiomedico.app.domain.model.SymptomStatus
import com.coachbiomedico.app.domain.model.UserProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class CoachContextBuilderTest {

    private val builder = CoachContextBuilder()

    @Test
    fun `system prompt includes mandatory rules dietary restrictions and custom extension`() {
        val profile = UserProfile(
            goals = "Ganar resistencia",
            activityLevel = "Fuerza 3x/semana",
            dietaryRestrictions = "Vegetariana",
            customSystemPromptExtension = "Responde siempre con un resumen breve al final."
        )

        val prompt = builder.buildSystemPrompt(profile)

        assertTrue(prompt.contains("No diagnostiques ni trates enfermedades"))
        assertTrue(prompt.contains("Vegetariana"))
        assertTrue(prompt.contains("Responde siempre con un resumen breve al final."))
    }

    @Test
    fun `user context respects privacy toggles and formats lab freshness`() {
        val profile = UserProfile(
            shareHealthConnectWithAi = false,
            shareLabsWithAi = true,
            shareBodyWithAi = true
        )
        val now = Instant.parse("2026-12-01T10:00:00Z")
        val lab = EvaluatedLabMarker(
            marker = LabMarker(
                id = 1,
                name = "Vitamina D",
                normalizedKey = "vitamina d",
                value = 34.0,
                unit = "ng/mL",
                date = LocalDate.of(2026, 7, 1)
            ),
            ageDays = 153,
            validityStatus = LabValidityStatus.MODERADA,
            deltaAbsolute = 6.0,
            deltaPercent = 21.43,
            daysSincePrevious = 180
        )

        val context = builder.buildUserContext(
            profile = profile.copy(heightCm = 175.0),
            healthSummary = HealthSummary(avgDailySteps = 9500, lastSyncAt = now),
            bodyTrend = BodyTrend(
                latest = BodyMeasurement(date = LocalDate.of(2026, 11, 29), weightKg = 74.5)
            ),
            evaluatedLabs = listOf(lab),
            checkIn = DailyCheckIn(energyLevel = 4, availableMinutes = 30),
            milestones = listOf(
                Milestone(
                    date = LocalDate.of(2026, 11, 25),
                    title = "Inicio Magnesio",
                    areas = setOf(MilestoneArea.SUPLEMENTACION, MilestoneArea.SUENO)
                )
            ),
            effortTags = listOf(
                EffortTag(date = LocalDate.of(2026, 11, 30), type = EffortType.FUERZA)
            ),
            now = now,
            zoneId = ZoneOffset.UTC
        )

        assertTrue(context.contains("Omitido por preferencia de privacidad"))
        assertFalse(context.contains("9500"))
        assertTrue(context.contains("Vitamina D: 34 ng/mL"))
        assertTrue(context.contains("antigüedad: 153 días [moderada]"))
        assertTrue(context.contains("Nivel de energía: 4/5"))
        assertTrue(context.contains("IMC estimado (175 cm)"))
        assertTrue(context.contains("Inicio Magnesio"))
        assertTrue(context.contains("Fuerza"))
    }

    @Test
    fun `includes age active symptoms and recent meals while excluding resolved symptoms`() {
        val profile = UserProfile(birthDate = LocalDate.of(1990, 5, 10), heightCm = 180.0)
        val sys = builder.buildSystemPrompt(profile, today = LocalDate.of(2026, 12, 1))
        assertTrue(sys.contains("36 años"))

        val now = Instant.parse("2026-12-01T12:00:00Z")
        val context = builder.buildUserContext(
            profile = profile,
            healthSummary = null,
            bodyTrend = null,
            evaluatedLabs = emptyList(),
            checkIn = DailyCheckIn(),
            symptoms = listOf(
                SymptomLog(
                    zoneOrTitle = "Hombro derecho",
                    intensity = 6,
                    startDate = LocalDate.of(2026, 11, 28),
                    lastUpdatedDate = LocalDate.of(2026, 12, 1),
                    status = SymptomStatus.ACTIVE
                ),
                SymptomLog(
                    zoneOrTitle = "Gemelo izquierdo",
                    intensity = 2,
                    startDate = LocalDate.of(2026, 11, 20),
                    lastUpdatedDate = LocalDate.of(2026, 11, 25),
                    resolvedDate = LocalDate.of(2026, 11, 25),
                    status = SymptomStatus.RESOLVED
                )
            ),
            meals = listOf(
                MealLog(
                    timestamp = now.minusSeconds(3600),
                    description = "Ensalada de garbanzos y aguacate",
                    estimatedKcal = 540,
                    proteinG = 22.0
                )
            ),
            now = now,
            zoneId = ZoneOffset.UTC
        )

        assertTrue(context.contains("Hombro derecho [ACTIVE] | intensidad: 6/10 | lleva 3 días"))
        assertFalse(context.contains("Gemelo izquierdo"))
        assertTrue(context.contains("Ensalada de garbanzos y aguacate [540 kcal, P 22g]"))
    }
}
