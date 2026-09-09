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

import kotlin.math.floor

data class GoalPacerConfig(
    val toleranceS: Double = DEFAULT_TOLERANCE_S,
    val releaseToleranceS: Double = toleranceS * RELEASE_RATIO,
    val announcementCooldownMs: Long = 10_000,
    val warmUpMs: Long = 30_000,
    val warmUpM: Double = 100.0,
    val splitDistanceM: Double = 1000.0,
) {

    init {
        require(toleranceS > 0) { "Tolerance must be positive, was $toleranceS" }
        require(releaseToleranceS >= 0 && releaseToleranceS <= toleranceS) {
            "Release tolerance must lie inside the band, was $releaseToleranceS of $toleranceS"
        }
        require(splitDistanceM > 0) { "Split distance must be positive, was $splitDistanceM" }
    }

    companion object {
        const val DEFAULT_TOLERANCE_S = 15.0
        const val RELEASE_RATIO = 0.55
    }

}

class GoalStateMachine(
    private val goal: Goal,
    private val config: GoalPacerConfig = GoalPacerConfig(),
) {

    private var status = GoalStatus.ON_TRACK
    private var announcedStatus = GoalStatus.ON_TRACK
    private var lastAnnouncementMs: Long? = null
    private var splitsReached = 0
    private var primed = false
    private var lastState: GoalState? = null
    private var finalState: GoalState? = null

    fun update(coveredM: Double, activeDurationMs: Long, nowMs: Long): GoalState {
        finalState?.let { return it }

        if (!coveredM.isFinite() || activeDurationMs < 0) {
            return lastState ?: initialState()
        }
        val covered = coveredM.coerceAtLeast(0.0)

        val gapSeconds = (goal.timeAt(covered) - activeDurationMs) / 1000.0
        val gapMeters = covered - goal.distanceAt(activeDurationMs)
        val events = mutableListOf<GoalEvent>()

        val completedSplits = floor(covered / config.splitDistanceM).toInt()
        if (primed) {
            while (completedSplits > splitsReached) {
                splitsReached++
                events += GoalEvent.SplitReached(splitsReached, config.splitDistanceM, gapSeconds)
            }
        } else {
            splitsReached = completedSplits
            primed = true
        }

        status = classify(gapSeconds)

        val outcome = when {
            covered >= goal.distanceM -> GoalOutcome.DISTANCE_REACHED
            activeDurationMs >= goal.durationMs -> GoalOutcome.TIME_ELAPSED
            else -> null
        }

        if (outcome != null) {
            events += when (outcome) {
                GoalOutcome.DISTANCE_REACHED ->
                    GoalEvent.GoalReached((goal.durationMs - activeDurationMs) / 1000.0)

                GoalOutcome.TIME_ELAPSED ->
                    GoalEvent.GoalMissed(goal.distanceM - covered)
            }
        } else if (status != announcedStatus && isWarmedUp(covered, activeDurationMs) && hasCooledDown(nowMs)) {
            events += GoalEvent.StatusChanged(status, gapSeconds)
            announcedStatus = status
            lastAnnouncementMs = nowMs
        }

        val state = GoalState(
            goal = goal,
            gapSeconds = gapSeconds,
            gapMeters = gapMeters,
            requiredSpeed = goal.requiredSpeed(covered, activeDurationMs),
            status = status,
            outcome = outcome,
            events = events,
        )
        lastState = state
        if (outcome != null) {
            finalState = state.copy(events = emptyList())
        }
        return state
    }

    private fun classify(gapSeconds: Double): GoalStatus {
        val enter = config.toleranceS
        val release = config.releaseToleranceS
        return when (status) {
            GoalStatus.ON_TRACK -> when {
                gapSeconds > enter -> GoalStatus.AHEAD
                gapSeconds < -enter -> GoalStatus.BEHIND
                else -> GoalStatus.ON_TRACK
            }

            GoalStatus.AHEAD -> when {
                gapSeconds < -enter -> GoalStatus.BEHIND
                gapSeconds < release -> GoalStatus.ON_TRACK
                else -> GoalStatus.AHEAD
            }

            GoalStatus.BEHIND -> when {
                gapSeconds > enter -> GoalStatus.AHEAD
                gapSeconds > -release -> GoalStatus.ON_TRACK
                else -> GoalStatus.BEHIND
            }
        }
    }

    private fun isWarmedUp(coveredM: Double, activeDurationMs: Long) =
        activeDurationMs >= config.warmUpMs && coveredM >= config.warmUpM

    private fun hasCooledDown(nowMs: Long) =
        lastAnnouncementMs?.let { nowMs - it >= config.announcementCooldownMs } ?: true

    private fun initialState() = GoalState(
        goal = goal,
        gapSeconds = 0.0,
        gapMeters = 0.0,
        requiredSpeed = goal.speed,
        status = GoalStatus.ON_TRACK,
        outcome = null,
    )

}
