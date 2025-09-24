package de.tadris.fitness.util.charts.formatter;

import com.github.mikephil.charting.formatter.ValueFormatter;

import de.tadris.fitness.util.unit.DistanceUnitUtils;

public class PaceFormatter extends ValueFormatter {
    DistanceUnitUtils distanceUnitUtils;

    public PaceFormatter(DistanceUnitUtils distanceUnitUtils) {
        this.distanceUnitUtils = distanceUnitUtils;
    }

    @Override
    public String getFormattedValue(float value) {
        return distanceUnitUtils.getPace(value, false, false);
    }
}
