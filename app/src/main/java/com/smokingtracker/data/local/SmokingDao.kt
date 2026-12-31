package com.smokingtracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SmokingDao {
    @Query("SELECT * FROM smoking_entries ORDER BY timestamp ASC")
    fun getAllEntriesFlow(): Flow<List<SmokingEntryEntity>>

    @Query("SELECT * FROM smoking_entries ORDER BY timestamp ASC")
    suspend fun getAllEntriesList(): List<SmokingEntryEntity>

    @Query("SELECT * FROM smoking_entries WHERE isResisted = :isResisted ORDER BY timestamp ASC")
    fun getEntriesByResistedFlow(isResisted: Boolean): Flow<List<SmokingEntryEntity>>

    @Query("SELECT timestamp FROM smoking_entries WHERE isResisted = 0 ORDER BY timestamp ASC")
    fun getNonResistedTimestampsFlow(): Flow<List<Long>>

    @Query("SELECT * FROM smoking_entries WHERE isResisted = 0 AND timestamp <= :nowMillis ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastSmokedEntry(nowMillis: Long): SmokingEntryEntity?

    @Query("SELECT COUNT(*) FROM smoking_entries WHERE isResisted = :isResisted AND timestamp BETWEEN :startMillis AND :endMillis")
    suspend fun getEntryCountInRange(startMillis: Long, endMillis: Long, isResisted: Boolean = false): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntry(entry: SmokingEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntries(entries: List<SmokingEntryEntity>): List<Long>

    @Query("DELETE FROM smoking_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long): Int

    @Query("UPDATE smoking_entries SET timestamp = :newTimestamp WHERE id = :id")
    suspend fun updateEntryTimestampById(id: Long, newTimestamp: Long): Int

    @Query("UPDATE smoking_entries SET trigger_name = :trigger WHERE id = :id")
    suspend fun updateEntryTriggerById(id: Long, trigger: String?): Int

    @Query("DELETE FROM smoking_entries")
    suspend fun clearAllEntries()

    @Transaction
    suspend fun clearAndInsertEntries(entries: List<SmokingEntryEntity>) {
        clearAllEntries()
        if (entries.isNotEmpty()) {
            insertEntries(entries)
        }
    }
}
