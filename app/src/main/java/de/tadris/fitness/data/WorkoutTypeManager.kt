/*
 * Copyright (c) 2023 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.data

import android.content.Context
import android.util.Log
import androidx.annotation.ColorInt
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.util.Icon
import java.util.Collections
import java.util.UUID

class WorkoutTypeManager(val context: Context) {
    private val database = Instance.getInstance(context).db.workoutTypeDao()
    val presets: ArrayList<WorkoutType> = arrayListOf(
        WorkoutType(
            WORKOUT_TYPE_ID_RUNNING,
            context.getString(R.string.workoutTypeRunning),
            5,
            context.resources.getColor(R.color.colorPrimaryRunning),
            Icon.RUNNING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_WALKING,
            context.getString(R.string.workoutTypeWalking),
            5,
            context.resources.getColor(R.color.colorPrimaryRunning),
            Icon.WALKING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_HIKING,
            context.getString(R.string.workoutTypeHiking),
            5,
            context.resources.getColor(R.color.colorPrimaryHiking),
            Icon.HIKING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_CYCLING,
            context.getString(R.string.workoutTypeCycling),
            10,
            context.resources.getColor(R.color.colorPrimaryBicycling),
            Icon.CYCLING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_INLINE_SKATING,
            context.getString(R.string.workoutTypeInlineSkating),
            7,
            context.resources.getColor(R.color.colorPrimarySkating),
            Icon.INLINE_SKATING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_SKATEBOARDING,
            context.getString(R.string.workoutTypeSkateboarding),
            7,
            context.resources.getColor(R.color.colorPrimarySkating),
            Icon.SKATEBOARDING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_ROWING,
            context.getString(R.string.workoutTypeRowing),
            7,
            context.resources.getColor(R.color.colorPrimaryWaterSports),
            Icon.ROWING.name,
            -1, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_SWIMMING,
            context.getString(R.string.workoutTypeSwimming),
            4,
            context.resources.getColor(R.color.colorPrimaryWaterSports),
            Icon.POOL.name,
            8, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_OTHER,
            context.getString(R.string.workoutTypeOther),
            7,
            context.resources.getColor(R.color.colorPrimary),
            Icon.OTHER.name,
            0, RecordingType.GPS.id
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_TREADMILL,
            context.getString(R.string.workoutTypeTreadmill),
            5,
            context.resources.getColor(R.color.colorPrimaryRunning),
            Icon.RUNNING.name,
            -1, RecordingType.INDOOR.id,
            R.plurals.workoutStep
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_ROPE_SKIPPING,
            context.getString(R.string.workoutTypeRopeSkipping),
            3,
            context.resources.getColor(R.color.colorPrimary),
            Icon.ROPE_SKIPPING.name,
            11, RecordingType.INDOOR.id,
            R.plurals.workoutJump
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_TRAMPOLINE_JUMPING,
            context.getString(R.string.workoutTypeTrampolineJumping),
            3,
            context.resources.getColor(R.color.colorPrimary),
            Icon.TRAMPOLINE_JUMPING.name,
            4, RecordingType.INDOOR.id,
            R.plurals.workoutJump
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_PUSH_UPS,
            context.getString(R.string.workoutTypePushUps),
            1,
            context.resources.getColor(R.color.colorPrimary),
            Icon.PUSH_UPS.name,
            6, RecordingType.INDOOR.id,
            R.plurals.workoutPushUp
        ),
        WorkoutType(
            WORKOUT_TYPE_ID_PULL_UPS,
            context.getString(R.string.workoutTypePullUps),
            1,
            context.resources.getColor(R.color.colorPrimary),
            Icon.PULL_UPS.name,
            6, RecordingType.INDOOR.id,
            R.plurals.workoutPullUp
        )
    )

    fun allWorkoutTypes(): List<WorkoutType> {
        return presets + customWorkoutTypes()
    }

    fun customWorkoutTypes(): List<WorkoutType> {
        return database.findAll().asList()
    }

    fun getWorkoutTypeById(id: String): WorkoutType? {
        var retType = allWorkoutTypes().find { workoutType -> workoutType.id == id }

        if (retType == null && WORKOUT_TYPE_ID_OTHER != id) {
            retType = getWorkoutTypeById(WORKOUT_TYPE_ID_OTHER) // Default to 'Other' type
        }

        return retType
    }

    fun getAllTypesSorted(): List<WorkoutType> {
        val list = allWorkoutTypes()
        val db = Instance.getInstance(context).db

        Collections.sort(list) {o1: WorkoutType, o2: WorkoutType ->
            db.getLastWorkoutTimeByType(o2.id).compareTo(db.getLastWorkoutTimeByType(o1.id))
        }

        return list
    }

    fun idExists(id: String): Boolean {
        return allWorkoutTypes().find { workoutType -> workoutType.id == id } != null
    }

    fun customIdExists(id: String): Boolean {
        return customWorkoutTypes().find { workoutType -> workoutType.id == id } != null
    }

    fun createCustomWorkoutType(
        name: String,
        minDistance: Int,
        @ColorInt color: Int,
        icon: String,
        MET: Int,
        recordType: String
    ) {
        var uuid: String
        do {
            uuid = UUID.randomUUID().toString()
        } while (idExists(uuid))
        database.insert(WorkoutType(uuid, name, color, color, icon, MET, recordType))
    }

    fun updateWorkoutType(workoutType: WorkoutType) {
        if (customIdExists(workoutType.id)) {
            database.update(workoutType)
        } else {
            Log.w(LOG_ID, "updateWorkoutType: There exists no WorkoutType with the given id \"${workoutType.id}\" or it is a preset WorkoutType. - Did not update any Tag.")
        }
    }

    companion object {
        const val LOG_ID: String = "WorkoutTypeManager"

        const val WORKOUT_TYPE_ID_OTHER: String = "other"
        const val WORKOUT_TYPE_ID_RUNNING: String = "running"
        const val WORKOUT_TYPE_ID_WALKING: String = "walking"
        const val WORKOUT_TYPE_ID_HIKING: String = "hiking"
        const val WORKOUT_TYPE_ID_CYCLING: String = "cycling"
        const val WORKOUT_TYPE_ID_INLINE_SKATING: String = "inline_skating"
        const val WORKOUT_TYPE_ID_SKATEBOARDING: String = "skateboarding"
        const val WORKOUT_TYPE_ID_ROWING: String = "rowing"
        const val WORKOUT_TYPE_ID_SWIMMING: String = "swimming"
        const val WORKOUT_TYPE_ID_TREADMILL: String = "treadmill"
        const val WORKOUT_TYPE_ID_ROPE_SKIPPING: String = "rope_skipping"
        const val WORKOUT_TYPE_ID_TRAMPOLINE_JUMPING: String = "trampoline_jumping"
        const val WORKOUT_TYPE_ID_PUSH_UPS: String = "push-ups"
        const val WORKOUT_TYPE_ID_PULL_UPS: String = "pull-ups"

    }
}
