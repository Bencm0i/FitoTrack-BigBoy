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
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.tadris.fitness.Instance
import de.tadris.fitness.util.WorkoutLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class EndurainUploadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val settingsRepository = EndurainSettingsRepository(applicationContext)
        val configuration = settingsRepository.getUploadConfiguration() ?: return@withContext Result.success()
        val database = Instance.getInstance(applicationContext).db
        val queueRepository = EndurainUploadQueueRepository(database)
        val item = queueRepository.claimNextPending() ?: return@withContext Result.success()
        WorkoutLogger.log(TAG, "Claimed queue=${item.id} workout=${item.workoutId} attempt=${item.attempts}")

        try {
            if (database.workoutDao().findById(item.workoutId) == null) {
                queueRepository.markSkipped(item.id, "Workout not found")
                WorkoutLogger.log(TAG, "Skipped queue=${item.id}: workout not found")
                scheduleNextIfPending(queueRepository)
                return@withContext Result.success()
            }

            val file = EndurainWorkoutExporter().exportWorkout(applicationContext, item.workoutId)
            val uploadResult = EndurainClient().uploadGpx(
                configuration.baseUrl,
                configuration.apiKey,
                file,
            )

            when {
                uploadResult.success -> {
                    queueRepository.markUploaded(item.id)
                    WorkoutLogger.log(TAG, "Uploaded queue=${item.id} status=${uploadResult.httpStatus}")
                    scheduleNextIfPending(queueRepository)
                    Result.success()
                }

                uploadResult.httpStatus == 409 -> {
                    queueRepository.markUploaded(item.id)
                    WorkoutLogger.log(TAG, "Marked duplicate as uploaded queue=${item.id}")
                    scheduleNextIfPending(queueRepository)
                    Result.success()
                }

                EndurainUploadErrorMapper.shouldRetryHttpFailure(uploadResult.httpStatus) -> {
                    queueRepository.markRetry(
                        item.id,
                        EndurainUploadErrorMapper.messageForHttpFailure(
                            uploadResult.httpStatus,
                            uploadResult.message,
                        )
                            .withoutSecret(configuration.apiKey)
                    )
                    WorkoutLogger.log(TAG, "Retryable failure queue=${item.id} status=${uploadResult.httpStatus}")
                    Result.retry()
                }

                else -> {
                    queueRepository.markFailed(
                        item.id,
                        EndurainUploadErrorMapper.messageForHttpFailure(
                            uploadResult.httpStatus,
                            uploadResult.message,
                        ).withoutSecret(configuration.apiKey)
                    )
                    WorkoutLogger.log(TAG, "Permanent failure queue=${item.id} status=${uploadResult.httpStatus}")
                    scheduleNextIfPending(queueRepository)
                    Result.success()
                }
            }
        } catch (e: IOException) {
            queueRepository.markRetry(
                item.id,
                EndurainUploadErrorMapper.messageForNetworkFailure(e.message)
                    .withoutSecret(configuration.apiKey)
            )
            WorkoutLogger.log(TAG, "Network retry queue=${item.id}: ${e.javaClass.simpleName}")
            Result.retry()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            queueRepository.markFailed(
                item.id,
                (e.message ?: "Upload failed").withoutSecret(configuration.apiKey)
            )
            WorkoutLogger.log(TAG, "Permanent exception queue=${item.id}: ${e.javaClass.simpleName}")
            scheduleNextIfPending(queueRepository)
            Result.success()
        }
    }

    private fun scheduleNextIfPending(queueRepository: EndurainUploadQueueRepository) {
        if (queueRepository.hasPending()) {
            EndurainUploadScheduler(applicationContext).scheduleNow()
        }
    }

    private fun String.withoutSecret(secret: String): String {
        if (secret.isBlank()) return this
        return replace(secret, "****")
    }

    companion object {
        private const val TAG = "EndurainWorker"
    }
}
