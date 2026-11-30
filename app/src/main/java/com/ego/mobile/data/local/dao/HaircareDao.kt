package com.ego.mobile.data.local.dao

import androidx.room.Embedded
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ego.mobile.data.local.entity.HaircareOccurrenceEntity
import com.ego.mobile.data.local.entity.HaircareRoutineEntity
import kotlinx.coroutines.flow.Flow

data class HaircareHistoryOccurrenceEntity(
    @Embedded val occurrence: HaircareOccurrenceEntity,
    val supersededAt: Long?,
)

@Dao
interface HaircareDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: HaircareRoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: HaircareRoutineEntity)

    @Query("SELECT * FROM haircare_routines ORDER BY id DESC LIMIT 1")
    fun getActiveRoutine(): Flow<HaircareRoutineEntity?>

    @Query("SELECT * FROM haircare_routines WHERE id = :routineId")
    suspend fun getRoutineById(routineId: Long): HaircareRoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOccurrence(occurrence: HaircareOccurrenceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOccurrences(occurrences: List<HaircareOccurrenceEntity>): List<Long>

    @Transaction
    suspend fun insertRoutineWithOccurrences(
        routine: HaircareRoutineEntity,
        occurrences: List<HaircareOccurrenceEntity>,
    ): Long {
        val routineId = insertRoutine(routine)
        insertOccurrences(occurrences.map { it.copy(routineId = routineId) })
        return routineId
    }

    @Update
    suspend fun updateOccurrence(occurrence: HaircareOccurrenceEntity)

    @Query("SELECT * FROM haircare_occurrences WHERE id = :occurrenceId")
    suspend fun getOccurrenceById(occurrenceId: Long): HaircareOccurrenceEntity?

    @Query("SELECT * FROM haircare_occurrences WHERE routineId = :routineId ORDER BY orderIndex ASC, scheduledDate ASC")
    fun observeOccurrencesForRoutine(routineId: Long): Flow<List<HaircareOccurrenceEntity>>

    @Query("SELECT * FROM haircare_occurrences WHERE routineId = :routineId AND (status = 'PENDING' OR status = 'RESCHEDULED') ORDER BY scheduledDate ASC, orderIndex ASC LIMIT 1")
    fun observeNextPendingOccurrence(routineId: Long): Flow<HaircareOccurrenceEntity?>

    @Query("""SELECT o.*, (SELECT r.createdAt FROM haircare_routines r
        WHERE r.id > o.routineId ORDER BY r.id LIMIT 1) AS supersededAt
        FROM haircare_occurrences o ORDER BY o.id""")
    fun observeAllOccurrences(): Flow<List<HaircareHistoryOccurrenceEntity>>

    @Query("SELECT * FROM haircare_occurrences WHERE status = 'COMPLETED' ORDER BY executedAt DESC")
    fun observeCompletedOccurrences(): Flow<List<HaircareOccurrenceEntity>>

    @Query("SELECT * FROM haircare_occurrences WHERE routineId = (SELECT MAX(id) FROM haircare_routines) AND scheduledDate = :date ORDER BY orderIndex, id")
    suspend fun readDay(date: String): List<HaircareOccurrenceEntity>

    @Query("DELETE FROM haircare_routines WHERE id = :routineId")
    suspend fun deleteRoutine(routineId: Long)
}
