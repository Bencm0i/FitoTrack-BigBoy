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

package de.tadris.fitness.recording.announcement

import android.content.Context
import android.preference.PreferenceManager
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.recording.pacer.GoalEvent
import de.tadris.fitness.recording.pacer.GoalStatus
import kotlin.math.abs
import kotlin.math.roundToInt

class GoalAnnouncements(
    private val context: Context,
    private val ttsController: TTSController,
) {

    private val distanceUnitUtils = Instance.getInstance(context).distanceUnitUtils

    val isEnabled
        get() = PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean("announcement_goal_gap", false)

    fun announce(event: GoalEvent) {
        if (!isEnabled || !ttsController.isTtsAvailable) return
        textFor(event)?.let { ttsController.speak(it) }
    }

    private fun textFor(event: GoalEvent): String? = when (event) {
        is GoalEvent.StatusChanged -> when (event.status) {
            GoalStatus.AHEAD -> context.getString(R.string.goalSpokenNowAhead)
            GoalStatus.BEHIND -> context.getString(R.string.goalSpokenNowBehind)
            GoalStatus.ON_TRACK -> context.getString(R.string.goalSpokenBackOnTrack)
        }

        is GoalEvent.SplitReached -> {
            val split = distanceUnitUtils.getDistance(
                (event.index * event.splitDistanceM).roundToInt(), true
            )
            split + ", " + gapPhrase(event.gapSeconds)
        }

        is GoalEvent.GoalReached ->
            context.getString(R.string.goalSpokenReached).format(spokenSeconds(event.secondsToSpare))

        is GoalEvent.GoalMissed ->
            context.getString(R.string.goalSpokenMissed)
                .format(distanceUnitUtils.getDistance(event.remainingM.roundToInt(), true))
    }

    private fun gapPhrase(gapSeconds: Double): String {
        val spoken = spokenSeconds(gapSeconds)
        return if (gapSeconds >= 0) {
            context.getString(R.string.goalSpokenAhead).format(spoken)
        } else {
            context.getString(R.string.goalSpokenBehind).format(spoken)
        }
    }

    private fun spokenSeconds(seconds: Double): String {
        val whole = abs(seconds).roundToInt()
        return context.resources.getQuantityString(R.plurals.seconds, whole, whole)
    }

}
