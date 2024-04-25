package de.tadris.fitness.ui.workout.diagram;

import android.content.Context;
import com.github.mikephil.charting.formatter.DefaultValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import de.tadris.fitness.R;
import de.tadris.fitness.data.BaseSample;
import de.tadris.fitness.data.BaseWorkout;
import de.tadris.fitness.data.BaseWorkoutData;
import de.tadris.fitness.data.GpsSample;

import java.util.List;

public class CadenceConverter extends AbstractSampleConverter {
    float min = Float.POSITIVE_INFINITY;
    public CadenceConverter(Context context) {
        super(context);
    }

    @Override
    public void onCreate(BaseWorkoutData data) {
        List<GpsSample> samples = data.castToGpsData().getSamples();
        for (GpsSample sample : samples) {
            if (sample.cadence < this.min) {
                this.min = sample.cadence;
            }
        }
    }

    @Override
    public float getValue(BaseSample sample) {
        return (float) ((GpsSample) sample).cadence;
    }

    @Override
    public ValueFormatter getYValueFormatter() {
        return new DefaultValueFormatter(0);
    }

    @Override
    public String getName() {
        return getString(R.string.workoutCadence);
    }

    @Override
    public int getColor() {
        return R.color.diagramCadence;
    }

    @Override
    public String getUnit() {
        return "spm";
    }

    @Override
    public float getMinValue(BaseWorkout workout) {
        return this.min;
    }

    @Override
    public float getMaxValue(BaseWorkout workout) {
        return workout.maxCadence;
    }
}
