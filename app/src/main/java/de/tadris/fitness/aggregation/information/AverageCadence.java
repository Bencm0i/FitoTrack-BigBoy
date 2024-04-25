package de.tadris.fitness.aggregation.information;

import android.content.Context;

import androidx.annotation.StringRes;

import de.tadris.fitness.R;
import de.tadris.fitness.aggregation.AggregationType;
import de.tadris.fitness.data.BaseWorkout;

public class AverageCadence extends AbstractWorkoutInformation {

    public AverageCadence(Context context) {
        super(context);
    }

    @Override
    @StringRes
    public int getTitleRes() {
        return R.string.workoutAvgCadence;
    }

    @Override
    public String getUnit() {
        return "spm";
    }

    @Override
    public String getId() {
        return "average-cadence";
    }

    @Override
    public boolean isInformationAvailableFor(BaseWorkout workout) {
        return workout.hasCadenceData();
    }

    @Override
    public double getValueFromWorkout(BaseWorkout workout) {
        return workout.avgCadence;
    }

    @Override
    public AggregationType getAggregationType() {
        return AggregationType.AVERAGE;
    }
}
