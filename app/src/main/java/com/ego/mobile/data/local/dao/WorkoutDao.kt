package com.ego.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ego.mobile.data.local.entity.WorkoutExerciseEntity
import com.ego.mobile.data.local.entity.WorkoutSessionEntity
import com.ego.mobile.data.local.relation.WorkoutSessionWithExercises
import kotlinx.coroutines.flow.Flow
import com.ego.mobile.data.local.entity.WorkoutSetEntity
import com.ego.mobile.domain.model.SetChange
import com.ego.mobile.domain.model.initialReps
import com.ego.mobile.domain.model.WorkoutSessionStatus
import com.ego.mobile.data.local.mapper.toDomain
import com.ego.mobile.data.local.mapper.toEntity

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(row: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Transaction
    suspend fun start(title: String, timestamp: Long, exercises: List<WorkoutExerciseEntity>): WorkoutSessionWithExercises {
        getActiveSessionSync()?.let { return it }
        require(title.isNotBlank())
        val id = insertSession(WorkoutSessionEntity(title = title.trim(), startedAt = timestamp, status = "IN_PROGRESS"))
        exercises.forEach { addWithSets(it.copy(sessionId = id)) }
        return checkNotNull(getSessionWithExercisesSync(id))
    }

    @Transaction
    suspend fun transition(id: Long, status: WorkoutSessionStatus, timestamp: Long) {
        val session = checkNotNull(getSessionWithExercisesSync(id))
        if (status == WorkoutSessionStatus.COMPLETED) {
            if (session.session.status == status.name) return
            require(session.exercises.any { e -> e.sets.any { it.completed } }) { "Conclua pelo menos uma série." }
        }
        updateSession(session.session.toDomain().transitionTo(status, timestamp).toEntity())
    }

    @Transaction
    suspend fun addWithSets(exercise: WorkoutExerciseEntity): Long {
        require(getActiveSessionSync()?.session?.id == exercise.sessionId)
        val id = insertExercise(exercise)
        insertSets(List(exercise.setsCount) { position ->
            WorkoutSetEntity(exerciseId = id, position = position, weightKg = exercise.weightKg, reps = exercise.reps.initialReps())
        })
        return id
    }

    @Transaction
    suspend fun appendSet(exerciseId: Long) {
        val item = checkNotNull(getActiveSessionSync()?.exercises?.find { it.exercise.id == exerciseId })
        val last = item.sets.maxByOrNull { it.position }
        val row = last?.copy(id = 0, position = last.position + 1, completed = false)
            ?: WorkoutSetEntity(exerciseId = exerciseId, position = 0, weightKg = item.exercise.weightKg, reps = item.exercise.reps.initialReps())
        insertSets(listOf(row))
    }

    @Transaction
    suspend fun changeSet(id: Long, change: SetChange) {
        val row = checkNotNull(getActiveSessionSync()?.exercises?.flatMap { it.sets }?.find { it.id == id })
        when (change) {
            is SetChange.Weight -> {
                require(change.kg == null || (change.kg.isFinite() && change.kg >= 0))
                updateSet(row.copy(weightKg = change.kg))
            }
            is SetChange.Repetitions -> {
                require(change.count == null || change.count >= 0)
                val reps = change.count?.takeIf { it > 0 }
                updateSet(row.copy(reps = reps, completed = row.completed && reps != null))
            }
            is SetChange.Check -> {
                require(!change.completed || row.reps != null)
                updateSet(row.copy(completed = change.completed))
            }
            SetChange.Remove -> deleteSet(id)
        }
    }

    @Transaction
    suspend fun editMetadata(exercise: WorkoutExerciseEntity) {
        val current = checkNotNull(getActiveSessionSync()?.exercises?.find { it.exercise.id == exercise.id })
        updateExercise(current.exercise.copy(name = exercise.name, notes = exercise.notes))
    }

    @Transaction
    suspend fun removeActiveExercise(id: Long) {
        require(getActiveSessionSync()?.exercises?.any { it.exercise.id == id } == true)
        deleteExercise(id)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): WorkoutSessionEntity?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status IN ('IN_PROGRESS', 'PAUSED') ORDER BY startedAt DESC LIMIT 1")
    fun getActiveSession(): Flow<WorkoutSessionWithExercises?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status IN ('IN_PROGRESS', 'PAUSED') ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSessionSync(): WorkoutSessionWithExercises?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    fun getSessionWithExercises(sessionId: Long): Flow<WorkoutSessionWithExercises?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionWithExercisesSync(sessionId: Long): WorkoutSessionWithExercises?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC")
    fun getCompletedSessions(): Flow<List<WorkoutSessionWithExercises>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: WorkoutExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: WorkoutExerciseEntity)

    @Query("DELETE FROM workout_exercises WHERE id = :exerciseId")
    suspend fun deleteExercise(exerciseId: Long)

    @Query("SELECT * FROM workout_exercises WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    fun getExercisesBySessionId(sessionId: Long): Flow<List<WorkoutExerciseEntity>>

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)
}
