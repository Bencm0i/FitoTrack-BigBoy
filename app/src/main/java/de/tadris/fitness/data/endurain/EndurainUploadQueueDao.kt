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

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EndurainUploadQueueDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfAbsent(entity: EndurainUploadQueueEntity): Long

    @Query("SELECT * FROM endurain_upload_queue WHERE workoutId = :workoutId")
    fun findByWorkoutId(workoutId: Long): EndurainUploadQueueEntity?

    @Query("SELECT * FROM endurain_upload_queue WHERE workoutId = :workoutId")
    fun observeByWorkoutId(workoutId: Long): Flow<EndurainUploadQueueEntity?>

    @Query(
        "SELECT workout.id FROM workout " +
            "LEFT JOIN endurain_upload_queue ON endurain_upload_queue.workoutId = workout.id " +
            "WHERE workout.`end` != -1 AND endurain_upload_queue.id IS NULL " +
            "AND EXISTS (" +
            "SELECT 1 FROM route_sample WHERE route_sample.workoutId = workout.id LIMIT 1" +
            ") " +
            "ORDER BY workout.start DESC"
    )
    fun findFinishedWorkoutIdsWithoutQueueRows(): List<Long>

    @Query(
        "SELECT * FROM endurain_upload_queue " +
            "WHERE status = :status ORDER BY createdAt ASC LIMIT 1"
    )
    fun findNextByStatus(status: EndurainUploadStatus): EndurainUploadQueueEntity?

    @Query(
        "UPDATE endurain_upload_queue SET status = :newStatus, attempts = attempts + 1, " +
            "lastError = NULL, updatedAt = :updatedAt, uploadedAt = NULL " +
            "WHERE id = :id AND status = :currentStatus"
    )
    fun markUploadingIfStatus(
        id: Long,
        currentStatus: EndurainUploadStatus,
        newStatus: EndurainUploadStatus,
        updatedAt: Long,
    ): Int

    @Query(
        "UPDATE endurain_upload_queue SET status = :status, lastError = :lastError, " +
            "updatedAt = :updatedAt, uploadedAt = :uploadedAt WHERE id = :id"
    )
    fun updateStatus(
        id: Long,
        status: EndurainUploadStatus,
        lastError: String?,
        updatedAt: Long,
        uploadedAt: Long?,
    )

    @Query(
        "UPDATE endurain_upload_queue SET status = :newStatus, lastError = :lastError, " +
            "updatedAt = :updatedAt, uploadedAt = NULL " +
            "WHERE status = :currentStatus AND updatedAt < :updatedBefore"
    )
    fun updateStaleStatus(
        currentStatus: EndurainUploadStatus,
        newStatus: EndurainUploadStatus,
        updatedBefore: Long,
        updatedAt: Long,
        lastError: String?,
    ): Int

    @Query("SELECT COUNT(*) FROM endurain_upload_queue WHERE status = :status")
    fun countByStatus(status: EndurainUploadStatus): Int

    @Query(
        "SELECT " +
            "COUNT(CASE WHEN status = 'UPLOADED' THEN 1 END) AS uploaded, " +
            "COUNT(CASE WHEN status IN ('PENDING', 'UPLOADING') THEN 1 END) AS pendingOrUploading, " +
            "COUNT(CASE WHEN status = 'FAILED' THEN 1 END) AS failed, " +
            "COUNT(CASE WHEN status = 'SKIPPED' THEN 1 END) AS skipped " +
            "FROM endurain_upload_queue"
    )
    fun observeSummary(): Flow<EndurainUploadQueueSummary>

    @Query(
        "UPDATE endurain_upload_queue SET status = :newStatus, lastError = NULL, " +
            "updatedAt = :updatedAt, uploadedAt = NULL WHERE status = :currentStatus"
    )
    fun updateAllByStatus(
        currentStatus: EndurainUploadStatus,
        newStatus: EndurainUploadStatus,
        updatedAt: Long,
    ): Int
}
