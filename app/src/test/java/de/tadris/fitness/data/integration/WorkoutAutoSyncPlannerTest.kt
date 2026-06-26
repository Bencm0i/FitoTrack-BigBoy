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

package de.tadris.fitness.data.integration

import android.content.Context
import de.tadris.fitness.data.Workout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutAutoSyncPlannerTest {

    @Test
    fun enabledAutoSyncWithConfiguredIntegrationEnqueues() {
        assertTrue(
            WorkoutAutoSyncPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoSyncEnabled = true),
                configuration = TestIntegrationConfig,
                integration = configuredIntegration,
            )
        )
    }

    @Test
    fun disabledSettingsDoNotEnqueue() {
        assertFalse(
            WorkoutAutoSyncPlanner.shouldAutoEnqueue(
                settings = settings(enabled = false, autoSyncEnabled = true),
                configuration = TestIntegrationConfig,
                integration = configuredIntegration,
            )
        )
    }

    @Test
    fun disabledAutoSyncDoesNotEnqueue() {
        assertFalse(
            WorkoutAutoSyncPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoSyncEnabled = false),
                configuration = TestIntegrationConfig,
                integration = configuredIntegration,
            )
        )
    }

    @Test
    fun missingConfigurationDoesNotEnqueue() {
        assertFalse(
            WorkoutAutoSyncPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoSyncEnabled = true),
                configuration = null,
                integration = configuredIntegration,
            )
        )
    }

    @Test
    fun invalidConfigurationDoesNotEnqueue() {
        assertFalse(
            WorkoutAutoSyncPlanner.shouldAutoEnqueue(
                settings = settings(enabled = true, autoSyncEnabled = true),
                configuration = TestIntegrationConfig,
                integration = unconfiguredIntegration,
            )
        )
    }

    private fun settings(
        enabled: Boolean,
        autoSyncEnabled: Boolean,
    ): CommonIntegrationSettings =
        CommonIntegrationSettings(
            enabled = enabled,
            autoSyncEnabled = autoSyncEnabled,
            wifiOnly = true,
        )

    private val configuredIntegration = testIntegration(isConfigured = true)
    private val unconfiguredIntegration = testIntegration(isConfigured = false)

    private fun testIntegration(isConfigured: Boolean): WorkoutIntegration =
        object : WorkoutIntegration {
            override val id: String = "test"

            override fun isConfigured(config: IntegrationConfig): Boolean = isConfigured

            override fun shouldEnqueue(workout: Workout, context: WorkoutEnqueueContext): Boolean = true

            override fun loadConfig(context: Context): IntegrationConfig? = TestIntegrationConfig

            override fun loadCommonSettings(context: Context): CommonIntegrationSettings =
                CommonIntegrationSettings(enabled = false, autoSyncEnabled = false, wifiOnly = true)

            override suspend fun syncWorkout(
                context: Context,
                workoutId: Long,
                config: IntegrationConfig,
            ): SyncResult = SyncResult.Success()
        }

    private object TestIntegrationConfig : IntegrationConfig {
        override val integrationId: String = "test"
    }
}
