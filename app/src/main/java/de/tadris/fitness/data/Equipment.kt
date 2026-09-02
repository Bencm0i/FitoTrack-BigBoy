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

import android.content.Context
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fasterxml.jackson.annotation.JsonIgnore
import de.tadris.fitness.R

/**
 * A piece of equipment owned by the user, e.g. a specific pair of running shoes.
 *
 * @property id Unique ID
 * @property name User-given name
 * @property typeId ID of the [EquipmentType]
 * @property durabilityUnit How usage is measured, see [DurabilityUnit]
 * @property durabilityTotal Expected total lifespan in the durability unit (meters, ms or repetitions), null if unknown
 * @property durabilityUsedInitial Usage before tracking started, in the durability unit
 * @property notes User defined notes
 * @property defaultForWorkoutTypeId Workout type this equipment is preselected for, null if none
 * @property active Whether this equipment is still in use (false = retired)
 */
@Entity(tableName = "equipment")
data class Equipment(
    @PrimaryKey
    val id: String,
    val name: String,
    val typeId: String,
    val durabilityUnit: String,
    val durabilityTotal: Double?,
    val durabilityUsedInitial: Double = 0.0,
    val notes: String? = null,
    val defaultForWorkoutTypeId: String? = null,
    val active: Boolean = true,
) {

    @get:JsonIgnore
    val durabilityUnitDecoded get() = DurabilityUnit.findById(durabilityUnit)

    /**
     * Warning text if [workout] pushed the total [usage] past 90% or 100% of the expected lifespan, else null
     */
    fun wearMessage(context: Context, usage: Double, workout: Workout): String? {
        val total = durabilityTotal
        if (!active || total == null) return null
        val before = usage - durabilityUnitDecoded.usageOf(workout)
        val warnAt = total * 0.9
        return when {
            before < total && usage >= total -> context.getString(R.string.equipmentLifespanReached, name)
            before < warnAt && usage >= warnAt -> context.getString(R.string.equipmentLifespanWarning, name)
            else -> null
        }
    }

}

enum class DurabilityUnit(val id: String) {
    DISTANCE("distance"),
    DURATION("duration"),
    REPETITIONS("repetitions");

    fun usageOf(workout: Workout): Double = when (this) {
        DISTANCE -> workout.distance
        DURATION -> workout.activeDuration.toDouble()
        REPETITIONS -> workout.repetitions.toDouble()
    }

    companion object {
        fun findById(id: String) = entries.firstOrNull { it.id == id } ?: DISTANCE
    }
}
