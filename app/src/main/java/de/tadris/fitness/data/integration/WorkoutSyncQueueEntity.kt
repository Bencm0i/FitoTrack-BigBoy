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

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import de.tadris.fitness.data.Workout

@Entity(
    tableName = "workout_sync_queue",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["integrationId", "direction", "workoutId"], unique = true),
        Index(value = ["integrationId", "status"]),
        Index(value = ["status"]),
        Index(value = ["workoutId"]),
    ],
)
data class WorkoutSyncQueueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val integrationId: String,
    val direction: WorkoutSyncDirection,
    val workoutId: Long,
    val status: WorkoutSyncStatus,
    val attempts: Int,
    val lastError: String?,
    val remoteId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val syncedAt: Long?,
)
