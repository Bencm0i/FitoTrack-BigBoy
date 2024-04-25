package de.tadris.fitness.ui.workout.diagram;

import android.content.Context;
import com.github.mikephil.charting.formatter.DefaultValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import de.tadris.fitness.R;
import de.tadris.fitness.data.*;

import java.util.List;

public class PowerConverter extends AbstractSampleConverter {
    float min = Float.POSITIVE_INFINITY;

    public PowerConverter(Context context) {
        super(context);
    }

    @Override
    public void onCreate(BaseWorkoutData data) {
        List<GpsSample> samples = data.castToGpsData().getSamples();
        for (GpsSample sample : samples) {
            if (sample.power < this.min) {
                this.min = sample.power;
            }
        }
    }

    @Override
    public float getValue(BaseSample sample) {
        return (float) ((GpsSample) sample).power;
    }

    @Override
    public ValueFormatter getYValueFormatter() {
        return new DefaultValueFormatter(0);
    }

    @Override
    public String getName() {
        return getString(R.string.workoutPower);
    }

    @Override
    public int getColor() {
        return R.color.diagramPower;
    }

    @Override
    public String getUnit() {
        return "W";
    }

    @Override
    public float getMinValue(BaseWorkout workout) {
        return this.min;
    }

    @Override
    public float getMaxValue(BaseWorkout workout) {
        return workout.maxPower;
    }
}
