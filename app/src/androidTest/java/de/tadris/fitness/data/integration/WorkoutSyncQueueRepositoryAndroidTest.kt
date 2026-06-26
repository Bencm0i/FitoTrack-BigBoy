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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.tadris.fitness.data.AppDatabase
import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.integration.endurain.EndurainIntegration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class WorkoutSyncQueueRepositoryAndroidTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutSyncQueueRepository
    private var now = 1_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        now = 1_000L
        repository = WorkoutSyncQueueRepository(
            database = database,
            integrationId = EndurainIntegration.ID,
            clock = { now },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun backfillQueuesFinishedWorkoutsWithoutQueueRows() {
        insertWorkout(id = 1, end = 2_000)
        insertWorkout(id = 2, end = 3_000)
        insertWorkout(id = 3, end = -1)
        insertWorkout(id = 4, end = 4_000)
        insertRouteSample(workoutId = 2)
        insertRouteSample(workoutId = 3)
        insertRouteSample(workoutId = 4)
        repository.enqueueWorkout(2)

        assertEquals(2, repository.queueAllUnsyncedFinishedWorkouts())
        assertNotNull(repository.findByWorkoutId(1))
        assertNotNull(repository.findByWorkoutId(2))
        assertNull(repository.findByWorkoutId(3))
        assertNotNull(repository.findByWorkoutId(4))

        assertEquals(0, repository.queueAllUnsyncedFinishedWorkouts())
    }

    @Test
    fun backfillUsesIntegrationEligibility() {
        insertWorkout(id = 1, end = 2_000)
        insertWorkout(id = 2, end = 3_000)
        insertRouteSample(workoutId = 2)

        val queued = repository.queueAllUnsyncedFinishedWorkouts(
            shouldEnqueue = EndurainIntegration()::shouldEnqueue,
        )

        assertEquals(1, queued)
        assertNull(repository.findByWorkoutId(1))
        assertNotNull(repository.findByWorkoutId(2))
    }

    @Test
    fun claimNextPendingRetriesStaleSyncingRows() {
        insertWorkout(id = 1)
        insertRouteSample(workoutId = 1)
        val queued = repository.enqueueWorkout(1)

        val claimed = repository.claimNextPending()
        assertEquals(queued.id, claimed!!.id)
        assertEquals(WorkoutSyncStatus.SYNCING, claimed.status)
        assertEquals(1, claimed.attempts)
        assertNull(repository.claimNextPending())

        now += 16 * 60 * 1_000L

        val reclaimed = repository.claimNextPending()
        assertEquals(queued.id, reclaimed!!.id)
        assertEquals(WorkoutSyncStatus.SYNCING, reclaimed.status)
        assertEquals(2, reclaimed.attempts)
        assertNull(reclaimed.lastError)
    }

    @Test
    fun queueWorkoutForSyncRequeuesOnlyAllowedStatuses() {
        insertWorkout(id = 1)
        insertWorkout(id = 2)
        insertWorkout(id = 3)
        val failed = repository.enqueueWorkout(1)
        val synced = repository.enqueueWorkout(2)
        val pending = repository.enqueueWorkout(3)
        repository.markStatus(failed.id, WorkoutSyncStatus.FAILED, "failed")
        repository.markSynced(synced.id)

        repository.queueWorkoutForSync(1)
        repository.queueWorkoutForSync(2)
        repository.queueWorkoutForSync(3)

        assertEquals(WorkoutSyncStatus.PENDING, repository.findByWorkoutId(1)!!.status)
        assertEquals(WorkoutSyncStatus.SYNCED, repository.findByWorkoutId(2)!!.status)
        assertEquals(WorkoutSyncStatus.PENDING, repository.findByWorkoutId(3)!!.status)

        repository.queueWorkoutForSync(2, forceSynced = true)

        assertEquals(WorkoutSyncStatus.PENDING, repository.findByWorkoutId(2)!!.status)
        assertEquals(WorkoutSyncStatus.PENDING, repository.findByWorkoutId(pending.workoutId)!!.status)
    }

    @Test
    fun retryAllFailedResetsOnlyFailedRows() {
        insertWorkout(id = 1)
        insertWorkout(id = 2)
        insertWorkout(id = 3)
        val failed = repository.enqueueWorkout(1)
        val synced = repository.enqueueWorkout(2)
        val skipped = repository.enqueueWorkout(3)
        repository.markStatus(failed.id, WorkoutSyncStatus.FAILED, "failed")
        repository.markSynced(synced.id)
        repository.markStatus(skipped.id, WorkoutSyncStatus.SKIPPED, "skipped")

        assertEquals(1, repository.retryAllFailed())

        assertEquals(WorkoutSyncStatus.PENDING, repository.findByWorkoutId(1)!!.status)
        assertEquals(WorkoutSyncStatus.SYNCED, repository.findByWorkoutId(2)!!.status)
        assertEquals(WorkoutSyncStatus.SKIPPED, repository.findByWorkoutId(3)!!.status)
    }

    @Test
    fun observeSummaryReportsQueueCounts() = runBlocking {
        insertWorkout(id = 1)
        insertWorkout(id = 2)
        insertWorkout(id = 3)
        val failed = repository.enqueueWorkout(1)
        val synced = repository.enqueueWorkout(2)
        repository.enqueueWorkout(3)
        repository.markStatus(failed.id, WorkoutSyncStatus.FAILED, "failed")
        repository.markSynced(synced.id)

        val summary = repository.observeSummary().first()

        assertEquals(1, summary.uploaded)
        assertEquals(1, summary.pendingOrUploading)
        assertEquals(1, summary.failed)
        assertEquals(0, summary.skipped)
    }

    private fun insertWorkout(id: Long, end: Long = 2_000) {
        database.workoutDao().insertWorkout(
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
        )
    }

    private fun insertRouteSample(workoutId: Long) {
        database.workoutDao().insertSample(
            RouteSample(
                workoutId = workoutId,
                id = workoutId * 100,
                timestamp = 1_000,
                relativeTime = 0,
                latitude = 52.0,
                longitude = 21.0,
                elevation = 100.0,
                elevationMSL = 100.0,
                speed = 2.0,
                pressure = -1f,
            )
        )
    }
}
