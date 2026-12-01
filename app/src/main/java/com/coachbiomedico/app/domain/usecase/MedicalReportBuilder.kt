package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.MedicalHistoryEntry
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.UserProfile
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

class MedicalReportBuilder @Inject constructor() {

    fun buildReport(
        profile: UserProfile,
        bodyTrend: BodyTrend,
        healthSummary: HealthSummary,
        evaluatedLabs: List<EvaluatedLabMarker>,
        milestones: List<Milestone>,
        medicalHistory: List<MedicalHistoryEntry> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("INFORME DE SEGUIMIENTO BIOMÉDICO")
        sb.appendLine("Fecha de emisión: $today")
        sb.appendLine("==========================================")

        sb.appendLine("\n1. DATOS GENERALES")
        if (profile.displayName.isNotBlank()) {
            sb.appendLine("- Nombre: ${profile.displayName}")
        }
        val ageStr = profile.birthDate?.let { dob ->
            val years = java.time.Period.between(dob, today).years.coerceAtLeast(0)
            "$years años (nac. $dob)"
        } ?: "No registrada"
        sb.appendLine("- Edad: $ageStr")
        sb.appendLine("- Altura: ${profile.heightCm?.let { "${formatNum(it)} cm" } ?: "No registrada"}")
        sb.appendLine("- Actividad habitual: ${profile.activityLevel}")
        sb.appendLine("- Alimentación: ${profile.dietaryRestrictions}")

        sb.appendLine("\n2. COMPOSICIÓN CORPORAL")
        val latestBody = bodyTrend.latest
        if (latestBody == null) {
            sb.appendLine("- Sin mediciones registradas.")
        } else {
            val metrics = buildList {
                latestBody.weightKg?.let { add("Peso ${formatNum(it)} kg") }
                latestBody.bodyFatPercent?.let { add("Grasa ${formatNum(it)}%") }
                latestBody.visceralFat?.let { add("Visceral ${formatNum(it)}") }
                latestBody.muscleMassKg?.let { add("Músculo ${formatNum(it)} kg") }
            }
            sb.appendLine("- Última medición (${latestBody.date}): ${metrics.joinToString(", ")}")
            if (bodyTrend.weightDeltaKg != null && bodyTrend.daysBetween != null) {
                val sign = if (bodyTrend.weightDeltaKg >= 0) "+" else ""
                sb.appendLine("- Variación de peso: $sign${formatNum(bodyTrend.weightDeltaKg)} kg en ${bodyTrend.daysBetween} días")
            }
        }

        sb.appendLine("\n3. ACTIVIDAD Y DESCANSO (Health Connect, últimos ${healthSummary.windowDays} días)")
        if (healthSummary.lastSyncAt == null) {
            sb.appendLine("- Sin datos sincronizados.")
        } else {
            healthSummary.avgDailySteps?.let { sb.appendLine("- Pasos medios/día: $it") }
            healthSummary.totalDistanceKm?.let { sb.appendLine("- Distancia total: ${formatNum(it)} km") }
            healthSummary.avgSleepMinutes?.let { sb.appendLine("- Sueño medio/día: ${it / 60}h ${it % 60}m") }
            healthSummary.restingHeartRateBpm?.let { sb.appendLine("- FC en reposo: $it lpm") }
            healthSummary.avgHeartRateBpm?.let { sb.appendLine("- Frecuencia cardíaca media: $it lpm") }
            healthSummary.avgHrvRmssdMs?.let { sb.appendLine("- HRV media (RMSSD): ${formatNum(it)} ms") }
            healthSummary.avgSpo2Percent?.let { sb.appendLine("- SpO2 media: ${formatNum(it)}%") }
            healthSummary.latestVo2Max?.let { sb.appendLine("- VO2 Max: ${formatNum(it)} ml/kg/min") }
            sb.appendLine("- Sesiones de ejercicio registradas: ${healthSummary.exerciseSessionsCount}")
        }

        sb.appendLine("\n4. ANALÍTICAS REGISTRADAS")
        if (evaluatedLabs.isEmpty()) {
            sb.appendLine("- Sin analíticas registradas.")
        } else {
            evaluatedLabs.forEach { item ->
                val m = item.marker
                val ref = if (m.referenceMin != null || m.referenceMax != null) {
                    " (Ref: ${m.referenceMin?.let(::formatNum) ?: "?"}–${m.referenceMax?.let(::formatNum) ?: "?"})"
                } else ""
                val delta = if (item.deltaAbsolute != null && item.daysSincePrevious != null) {
                    val sign = if (item.deltaAbsolute >= 0) "+" else ""
                    " | Cambio previo: $sign${formatNum(item.deltaAbsolute)} ${m.unit} en ${item.daysSincePrevious}d"
                } else ""
                sb.appendLine("- ${m.date} | ${m.name}: ${formatNum(m.value)} ${m.unit}$ref [${item.validityStatus.label}, ${item.ageDays}d]$delta")
            }
        }

        sb.appendLine("\n5. HITOS Y CAMBIOS RECIENTES")
        if (milestones.isEmpty()) {
            sb.appendLine("- Sin hitos registrados.")
        } else {
            milestones.take(10).forEach { ms ->
                val range = ms.endDate?.let { "${ms.date} a $it" } ?: ms.date.toString()
                val areas = if (ms.areas.isNotEmpty()) " (${ms.areas.joinToString(", ") { it.label }})" else ""
                sb.appendLine("- $range: ${ms.title}$areas")
            }
        }

        sb.appendLine("\n6. ANTECEDENTES Y EPISODIOS MÉDICOS")
        if (medicalHistory.isEmpty()) {
            sb.appendLine("- Sin antecedentes registrados.")
        } else {
            medicalHistory.forEach { h ->
                val datePart = h.eventDate?.toString() ?: h.approximateDateLabel.ifBlank { "sin fecha" }
                val impact = if (h.impactNotes.isNotBlank()) " — ${h.impactNotes}" else ""
                sb.appendLine("- [${h.type.label}] ${h.title} ($datePart, ${h.status.label})$impact")
            }
        }

        return sb.toString().trim()
    }

    private fun formatNum(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
