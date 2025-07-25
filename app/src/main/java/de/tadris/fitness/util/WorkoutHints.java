package de.tadris.fitness.util;

import android.content.Context;

import de.tadris.fitness.R;

public class WorkoutHints {
    public static String assignHintsToWorkoutId(Context context, String workoutTypeId){
        switch(workoutTypeId){
            case "running":
                return context.getString(R.string.runningRecordingHint);
            case "walking":
                return context.getString(R.string.runningRecordingHint);
            case "treadmill":
                return context.getString(R.string.treadmillRecordingHint);
            case "rope_skipping":
                return context.getString(R.string.ropeSkippingRecordingHint);
            case "trampoline_jumping":
                return context.getString(R.string.trampolineJumpingRecordingHint);
            case "push-ups":
                return context.getString(R.string.pushUpsRecordingHint);
            default:
                return "";
        }
    }
}
