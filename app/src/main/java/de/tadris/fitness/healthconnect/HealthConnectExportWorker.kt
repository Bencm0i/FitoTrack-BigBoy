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
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout

class HealthConnectExportWorker(
    context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!HealthConnectManager.isEnabled(context)) return Result.success()

        val client = HealthConnectManager.client(context) ?: return fail(
            HealthConnectManager.sdkStatusMessage(context)
                ?: context.getString(R.string.healthConnectUnsupported)
        )

        val grantedPermissions = try {
            client.permissionController.getGrantedPermissions()
        } catch (e: Exception) {
            return fail(e.localizedMessage ?: e.javaClass.simpleName)
        }

        HealthConnectManager.saveGrantedPermissions(context, grantedPermissions)
        if (!HealthConnectManager.hasCorePermission(grantedPermissions)) {
            HealthConnectManager.setEnabled(context, false)
            return fail(context.getString(R.string.healthConnectPermissionDenied))
        }

        setStatus(context.getString(R.string.healthConnectExporting))

        return try {
            val workouts = getWorkoutsToExport()
            if (workouts.isEmpty()) {
                setStatus(context.getString(R.string.healthConnectExportFinishedNoData))
                return Result.success()
            }

            val exporter = HealthConnectExporter(context, client, grantedPermissions)
            var exportedWorkouts = 0
            var exportedRecords = 0

            workouts.forEach { workout ->
                val recordCount = exporter.exportWorkout(workout)
                if (recordCount > 0) {
                    exportedWorkouts++
                    exportedRecords += recordCount
                }
            }

            setStatus(context.getString(R.string.healthConnectExportFinished, exportedWorkouts, exportedRecords))
            Result.success()
        } catch (e: Exception) {
            fail(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    private fun getWorkoutsToExport(): List<Workout> {
        val dao = Instance.getInstance(applicationContext).db.workoutDao()
        val exportAll = inputData.getBoolean(HealthConnectManager.INPUT_EXPORT_ALL, false)
        if (exportAll) return dao.getAllWorkoutsHistorically().toList()

        val workoutId = inputData.getLong(HealthConnectManager.INPUT_WORKOUT_ID, -1L)
        return dao.findById(workoutId)?.let { listOf(it) } ?: emptyList()
    }

    private suspend fun setStatus(status: String) {
        HealthConnectManager.setStatus(applicationContext, status)
        setProgress(workDataOf(HealthConnectManager.PROGRESS to status))
    }

    private suspend fun fail(message: String): Result {
        setStatus(applicationContext.getString(R.string.healthConnectExportFailed, message))
        return Result.failure()
    }
}
