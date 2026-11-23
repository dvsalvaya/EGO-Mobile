package com.ego.mobile.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.ego.mobile.data.local.entity.WorkoutExerciseEntity
import com.ego.mobile.data.local.entity.WorkoutSessionEntity

data class WorkoutSessionWithExercises(
    @Embedded
    val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId",
        entity = WorkoutExerciseEntity::class,
    )
    val exercises: List<ExerciseWithSets> = emptyList(),
)

data class ExerciseWithSets(
    @Embedded val exercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseId")
    val sets: List<com.ego.mobile.data.local.entity.WorkoutSetEntity>,
)
