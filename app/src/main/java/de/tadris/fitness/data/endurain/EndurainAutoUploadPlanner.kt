/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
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

package de.tadris.fitness.data.endurain

import android.content.Context
import de.tadris.fitness.Instance
import de.tadris.fitness.data.Workout
import de.tadris.fitness.util.WorkoutLogger

class EndurainAutoUploadPlanner(private val context: Context) {

    fun onRecordedWorkoutFinalized(workout: Workout) {
        val settings = EndurainSettingsRepository(context).getSettings()
        if (!shouldAutoEnqueue(settings, hasRouteData = true)) {
            WorkoutLogger.log(TAG, "Auto enqueue skipped for workout=${workout.id}: disabled")
            return
        }

        val database = Instance.getInstance(context).db
        if (!shouldAutoEnqueue(settings, database.workoutDao().getAllSamplesOfWorkout(workout.id).isNotEmpty())) {
            WorkoutLogger.log(TAG, "Auto enqueue skipped for workout=${workout.id}: no route data")
            return
        }

        val queueItem = EndurainUploadQueueRepository(database).enqueueWorkout(workout.id)
        WorkoutLogger.log(TAG, "Auto enqueue workout=${workout.id} queue=${queueItem.id}")
        EndurainUploadScheduler(context).scheduleNow()
    }

    companion object {
        private const val TAG = "EndurainAutoUpload"

        internal fun shouldAutoEnqueue(
            settings: EndurainSettings,
            hasRouteData: Boolean,
        ): Boolean = settings.canAutoUpload && hasRouteData
    }
}
