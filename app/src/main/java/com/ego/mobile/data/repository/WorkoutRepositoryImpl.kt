package com.ego.mobile.data.repository

import com.ego.mobile.data.local.dao.WorkoutDao
import com.ego.mobile.data.local.mapper.toDomain
import com.ego.mobile.data.local.mapper.toEntity
import com.ego.mobile.domain.model.WorkoutExercise
import com.ego.mobile.domain.model.WorkoutSession
import com.ego.mobile.domain.model.WorkoutSessionStatus
import com.ego.mobile.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutRepositoryImpl(
    private val workoutDao: WorkoutDao,
) : WorkoutRepository {

    override fun getActiveSession(): Flow<WorkoutSession?> {
        return workoutDao.getActiveSession().map { it?.toDomain() }
    }

    override suspend fun getActiveSessionSync(): WorkoutSession? {
        return workoutDao.getActiveSessionSync()?.toDomain()
    }

    override fun getCompletedSessions(): Flow<List<WorkoutSession>> {
        return workoutDao.getCompletedSessions().map { list -> list.map { it.toDomain() } }
    }

    override fun getSessionById(sessionId: Long): Flow<WorkoutSession?> {
        return workoutDao.getSessionWithExercises(sessionId).map { it?.toDomain() }
    }

    override suspend fun startSession(title: String, startedAt: Long): Result<WorkoutSession> =
        startPrescribed(title, startedAt, emptyList())

    override suspend fun startPrescribed(title: String, startedAt: Long, exercises: List<WorkoutExercise>) = runCatching {
        workoutDao.start(title, startedAt, exercises.map { it.toEntity() }).toDomain()
    }

    override suspend fun appendSet(exerciseId: Long) = runCatching { workoutDao.appendSet(exerciseId) }
    override suspend fun changeSet(id: Long, change: com.ego.mobile.domain.model.SetChange) = runCatching { workoutDao.changeSet(id, change) }

    override suspend fun pauseSession(sessionId: Long) = runCatching {
        workoutDao.transition(sessionId, WorkoutSessionStatus.PAUSED, System.currentTimeMillis())
    }

    override suspend fun resumeSession(sessionId: Long) = runCatching {
        workoutDao.transition(sessionId, WorkoutSessionStatus.IN_PROGRESS, System.currentTimeMillis())
    }

    override suspend fun completeSession(sessionId: Long, endedAt: Long) = runCatching {
        workoutDao.transition(sessionId, WorkoutSessionStatus.COMPLETED, endedAt)
    }

    override suspend fun cancelSession(sessionId: Long) = runCatching {
        workoutDao.transition(sessionId, WorkoutSessionStatus.CANCELLED, System.currentTimeMillis())
    }

    override suspend fun deleteSession(sessionId: Long): Result<Unit> = runCatching {
        workoutDao.deleteSession(sessionId)
    }

    override suspend fun addExercise(exercise: WorkoutExercise): Result<Long> = runCatching {
        workoutDao.addWithSets(exercise.toEntity())
    }

    override suspend fun updateExercise(exercise: WorkoutExercise): Result<Unit> = runCatching {
        workoutDao.editMetadata(exercise.toEntity())
    }

    override suspend fun removeExercise(exerciseId: Long): Result<Unit> = runCatching {
        workoutDao.removeActiveExercise(exerciseId)
    }
}
