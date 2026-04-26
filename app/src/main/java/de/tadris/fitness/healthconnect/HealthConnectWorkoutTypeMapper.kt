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

internal object HealthConnectWorkoutTypeMapper {

    fun exerciseTypeFor(workoutTypeId: String): Int =
        when (workoutTypeId) {
            WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
            WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
            WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
            WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
            WorkoutTypeManager.WORKOUT_TYPE_ID_INLINE_SKATING,
            WorkoutTypeManager.WORKOUT_TYPE_ID_SKATEBOARDING -> ExerciseSessionRecord.EXERCISE_TYPE_SKATING
            WorkoutTypeManager.WORKOUT_TYPE_ID_ROWING -> ExerciseSessionRecord.EXERCISE_TYPE_ROWING
            WorkoutTypeManager.WORKOUT_TYPE_ID_SWIMMING -> ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER
            WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
            WorkoutTypeManager.WORKOUT_TYPE_ID_ROPE_SKIPPING -> ExerciseSessionRecord.EXERCISE_TYPE_GYMNASTICS
            WorkoutTypeManager.WORKOUT_TYPE_ID_TRAMPOLINE_JUMPING -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
            WorkoutTypeManager.WORKOUT_TYPE_ID_PUSH_UPS,
            WorkoutTypeManager.WORKOUT_TYPE_ID_PULL_UPS -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
            else -> ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
        }
}
