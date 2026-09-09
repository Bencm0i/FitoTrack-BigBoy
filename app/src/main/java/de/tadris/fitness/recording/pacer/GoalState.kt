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

enum class GoalStatus {
    AHEAD,
    ON_TRACK,
    BEHIND,
}

enum class GoalOutcome {
    DISTANCE_REACHED,

    TIME_ELAPSED,
}

sealed interface GoalEvent {

    data class StatusChanged(val status: GoalStatus, val gapSeconds: Double) : GoalEvent

    data class SplitReached(
        val index: Int,
        val splitDistanceM: Double,
        val gapSeconds: Double,
    ) : GoalEvent

    data class GoalReached(val secondsToSpare: Double) : GoalEvent

    data class GoalMissed(val remainingM: Double) : GoalEvent

}

data class GoalState(
    val goal: Goal,
    val gapSeconds: Double,
    val gapMeters: Double,
    val requiredSpeed: Double?,
    val status: GoalStatus,
    val outcome: GoalOutcome?,
    val events: List<GoalEvent> = emptyList(),
) {

    val isFinished get() = outcome != null

}

sealed interface GoalResult {

    data class Reached(val secondsToSpare: Double) : GoalResult

    data class Missed(val remainingM: Double) : GoalResult

}

fun goalResultOf(goal: Goal, coveredM: Double, reachedAtMs: Long?): GoalResult =
    if (reachedAtMs != null) {
        GoalResult.Reached((goal.durationMs - reachedAtMs) / 1000.0)
    } else {
        GoalResult.Missed((goal.distanceM - coveredM).coerceAtLeast(0.0))
    }
