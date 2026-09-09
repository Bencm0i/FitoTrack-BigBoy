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

data class Goal(
    val distanceM: Double,
    val durationMs: Long,
) {

    init {
        require(distanceM > 0) { "Goal distance must be positive, was $distanceM" }
        require(durationMs > 0) { "Goal duration must be positive, was $durationMs" }
    }

    val speed get() = distanceM / (durationMs / 1000.0)

    fun timeAt(distanceM: Double) = (distanceM / this.distanceM * durationMs).toLong()

    fun distanceAt(activeDurationMs: Long) = activeDurationMs.toDouble() / durationMs * distanceM

    fun requiredSpeed(coveredM: Double, activeDurationMs: Long): Double? {
        val remainingDistance = distanceM - coveredM
        val remainingTime = durationMs - activeDurationMs
        if (remainingDistance <= 0 || remainingTime <= 0) return null
        return remainingDistance / (remainingTime / 1000.0)
    }

}
