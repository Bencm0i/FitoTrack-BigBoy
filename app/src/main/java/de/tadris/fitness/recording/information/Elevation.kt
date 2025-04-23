package de.tadris.fitness.recording.information

import android.content.Context
import de.tadris.fitness.R
import de.tadris.fitness.recording.gps.GpsWorkoutRecorder

class Elevation (context: Context) : GpsRecordingInformation(context) {

    override val id = "elevation"
    override val isEnabledByDefault = false
    override fun canBeDisplayed() = true

    override fun getTitle(): String = getString(R.string.currentElevation)

    override fun getDisplayedText(recorder: GpsWorkoutRecorder): String {
        return distanceUnitUtils.getDistance(recorder.elevation)
    }

    override fun getSpokenText(recorder: GpsWorkoutRecorder): String {
        return getString(R.string.currentElevation) + ": " + distanceUnitUtils.getElevation(
            recorder.elevation,
            true
        ) + "."
    }
}