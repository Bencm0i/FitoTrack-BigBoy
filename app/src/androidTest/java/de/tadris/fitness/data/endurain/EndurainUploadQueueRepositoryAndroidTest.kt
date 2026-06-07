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

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.tadris.fitness.data.AppDatabase
import de.tadris.fitness.data.Workout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class EndurainUploadQueueRepositoryAndroidTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: EndurainUploadQueueRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = EndurainUploadQueueRepository(database, clock = { 1_000 })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun backfillQueuesOnlyFinishedWorkoutsWithoutQueueRows() {
        insertWorkout(id = 1, end = 2_000)
        insertWorkout(id = 2, end = 3_000)
        insertWorkout(id = 3, end = -1)
        repository.enqueueWorkout(2)

        assertEquals(1, repository.queueAllUnsyncedFinishedWorkouts())
        assertNotNull(repository.findByWorkoutId(1))
        assertNotNull(repository.findByWorkoutId(2))
        assertEquals(null, repository.findByWorkoutId(3))

        assertEquals(0, repository.queueAllUnsyncedFinishedWorkouts())
    }

    @Test
    fun queueWorkoutForUploadRequeuesOnlyAllowedStatuses() {
        insertWorkout(id = 1)
        insertWorkout(id = 2)
        insertWorkout(id = 3)
        val failed = repository.enqueueWorkout(1)
        val uploaded = repository.enqueueWorkout(2)
        val pending = repository.enqueueWorkout(3)
        repository.markFailed(failed.id, "failed")
        repository.markUploaded(uploaded.id)

        repository.queueWorkoutForUpload(1)
        repository.queueWorkoutForUpload(2)
        repository.queueWorkoutForUpload(3)

        assertEquals(EndurainUploadStatus.PENDING, repository.findByWorkoutId(1)!!.status)
        assertEquals(EndurainUploadStatus.UPLOADED, repository.findByWorkoutId(2)!!.status)
        assertEquals(EndurainUploadStatus.PENDING, repository.findByWorkoutId(3)!!.status)

        repository.queueWorkoutForUpload(2, forceUploaded = true)

        assertEquals(EndurainUploadStatus.PENDING, repository.findByWorkoutId(2)!!.status)
        assertEquals(EndurainUploadStatus.PENDING, repository.findByWorkoutId(pending.workoutId)!!.status)
    }

    @Test
    fun retryAllFailedResetsOnlyFailedRows() {
        insertWorkout(id = 1)
        insertWorkout(id = 2)
        insertWorkout(id = 3)
        val failed = repository.enqueueWorkout(1)
        val uploaded = repository.enqueueWorkout(2)
        val skipped = repository.enqueueWorkout(3)
        repository.markFailed(failed.id, "failed")
        repository.markUploaded(uploaded.id)
        repository.markSkipped(skipped.id, "skipped")

        assertEquals(1, repository.retryAllFailed())

        assertEquals(EndurainUploadStatus.PENDING, repository.findByWorkoutId(1)!!.status)
        assertEquals(EndurainUploadStatus.UPLOADED, repository.findByWorkoutId(2)!!.status)
        assertEquals(EndurainUploadStatus.SKIPPED, repository.findByWorkoutId(3)!!.status)
    }

    @Test
    fun observeSummaryReportsQueueCounts() = runBlocking {
        insertWorkout(id = 1)
        insertWorkout(id = 2)
        insertWorkout(id = 3)
        val failed = repository.enqueueWorkout(1)
        val uploaded = repository.enqueueWorkout(2)
        repository.enqueueWorkout(3)
        repository.markFailed(failed.id, "failed")
        repository.markUploaded(uploaded.id)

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
}
