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
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Velocity
import de.tadris.fitness.Instance
import de.tadris.fitness.data.CalculatedValues
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutData
import de.tadris.fitness.data.WorkoutTypeManager
import java.time.Instant
import java.time.ZoneId

class HealthConnectExporter(
    private val context: Context,
    private val healthConnectClient: HealthConnectClient,
    private val grantedPermissions: Set<String>,
) {

    private val workoutDao = Instance.getInstance(context).db.workoutDao()
    private val clientRecordVersion = System.currentTimeMillis()
    private val device = Device(
        type = Device.TYPE_PHONE,
        manufacturer = Build.MANUFACTURER,
        model = Build.MODEL
    )

    suspend fun exportWorkout(workout: Workout): Int {
        if (!HealthConnectManager.hasCorePermission(grantedPermissions)) return 0
        if (workout.end <= workout.start) return 0

        val data = WorkoutData.fromWorkout(workoutDao, workout)
        val records = buildRecords(workout, data)
        if (records.isEmpty()) return 0

        records.chunked(50).forEach { healthConnectClient.insertRecords(it) }
        return records.size
    }

    private fun buildRecords(workout: Workout, data: WorkoutData): List<Record> {
        val start = Instant.ofEpochMilli(workout.start)
        val end = Instant.ofEpochMilli(workout.end)
        val zone = ZoneId.systemDefault().rules
        val startOffset = zone.getOffset(start)
        val endOffset = zone.getOffset(end)
        val records = mutableListOf<Record>()
        val route = buildRoute(workout, data)

        records.add(
            ExerciseSessionRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                metadata = metadata(workout, "session"),
                exerciseType = exerciseTypeFor(workout),
                title = workout.getWorkoutType(context).title,
                notes = workout.comment,
                exerciseRoute = route,
            )
        )

        addDistance(workout, start, end, startOffset, endOffset, records)
        addActiveCalories(workout, start, end, startOffset, endOffset, records)
        addElevation(workout, data, start, end, startOffset, endOffset, records)
        addSteps(workout, start, end, startOffset, endOffset, records)

        if (HealthConnectManager.isDetailedExportEnabled(context)) {
            addHeartRate(workout, data, start, end, startOffset, endOffset, records)
            addSpeed(workout, data, start, end, startOffset, endOffset, records)
        }

        return records
    }

    private fun buildRoute(workout: Workout, data: WorkoutData): ExerciseRoute? {
        if (!HealthConnectManager.isDetailedExportEnabled(context)) return null
        if (HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE !in grantedPermissions) return null

        val start = Instant.ofEpochMilli(workout.start)
        val end = Instant.ofEpochMilli(workout.end)
        val points = data.samples
            .asSequence()
            .filter { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }
            .map {
                ExerciseRoute.Location(
                    time = Instant.ofEpochMilli(it.timestamp),
                    latitude = it.latitude,
                    longitude = it.longitude,
                    altitude = Length.meters(it.elevationMSL),
                )
            }
            .filter { !it.time.isBefore(start) && it.time.isBefore(end) }
            .distinctBy { it.time }
            .sortedBy { it.time }
            .toList()

        return if (points.isNotEmpty()) ExerciseRoute(points) else null
    }

    private fun addDistance(
        workout: Workout,
        start: Instant,
        end: Instant,
        startOffset: java.time.ZoneOffset,
        endOffset: java.time.ZoneOffset,
        records: MutableList<Record>,
    ) {
        if (HealthPermission.getWritePermission(DistanceRecord::class) !in grantedPermissions) return
        if (workout.distance <= 0.0) return

        records.add(
            DistanceRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                distance = Length.meters(workout.distance),
                metadata = metadata(workout, "distance"),
            )
        )
    }

    private fun addActiveCalories(
        workout: Workout,
        start: Instant,
        end: Instant,
        startOffset: java.time.ZoneOffset,
        endOffset: java.time.ZoneOffset,
        records: MutableList<Record>,
    ) {
        if (HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class) !in grantedPermissions) return
        if (workout.energy <= 0.0) return

        records.add(
            ActiveCaloriesBurnedRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                energy = Energy.joules(workout.energy),
                metadata = metadata(workout, "active-calories"),
            )
        )
    }

    private fun addElevation(
        workout: Workout,
        data: WorkoutData,
        start: Instant,
        end: Instant,
        startOffset: java.time.ZoneOffset,
        endOffset: java.time.ZoneOffset,
        records: MutableList<Record>,
    ) {
        if (HealthPermission.getWritePermission(ElevationGainedRecord::class) !in grantedPermissions) return
        if (data.samples.isEmpty()) return

        val ascent = CalculatedValues(data).ascent
        if (ascent <= 0.0) return

        records.add(
            ElevationGainedRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                elevation = Length.meters(ascent),
                metadata = metadata(workout, "elevation"),
            )
        )
    }

    private fun addSteps(
        workout: Workout,
        start: Instant,
        end: Instant,
        startOffset: java.time.ZoneOffset,
        endOffset: java.time.ZoneOffset,
        records: MutableList<Record>,
    ) {
        if (HealthPermission.getWritePermission(StepsRecord::class) !in grantedPermissions) return
        if (workout.repetitions <= 0) return
        if (workout.workoutTypeId != WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL) return

        records.add(
            StepsRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                count = workout.repetitions.toLong(),
                metadata = metadata(workout, "steps"),
            )
        )
    }

    private fun addHeartRate(
        workout: Workout,
        data: WorkoutData,
        start: Instant,
        end: Instant,
        startOffset: java.time.ZoneOffset,
        endOffset: java.time.ZoneOffset,
        records: MutableList<Record>,
    ) {
        if (HealthPermission.getWritePermission(HeartRateRecord::class) !in grantedPermissions) return

        val samples = data.heartRateSamples
            .asSequence()
            .filter { it.heartRate in 20..250 }
            .map { HeartRateRecord.Sample(Instant.ofEpochMilli(it.timestamp), it.heartRate.toLong()) }
            .filter { !it.time.isBefore(start) && it.time.isBefore(end) }
            .distinctBy { it.time }
            .sortedBy { it.time }
            .toList()

        if (samples.isEmpty()) return
        records.add(
            HeartRateRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                samples = samples,
                metadata = metadata(workout, "heart-rate"),
            )
        )
    }

    private fun addSpeed(
        workout: Workout,
        data: WorkoutData,
        start: Instant,
        end: Instant,
        startOffset: java.time.ZoneOffset,
        endOffset: java.time.ZoneOffset,
        records: MutableList<Record>,
    ) {
        if (HealthPermission.getWritePermission(SpeedRecord::class) !in grantedPermissions) return

        val samples = data.samples
            .asSequence()
            .filter { it.speed > 0.0 }
            .map {
                SpeedRecord.Sample(
                    time = Instant.ofEpochMilli(it.timestamp),
                    speed = Velocity.metersPerSecond(it.speed)
                )
            }
            .filter { !it.time.isBefore(start) && it.time.isBefore(end) }
            .distinctBy { it.time }
            .sortedBy { it.time }
            .toList()

        if (samples.isEmpty()) return
        records.add(
            SpeedRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                samples = samples,
                metadata = metadata(workout, "speed"),
            )
        )
    }

    private fun metadata(workout: Workout, recordType: String): Metadata =
        Metadata.activelyRecorded(
            device,
            "fitotrack:${workout.uuid}:$recordType",
            clientRecordVersion
        )

    private fun exerciseTypeFor(workout: Workout): Int =
        when (workout.workoutTypeId) {
            WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
            WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
            WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
            WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
            WorkoutTypeManager.WORKOUT_TYPE_ID_INLINE_SKATING,
            WorkoutTypeManager.WORKOUT_TYPE_ID_SKATEBOARDING -> ExerciseSessionRecord.EXERCISE_TYPE_SKATING
            WorkoutTypeManager.WORKOUT_TYPE_ID_ROWING -> ExerciseSessionRecord.EXERCISE_TYPE_ROWING
            WorkoutTypeManager.WORKOUT_TYPE_ID_SWIMMING -> ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER
            WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
            WorkoutTypeManager.WORKOUT_TYPE_ID_ROPE_SKIPPING -> ExerciseSessionRecord.EXERCISE_TYPE_GYMNASTICS
            WorkoutTypeManager.WORKOUT_TYPE_ID_TRAMPOLINE_JUMPING -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
            WorkoutTypeManager.WORKOUT_TYPE_ID_PUSH_UPS,
            WorkoutTypeManager.WORKOUT_TYPE_ID_PULL_UPS -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
            else -> ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
        }
}
