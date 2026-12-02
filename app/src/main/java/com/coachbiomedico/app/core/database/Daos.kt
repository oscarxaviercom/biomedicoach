package com.coachbiomedico.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface LabMarkerDao {
    @Query("SELECT * FROM lab_markers ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<LabMarkerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(marker: LabMarkerEntity): Long

    @Query("DELETE FROM lab_markers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: BodyMeasurementEntity): Long

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(sessionId: Long = 1L): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: Long = 1L)
}

@Dao
interface ChatSessionDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE id = :id")
    suspend fun getById(id: Long): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitleAndTime(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE chat_sessions SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long)

    @Query("DELETE FROM chat_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestones ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<MilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(milestone: MilestoneEntity): Long

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface EffortTagDao {
    @Query("SELECT * FROM effort_tags ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<EffortTagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: EffortTagEntity): Long

    @Query("DELETE FROM effort_tags WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SymptomLogDao {
    @Query("SELECT * FROM symptom_logs ORDER BY lastUpdatedDate DESC, id DESC")
    fun observeAll(): Flow<List<SymptomLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SymptomLogEntity): Long

    @Query("DELETE FROM symptom_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MealLogDao {
    @Query("SELECT * FROM meal_logs ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<MealLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MealLogEntity): Long

    @Query("DELETE FROM meal_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MedicalHistoryDao {
    @Query("SELECT * FROM medical_history_entries ORDER BY id DESC")
    fun observeAll(): Flow<List<MedicalHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MedicalHistoryEntity): Long

    @Query("DELETE FROM medical_history_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medication_entries ORDER BY isActive DESC, id DESC")
    fun observeAll(): Flow<List<MedicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MedicationEntity): Long

    @Query("DELETE FROM medication_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DailyHealthMetricDao {
    @Query("SELECT * FROM daily_health_metrics ORDER BY date ASC")
    fun observeAll(): Flow<List<DailyHealthMetricEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DailyHealthMetricEntity>)
}

@Dao
interface HealthSyncDao {
    @Query("SELECT * FROM health_sync_snapshot WHERE id = 1")
    fun observeSnapshot(): Flow<HealthSyncSnapshotEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: HealthSyncSnapshotEntity)
}
