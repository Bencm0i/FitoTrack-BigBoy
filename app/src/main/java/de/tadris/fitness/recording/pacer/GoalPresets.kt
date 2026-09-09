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

package de.tadris.fitness.recording.pacer

object GoalPresets {

    val distancesM = listOf(5_000, 10_000, 21_098, 42_195)

    const val MAX_PLAUSIBLE_SPEED = 30.0

    fun toMeters(userDistance: Double, userUnitsPerKilometre: Double): Double {
        require(userUnitsPerKilometre > 0) { "Unit factor must be positive" }
        return userDistance / userUnitsPerKilometre * 1000.0
    }

    fun fromMeters(meters: Double, userUnitsPerKilometre: Double): Double {
        require(userUnitsPerKilometre > 0) { "Unit factor must be positive" }
        return meters / 1000.0 * userUnitsPerKilometre
    }

    fun impliedPaceMinPerKm(distanceM: Int, durationS: Int): Double? {
        if (distanceM <= 0 || durationS <= 0) return null
        return (durationS / 60.0) / (distanceM / 1000.0)
    }

    fun isPlausible(distanceM: Int, durationS: Int): Boolean {
        if (distanceM <= 0 || durationS <= 0) return false
        return distanceM.toDouble() / durationS <= MAX_PLAUSIBLE_SPEED
    }

}
