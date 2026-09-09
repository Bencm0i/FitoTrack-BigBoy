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

import de.tadris.fitness.recording.pacer.Goal
import de.tadris.fitness.recording.pacer.GoalResult
import de.tadris.fitness.recording.pacer.goalResultOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalResultTest {

    private val goal = Goal(distanceM = 10_000.0, durationMs = 3_000_000)

    @Test
    fun reachedReportsTimeToSpare() {
        val result = goalResultOf(goal, coveredM = 10_400.0, reachedAtMs = 2_800_000)

        assertTrue(result is GoalResult.Reached)
        assertEquals(200.0, (result as GoalResult.Reached).secondsToSpare, 0.001)
    }

    @Test
    fun reachedExactlyOnTimeHasNoMargin() {
        val result = goalResultOf(goal, coveredM = 10_000.0, reachedAtMs = 3_000_000)

        assertEquals(0.0, (result as GoalResult.Reached).secondsToSpare, 0.001)
    }

    @Test
    fun missedReportsWhatWasLeft() {
        val result = goalResultOf(goal, coveredM = 9_941.0, reachedAtMs = null)

        assertTrue(result is GoalResult.Missed)
        assertEquals(59.0, (result as GoalResult.Missed).remainingM, 0.001)
    }

    @Test
    fun missedShortfallStaysUnderAKilometreWhereItBelongs() {
        val result = goalResultOf(goal, coveredM = 9_500.0, reachedAtMs = null) as GoalResult.Missed
        assertTrue("500 m short must stay below the kilometre threshold", result.remainingM < 1000)
        assertEquals(500.0, result.remainingM, 0.001)
    }

    @Test
    fun stoppingEarlyIsStillAMiss() {
        val result = goalResultOf(goal, coveredM = 2_000.0, reachedAtMs = null)

        assertEquals(8_000.0, (result as GoalResult.Missed).remainingM, 0.001)
    }

    @Test
    fun overshootWithoutAReachedEventNeverGoesNegative() {
        val result = goalResultOf(goal, coveredM = 12_000.0, reachedAtMs = null)

        assertEquals(0.0, (result as GoalResult.Missed).remainingM, 0.001)
    }

}
