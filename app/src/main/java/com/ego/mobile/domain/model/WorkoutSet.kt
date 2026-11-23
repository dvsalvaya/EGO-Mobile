package com.ego.mobile.domain.model

data class WorkoutSet(
    val id: Long = 0,
    val position: Int,
    val weightKg: Double?,
    val reps: Int?,
    val completed: Boolean = false,
) {
    init {
        require(position >= 0)
        require(weightKg == null || (weightKg.isFinite() && weightKg >= 0))
        require(reps == null || reps > 0)
        require(!completed || reps != null)
    }
}

fun String?.initialReps(): Int? = this?.trim()?.toIntOrNull()?.takeIf { it > 0 }

sealed interface SetChange {
    data class Weight(val kg: Double?) : SetChange
    data class Repetitions(val count: Int?) : SetChange
    data class Check(val completed: Boolean) : SetChange
    data object Remove : SetChange
}
