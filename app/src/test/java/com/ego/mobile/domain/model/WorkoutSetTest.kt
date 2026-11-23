package com.ego.mobile.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class WorkoutSetTest {
    @Test fun validatesRecordedSetValuesAndCompletion() {
        val checked = WorkoutSet(position = 0, weightKg = null, reps = 12, completed = true)
        assertEquals(12, checked.reps)
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutSet(position = -1, weightKg = null, reps = 12)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutSet(position = 0, weightKg = -0.1, reps = 12)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutSet(position = 0, weightKg = Double.NaN, reps = 12)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutSet(position = 0, weightKg = Double.POSITIVE_INFINITY, reps = 12)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutSet(position = 0, weightKg = null, reps = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutSet(position = 0, weightKg = null, reps = null, completed = true)
        }
    }

    @Test fun onlyFixedPositiveTemplateTargetsInitializeRepetitions() {
        assertEquals(10, "10".initialReps())
        assertNull("8–12".initialReps())
        assertNull("8-12".initialReps())
        assertNull("".initialReps())
        assertNull(null.initialReps())
        assertNull("0".initialReps())
        assertNull("abc".initialReps())
    }
}
