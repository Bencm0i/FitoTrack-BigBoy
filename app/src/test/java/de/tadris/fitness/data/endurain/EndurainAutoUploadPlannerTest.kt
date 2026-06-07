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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EndurainAutoUploadPlannerTest {

    @Test
    fun enabledAutoUploadWithRouteDataEnqueues() {
        assertTrue(
            EndurainAutoUploadPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoUploadEnabled = true),
                hasRouteData = true,
            )
        )
    }

    @Test
    fun disabledSettingsDoNotEnqueue() {
        assertFalse(
            EndurainAutoUploadPlanner.shouldAutoEnqueue(
                settings = settings(enabled = false, autoUploadEnabled = true),
                hasRouteData = true,
            )
        )
    }

    @Test
    fun disabledAutoUploadDoesNotEnqueue() {
        assertFalse(
            EndurainAutoUploadPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoUploadEnabled = false),
                hasRouteData = true,
            )
        )
    }

    @Test
    fun workoutWithoutRouteDataDoesNotEnqueue() {
        assertFalse(
            EndurainAutoUploadPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoUploadEnabled = true),
                hasRouteData = false,
            )
        )
    }

    private fun settings(
        enabled: Boolean,
        autoUploadEnabled: Boolean,
    ) = EndurainSettings(
        enabled = enabled,
        baseUrl = "https://endurain.example.com",
        apiKeyConfigured = true,
        autoUploadEnabled = autoUploadEnabled,
        wifiOnly = true,
    )
}
