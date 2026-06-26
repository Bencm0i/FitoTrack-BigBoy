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
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.tadris.fitness.Instance
import de.tadris.fitness.data.integration.WorkoutSyncStatus
import de.tadris.fitness.util.WorkoutLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WorkoutSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val integrationId = inputData.getString(KEY_INTEGRATION_ID) ?: return@withContext Result.success()
        val integration = WorkoutIntegrationRegistry.get(integrationId)
            ?: return@withContext Result.success()
        val configuration = integration.loadConfig(applicationContext)
            ?: return@withContext Result.success()
        val database = Instance.getInstance(applicationContext).db
        val queueRepository = WorkoutSyncQueueRepository(database, integrationId)
        val item = queueRepository.claimNextPending() ?: return@withContext Result.success()
        WorkoutLogger.log(
            TAG,
            "Claimed integration=$integrationId queue=${item.id} workout=${item.workoutId} attempt=${item.attempts}"
        )

        try {
            if (database.workoutDao().findById(item.workoutId) == null) {
                queueRepository.markStatus(item.id, WorkoutSyncStatus.SKIPPED, "Workout not found")
                WorkoutLogger.log(TAG, "Skipped integration=$integrationId queue=${item.id}: workout not found")
                scheduleNextIfPending(queueRepository, integrationId)
                return@withContext Result.success()
            }

            when (val syncResult = integration.syncWorkout(applicationContext, item.workoutId, configuration)) {
                is SyncResult.Success -> {
                    queueRepository.markSynced(item.id, syncResult.remoteId)
                    WorkoutLogger.log(TAG, "Synced integration=$integrationId queue=${item.id}")
                    scheduleNextIfPending(queueRepository, integrationId)
                    Result.success()
                }

                is SyncResult.Duplicate -> {
                    queueRepository.markSynced(item.id, syncResult.remoteId)
                    WorkoutLogger.log(TAG, "Marked duplicate as synced integration=$integrationId queue=${item.id}")
                    scheduleNextIfPending(queueRepository, integrationId)
                    Result.success()
                }

                is SyncResult.RetryableFailure -> {
                    queueRepository.markStatus(item.id, WorkoutSyncStatus.PENDING, syncResult.message)
                    WorkoutLogger.log(TAG, "Retryable failure integration=$integrationId queue=${item.id}")
                    Result.retry()
                }

                is SyncResult.PermanentFailure -> {
                    queueRepository.markStatus(item.id, WorkoutSyncStatus.FAILED, syncResult.message)
                    WorkoutLogger.log(TAG, "Permanent failure integration=$integrationId queue=${item.id}")
                    scheduleNextIfPending(queueRepository, integrationId)
                    Result.success()
                }

                is SyncResult.Skipped -> {
                    queueRepository.markStatus(item.id, WorkoutSyncStatus.SKIPPED, syncResult.message)
                    WorkoutLogger.log(TAG, "Skipped integration=$integrationId queue=${item.id}")
                    scheduleNextIfPending(queueRepository, integrationId)
                    Result.success()
                }

                is SyncResult.NeedsUserAction -> {
                    queueRepository.markStatus(item.id, WorkoutSyncStatus.NEEDS_USER_ACTION, syncResult.message)
                    WorkoutLogger.log(TAG, "Needs user action integration=$integrationId queue=${item.id}")
                    scheduleNextIfPending(queueRepository, integrationId)
                    Result.success()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            queueRepository.markStatus(item.id, WorkoutSyncStatus.FAILED, e.message ?: "Sync failed")
            WorkoutLogger.log(TAG, "Permanent exception integration=$integrationId queue=${item.id}: ${e.javaClass.simpleName}")
            scheduleNextIfPending(queueRepository, integrationId)
            Result.success()
        }
    }

    private fun scheduleNextIfPending(
        queueRepository: WorkoutSyncQueueRepository,
        integrationId: String,
    ) {
        if (queueRepository.hasPending()) {
            WorkoutSyncScheduler(applicationContext).scheduleNow(integrationId)
        }
    }

    companion object {
        const val KEY_INTEGRATION_ID = "integrationId"
        private const val TAG = "WorkoutSyncWorker"
    }
}
