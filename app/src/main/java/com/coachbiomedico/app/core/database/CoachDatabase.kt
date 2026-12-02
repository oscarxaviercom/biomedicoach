package com.coachbiomedico.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        UserProfileEntity::class,
        LabMarkerEntity::class,
        BodyMeasurementEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        MilestoneEntity::class,
        EffortTagEntity::class,
        SymptomLogEntity::class,
        MealLogEntity::class,
        MedicalHistoryEntity::class,
        MedicationEntity::class,
        DailyHealthMetricEntity::class,
        HealthSyncSnapshotEntity::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class CoachDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun labMarkerDao(): LabMarkerDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun effortTagDao(): EffortTagDao
    abstract fun symptomLogDao(): SymptomLogDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun medicalHistoryDao(): MedicalHistoryDao
    abstract fun medicationDao(): MedicationDao
    abstract fun dailyHealthMetricDao(): DailyHealthMetricDao
    abstract fun healthSyncDao(): HealthSyncDao
}
