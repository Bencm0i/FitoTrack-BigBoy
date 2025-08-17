/*
 * Copyright (c) 2021 Jannis Scheibe <jannis@tadris.de>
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
import de.tadris.fitness.recording.gps.GpsWorkoutRecorder

class AverageSpeedMotion(context: Context) : SpeedStatRecordingInformation(context) {

    override val id = "avgSpeedMotion"
    override val isEnabledByDefault = false
    override fun canBeDisplayed() = true

    override val shortStringSpeedId = R.string.avgSpeedInMotion
    override val shortStringPaceId = R.string.avgPaceInMotion
    override val spokenStringSpeedId = R.string.workoutAvgSpeedLong
    override val spokenStringPaceId = R.string.workoutAvgPaceLong

    override fun speedStat(recorder: GpsWorkoutRecorder): Double {
        return recorder.avgSpeed;
    }
}