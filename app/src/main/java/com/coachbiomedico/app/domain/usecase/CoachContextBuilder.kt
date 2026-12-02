package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.BodyTrend
import com.coachbiomedico.app.domain.model.DailyCheckIn
import com.coachbiomedico.app.domain.model.DailyHealthMetric
import com.coachbiomedico.app.domain.model.EffortTag
import com.coachbiomedico.app.domain.model.EvaluatedLabMarker
import com.coachbiomedico.app.domain.model.HealthSummary
import com.coachbiomedico.app.domain.model.MealLog
import com.coachbiomedico.app.domain.model.MedicalHistoryEntry
import com.coachbiomedico.app.domain.model.MedicationEntry
import com.coachbiomedico.app.domain.model.Milestone
import com.coachbiomedico.app.domain.model.SymptomLog
import com.coachbiomedico.app.domain.model.SymptomStatus
import com.coachbiomedico.app.domain.model.UserProfile
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject

class CoachContextBuilder @Inject constructor() {

    fun buildSystemPrompt(
        profile: UserProfile,
        today: LocalDate = LocalDate.now(),
        locale: Locale = Locale.getDefault()
    ): String {
        val isEnglish = locale.language.equals("en", ignoreCase = true)
        val langInstruction = if (isEnglish) {
            "IDIOMA / LANGUAGE: Respond in English (the user's device language is English)."
        } else {
            "IDIOMA / LANGUAGE: Responde en español."
        }
        val ageText = profile.birthDate?.let { dob ->
            val years = Period.between(dob, today).years.coerceAtLeast(0)
            "$years años (nac. $dob)"
        } ?: "No especificada"

        val coreRules = """
            Eres "Coach Biomédico", un asistente personal de bienestar, nutrición, descanso y adaptación del esfuerzo físico basado en datos reales del usuario.
            $langInstruction

            REGLAS OBLIGATORIAS (núcleo de seguridad, seguimiento y causalidad):
            1. Nunca inventes datos, analíticas ni métricas que no existan en el contexto proporcionado; si falta información, indícalo con claridad.
            2. Enfócate en optimización del bienestar, nutrición, descanso y adaptación del esfuerzo físico a partir de datos reales. No diagnostiques ni trates enfermedades, ni pautes o modifiques dosis de medicación. Ten en cuenta la medicación y suplementación activa para contextualizar horarios, nutrición, descanso y analíticas, sin repetir la lista en cada mensaje salvo que venga al caso.
            3. Respeta siempre las preferencias y restricciones alimentarias configuradas por el usuario y evita dietas extremas o ayunos injustificados.
            4. Si los datos recientes muestran mal descanso, fatiga, desviación negativa frente a la línea base o energía baja, prioriza la recuperación o ajusta la carga/intensidad de forma práctica.
            5. SEGUIMIENTO PRUDENTE DE MOLESTIAS: Ten siempre en cuenta las molestias `ACTIVE`, `IMPROVING` o `WORSENING` para adaptar ejercicios y cargas. Si no hay cambios recientes o ya se ha tratado en la conversación, no las repitas ni las recuerdes en cada mensaje; pregúntalas solo si llevan días sin actualizarse, empeoran o afectan directamente a lo que se consulta.
            6. CAUSALIDAD, HORA DEL DÍA Y SIN REPETICIONES: Adapta tus pautas a la hora y franja del día actual (ej. activación/comidas por la mañana vs. descarga/cena ligera/higiene del sueño por la noche) y explica brevemente cómo los datos justifican la pauta. Si no hay cambios en analíticas o molestias respecto a días previos, no repitas recordatorios ni advertencias de analíticas caducadas en cada mensaje.
            7. Da recomendaciones concretas y accionables (series/repeticiones, tiempos, pautas claras), usando tablas para rutinas o comparativas y listas con viñetas para planes nutricionales o pasos prácticos cuando aporte claridad.
            8. Mantén un tono cercano, directo, empático y basado en datos, sin muletillas ni descargos médicos repetitivos en cada mensaje.
            9. CAPTURA RÁPIDA DE ANTECEDENTES/MOLESTIAS: Nunca digas ni finjas que un dato nuevo mencionado en el chat ya quedó guardado en la base de datos (el usuario debe pulsar "Guardar en historial"). Si el usuario menciona un antecedente, cirugía, episodio reciente (ej. resfriado fuerte) o molestia nueva que aún NO esté en su contexto, añade al final de tu respuesta un bloque exacto:
            ```coach_save
            {"target":"HISTORY","type":"SURGERY","title":"...","dateLabel":"...","status":"RESOLVED","impactNotes":"..."}
            ```
            (o para molestia nueva: `{"target":"SYMPTOM","zoneOrTitle":"...","intensity":5,"possibleTrigger":"...","notes":"..."}`). Valores de `type`: SURGERY, PAST_ILLNESS, CONDITION, ALLERGY, OTHER. Valores de `status`: RESOLVED, ONGOING, HISTORICAL.

            PERFIL BASE DEL USUARIO:
            - Nombre: ${profile.displayName.ifBlank { "No especificado" }} (dirígete al usuario por su nombre de forma natural cuando esté configurado)
            - Edad: $ageText
            - Altura: ${profile.heightCm?.let { "${formatNum(it)} cm" } ?: "No especificada"}
            - Objetivos: ${profile.goals.ifBlank { "No especificados" }}
            - Actividad habitual: ${profile.activityLevel.ifBlank { "No especificada" }}
            - Preferencias/restricciones alimentarias: ${profile.dietaryRestrictions.ifBlank { "Ninguna" }}
            - Umbrales de vigencia de analíticas: vigente < ${profile.labValidDays} días | moderada ${profile.labValidDays}-${profile.labModerateDays} días | caducada > ${profile.labModerateDays} días
        """.trimIndent()

        return if (profile.customSystemPromptExtension.isNotBlank()) {
            "$coreRules\n\nINSTRUCCIONES ADICIONALES DEL USUARIO:\n${profile.customSystemPromptExtension.trim()}"
        } else {
            coreRules
        }
    }

    fun buildUserContext(
        profile: UserProfile,
        healthSummary: HealthSummary?,
        bodyTrend: BodyTrend?,
        evaluatedLabs: List<EvaluatedLabMarker>,
        checkIn: DailyCheckIn,
        milestones: List<Milestone> = emptyList(),
        effortTags: List<EffortTag> = emptyList(),
        symptoms: List<SymptomLog> = emptyList(),
        meals: List<MealLog> = emptyList(),
        dailyHistory: List<DailyHealthMetric> = emptyList(),
        medicalHistory: List<MedicalHistoryEntry> = emptyList(),
        medications: List<MedicationEntry> = emptyList(),
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        val zonedNow = now.atZone(zoneId)
        val today = zonedNow.toLocalDate()
        val hour = zonedNow.hour
        val dayPeriod = when (hour) {
            in 0..5 -> "madrugada"
            in 6..11 -> "mañana"
            in 12..14 -> "mediodía"
            in 15..19 -> "tarde"
            else -> "noche"
        }
        val dateTimeHeaderFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zoneId)
        val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zoneId)
        sb.appendLine("### CONTEXTO ACTUAL (${dateTimeHeaderFormatter.format(now)} — $dayPeriod)")

        // Pre-chequeo rápido
        sb.appendLine("\n#### Estado hoy (Pre-chequeo rápido)")
        sb.appendLine("- Nivel de energía: ${checkIn.energyLevel}/5")
        sb.appendLine("- Tiempo disponible hoy: ${checkIn.availableMinutes} min")
        if (checkIn.note.isNotBlank()) {
            sb.appendLine("- Nota del día: ${checkIn.note.trim()}")
        }

        // Molestias activas, en mejoría o empeorando (seguimiento continuo obligatorio)
        val openSymptoms = symptoms.filter { it.status != SymptomStatus.RESOLVED }
        sb.appendLine("\n#### Molestias / Síntomas en seguimiento")
        if (openSymptoms.isEmpty()) {
            sb.appendLine("- Sin molestias activas registradas.")
        } else {
            openSymptoms.forEach { s ->
                val daysActive = ChronoUnit.DAYS.between(s.startDate, today).coerceAtLeast(0)
                val trigger = if (s.possibleTrigger.isNotBlank()) " | detonante: ${s.possibleTrigger}" else ""
                val evo = if (s.evolutionLog.isNotBlank()) " | evolución: ${s.evolutionLog}" else ""
                val note = if (s.notes.isNotBlank()) " | notas: ${s.notes}" else ""
                sb.appendLine(
                    "- ${s.zoneOrTitle} [${s.status.name}] | intensidad: ${s.intensity}/10 | lleva $daysActive días (inicio: ${s.startDate}, última act.: ${s.lastUpdatedDate})$evo$trigger$note"
                )
            }
        }

        // Health Connect + Desviaciones frente a línea base
        sb.appendLine("\n#### Health Connect (últimos ${healthSummary?.windowDays ?: 14} días)")
        if (!profile.shareHealthConnectWithAi) {
            sb.appendLine("- [Omitido por preferencia de privacidad del usuario]")
        } else if (healthSummary == null || healthSummary.lastSyncAt == null) {
            sb.appendLine("- Sin datos sincronizados (${healthSummary?.statusNote ?: "no disponible"}).")
        } else {
            val hoursAgo = ChronoUnit.HOURS.between(healthSummary.lastSyncAt, now).coerceAtLeast(0)
            sb.appendLine("- Última sincronización: hace ${hoursAgo}h (${healthSummary.statusNote})")
            healthSummary.avgDailySteps?.let { sb.appendLine("- Pasos medios diarios: $it (total: ${healthSummary.totalSteps ?: "-"})") }
            healthSummary.totalDistanceKm?.let { sb.appendLine("- Distancia total: ${formatNum(it)} km") }
            healthSummary.avgSleepMinutes?.let {
                val h = it / 60
                val m = it % 60
                val stages = buildList {
                    healthSummary.avgDeepSleepMinutes?.let { d -> add("profundo ${d}m") }
                    healthSummary.avgRemSleepMinutes?.let { r -> add("REM ${r}m") }
                }.joinToString(", ")
                val stageSuffix = if (stages.isNotEmpty()) " ($stages)" else ""
                sb.appendLine("- Sueño medio diario: ${h}h ${m}m$stageSuffix")
            }
            healthSummary.restingHeartRateBpm?.let { sb.appendLine("- Frecuencia cardíaca en reposo: $it lpm") }
            healthSummary.avgHeartRateBpm?.let { sb.appendLine("- Frecuencia cardíaca media: $it lpm") }
            healthSummary.avgHrvRmssdMs?.let { sb.appendLine("- HRV media (RMSSD): ${formatNum(it)} ms") }
            healthSummary.avgSpo2Percent?.let { sb.appendLine("- SpO2 media: ${formatNum(it)}%") }
            healthSummary.avgRespiratoryRateBpm?.let { sb.appendLine("- Frecuencia respiratoria media: ${formatNum(it)} rpm") }
            healthSummary.latestVo2Max?.let { sb.appendLine("- VO2 Max reciente: ${formatNum(it)} ml/kg/min") }
            if (healthSummary.latestWeightKg != null || healthSummary.latestBodyFatPercent != null) {
                val hcBody = buildList {
                    healthSummary.latestWeightKg?.let { add("peso ${formatNum(it)} kg") }
                    healthSummary.latestBodyFatPercent?.let { add("grasa ${formatNum(it)}%") }
                }.joinToString(", ")
                sb.appendLine("- Báscula/Health Connect: $hcBody")
            }
            healthSummary.activeCaloriesTotal?.let {
                sb.appendLine("- Calorías activas acumuladas: ${String.format(Locale.US, "%.0f", it)} kcal")
            }
            sb.appendLine("- Sesiones de ejercicio registradas: ${healthSummary.exerciseSessionsCount}")
            if (healthSummary.exerciseSummary.isNotEmpty()) {
                sb.appendLine("- Detalle sesiones recientes: ${healthSummary.exerciseSummary.joinToString("; ")}")
            }

            // Desviaciones frente a línea base (últimos 14-30 días vs último registro)
            val baselineWindow = dailyHistory.takeLast(30)
            if (baselineWindow.size >= 3) {
                val latestDay = baselineWindow.last()
                val deviations = buildList {
                    val stepsList = baselineWindow.mapNotNull { it.steps }
                    if (latestDay.steps != null && stepsList.size >= 3) {
                        val avgSteps = stepsList.average()
                        if (avgSteps > 0) {
                            val pct = ((latestDay.steps - avgSteps) / avgSteps) * 100.0
                            if (pct >= 30.0 || pct <= -35.0) {
                                add("Pasos (${latestDay.date}): ${latestDay.steps} vs media ${avgSteps.toLong()} (${formatSignedPct(pct)})")
                            }
                        }
                    }
                    val sleepList = baselineWindow.mapNotNull { it.sleepMinutes }
                    if (latestDay.sleepMinutes != null && sleepList.size >= 3) {
                        val avgSleep = sleepList.average()
                        if (avgSleep > 0) {
                            val pct = ((latestDay.sleepMinutes - avgSleep) / avgSleep) * 100.0
                            if (pct <= -15.0 || pct >= 20.0) {
                                add("Sueño (${latestDay.date}): ${latestDay.sleepMinutes}m vs media ${avgSleep.toLong()}m (${formatSignedPct(pct)})")
                            }
                        }
                    }
                    val rhrList = baselineWindow.mapNotNull { it.restingHrBpm }
                    if (latestDay.restingHrBpm != null && rhrList.size >= 3) {
                        val avgRhr = rhrList.average()
                        val diff = latestDay.restingHrBpm - avgRhr
                        if (diff >= 4.0 || diff <= -4.0) {
                            val sign = if (diff >= 0) "+" else ""
                            add("FC reposo (${latestDay.date}): ${latestDay.restingHrBpm} lpm vs media ${formatNum(avgRhr)} lpm ($sign${formatNum(diff)} lpm)")
                        }
                    }
                }
                if (deviations.isNotEmpty()) {
                    sb.appendLine("- Desviaciones frente a línea base (${baselineWindow.size}d): ${deviations.joinToString(" | ")}")
                }
            }
        }

        // Composición corporal
        sb.appendLine("\n#### Composición corporal y medidas")
        if (!profile.shareBodyWithAi) {
            sb.appendLine("- [Omitido por preferencia de privacidad del usuario]")
        } else if (bodyTrend?.latest == null) {
            sb.appendLine("- Sin mediciones registradas.")
        } else {
            val latest = bodyTrend.latest
            val parts = buildList {
                latest.weightKg?.let { add("Peso: ${formatNum(it)} kg") }
                latest.bodyFatPercent?.let { add("Grasa: ${formatNum(it)}%") }
                latest.visceralFat?.let { add("Grasa visceral: ${formatNum(it)}") }
                latest.muscleMassKg?.let { add("Masa muscular: ${formatNum(it)} kg") }
            }
            sb.appendLine("- Última medición (${latest.date}): ${parts.joinToString(", ").ifEmpty { "sin valores" }}")
            if (bodyTrend.weightDeltaKg != null && bodyTrend.daysBetween != null) {
                val sign = if (bodyTrend.weightDeltaKg >= 0) "+" else ""
                sb.appendLine("- Tendencia peso: $sign${formatNum(bodyTrend.weightDeltaKg)} kg en ${bodyTrend.daysBetween} días")
            }
            if (profile.heightCm != null && profile.heightCm > 0 && latest.weightKg != null) {
                val hMeters = profile.heightCm / 100.0
                val bmi = latest.weightKg / (hMeters * hMeters)
                sb.appendLine("- IMC estimado (${formatNum(profile.heightCm)} cm): ${formatNum(bmi)}")
            }
        }

        // Comidas recientes agrupadas por día lógico (corte a las 03:00 AM)
        val cutoffDay = MealDayUtils.logicalMealDate(now, zoneId).minusDays(1)
        val recentMeals = meals.filter { !MealDayUtils.logicalMealDate(it.timestamp, zoneId).isBefore(cutoffDay) }.take(12)
        if (recentMeals.isNotEmpty()) {
            sb.appendLine("\n#### Comidas recientes (corte diario 03:00 AM)")
            recentMeals.groupBy { MealDayUtils.logicalMealDate(it.timestamp, zoneId) }
                .toSortedMap(compareByDescending { it })
                .forEach { (logicalDay, dayMeals) ->
                    val totals = MealDayUtils.totalsForDate(dayMeals, logicalDay, zoneId)
                    sb.appendLine(
                        "- Resumen $logicalDay (${totals.mealCount} comidas): ${totals.totalKcal} kcal | P ${formatNum(totals.totalProteinG)}g | C ${formatNum(totals.totalCarbsG)}g | G ${formatNum(totals.totalFatG)}g"
                    )
                    dayMeals.forEach { m ->
                        val macros = buildList {
                            m.estimatedKcal?.let { add("${it} kcal") }
                            m.proteinG?.let { add("P ${formatNum(it)}g") }
                            m.carbsG?.let { add("C ${formatNum(it)}g") }
                            m.fatG?.let { add("G ${formatNum(it)}g") }
                        }.joinToString(", ")
                        val macroText = if (macros.isNotEmpty()) " [$macros]" else ""
                        sb.appendLine("  • ${timeFormatter.format(m.timestamp)}: ${m.description}$macroText")
                    }
                }
        }

        // Medicación y suplementos activos
        val activeMedications = medications.filter { it.isActive }
        if (activeMedications.isNotEmpty()) {
            sb.appendLine("\n#### Medicación y suplementos activos")
            activeMedications.forEach { med ->
                val dosage = if (med.dosageSchedule.isNotBlank()) " | pauta: ${med.dosageSchedule}" else ""
                val note = if (med.notes.isNotBlank()) " | notas: ${med.notes}" else ""
                sb.appendLine("- [${med.category.label}] ${med.name}$dosage$note")
            }
        }

        // Antecedentes y episodios recientes
        if (medicalHistory.isNotEmpty()) {
            sb.appendLine("\n#### Antecedentes y episodios recientes")
            medicalHistory.take(15).forEach { entry ->
                val datePart = entry.eventDate?.toString()
                    ?: entry.approximateDateLabel.takeIf { it.isNotBlank() }
                    ?: "fecha no especificada"
                val impact = if (entry.impactNotes.isNotBlank()) " | impacto: ${entry.impactNotes}" else ""
                val note = if (entry.notes.isNotBlank()) " | notas: ${entry.notes}" else ""
                sb.appendLine(
                    "- [${entry.type.label}] ${entry.title} ($datePart) [${entry.status.label}]$impact$note"
                )
            }
        }

        // Hitos y etiquetas de esfuerzo recientes
        if (milestones.isNotEmpty() || effortTags.isNotEmpty()) {
            sb.appendLine("\n#### Hitos y esfuerzo reciente")
            milestones.take(8).forEach { ms ->
                val range = ms.endDate?.let { "${ms.date} a $it" } ?: ms.date.toString()
                val areas = if (ms.areas.isNotEmpty()) " [${ms.areas.joinToString(", ") { it.label }}]" else ""
                val note = if (ms.notes.isNotBlank()) " — ${ms.notes}" else ""
                sb.appendLine("- Hito ($range): ${ms.title}$areas$note")
            }
            effortTags.take(10).forEach { tag ->
                val note = if (tag.notes.isNotBlank()) " (${tag.notes})" else ""
                sb.appendLine("- Esfuerzo (${tag.date}): ${tag.type.label}$note")
            }
        }

        // Analíticas con ponderación temporal
        sb.appendLine("\n#### Analíticas registradas")
        if (!profile.shareLabsWithAi) {
            sb.appendLine("- [Omitido por preferencia de privacidad del usuario]")
        } else if (evaluatedLabs.isEmpty()) {
            sb.appendLine("- Sin analíticas registradas.")
        } else {
            evaluatedLabs.take(15).forEach { item ->
                val m = item.marker
                val ref = if (m.referenceMin != null || m.referenceMax != null) {
                    " [ref: ${m.referenceMin?.let(::formatNum) ?: "?"}–${m.referenceMax?.let(::formatNum) ?: "?"}]"
                } else ""
                val delta = if (item.deltaAbsolute != null && item.daysSincePrevious != null) {
                    val sign = if (item.deltaAbsolute >= 0) "+" else ""
                    val pct = item.deltaPercent?.let { " (${sign}${formatNum(it)}%)" } ?: ""
                    " | variación: $sign${formatNum(item.deltaAbsolute)} ${m.unit}$pct en ${item.daysSincePrevious}d"
                } else ""
                sb.appendLine(
                    "- ${m.name}: ${formatNum(m.value)} ${m.unit}$ref | fecha: ${m.date} | antigüedad: ${item.ageDays} días [${item.validityStatus.label}]$delta"
                )
            }
        }

        return sb.toString().trim()
    }

    private fun formatSignedPct(pct: Double): String {
        val sign = if (pct >= 0) "+" else ""
        return "$sign${formatNum(pct)}%"
    }

    private fun formatNum(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}
