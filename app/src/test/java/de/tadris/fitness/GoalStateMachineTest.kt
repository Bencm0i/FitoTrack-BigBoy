/*
 * Copyright (c) 2026 The FitoTrack contributors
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

package de.tadris.fitness

import de.tadris.fitness.recording.pacer.Goal
import de.tadris.fitness.recording.pacer.GoalEvent
import de.tadris.fitness.recording.pacer.GoalOutcome
import de.tadris.fitness.recording.pacer.GoalState
import de.tadris.fitness.recording.pacer.GoalStateMachine
import de.tadris.fitness.recording.pacer.GoalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalStateMachineTest {

    private val goal = Goal(distanceM = 10_000.0, durationMs = 3_000_000)

    private fun machine() = GoalStateMachine(goal)

    private fun coveredForGap(gapSeconds: Double, activeDurationMs: Long) =
        (activeDurationMs + gapSeconds * 1000.0) / goal.durationMs * goal.distanceM

    private fun GoalStateMachine.tick(
        gapSeconds: Double,
        activeDurationMs: Long,
        nowMs: Long,
    ) = update(coveredForGap(gapSeconds, activeDurationMs), activeDurationMs, nowMs)

    private fun GoalState.statusChanges() = events.filterIsInstance<GoalEvent.StatusChanged>()

    private fun GoalState.splits() = events.filterIsInstance<GoalEvent.SplitReached>()

    @Test
    fun coldStartIsOnTrackAndSilent() {
        val state = machine().update(0.0, 0, 0)

        assertEquals(GoalStatus.ON_TRACK, state.status)
        assertEquals(0.0, state.gapSeconds, 0.001)
        assertEquals(0.0, state.gapMeters, 0.001)
        assertNull(state.outcome)
        assertTrue(state.events.isEmpty())
    }

    @Test
    fun crossesIntoBehindPastTheBand() {
        val state = machine().tick(gapSeconds = -16.0, activeDurationMs = 600_000, nowMs = 600_000)

        assertEquals(GoalStatus.BEHIND, state.status)
        assertEquals(1, state.statusChanges().size)
        assertEquals(GoalStatus.BEHIND, state.statusChanges().single().status)
        assertEquals(-16.0, state.statusChanges().single().gapSeconds, 0.01)
    }

    @Test
    fun holdsStatusInsideHysteresis() {
        val machine = machine()
        machine.tick(-16.0, 600_000, 600_000)

        val state = machine.tick(-12.0, 660_000, 660_000)

        assertEquals(GoalStatus.BEHIND, state.status)
        assertTrue(state.statusChanges().isEmpty())
    }

    @Test
    fun releasesAtNarrowThreshold() {
        val machine = machine()
        machine.tick(-16.0, 600_000, 600_000)
        machine.tick(-12.0, 660_000, 660_000)

        val state = machine.tick(-7.0, 720_000, 720_000)

        assertEquals(GoalStatus.ON_TRACK, state.status)
        assertEquals(GoalStatus.ON_TRACK, state.statusChanges().single().status)
    }

    @Test
    fun doesNotFlapAtTheBandEdge() {
        val machine = machine()
        val gaps = listOf(-16.0, -14.0, -16.0, -14.0)

        val announcements = gaps.mapIndexed { i, gap ->
            val at = 600_000L + i * 60_000L
            machine.tick(gap, at, at).statusChanges().size
        }.sum()

        assertEquals(1, announcements)
    }

    @Test
    fun cooldownDefersAnnouncementRatherThanDroppingIt() {
        val machine = machine()
        assertEquals(1, machine.tick(-16.0, 600_000, 100_000).statusChanges().size)

        val suppressed = machine.tick(20.0, 640_000, 104_000)
        assertEquals(GoalStatus.AHEAD, suppressed.status)
        assertTrue(suppressed.statusChanges().isEmpty())

        val deferred = machine.tick(20.0, 700_000, 110_000)
        assertEquals(GoalStatus.AHEAD, deferred.statusChanges().single().status)
    }

    @Test
    fun warmUpSuppressesStatusChangeButNotTheStatus() {
        val machine = machine()

        val early = machine.tick(-20.0, 25_000, 25_000)
        assertEquals(GoalStatus.BEHIND, early.status)
        assertTrue("nothing spoken during warm-up", early.events.isEmpty())

        val warmed = machine.update(150.0, 65_000, 65_000)
        assertEquals(GoalStatus.BEHIND, warmed.status)
        assertEquals(GoalStatus.BEHIND, warmed.statusChanges().single().status)
    }

    @Test
    fun distanceReachedEarlyReportsTheMargin() {
        val state = machine().update(10_000.0, 2_800_000, 2_800_000)

        assertEquals(GoalOutcome.DISTANCE_REACHED, state.outcome)
        assertTrue(state.isFinished)
        val reached = state.events.filterIsInstance<GoalEvent.GoalReached>().single()
        assertEquals(200.0, reached.secondsToSpare, 0.001)
    }

    @Test
    fun timeRunningOutReportsTheShortfall() {
        val state = machine().update(9_600.0, 3_000_000, 3_000_000)

        assertEquals(GoalOutcome.TIME_ELAPSED, state.outcome)
        val missed = state.events.filterIsInstance<GoalEvent.GoalMissed>().single()
        assertEquals(400.0, missed.remainingM, 0.001)
    }

    @Test
    fun outcomeIsLatchedAndFurtherSamplesAreSilent() {
        val machine = machine()
        val finish = machine.update(10_000.0, 2_800_000, 2_800_000)

        repeat(10) { i ->
            val after = machine.update(10_500.0 + i, 2_810_000L + i * 1_000, 2_810_000L + i * 1_000)
            assertTrue("no further events after the outcome", after.events.isEmpty())
            assertEquals(GoalOutcome.DISTANCE_REACHED, after.outcome)
            assertEquals(finish.gapSeconds, after.gapSeconds, 0.001)
        }
    }

    @Test
    fun splitIsAnnouncedOnceDespiteJitterAroundTheMark() {
        val machine = machine()
        val distances = listOf(999.0, 1_000.0, 999.0, 1_001.0)

        val splits = distances.flatMap { covered ->
            machine.update(covered, 300_000, 300_000).splits()
        }

        assertEquals(1, splits.size)
        assertEquals(1, splits.single().index)
        assertEquals(1_000.0, splits.single().splitDistanceM, 0.001)
    }

    @Test
    fun resumingMidWorkoutDoesNotReplayEverySplit() {
        val machine = machine()

        val resumed = machine.update(6_000.0, 1_800_000, 1_800_000)
        assertTrue("no backlog of split announcements", resumed.splits().isEmpty())

        val next = machine.update(7_000.0, 2_100_000, 2_100_000)
        assertEquals(7, next.splits().single().index)
    }

    @Test
    fun unusableSamplesAreDroppedWithoutSideEffects() {
        val machine = machine()
        val good = machine.update(2_000.0, 600_000, 600_000)

        val nan = machine.update(Double.NaN, 610_000, 610_000)
        assertEquals("last good state is repeated", good.gapSeconds, nan.gapSeconds, 0.001)
        assertTrue(nan.events.isEmpty())

        val negativeTime = machine.update(2_100.0, -1, 620_000)
        assertTrue(negativeTime.events.isEmpty())

        val backwards = machine.update(1_500.0, 630_000, 630_000)
        assertTrue(backwards.splits().isEmpty())
        assertTrue(backwards.gapSeconds.isFinite())
    }

}
