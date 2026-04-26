/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 */

package de.tadris.fitness.healthconnect

import androidx.health.connect.client.records.ExerciseSessionRecord
import de.tadris.fitness.data.WorkoutTypeManager
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthConnectWorkoutTypeMapperTest {

    @Test
    fun mapsGpsWorkoutTypesToHealthConnectExerciseTypes() {
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            HealthConnectWorkoutTypeMapper.exerciseTypeFor(WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING)
        )
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
            HealthConnectWorkoutTypeMapper.exerciseTypeFor(WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING)
        )
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER,
            HealthConnectWorkoutTypeMapper.exerciseTypeFor(WorkoutTypeManager.WORKOUT_TYPE_ID_SWIMMING)
        )
    }

    @Test
    fun mapsIndoorWorkoutTypesToSpecificExerciseTypes() {
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
            HealthConnectWorkoutTypeMapper.exerciseTypeFor(WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL)
        )
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            HealthConnectWorkoutTypeMapper.exerciseTypeFor(WorkoutTypeManager.WORKOUT_TYPE_ID_PUSH_UPS)
        )
    }

    @Test
    fun fallsBackToOtherWorkoutForUnknownTypes() {
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT,
            HealthConnectWorkoutTypeMapper.exerciseTypeFor("custom-workout")
        )
    }
}
