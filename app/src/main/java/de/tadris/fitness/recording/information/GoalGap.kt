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

package de.tadris.fitness.recording.information

import android.content.Context
import de.tadris.fitness.R
import de.tadris.fitness.recording.event.AggregatedRecordingValuesEvent
import de.tadris.fitness.recording.event.GoalStateEvent
import de.tadris.fitness.recording.pacer.GoalStatus
import kotlin.math.abs
import kotlin.math.roundToLong

class GoalGap(context: Context) : RecordingInformation(context) {

    override val id = "goal_gap"
    override val isEnabledByDefault = false
    override fun canBeDisplayed() = true

    override fun getTitle(): String {
        return getString(R.string.goalTitle)
    }

    override fun getDisplayedText(values: AggregatedRecordingValuesEvent): String {
        val state = GoalStateEvent.getCurrentState() ?: return "-"
        val sign = if (state.gapSeconds < 0) "-" else "+"
        return sign + distanceUnitUtils.getMinuteSecondTime(abs(state.gapSeconds * 1000).roundToLong())
    }

    override fun getSpokenText(values: AggregatedRecordingValuesEvent): String? {
        val state = GoalStateEvent.getCurrentState() ?: return null
        val seconds = abs(state.gapSeconds).roundToLong().toInt()
        val spokenGap = context.resources.getQuantityString(R.plurals.seconds, seconds, seconds)
        return when (state.status) {
            GoalStatus.AHEAD -> getString(R.string.goalSpokenAhead).format(spokenGap)
            GoalStatus.BEHIND -> getString(R.string.goalSpokenBehind).format(spokenGap)
            GoalStatus.ON_TRACK -> getString(R.string.goalSpokenOnTrack)
        }
    }

}
