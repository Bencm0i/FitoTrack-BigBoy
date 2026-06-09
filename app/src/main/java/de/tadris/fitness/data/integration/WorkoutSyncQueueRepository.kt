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

import de.tadris.fitness.data.AppDatabase
import de.tadris.fitness.data.Workout
import kotlinx.coroutines.flow.Flow

data class WorkoutSyncQueueSummary(
    val uploaded: Int,
    val pendingOrUploading: Int,
    val failed: Int,
    val skipped: Int,
)

class WorkoutSyncQueueRepository(
    private val database: AppDatabase,
    private val integrationId: String,
    private val direction: WorkoutSyncDirection = WorkoutSyncDirection.EXPORT,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    private val dao get() = database.workoutSyncQueueDao()

    fun enqueueWorkout(workoutId: Long): WorkoutSyncQueueEntity {
        insertPendingWorkoutIfAbsent(workoutId)
        return dao.findByWorkout(integrationId, direction, workoutId)!!
    }

    fun queueWorkoutForSync(workoutId: Long, forceSynced: Boolean = false): WorkoutSyncQueueEntity =
        database.runInTransaction<WorkoutSyncQueueEntity> {
            val existing = dao.findByWorkout(integrationId, direction, workoutId)
            when {
                existing == null -> enqueueWorkout(workoutId)
                existing.status == WorkoutSyncStatus.FAILED ||
                    existing.status == WorkoutSyncStatus.SKIPPED ||
                    existing.status == WorkoutSyncStatus.NEEDS_USER_ACTION ||
                    (existing.status == WorkoutSyncStatus.SYNCED && forceSynced) -> {
                    markRetry(existing.id, null)
                    dao.findByWorkout(integrationId, direction, workoutId)!!
                }

                else -> existing
            }
        }

    private fun insertPendingWorkoutIfAbsent(workoutId: Long): Long {
        val now = clock()
        return dao.insertIfAbsent(
            WorkoutSyncQueueEntity(
                integrationId = integrationId,
                direction = direction,
                workoutId = workoutId,
                status = WorkoutSyncStatus.PENDING,
                attempts = 0,
                lastError = null,
                remoteId = null,
                createdAt = now,
                updatedAt = now,
                syncedAt = null,
            )
        )
    }

    fun queueAllUnsyncedFinishedWorkouts(
        shouldEnqueue: (Workout, WorkoutEnqueueContext) -> Boolean = { _, _ -> true },
    ): Int = database.runInTransaction<Int> {
        dao.findFinishedWorkoutsWithoutQueueRows(integrationId, direction).count { workout ->
            val hasRouteData = database.workoutDao().getAllSamplesOfWorkout(workout.id).isNotEmpty()
            val enqueueContext = WorkoutEnqueueContext(hasRouteData = hasRouteData)
            shouldEnqueue(workout, enqueueContext) && insertPendingWorkoutIfAbsent(workout.id) != -1L
        }
    }

    fun findByWorkoutId(workoutId: Long): WorkoutSyncQueueEntity? =
        dao.findByWorkout(integrationId, direction, workoutId)

    fun observeByWorkoutId(workoutId: Long): Flow<WorkoutSyncQueueEntity?> =
        dao.observeByWorkout(integrationId, direction, workoutId)

    fun claimNextPending(): WorkoutSyncQueueEntity? = database.runInTransaction<WorkoutSyncQueueEntity?> {
        resetStaleSyncing()
        val pending = dao.findNextByStatus(
            integrationId,
            direction,
            WorkoutSyncStatus.PENDING,
        ) ?: return@runInTransaction null
        val now = clock()
        val claimed = dao.markSyncingIfStatus(
            id = pending.id,
            currentStatus = WorkoutSyncStatus.PENDING,
            newStatus = WorkoutSyncStatus.SYNCING,
            updatedAt = now,
        )
        if (claimed == 1) {
            pending.copy(
                status = WorkoutSyncStatus.SYNCING,
                attempts = pending.attempts + 1,
                lastError = null,
                updatedAt = now,
                syncedAt = null,
            )
        } else {
            null
        }
    }

    fun markSynced(id: Long, remoteId: String? = null) {
        val now = clock()
        dao.updateStatus(
            id = id,
            status = WorkoutSyncStatus.SYNCED,
            lastError = null,
            remoteId = remoteId,
            updatedAt = now,
            syncedAt = now,
        )
    }

    fun markFailed(id: Long, error: String) {
        dao.updateStatus(id, WorkoutSyncStatus.FAILED, error, null, clock(), null)
    }

    fun markNeedsUserAction(id: Long, error: String) {
        dao.updateStatus(id, WorkoutSyncStatus.NEEDS_USER_ACTION, error, null, clock(), null)
    }

    fun markSkipped(id: Long, error: String?) {
        dao.updateStatus(id, WorkoutSyncStatus.SKIPPED, error, null, clock(), null)
    }

    fun markRetry(id: Long, error: String?) {
        dao.updateStatus(id, WorkoutSyncStatus.PENDING, error, null, clock(), null)
    }

    fun retryFailedWorkout(workoutId: Long): Boolean {
        val queueItem = dao.findByWorkout(integrationId, direction, workoutId) ?: return false
        if (queueItem.status != WorkoutSyncStatus.FAILED &&
            queueItem.status != WorkoutSyncStatus.NEEDS_USER_ACTION
        ) {
            return false
        }
        markRetry(queueItem.id, null)
        return true
    }

    fun retryAllFailed(): Int {
        val now = clock()
        val failed = dao.updateAllByStatus(
            integrationId = integrationId,
            direction = direction,
            currentStatus = WorkoutSyncStatus.FAILED,
            newStatus = WorkoutSyncStatus.PENDING,
            updatedAt = now,
        )
        val needsUserAction = dao.updateAllByStatus(
            integrationId = integrationId,
            direction = direction,
            currentStatus = WorkoutSyncStatus.NEEDS_USER_ACTION,
            newStatus = WorkoutSyncStatus.PENDING,
            updatedAt = now,
        )
        return failed + needsUserAction
    }

    fun hasPending(): Boolean =
        dao.countByStatus(integrationId, direction, WorkoutSyncStatus.PENDING) > 0

    fun summary(): WorkoutSyncQueueSummary =
        WorkoutSyncQueueSummary(
            uploaded = dao.countByStatus(integrationId, direction, WorkoutSyncStatus.SYNCED),
            pendingOrUploading = dao.countByStatus(integrationId, direction, WorkoutSyncStatus.PENDING) +
                dao.countByStatus(integrationId, direction, WorkoutSyncStatus.SYNCING),
            failed = dao.countByStatus(integrationId, direction, WorkoutSyncStatus.FAILED) +
                dao.countByStatus(integrationId, direction, WorkoutSyncStatus.NEEDS_USER_ACTION),
            skipped = dao.countByStatus(integrationId, direction, WorkoutSyncStatus.SKIPPED),
        )

    fun observeSummary(): Flow<WorkoutSyncQueueSummary> =
        dao.observeSummary(integrationId, direction)

    private fun resetStaleSyncing(): Int {
        val now = clock()
        return dao.updateStaleStatus(
            integrationId = integrationId,
            direction = direction,
            currentStatus = WorkoutSyncStatus.SYNCING,
            newStatus = WorkoutSyncStatus.PENDING,
            updatedBefore = now - STALE_SYNCING_TIMEOUT_MS,
            updatedAt = now,
            lastError = "Sync interrupted; queued for retry",
        )
    }

    companion object {
        private const val STALE_SYNCING_TIMEOUT_MS = 15 * 60 * 1_000L
    }
}
