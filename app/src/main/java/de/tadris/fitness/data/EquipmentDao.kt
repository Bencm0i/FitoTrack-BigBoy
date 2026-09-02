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

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface EquipmentDao {

    @Query("SELECT * FROM equipment WHERE id = :id")
    fun findById(id: String?): Equipment?

    @Query("SELECT * FROM equipment ORDER BY active DESC, name ASC")
    fun findAll(): List<Equipment>

    @Query("SELECT * FROM equipment WHERE typeId = :typeId")
    fun findByType(typeId: String): List<Equipment>

    @Query("SELECT * FROM equipment WHERE active = 1 AND defaultForWorkoutTypeId = :workoutTypeId LIMIT 1")
    fun findDefaultForWorkoutType(workoutTypeId: String): Equipment?

    @Query("SELECT equipment.* FROM equipment JOIN equipment_type ON equipment.typeId = equipment_type.id WHERE equipment.active = 1 AND ',' || equipment_type.correspondingWorkoutTypeIds || ',' LIKE '%,' || :workoutTypeId || ',%' ORDER BY equipment.name")
    fun findUsableFor(workoutTypeId: String): List<Equipment>

    fun findPreselectedFor(workoutTypeId: String): Equipment? =
        findDefaultForWorkoutType(workoutTypeId) ?: findUsableFor(workoutTypeId).singleOrNull()

    @Query("UPDATE equipment SET defaultForWorkoutTypeId = NULL WHERE defaultForWorkoutTypeId = :workoutTypeId AND id != :exceptId")
    fun clearDefaultForWorkoutType(workoutTypeId: String, exceptId: String)

    @Insert
    fun insert(equipment: Equipment)

    @Update
    fun update(equipment: Equipment)

    @Delete
    fun delete(equipment: Equipment)

}
