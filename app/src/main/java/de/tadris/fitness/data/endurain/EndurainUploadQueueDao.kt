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

@Dao
interface EndurainUploadQueueDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfAbsent(entity: EndurainUploadQueueEntity): Long

    @Query("SELECT * FROM endurain_upload_queue WHERE workoutId = :workoutId")
    fun findByWorkoutId(workoutId: Long): EndurainUploadQueueEntity?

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

    @Query("SELECT COUNT(*) FROM endurain_upload_queue WHERE status = :status")
    fun countByStatus(status: EndurainUploadStatus): Int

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
