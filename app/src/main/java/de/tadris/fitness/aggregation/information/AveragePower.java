package de.tadris.fitness.aggregation.information;

import android.content.Context;

import androidx.annotation.StringRes;

import de.tadris.fitness.R;
import de.tadris.fitness.aggregation.AggregationType;
import de.tadris.fitness.data.BaseWorkout;

public class AveragePower extends AbstractWorkoutInformation {

    public AveragePower(Context context) {
        super(context);
    }

    @Override
    @StringRes
    public int getTitleRes() {
        return R.string.workoutAvgPower;
    }

    @Override
    public String getUnit() {
        return "watts";
    }

    @Override
    public String getId() {
        return "average-power";
    }

    @Override
    public boolean isInformationAvailableFor(BaseWorkout workout) {
        return workout.hasPowerData();
    }

    @Override
    public double getValueFromWorkout(BaseWorkout workout) {
        return workout.avgPower;
    }

    @Override
    public AggregationType getAggregationType() {
        return AggregationType.AVERAGE;
    }
}
