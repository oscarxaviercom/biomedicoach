package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.MealLog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DailyNutritionTotals(
    val date: LocalDate,
    val totalKcal: Int,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val mealCount: Int
)

object MealDayUtils {
    private const val DAY_CUTOFF_HOUR = 3L

    /**
     * Cualquier comida registrada entre las 00:00 y las 02:59 pertenece al día lógico anterior
     * (p. ej. una cena subida a las 00:30 cuenta para el día previo).
     */
    fun logicalMealDate(timestamp: Instant, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        return timestamp.atZone(zoneId).minusHours(DAY_CUTOFF_HOUR).toLocalDate()
    }

    fun totalsForDate(
        meals: List<MealLog>,
        targetDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyNutritionTotals {
        val dayMeals = meals.filter { logicalMealDate(it.timestamp, zoneId) == targetDate }
        return DailyNutritionTotals(
            date = targetDate,
            totalKcal = dayMeals.mapNotNull { it.estimatedKcal }.sum(),
            totalProteinG = dayMeals.mapNotNull { it.proteinG }.sum(),
            totalCarbsG = dayMeals.mapNotNull { it.carbsG }.sum(),
            totalFatG = dayMeals.mapNotNull { it.fatG }.sum(),
            mealCount = dayMeals.size
        )
    }
}
