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

package de.tadris.fitness.data.integration

import android.content.Context
import de.tadris.fitness.Instance
import de.tadris.fitness.data.Workout
import de.tadris.fitness.util.WorkoutLogger

class WorkoutAutoSyncPlanner(private val context: Context) {

    fun onRecordedWorkoutFinalized(workout: Workout) {
        val database = Instance.getInstance(context).db
        val hasRouteData = database.workoutDao().getAllSamplesOfWorkout(workout.id).isNotEmpty()
        val enqueueContext = WorkoutEnqueueContext(hasRouteData = hasRouteData)
        val settingsRepository = WorkoutIntegrationSettingsRepository(context)

        WorkoutIntegrationRegistry.all().forEach { integration ->
            val settings = settingsRepository.getCommonSettings(integration.id)
            val configuration = settingsRepository.getSyncConfiguration(integration.id)
            if (!shouldAutoEnqueue(settings, configuration, integration)) {
                WorkoutLogger.log(TAG, "Auto enqueue skipped integration=${integration.id} workout=${workout.id}")
                return@forEach
            }
            if (!integration.shouldEnqueue(workout, enqueueContext)) {
                WorkoutLogger.log(TAG, "Auto enqueue rejected integration=${integration.id} workout=${workout.id}")
                return@forEach
            }

            val queueItem = WorkoutSyncQueueRepository(database, integration.id).enqueueWorkout(workout.id)
            WorkoutLogger.log(TAG, "Auto enqueue integration=${integration.id} workout=${workout.id} queue=${queueItem.id}")
            WorkoutSyncScheduler(context).scheduleNow(integration.id)
        }
    }

    companion object {
        private const val TAG = "WorkoutAutoSync"

        internal fun shouldAutoEnqueue(
            settings: CommonIntegrationSettings,
            configuration: IntegrationConfig?,
            integration: WorkoutIntegration,
        ): Boolean =
            settings.enabled &&
                settings.autoSyncEnabled &&
                configuration != null &&
                integration.isConfigured(configuration)
    }
}
