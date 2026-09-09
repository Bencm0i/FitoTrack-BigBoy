/*
 * Copyright (c) 2026 The FitoTrack contributors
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

import de.tadris.fitness.recording.pacer.GoalPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalPresetsTest {

    private val metric = 1.0
    private val imperial = 0.621371

    @Test
    fun impliedPaceMetric() {
        assertEquals(5.0, GoalPresets.impliedPaceMinPerKm(10_000, 3_000)!!, 0.001)
    }

    @Test
    fun impliedPaceConvertsToMilesCorrectly() {
        val minPerKm = GoalPresets.impliedPaceMinPerKm(10_000, 3_000)!!
        val minPerMile = minPerKm / imperial
        assertEquals(8.0467, minPerMile, 0.001)

        val secondsTotal = 60 * minPerKm / imperial
        assertEquals(8, secondsTotal.toInt() / 60)
        assertEquals(2, secondsTotal.toInt() % 60)
    }

    @Test
    fun impliedPaceIsNullForDegenerateGoals() {
        assertNull(GoalPresets.impliedPaceMinPerKm(0, 3_000))
        assertNull(GoalPresets.impliedPaceMinPerKm(10_000, 0))
        assertNull(GoalPresets.impliedPaceMinPerKm(-1, -1))
    }

    @Test
    fun milesEntryStoresMetres() {
        assertEquals(9977.9, GoalPresets.toMeters(6.2, imperial), 0.5)
        assertEquals(10_000.0, GoalPresets.toMeters(10.0, metric), 0.001)
    }

    @Test
    fun metresConvertBackToUserUnits() {
        assertEquals(6.2137, GoalPresets.fromMeters(10_000.0, imperial), 0.001)
        assertEquals(10.0, GoalPresets.fromMeters(10_000.0, metric), 0.001)
    }

    @Test
    fun unitConversionRoundTrips() {
        for (unit in listOf(metric, imperial)) {
            for (meters in listOf(400.0, 5_000.0, 10_000.0, 42_195.0)) {
                val back = GoalPresets.toMeters(GoalPresets.fromMeters(meters, unit), unit)
                assertEquals(meters, back, 0.001)
            }
        }
    }

    @Test
    fun presetsAreAbsoluteDistancesNotUnitDependent() {
        assertEquals(listOf(5_000, 10_000, 21_098, 42_195), GoalPresets.distancesM)
    }

    @Test
    fun plausibilityRejectsOnlyTypos() {
        assertTrue("a 50 minute 10 K is a normal goal", GoalPresets.isPlausible(10_000, 3_000))
        assertTrue("60 km/h is legitimate when cycling", GoalPresets.isPlausible(1_000, 60))
        assertFalse("100 m/s is not a workout", GoalPresets.isPlausible(1_000, 10))
        assertFalse(GoalPresets.isPlausible(0, 3_000))
        assertFalse(GoalPresets.isPlausible(10_000, 0))
    }

}
