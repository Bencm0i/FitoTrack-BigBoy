/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 */

package de.tadris.fitness.healthconnect

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthConnectManagerTest {

    @Test
    fun requiredPermissionsIncludeCoreWorkoutPermissions() {
        val permissions = HealthConnectManager.getRequiredPermissions()

        assertTrue(HealthPermission.getWritePermission(ExerciseSessionRecord::class) in permissions)
        assertTrue(HealthPermission.getWritePermission(DistanceRecord::class) in permissions)
        assertTrue(HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in permissions)
    }

    @Test
    fun corePermissionRequiresExerciseSessionWriteAccess() {
        assertTrue(
            HealthConnectManager.hasCorePermission(
                setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class))
            )
        )
        assertFalse(
            HealthConnectManager.hasCorePermission(
                setOf(HealthPermission.getWritePermission(DistanceRecord::class))
            )
        )
    }
}
