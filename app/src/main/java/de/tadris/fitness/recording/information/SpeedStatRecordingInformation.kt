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
import de.tadris.fitness.Instance
import de.tadris.fitness.recording.gps.GpsWorkoutRecorder

abstract class SpeedStatRecordingInformation(context: Context) : GpsRecordingInformation(context) {

    val paceToggle = Instance.getInstance(context).userPreferences.paceToggle
    abstract val shortStringSpeedId: Int
    abstract val shortStringPaceId: Int
    abstract val spokenStringSpeedId: Int
    abstract val spokenStringPaceId: Int

    abstract fun speedStat(recorder: GpsWorkoutRecorder): Double

    override fun getTitle(): String {
        if (paceToggle) {
            return getString(shortStringPaceId);
        } else {
            return getString(shortStringSpeedId);
        }
    }

    override fun getDisplayedText(recorder: GpsWorkoutRecorder): String {
        return distanceUnitUtils.getSpeedOrPaceWithWrittenUnit(speedStat(recorder), paceToggle);
    }

    override fun getSpokenText(recorder: GpsWorkoutRecorder): String {
        val spokenString: String;
        if (paceToggle) {
            spokenString = getString(spokenStringPaceId);
        } else {
            spokenString = getString(spokenStringSpeedId);
        }
        val speed = distanceUnitUtils.getSpeedOrPaceWithSpokenUnit(speedStat(recorder), paceToggle);
        return spokenString + ": " + speed + ".";
    }
}