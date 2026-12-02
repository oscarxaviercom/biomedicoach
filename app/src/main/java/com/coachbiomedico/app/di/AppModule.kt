package com.coachbiomedico.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.coachbiomedico.app.core.database.BodyMeasurementDao
import com.coachbiomedico.app.core.database.ChatMessageDao
import com.coachbiomedico.app.core.database.ChatSessionDao
import com.coachbiomedico.app.core.database.CoachDatabase
import com.coachbiomedico.app.core.database.DailyHealthMetricDao
import com.coachbiomedico.app.core.database.EffortTagDao
import com.coachbiomedico.app.core.database.HealthSyncDao
import com.coachbiomedico.app.core.database.LabMarkerDao
import com.coachbiomedico.app.core.database.MealLogDao
import com.coachbiomedico.app.core.database.MedicalHistoryDao
import com.coachbiomedico.app.core.database.MedicationDao
import com.coachbiomedico.app.core.database.MilestoneDao
import com.coachbiomedico.app.core.database.SymptomLogDao
import com.coachbiomedico.app.core.database.UserProfileDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE user_profile ADD COLUMN heightCm REAL")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `chat_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `endDate` TEXT, `title` TEXT NOT NULL, `areasJoined` TEXT NOT NULL, `notes` TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_milestones_date` ON `milestones` (`date`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `effort_tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `typeName` TEXT NOT NULL, `notes` TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_effort_tags_date` ON `effort_tags` (`date`)")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            val cols = listOf(
                "avgDeepSleepMinutes INTEGER",
                "avgRemSleepMinutes INTEGER",
                "restingHeartRateBpm INTEGER",
                "avgHrvRmssdMs REAL",
                "totalDistanceKm REAL",
                "latestWeightKg REAL",
                "latestBodyFatPercent REAL",
                "latestVo2Max REAL",
                "avgSpo2Percent REAL",
                "avgRespiratoryRateBpm REAL"
            )
            cols.forEach { col ->
                db.execSQL("ALTER TABLE health_sync_snapshot ADD COLUMN $col")
            }
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `daily_health_metrics` (`date` TEXT NOT NULL, `steps` INTEGER, `sleepMinutes` INTEGER, `restingHrBpm` INTEGER, `hrvRmssdMs` REAL, `activeCalories` REAL, `distanceKm` REAL, PRIMARY KEY(`date`))"
            )
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE user_profile ADD COLUMN birthDate TEXT")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `symptom_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `zoneOrTitle` TEXT NOT NULL, `intensity` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `lastUpdatedDate` TEXT NOT NULL, `resolvedDate` TEXT, `statusName` TEXT NOT NULL, `possibleTrigger` TEXT NOT NULL, `notes` TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_symptom_logs_statusName_lastUpdatedDate` ON `symptom_logs` (`statusName`, `lastUpdatedDate`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `meal_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `description` TEXT NOT NULL, `estimatedKcal` INTEGER, `proteinG` REAL, `carbsG` REAL, `fatG` REAL, `notes` TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_logs_timestamp` ON `meal_logs` (`timestamp`)")
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE user_profile ADD COLUMN displayName TEXT NOT NULL DEFAULT ''")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `medical_history_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `typeName` TEXT NOT NULL, `title` TEXT NOT NULL, `approximateDateLabel` TEXT NOT NULL, `eventDate` TEXT, `statusName` TEXT NOT NULL, `impactNotes` TEXT NOT NULL, `notes` TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_medical_history_entries_typeName_statusName` ON `medical_history_entries` (`typeName`, `statusName`)")
        }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE symptom_logs ADD COLUMN evolutionLog TEXT NOT NULL DEFAULT ''")
        }
    }

    private val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS medication_entries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    categoryName TEXT NOT NULL,
                    dosageSchedule TEXT NOT NULL,
                    isActive INTEGER NOT NULL,
                    notes TEXT NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CoachDatabase {
        return Room.databaseBuilder(
            context,
            CoachDatabase::class.java,
            "coach_biomedico.db"
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
            .build()
    }

    @Provides
    fun provideUserProfileDao(db: CoachDatabase): UserProfileDao = db.userProfileDao()

    @Provides
    fun provideLabMarkerDao(db: CoachDatabase): LabMarkerDao = db.labMarkerDao()

    @Provides
    fun provideBodyMeasurementDao(db: CoachDatabase): BodyMeasurementDao = db.bodyMeasurementDao()

    @Provides
    fun provideChatSessionDao(db: CoachDatabase): ChatSessionDao = db.chatSessionDao()

    @Provides
    fun provideChatMessageDao(db: CoachDatabase): ChatMessageDao = db.chatMessageDao()

    @Provides
    fun provideMilestoneDao(db: CoachDatabase): MilestoneDao = db.milestoneDao()

    @Provides
    fun provideEffortTagDao(db: CoachDatabase): EffortTagDao = db.effortTagDao()

    @Provides
    fun provideSymptomLogDao(db: CoachDatabase): SymptomLogDao = db.symptomLogDao()

    @Provides
    fun provideMealLogDao(db: CoachDatabase): MealLogDao = db.mealLogDao()

    @Provides
    fun provideMedicalHistoryDao(db: CoachDatabase): MedicalHistoryDao = db.medicalHistoryDao()

    @Provides
    fun provideMedicationDao(db: CoachDatabase): MedicationDao = db.medicationDao()

    @Provides
    fun provideDailyHealthMetricDao(db: CoachDatabase): DailyHealthMetricDao = db.dailyHealthMetricDao()

    @Provides
    fun provideHealthSyncDao(db: CoachDatabase): HealthSyncDao = db.healthSyncDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}
