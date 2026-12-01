package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.MealLog
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class MealDayUtilsTest {

    @Test
    fun `assigns meals before 03_00 AM to previous logical day`() {
        val lateDinner = Instant.parse("2026-12-02T00:30:00Z")
        val earlyBreakfast = Instant.parse("2026-12-02T07:30:00Z")

        assertEquals(LocalDate.of(2026, 12, 1), MealDayUtils.logicalMealDate(lateDinner, ZoneOffset.UTC))
        assertEquals(LocalDate.of(2026, 12, 2), MealDayUtils.logicalMealDate(earlyBreakfast, ZoneOffset.UTC))

        val meals = listOf(
            MealLog(timestamp = lateDinner, description = "Cena", estimatedKcal = 600, proteinG = 30.0),
            MealLog(timestamp = earlyBreakfast, description = "Desayuno", estimatedKcal = 400, proteinG = 20.0)
        )
        val dec1Totals = MealDayUtils.totalsForDate(meals, LocalDate.of(2026, 12, 1), ZoneOffset.UTC)
        val dec2Totals = MealDayUtils.totalsForDate(meals, LocalDate.of(2026, 12, 2), ZoneOffset.UTC)

        assertEquals(600, dec1Totals.totalKcal)
        assertEquals(400, dec2Totals.totalKcal)
    }
}
