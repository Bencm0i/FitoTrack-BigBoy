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

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfAbsent(entity: WorkoutSyncQueueEntity): Long

    @Query(
        "SELECT * FROM workout_sync_queue " +
            "WHERE integrationId = :integrationId AND direction = :direction AND workoutId = :workoutId"
    )
    fun findByWorkout(
        integrationId: String,
        direction: WorkoutSyncDirection,
        workoutId: Long,
    ): WorkoutSyncQueueEntity?

    @Query(
        "SELECT * FROM workout_sync_queue " +
            "WHERE integrationId = :integrationId AND direction = :direction AND workoutId = :workoutId"
    )
    fun observeByWorkout(
        integrationId: String,
        direction: WorkoutSyncDirection,
        workoutId: Long,
    ): Flow<WorkoutSyncQueueEntity?>

    @Query(
        "SELECT workout.id FROM workout " +
            "LEFT JOIN workout_sync_queue ON workout_sync_queue.workoutId = workout.id " +
            "AND workout_sync_queue.integrationId = :integrationId " +
            "AND workout_sync_queue.direction = :direction " +
            "WHERE workout.`end` != -1 AND workout_sync_queue.id IS NULL " +
            "AND EXISTS (" +
            "SELECT 1 FROM route_sample WHERE route_sample.workoutId = workout.id LIMIT 1" +
            ") " +
            "ORDER BY workout.start DESC"
    )
    fun findFinishedWorkoutIdsWithoutQueueRows(
        integrationId: String,
        direction: WorkoutSyncDirection,
    ): List<Long>

    @Query(
        "SELECT * FROM workout_sync_queue " +
            "WHERE integrationId = :integrationId AND direction = :direction AND status = :status " +
            "ORDER BY createdAt ASC LIMIT 1"
    )
    fun findNextByStatus(
        integrationId: String,
        direction: WorkoutSyncDirection,
        status: WorkoutSyncStatus,
    ): WorkoutSyncQueueEntity?

    @Query(
        "UPDATE workout_sync_queue SET status = :newStatus, attempts = attempts + 1, " +
            "lastError = NULL, updatedAt = :updatedAt, syncedAt = NULL " +
            "WHERE id = :id AND status = :currentStatus"
    )
    fun markSyncingIfStatus(
        id: Long,
        currentStatus: WorkoutSyncStatus,
        newStatus: WorkoutSyncStatus,
        updatedAt: Long,
    ): Int

    @Query(
        "UPDATE workout_sync_queue SET status = :status, lastError = :lastError, " +
            "remoteId = :remoteId, updatedAt = :updatedAt, syncedAt = :syncedAt " +
            "WHERE id = :id"
    )
    fun updateStatus(
        id: Long,
        status: WorkoutSyncStatus,
        lastError: String?,
        remoteId: String?,
        updatedAt: Long,
        syncedAt: Long?,
    )

    @Query(
        "UPDATE workout_sync_queue SET status = :newStatus, lastError = :lastError, " +
            "updatedAt = :updatedAt, syncedAt = NULL " +
            "WHERE integrationId = :integrationId AND direction = :direction " +
            "AND status = :currentStatus AND updatedAt < :updatedBefore"
    )
    fun updateStaleStatus(
        integrationId: String,
        direction: WorkoutSyncDirection,
        currentStatus: WorkoutSyncStatus,
        newStatus: WorkoutSyncStatus,
        updatedBefore: Long,
        updatedAt: Long,
        lastError: String?,
    ): Int

    @Query(
        "SELECT COUNT(*) FROM workout_sync_queue " +
            "WHERE integrationId = :integrationId AND direction = :direction AND status = :status"
    )
    fun countByStatus(
        integrationId: String,
        direction: WorkoutSyncDirection,
        status: WorkoutSyncStatus,
    ): Int

    @Query(
        "SELECT " +
            "COUNT(CASE WHEN status = 'SYNCED' THEN 1 END) AS uploaded, " +
            "COUNT(CASE WHEN status IN ('PENDING', 'SYNCING') THEN 1 END) AS pendingOrUploading, " +
            "COUNT(CASE WHEN status IN ('FAILED', 'NEEDS_USER_ACTION') THEN 1 END) AS failed, " +
            "COUNT(CASE WHEN status = 'SKIPPED' THEN 1 END) AS skipped " +
            "FROM workout_sync_queue " +
            "WHERE integrationId = :integrationId AND direction = :direction"
    )
    fun observeSummary(
        integrationId: String,
        direction: WorkoutSyncDirection,
    ): Flow<WorkoutSyncQueueSummary>

    @Query(
        "UPDATE workout_sync_queue SET status = :newStatus, lastError = NULL, " +
            "updatedAt = :updatedAt, syncedAt = NULL " +
            "WHERE integrationId = :integrationId AND direction = :direction AND status = :currentStatus"
    )
    fun updateAllByStatus(
        integrationId: String,
        direction: WorkoutSyncDirection,
        currentStatus: WorkoutSyncStatus,
        newStatus: WorkoutSyncStatus,
        updatedAt: Long,
    ): Int
}
