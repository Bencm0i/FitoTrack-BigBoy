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
package de.tadris.fitness

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.module.kotlin.jsonMapper
import com.fasterxml.jackson.module.kotlin.kotlinModule
import de.tadris.fitness.data.Equipment
import de.tadris.fitness.data.EquipmentType
import de.tadris.fitness.data.backup.model.DataContainer
import org.junit.Assert.assertEquals
import org.junit.Test

class EquipmentBackupSerializationTest {

    private val writerMapper = JsonMapper.builder().build()
    private val readerMapper = jsonMapper {
        addModule(kotlinModule())
        disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
    }

    @Test
    fun equipmentSurvivesBackupRoundTrip() {
        val container = DataContainer(
            intervalSets = emptyList(),
            workoutTypes = emptyList(),
            equipmentTypes = listOf(
                EquipmentType("trail_shoes", "Trail Shoes", "running", "running,hiking"),
            ),
            equipment = listOf(
                Equipment(
                    id = "0b2f1c4e-6d3a-4f7b-9c1e-2a5d8e7f6b31",
                    name = "Karhu Ikoni",
                    typeId = "trail_shoes",
                    durabilityUnit = "distance",
                    durabilityTotal = 800_000.0,
                    durabilityUsedInitial = 100_000.0,
                    notes = "bought used",
                    defaultForWorkoutTypeId = "running",
                    active = true,
                ),
            ),
        )

        val json = writerMapper.writeValueAsString(container)
        val restored = readerMapper.readValue(json, DataContainer::class.java)

        assertEquals(container.equipmentTypes, restored.equipmentTypes)
        assertEquals(container.equipment, restored.equipment)
    }

    @Test
    fun oldBackupWithoutEquipmentStillReadable() {
        val json = """{"intervalSets":[],"workoutTypes":[]}"""
        val restored = readerMapper.readValue(json, DataContainer::class.java)

        assertEquals(emptyList<EquipmentType>(), restored.equipmentTypes)
        assertEquals(emptyList<Equipment>(), restored.equipment)
    }

}
