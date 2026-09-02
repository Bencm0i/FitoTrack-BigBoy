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
package de.tadris.fitness.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fasterxml.jackson.annotation.JsonIgnore

/**
 * @property id Unique string ID
 * @property name Display name of the equipment type
 * @property icon Icon id, see [de.tadris.fitness.util.Icon]
 * @property correspondingWorkoutTypeIds Comma-separated workout type IDs this equipment type can be used for
 */
@Entity(tableName = "equipment_type")
data class EquipmentType(
    @PrimaryKey
    val id: String,
    val name: String,
    val icon: String,
    val correspondingWorkoutTypeIds: String,
) {

    @JsonIgnore
    fun getWorkoutTypeIds() = correspondingWorkoutTypeIds.split(",").filter { it.isNotBlank() }

    fun matchesWorkoutType(workoutTypeId: String) = workoutTypeId in getWorkoutTypeIds()

}
