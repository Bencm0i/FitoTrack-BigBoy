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

import de.tadris.fitness.data.AppDatabase
import kotlinx.coroutines.flow.Flow

data class EndurainUploadQueueSummary(
    val uploaded: Int,
    val pendingOrUploading: Int,
    val failed: Int,
    val skipped: Int,
)

class EndurainUploadQueueRepository(
    private val database: AppDatabase,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    private val dao get() = database.endurainUploadQueueDao()

    fun enqueueWorkout(workoutId: Long): EndurainUploadQueueEntity {
        insertPendingWorkoutIfAbsent(workoutId)
        return dao.findByWorkoutId(workoutId)!!
    }

    fun queueWorkoutForUpload(workoutId: Long, forceUploaded: Boolean = false): EndurainUploadQueueEntity =
        database.runInTransaction<EndurainUploadQueueEntity> {
            val existing = dao.findByWorkoutId(workoutId)
            when {
                existing == null -> enqueueWorkout(workoutId)
                existing.status == EndurainUploadStatus.FAILED ||
                    existing.status == EndurainUploadStatus.SKIPPED ||
                    (existing.status == EndurainUploadStatus.UPLOADED && forceUploaded) -> {
                    markRetry(existing.id, null)
                    dao.findByWorkoutId(workoutId)!!
                }

                else -> existing
            }
        }

    private fun insertPendingWorkoutIfAbsent(workoutId: Long): Long {
        val now = clock()
        return dao.insertIfAbsent(
            EndurainUploadQueueEntity(
                workoutId = workoutId,
                status = EndurainUploadStatus.PENDING,
                attempts = 0,
                lastError = null,
                createdAt = now,
                updatedAt = now,
                uploadedAt = null,
            )
        )
    }

    fun queueAllUnsyncedFinishedWorkouts(): Int = database.runInTransaction<Int> {
        dao.findFinishedWorkoutIdsWithoutQueueRows().count { workoutId ->
            insertPendingWorkoutIfAbsent(workoutId) != -1L
        }
    }

    fun findByWorkoutId(workoutId: Long): EndurainUploadQueueEntity? =
        dao.findByWorkoutId(workoutId)

    fun observeByWorkoutId(workoutId: Long): Flow<EndurainUploadQueueEntity?> =
        dao.observeByWorkoutId(workoutId)

    fun claimNextPending(): EndurainUploadQueueEntity? = database.runInTransaction<EndurainUploadQueueEntity?> {
        resetStaleUploading()
        val pending = dao.findNextByStatus(EndurainUploadStatus.PENDING) ?: return@runInTransaction null
        val now = clock()
        val claimed = dao.markUploadingIfStatus(
            id = pending.id,
            currentStatus = EndurainUploadStatus.PENDING,
            newStatus = EndurainUploadStatus.UPLOADING,
            updatedAt = now,
        )
        if (claimed == 1) {
            pending.copy(
                status = EndurainUploadStatus.UPLOADING,
                attempts = pending.attempts + 1,
                lastError = null,
                updatedAt = now,
                uploadedAt = null,
            )
        } else {
            null
        }
    }

    fun markUploaded(id: Long) {
        val now = clock()
        dao.updateStatus(id, EndurainUploadStatus.UPLOADED, null, now, now)
    }

    fun markFailed(id: Long, error: String) {
        dao.updateStatus(id, EndurainUploadStatus.FAILED, error, clock(), null)
    }

    fun markSkipped(id: Long, error: String?) {
        dao.updateStatus(id, EndurainUploadStatus.SKIPPED, error, clock(), null)
    }

    fun markRetry(id: Long, error: String?) {
        dao.updateStatus(id, EndurainUploadStatus.PENDING, error, clock(), null)
    }

    fun retryFailedWorkout(workoutId: Long): Boolean {
        val queueItem = dao.findByWorkoutId(workoutId) ?: return false
        if (queueItem.status != EndurainUploadStatus.FAILED) return false
        markRetry(queueItem.id, null)
        return true
    }

    fun retryAllFailed(): Int =
        dao.updateAllByStatus(
            currentStatus = EndurainUploadStatus.FAILED,
            newStatus = EndurainUploadStatus.PENDING,
            updatedAt = clock(),
        )

    fun hasPending(): Boolean =
        dao.countByStatus(EndurainUploadStatus.PENDING) > 0

    fun summary(): EndurainUploadQueueSummary =
        EndurainUploadQueueSummary(
            uploaded = dao.countByStatus(EndurainUploadStatus.UPLOADED),
            pendingOrUploading = dao.countByStatus(EndurainUploadStatus.PENDING) +
                dao.countByStatus(EndurainUploadStatus.UPLOADING),
            failed = dao.countByStatus(EndurainUploadStatus.FAILED),
            skipped = dao.countByStatus(EndurainUploadStatus.SKIPPED),
        )

    fun observeSummary(): Flow<EndurainUploadQueueSummary> =
        dao.observeSummary()

    private fun resetStaleUploading(): Int {
        val now = clock()
        return dao.updateStaleStatus(
            currentStatus = EndurainUploadStatus.UPLOADING,
            newStatus = EndurainUploadStatus.PENDING,
            updatedBefore = now - STALE_UPLOADING_TIMEOUT_MS,
            updatedAt = now,
            lastError = "Upload interrupted; queued for retry",
        )
    }

    companion object {
        private const val STALE_UPLOADING_TIMEOUT_MS = 15 * 60 * 1_000L
    }
}
