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
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import de.tadris.fitness.util.WorkoutLogger
import java.util.concurrent.TimeUnit

class WorkoutSyncScheduler(private val context: Context) {

    fun scheduleNow(integrationId: String, force: Boolean = false) {
        val settingsRepository = WorkoutIntegrationSettingsRepository(context)
        val settings = settingsRepository.getCommonSettings(integrationId)
        if (!force && settingsRepository.getSyncConfiguration(integrationId) == null) return

        val networkType = if (settings.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()
        val request = OneTimeWorkRequestBuilder<WorkoutSyncWorker>()
            .setInputData(workDataOf(WorkoutSyncWorker.KEY_INTEGRATION_ID to integrationId))
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(integrationId),
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request,
        )
        WorkoutLogger.log(TAG, "Scheduled workout sync integration=$integrationId network=$networkType force=$force")
    }

    private fun uniqueWorkName(integrationId: String): String = "workout_sync_$integrationId"

    companion object {
        private const val TAG = "WorkoutSyncScheduler"
    }
}
