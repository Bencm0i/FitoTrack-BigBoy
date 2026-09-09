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

package de.tadris.fitness.recording.component

import de.tadris.fitness.data.WorkoutEvent
import de.tadris.fitness.recording.RecorderService
import de.tadris.fitness.recording.actions.WorkoutActionSetGoal
import de.tadris.fitness.recording.event.AggregatedRecordingValuesEvent
import de.tadris.fitness.recording.event.GoalAnnouncementEvent
import de.tadris.fitness.recording.event.GoalStateEvent
import de.tadris.fitness.recording.pacer.Goal
import de.tadris.fitness.recording.pacer.GoalEvent
import de.tadris.fitness.recording.pacer.GoalPacerConfig
import de.tadris.fitness.recording.pacer.GoalStateMachine
import de.tadris.fitness.recording.pacer.GoalStatus
import de.tadris.fitness.util.WorkoutLogger.Companion.log
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class PacerComponent : RecorderServiceComponent {

    companion object {
        private const val TAG = "PacerComponent"
    }

    private lateinit var service: RecorderService
    private var machine: GoalStateMachine? = null

    override fun register(service: RecorderService) {
        this.service = service
        EventBus.getDefault().register(this)

        if (hasSettledGoal()) {
            log(TAG, "Goal already settled for this workout, pacer stays idle")
            EventBus.getDefault().postSticky(GoalStateEvent(null))
            return
        }
        applyGoal(service.instance.userPreferences.goal, "preferences")
    }

    private fun hasSettledGoal(): Boolean {
        val workoutId = service.stateHolder.workoutId
        if (workoutId <= 0) return false
        return service.instance.db.workoutDao().getEventsOfWorkout(workoutId).any {
            it.typeId == WorkoutEvent.TYPE_ID_GOAL_REACHED ||
                    it.typeId == WorkoutEvent.TYPE_ID_GOAL_MISSED
        }
    }

    override fun unregister() {
        EventBus.getDefault().unregister(this)
        machine = null
        EventBus.getDefault().removeStickyEvent(GoalStateEvent::class.java)
    }

    @Subscribe
    fun onSetGoal(event: WorkoutActionSetGoal) {
        applyGoal(event.goal, "user")
    }

    private fun applyGoal(goal: Goal?, source: String) {
        val preferences = service.instance.userPreferences
        machine = goal?.let {
            GoalStateMachine(
                goal = it,
                config = GoalPacerConfig(
                    toleranceS = preferences.goalToleranceS.toDouble(),
                    splitDistanceM = splitDistanceM(service),
                )
            )
        }
        log(TAG, "Goal from $source: " + describe(goal) + ", tolerance ${preferences.goalToleranceS}s")
        rememberGoalOnWorkout(goal)
        EventBus.getDefault().postSticky(GoalStateEvent(null))
    }

    override fun checkFast() {
        val machine = machine ?: return
        val values = AggregatedRecordingValuesEvent.getCurrentOptional() ?: return

        val state = machine.update(
            coveredM = values.distance,
            activeDurationMs = values.activeDuration,
            nowMs = System.currentTimeMillis(),
        )
        for (event in state.events) {
            log(TAG, "$event")
            EventBus.getDefault().post(GoalAnnouncementEvent(event))
            persist(event)
        }
        EventBus.getDefault().postSticky(GoalStateEvent(state))
    }

    private fun rememberGoalOnWorkout(goal: Goal?) {
        val dao = service.instance.db.workoutDao()
        val workoutId = service.stateHolder.workoutId
        if (workoutId <= 0 || dao.findById(workoutId) == null) return
        dao.editWorkout(workoutId) {
            it.copy(
                goalDistance = goal?.distanceM ?: 0.0,
                goalDuration = goal?.durationMs ?: 0L,
            )
        }
    }

    private fun persist(event: GoalEvent) {
        val typeId = when (event) {
            is GoalEvent.StatusChanged -> when (event.status) {
                GoalStatus.AHEAD -> WorkoutEvent.TYPE_ID_GOAL_AHEAD
                GoalStatus.BEHIND -> WorkoutEvent.TYPE_ID_GOAL_BEHIND
                GoalStatus.ON_TRACK -> WorkoutEvent.TYPE_ID_GOAL_ON_TRACK
            }

            is GoalEvent.GoalReached -> WorkoutEvent.TYPE_ID_GOAL_REACHED
            is GoalEvent.GoalMissed -> WorkoutEvent.TYPE_ID_GOAL_MISSED
            is GoalEvent.SplitReached -> return
        }
        service.instance.db.workoutDao().insertWorkoutEvent(
            WorkoutEvent(
                workoutId = service.stateHolder.workoutId,
                timestamp = System.currentTimeMillis(),
                relativeTime = service.stateHolder.relativeTime,
                typeId = typeId,
            )
        )
    }

    private fun splitDistanceM(service: RecorderService) =
        1000.0 / service.instance.distanceUnitUtils.distanceUnitSystem.getDistanceFromKilometers(1.0)

    private fun describe(goal: Goal?) =
        if (goal == null) "none" else "${goal.distanceM}m in ${goal.durationMs}ms"

}
