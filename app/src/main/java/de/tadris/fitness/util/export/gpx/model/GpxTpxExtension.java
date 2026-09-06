/*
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

package de.tadris.fitness.util.export.gpx.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import androidx.annotation.Keep;


@JsonIgnoreProperties(ignoreUnknown = true)
public class GpxTpxExtension {

    @DecimalPlaces(3)
    @JacksonXmlProperty(localName = "speed", namespace = "http://www.garmin.com/xmlschemas/TrackPointExtension/v2")
    private double speed;

    @JacksonXmlProperty(localName = "hr", namespace = "http://www.garmin.com/xmlschemas/TrackPointExtension/v2")
    @JsonInclude(value = JsonInclude.Include.CUSTOM, valueFilter = PositiveIntegerFilter.class)
    private int hr;

    /**
     * No-arg constructor required by Jackson for instantiation via reflection.
     */
    @Keep
    @SuppressWarnings("unused")
    public GpxTpxExtension() {
    }

    public GpxTpxExtension(double speed, int hr) {
        this.speed = speed;
        this.hr = hr;
    }

    public double getSpeed() {
        return speed;
    }

    public void setSpeed(double speed) {
        this.speed = speed;
    }

    public int getHr() {
        return hr;
    }

    public void setHr(int hr) {
        this.hr = hr;
    }
}
