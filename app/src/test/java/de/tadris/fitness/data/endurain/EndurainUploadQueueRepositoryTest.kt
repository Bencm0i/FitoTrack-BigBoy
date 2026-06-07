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

package de.tadris.fitness.data.endurain

import de.tadris.fitness.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Test

class EndurainUploadQueueRepositoryTest {

    @Test
    fun backfillEligibleIdsIncludesAllFinishedWorkoutsWithoutQueueRows() {
        val workouts = listOf(
            workout(id = 1, end = 2_000),
            workout(id = 2, end = 3_000),
        )

        assertEquals(
            listOf(1L, 2L),
            EndurainUploadQueueRepository.eligibleBackfillWorkoutIds(
                workouts = workouts,
                alreadyQueuedWorkoutIds = emptySet(),
            ),
        )
    }

    @Test
    fun backfillEligibleIdsSkipsAlreadyQueuedWorkouts() {
        val workouts = listOf(
            workout(id = 1, end = 2_000),
            workout(id = 2, end = 3_000),
            workout(id = 3, end = 4_000),
        )

        assertEquals(
            listOf(1L, 3L),
            EndurainUploadQueueRepository.eligibleBackfillWorkoutIds(
                workouts = workouts,
                alreadyQueuedWorkoutIds = setOf(2L),
            ),
        )
    }

    @Test
    fun backfillEligibleIdsReturnsEmptyWhenEverythingIsQueued() {
        val workouts = listOf(
            workout(id = 1, end = 2_000),
            workout(id = 2, end = 3_000),
        )

        assertEquals(
            emptyList<Long>(),
            EndurainUploadQueueRepository.eligibleBackfillWorkoutIds(
                workouts = workouts,
                alreadyQueuedWorkoutIds = setOf(1L, 2L),
            ),
        )
    }

    @Test
    fun backfillEligibleIdsSkipsRunningWorkouts() {
        val workouts = listOf(
            workout(id = 1, end = 2_000),
            workout(id = 2, end = -1),
        )

        assertEquals(
            listOf(1L),
            EndurainUploadQueueRepository.eligibleBackfillWorkoutIds(
                workouts = workouts,
                alreadyQueuedWorkoutIds = emptySet(),
            ),
        )
    }

    private fun workout(id: Long, end: Long): Workout =
        Workout(
            id = id,
            uuid = "workout-$id",
            start = 1_000,
            end = end,
            activeDuration = 1_000,
            comment = null,
            distance = 1_000.0,
            repetitions = 0,
            energy = 0.0,
            workoutTypeId = "running",
            intervalSetUsedId = -1,
        )
}
