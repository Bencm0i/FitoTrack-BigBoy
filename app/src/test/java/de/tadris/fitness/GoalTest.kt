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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GoalTest {

    private val goal = Goal(distanceM = 10_000.0, durationMs = 3_000_000)

    @Test
    fun impliedSpeed() {
        assertEquals(3.333, goal.speed, 0.001)
    }

    @Test
    fun timeAtDistance() {
        assertEquals(1_500_000L, goal.timeAt(5_000.0))
        assertEquals(0L, goal.timeAt(0.0))
        assertEquals(3_300_000L, goal.timeAt(11_000.0))
    }

    @Test
    fun distanceAtTime() {
        assertEquals(5_000.0, goal.distanceAt(1_500_000), 0.001)
        assertEquals(0.0, goal.distanceAt(0), 0.001)
    }

    @Test
    fun requiredSpeedOnSchedule() {
        assertEquals(goal.speed, goal.requiredSpeed(5_000.0, 1_500_000)!!, 0.001)
    }

    @Test
    fun requiredSpeedWhenBehind() {
        assertEquals(3.400, goal.requiredSpeed(4_900.0, 1_500_000)!!, 0.001)
    }

    @Test
    fun requiredSpeedIsNullWhenNothingIsLeftToDistribute() {
        assertNull("time used up", goal.requiredSpeed(4_900.0, 3_000_000))
        assertNull("time overrun", goal.requiredSpeed(4_900.0, 3_600_000))
        assertNull("distance already covered", goal.requiredSpeed(10_000.0, 1_500_000))
    }

    @Test
    fun degenerateGoalsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { Goal(0.0, 3_000_000) }
        assertThrows(IllegalArgumentException::class.java) { Goal(10_000.0, 0) }
        assertThrows(IllegalArgumentException::class.java) { Goal(-1.0, 3_000_000) }
        assertThrows(IllegalArgumentException::class.java) { Goal(10_000.0, -1) }
    }

}
