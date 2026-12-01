package com.coachbiomedico.app.data.healthconnect

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.coachbiomedico.app.domain.model.DailyHealthMetric
import com.coachbiomedico.app.domain.model.HealthSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(Vo2MaxRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(RespiratoryRateRecord::class)
    )

    fun getAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun createPlayStoreInstallIntent(): Intent {
        val uri = Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
        return Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.android.vending")
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
        }
    }

    private fun clientOrNull(): HealthConnectClient? {
        return if (getAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = clientOrNull() ?: return false
        return runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        }.getOrDefault(false)
    }

    suspend fun syncLastDays(windowDays: Int = 14): Result<HealthSummary> {
        val client = clientOrNull()
            ?: return Result.failure(IllegalStateException("Health Connect no está disponible en este dispositivo."))

        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        if (granted.isEmpty()) {
            return Result.failure(SecurityException("Faltan permisos de lectura de Health Connect."))
        }

        return runCatching {
            val now = Instant.now()
            val zone = ZoneId.systemDefault()
            val startInstant = LocalDate.now(zone)
                .minusDays((windowDays - 1).toLong())
                .atStartOfDay(zone)
                .toInstant()
            val range = TimeRangeFilter.between(startInstant, now)
            val safeDays = windowDays.coerceAtLeast(1)

            val aggregateResult = client.aggregate(
                AggregateRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        SleepSessionRecord.SLEEP_DURATION_TOTAL,
                        HeartRateRecord.BPM_AVG,
                        RestingHeartRateRecord.BPM_AVG,
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        DistanceRecord.DISTANCE_TOTAL
                    ),
                    timeRangeFilter = range
                )
            )

            val totalSteps = aggregateResult[StepsRecord.COUNT_TOTAL]
            val avgDailySteps = totalSteps?.let { it / safeDays }
            val totalSleepMinutes = aggregateResult[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.toMinutes()
            val avgSleepMinutes = totalSleepMinutes?.let { it / safeDays }
            val avgHeartRateBpm = aggregateResult[HeartRateRecord.BPM_AVG]
            val restingHeartRateBpm = aggregateResult[RestingHeartRateRecord.BPM_AVG]
            val activeCalories = aggregateResult[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
            val totalDistanceKm = aggregateResult[DistanceRecord.DISTANCE_TOTAL]?.inKilometers

            // Fases de sueño (profundo y REM)
            val sleepRecords = runCatching {
                client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, range)).records
            }.getOrDefault(emptyList())
            val deepSleepMinsTotal = sleepRecords.sumOf { session ->
                session.stages
                    .filter { it.stage == SleepSessionRecord.STAGE_TYPE_DEEP }
                    .sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }
            }
            val remSleepMinsTotal = sleepRecords.sumOf { session ->
                session.stages
                    .filter { it.stage == SleepSessionRecord.STAGE_TYPE_REM }
                    .sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }
            }
            val avgDeepSleepMinutes = if (deepSleepMinsTotal > 0 && sleepRecords.isNotEmpty()) {
                deepSleepMinsTotal / sleepRecords.size
            } else null
            val avgRemSleepMinutes = if (remSleepMinsTotal > 0 && sleepRecords.isNotEmpty()) {
                remSleepMinsTotal / sleepRecords.size
            } else null

            // HRV RMSSD
            val hrvRecords = runCatching {
                client.readRecords(ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, range)).records
            }.getOrDefault(emptyList())
            val avgHrvRmssdMs = if (hrvRecords.isNotEmpty()) {
                hrvRecords.map { it.heartRateVariabilityMillis }.average()
            } else null

            // Peso y % graso más recientes (últimos 90 días para capturar báscula)
            val bodyRange = TimeRangeFilter.between(now.minus(Duration.ofDays(90)), now)
            val latestWeightKg = runCatching {
                client.readRecords(ReadRecordsRequest(WeightRecord::class, bodyRange))
                    .records.maxByOrNull { it.time }?.weight?.inKilograms
            }.getOrNull()
            val latestBodyFatPercent = runCatching {
                client.readRecords(ReadRecordsRequest(BodyFatRecord::class, bodyRange))
                    .records.maxByOrNull { it.time }?.percentage?.value
            }.getOrNull()

            // VO2Max, SpO2, Frecuencia respiratoria
            val latestVo2Max = runCatching {
                client.readRecords(ReadRecordsRequest(Vo2MaxRecord::class, bodyRange))
                    .records.maxByOrNull { it.time }?.vo2MillilitersPerMinuteKilogram
            }.getOrNull()
            val spo2Records = runCatching {
                client.readRecords(ReadRecordsRequest(OxygenSaturationRecord::class, range)).records
            }.getOrDefault(emptyList())
            val avgSpo2Percent = if (spo2Records.isNotEmpty()) {
                spo2Records.map { it.percentage.value }.average()
            } else null
            val respRecords = runCatching {
                client.readRecords(ReadRecordsRequest(RespiratoryRateRecord::class, range)).records
            }.getOrDefault(emptyList())
            val avgRespiratoryRateBpm = if (respRecords.isNotEmpty()) {
                respRecords.map { it.rate }.average()
            } else null

            // Sesiones de ejercicio
            val sessionsResponse = runCatching {
                client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, range)).records
            }.getOrDefault(emptyList())

            val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE.withZone(zone)
            val sessionDescriptions = sessionsResponse
                .sortedByDescending { it.startTime }
                .take(5)
                .map { session ->
                    val dateStr = dateFormatter.format(session.startTime)
                    val mins = Duration.between(session.startTime, session.endTime).toMinutes()
                    val title = session.title?.takeIf { it.isNotBlank() } ?: "Sesión"
                    "$dateStr: $title (${mins}m)"
                }

            HealthSummary(
                windowDays = windowDays,
                avgDailySteps = avgDailySteps,
                totalSteps = totalSteps,
                avgSleepMinutes = avgSleepMinutes,
                avgDeepSleepMinutes = avgDeepSleepMinutes,
                avgRemSleepMinutes = avgRemSleepMinutes,
                avgHeartRateBpm = avgHeartRateBpm,
                restingHeartRateBpm = restingHeartRateBpm,
                avgHrvRmssdMs = avgHrvRmssdMs,
                activeCaloriesTotal = activeCalories,
                totalDistanceKm = totalDistanceKm,
                latestWeightKg = latestWeightKg,
                latestBodyFatPercent = latestBodyFatPercent,
                latestVo2Max = latestVo2Max,
                avgSpo2Percent = avgSpo2Percent,
                avgRespiratoryRateBpm = avgRespiratoryRateBpm,
                exerciseSessionsCount = sessionsResponse.size,
                exerciseSummary = sessionDescriptions,
                lastSyncAt = now,
                statusNote = "Sincronizado correctamente"
            )
        }
    }

    suspend fun readDailyBuckets(windowDays: Int = 14): List<DailyHealthMetric> {
        val client = clientOrNull() ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val endDateTime = LocalDate.now(zone).plusDays(1).atStartOfDay()
        val startDateTime = LocalDate.now(zone).minusDays((windowDays - 1).toLong()).atStartOfDay()

        return runCatching {
            val buckets = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        SleepSessionRecord.SLEEP_DURATION_TOTAL,
                        RestingHeartRateRecord.BPM_AVG,
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        DistanceRecord.DISTANCE_TOTAL
                    ),
                    timeRangeFilter = TimeRangeFilter.between(startDateTime, endDateTime),
                    timeRangeSlicer = Period.ofDays(1)
                )
            )
            buckets.mapNotNull { bucket ->
                val day = bucket.startTime.toLocalDate()
                val res = bucket.result
                val steps = res[StepsRecord.COUNT_TOTAL]
                val sleep = res[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.toMinutes()
                val rhr = res[RestingHeartRateRecord.BPM_AVG]
                val kcal = res[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
                val dist = res[DistanceRecord.DISTANCE_TOTAL]?.inKilometers
                if (steps == null && sleep == null && rhr == null && kcal == null && dist == null) {
                    null
                } else {
                    DailyHealthMetric(
                        date = day,
                        steps = steps,
                        sleepMinutes = sleep,
                        restingHrBpm = rhr,
                        activeCalories = kcal,
                        distanceKm = dist
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
    }
}
