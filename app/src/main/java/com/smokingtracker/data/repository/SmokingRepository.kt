package com.smokingtracker.data.repository

import android.database.SQLException
import android.util.Log
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.data.local.SmokingDao
import com.smokingtracker.data.local.SmokingEntryEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException

interface SmokingRepository {
    val smokingEntries: Flow<List<SmokingEntryEntity>>
    val nonResistedEntries: Flow<List<SmokingEntryEntity>>
    val nonResistedTimestamps: Flow<List<Long>>
    val resistedEntries: Flow<List<SmokingEntryEntity>>

    suspend fun getAllEntries(): List<SmokingEntryEntity>
    suspend fun getLastSmokedEntry(nowMillis: Long = System.currentTimeMillis()): SmokingEntryEntity?
    suspend fun getEntryCountInRange(startMillis: Long, endMillis: Long, isResisted: Boolean = false): Int

    suspend fun addEntry(timestamp: Long, trigger: String?): Long
    suspend fun addResistedEntry(timestamp: Long, trigger: String?): Long
    suspend fun removeEntryById(id: Long): Boolean
    suspend fun updateEntryTimestampById(id: Long, newTimestamp: Long): Boolean
    suspend fun updateEntryTriggerById(id: Long, trigger: String?): Boolean
    suspend fun clearAndInsertEntries(entities: List<SmokingEntryEntity>): Boolean
    suspend fun insertLegacyEntries(entities: List<SmokingEntryEntity>): Boolean
    suspend fun clearAllEntries(): Boolean

    companion object {
        operator fun invoke(
            smokingDao: SmokingDao,
            ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
            defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
        ): SmokingRepository = RoomSmokingRepository(
            smokingDao = smokingDao,
            ioDispatcher = ioDispatcher,
            defaultDispatcher = defaultDispatcher
        )
    }
}

class RoomSmokingRepository(
    private val smokingDao: SmokingDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : SmokingRepository {

    override val smokingEntries: Flow<List<SmokingEntryEntity>> = smokingDao.getAllEntriesFlow()
        .catchDatabaseError(emptyList())
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    override val nonResistedEntries: Flow<List<SmokingEntryEntity>> = smokingDao.getEntriesByResistedFlow(isResisted = false)
        .catchDatabaseError(emptyList())
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    override val nonResistedTimestamps: Flow<List<Long>> = smokingDao.getNonResistedTimestampsFlow()
        .catchDatabaseError(emptyList())
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    override val resistedEntries: Flow<List<SmokingEntryEntity>> = smokingDao.getEntriesByResistedFlow(isResisted = true)
        .catchDatabaseError(emptyList())
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)

    override suspend fun getAllEntries(): List<SmokingEntryEntity> = safeDbCall(emptyList()) {
        smokingDao.getAllEntriesList()
    }

    override suspend fun getLastSmokedEntry(nowMillis: Long): SmokingEntryEntity? = safeDbCall(null) {
        smokingDao.getLastSmokedEntry(nowMillis)
    }

    override suspend fun getEntryCountInRange(
        startMillis: Long,
        endMillis: Long,
        isResisted: Boolean
    ): Int = safeDbCall(0) {
        val start = minOf(startMillis, endMillis)
        val end = maxOf(startMillis, endMillis)
        smokingDao.getEntryCountInRange(start, end, isResisted)
    }

    override suspend fun addEntry(timestamp: Long, trigger: String?): Long {
        if (timestamp <= 0L) return -1L
        return safeDbCall(-1L) {
            smokingDao.insertEntry(
                SmokingEntryEntity(
                    timestamp = timestamp,
                    trigger = sanitizeTrigger(trigger),
                    isResisted = false
                )
            )
        }
    }

    override suspend fun addResistedEntry(timestamp: Long, trigger: String?): Long {
        if (timestamp <= 0L) return -1L
        return safeDbCall(-1L) {
            smokingDao.insertEntry(
                SmokingEntryEntity(
                    timestamp = timestamp,
                    trigger = sanitizeTrigger(trigger),
                    isResisted = true
                )
            )
        }
    }

    override suspend fun removeEntryById(id: Long): Boolean {
        if (id <= 0L) return false
        return safeDbCall(false) {
            smokingDao.deleteEntryById(id) > 0
        }
    }

    override suspend fun updateEntryTimestampById(id: Long, newTimestamp: Long): Boolean {
        if (id <= 0L || newTimestamp <= 0L) return false
        return safeDbCall(false) {
            smokingDao.updateEntryTimestampById(id, newTimestamp) > 0
        }
    }

    override suspend fun updateEntryTriggerById(id: Long, trigger: String?): Boolean {
        if (id <= 0L) return false
        return safeDbCall(false) {
            smokingDao.updateEntryTriggerById(id, sanitizeTrigger(trigger)) > 0
        }
    }

    override suspend fun clearAndInsertEntries(entities: List<SmokingEntryEntity>): Boolean =
        safeDbCall(false) {
            val sanitized = entities
                .filter { it.timestamp > 0L }
                .map {
                    it.copy(
                        id = 0L,
                        trigger = sanitizeTrigger(it.trigger)
                    )
                }
            smokingDao.clearAndInsertEntries(sanitized)
            true
        }

    override suspend fun insertLegacyEntries(entities: List<SmokingEntryEntity>): Boolean =
        safeDbCall(false) {
            val sanitized = entities
                .filter { it.timestamp > 0L }
                .map {
                    it.copy(
                        id = 0L,
                        trigger = sanitizeTrigger(it.trigger)
                    )
                }
            if (sanitized.isEmpty()) return@safeDbCall true
            val existingTimestamps = smokingDao.getAllEntriesList()
                .map { it.timestamp }
                .toHashSet()
            val toInsert = sanitized.filterNot { it.timestamp in existingTimestamps }
            if (toInsert.isNotEmpty()) {
                smokingDao.insertEntries(toInsert)
            }
            true
        }

    override suspend fun clearAllEntries(): Boolean = safeDbCall(false) {
        smokingDao.clearAllEntries()
        true
    }

    private fun sanitizeTrigger(trigger: String?): String? {
        val normalized = trigger?.let(TriggerItem::normalizeCustomName)?.takeIf { it.isNotEmpty() }
            ?: return null
        return TriggerType.fromKey(normalized)?.key ?: normalized
    }

    private fun <T> Flow<T>.catchDatabaseError(fallback: T): Flow<T> = catch { exception ->
        if (exception is CancellationException) throw exception
        if (exception is SQLException || exception is IOException || exception is IllegalStateException) {
            Log.e(TAG, "Database flow error", exception)
            emit(fallback)
        } else {
            throw exception
        }
    }

    private suspend inline fun <T> safeDbCall(
        fallback: T,
        crossinline block: suspend () -> T
    ): T = withContext(ioDispatcher) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SQLException) {
            Log.e(TAG, "SQLite operation failed", e)
            fallback
        } catch (e: IOException) {
            Log.e(TAG, "Database I/O operation failed", e)
            fallback
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Database state error", e)
            fallback
        }
    }

    companion object {
        private const val TAG = "SmokingRepository"
    }
}
