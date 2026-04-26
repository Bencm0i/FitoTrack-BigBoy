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

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.preference.PreferenceManager
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout

object HealthConnectManager {

    const val KEY_ENABLED = "healthConnectEnabled"
    const val KEY_AUTO_EXPORT = "healthConnectAutoExport"
    const val KEY_DETAILED_EXPORT = "healthConnectDetailedExport"
    const val KEY_SYNC_STATUS = "healthConnectSyncStatus"
    const val KEY_LAST_GRANTED_PERMISSIONS = "healthConnectLastGrantedPermissions"

    const val WORK_TAG = "FitoTrackHealthConnectExport"
    const val INPUT_WORKOUT_ID = "workoutId"
    const val INPUT_EXPORT_ALL = "exportAll"
    const val PROGRESS = "progress"

    private const val EXPORT_ALL_WORK_NAME = "FitoTrackHealthConnectExportAll"

    fun getRequiredPermissions(): Set<String> = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class),
        HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getWritePermission(HeartRateRecord::class),
        HealthPermission.getWritePermission(SpeedRecord::class),
        HealthPermission.getWritePermission(ElevationGainedRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
        HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE,
    )

    fun hasCorePermission(grantedPermissions: Set<String>): Boolean =
        HealthPermission.getWritePermission(ExerciseSessionRecord::class) in grantedPermissions

    fun client(context: Context): HealthConnectClient? =
        if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }

    fun sdkStatusMessage(context: Context): String? =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> null
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                context.getString(R.string.healthConnectUpdateRequired)
            else -> context.getString(R.string.healthConnectUnsupported)
        }

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun isDetailedExportEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DETAILED_EXPORT, true)

    @JvmStatic
    fun shouldAutoExport(context: Context): Boolean =
        isEnabled(context) && prefs(context).getBoolean(KEY_AUTO_EXPORT, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun saveGrantedPermissions(context: Context, grantedPermissions: Set<String>) {
        val relevant = grantedPermissions.intersect(getRequiredPermissions())
        prefs(context).edit().putStringSet(KEY_LAST_GRANTED_PERMISSIONS, relevant).apply()
    }

    fun setStatus(context: Context, status: String) {
        prefs(context).edit().putString(KEY_SYNC_STATUS, status).apply()
    }

    fun getStatus(context: Context): String =
        prefs(context).getString(KEY_SYNC_STATUS, "") ?: ""

    @JvmStatic
    fun enqueueWorkout(context: Context, workout: Workout) {
        if (!shouldAutoExport(context)) return

        val request = OneTimeWorkRequestBuilder<HealthConnectExportWorker>()
            .setInputData(workDataOf(INPUT_WORKOUT_ID to workout.id))
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "FitoTrackHealthConnectExport-${workout.id}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun enqueueExportAll(context: Context) {
        val request = OneTimeWorkRequestBuilder<HealthConnectExportWorker>()
            .setInputData(workDataOf(INPUT_EXPORT_ALL to true))
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            EXPORT_ALL_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    private fun prefs(context: Context) =
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
}
