f/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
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

package de.tadris.fitness.util.unit;

import org.junit.Assert;
import org.junit.Test;

public class DistanceUnitUtilsWorkoutListDurationTest {

    private static final long ONE_SECOND = 1000L;
    private static final long ONE_MINUTE = 60 * ONE_SECOND;
    private static final long ONE_HOUR = 60 * ONE_MINUTE;

    @Test
    public void defaultFormat_underOneHour_showsMinutesOnly() {
        Assert.assertEquals("23 min",
                DistanceUnitUtils.formatWorkoutListDuration(23 * ONE_MINUTE, "default"));
    }

    @Test
    public void defaultFormat_overOneHour_showsHoursAndMinutes() {
        Assert.assertEquals("1 h 23 m",
                DistanceUnitUtils.formatWorkoutListDuration(ONE_HOUR + 23 * ONE_MINUTE, "default"));
    }

    @Test
    public void defaultFormat_zeroDuration_showsZeroMinutes() {
        Assert.assertEquals("0 min", DistanceUnitUtils.formatWorkoutListDuration(0, "default"));
    }

    @Test
    public void unknownOrNullFormat_fallsBackToDefaultFormat() {
        Assert.assertEquals("23 min",
                DistanceUnitUtils.formatWorkoutListDuration(23 * ONE_MINUTE, "something-else"));
        Assert.assertEquals("23 min",
                DistanceUnitUtils.formatWorkoutListDuration(23 * ONE_MINUTE, null));
    }

    @Test
    public void hmsFormat_padsMinutesAndSeconds() {
        Assert.assertEquals("0:05:09",
                DistanceUnitUtils.formatWorkoutListDuration(5 * ONE_MINUTE + 9 * ONE_SECOND, "hms"));
    }

    @Test
    public void hmsFormat_overOneHour_includesUnpaddedHour() {
        Assert.assertEquals("1:23:45",
                DistanceUnitUtils.formatWorkoutListDuration(
                        ONE_HOUR + 23 * ONE_MINUTE + 45 * ONE_SECOND, "hms"));
    }

    @Test
    public void hmsFormat_multiDigitHour_isNotZeroPadded() {
        Assert.assertEquals("12:00:00",
                DistanceUnitUtils.formatWorkoutListDuration(12 * ONE_HOUR, "hms"));
    }

    @Test
    public void hmsFormat_zeroDuration_showsAllZeroes() {
        Assert.assertEquals("0:00:00", DistanceUnitUtils.formatWorkoutListDuration(0, "hms"));
    }
}
