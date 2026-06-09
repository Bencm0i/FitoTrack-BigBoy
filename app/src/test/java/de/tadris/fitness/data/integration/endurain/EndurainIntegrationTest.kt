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

package de.tadris.fitness.data.integration.endurain

import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.integration.WorkoutEnqueueContext
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EndurainIntegrationTest {

    private val integration = EndurainIntegration()

    @Test
    fun workoutWithRouteDataCanBeEnqueued() {
        assertTrue(integration.shouldEnqueue(workout(), enqueueContext(hasRouteData = true)))
    }

    @Test
    fun workoutWithoutRouteDataCannotBeEnqueued() {
        assertFalse(integration.shouldEnqueue(workout(), enqueueContext(hasRouteData = false)))
    }

    private fun enqueueContext(hasRouteData: Boolean): WorkoutEnqueueContext =
        WorkoutEnqueueContext(hasRouteData = hasRouteData)

    private fun workout(): Workout =
        Workout(
            id = 1,
            uuid = "test-workout",
            start = 1_000,
            end = 2_000,
            activeDuration = 1_000,
            distance = 1.0,
            repetitions = 0,
            energy = 0.0,
            workoutTypeId = "",
            intervalSetUsedId = -1,
        )
}
