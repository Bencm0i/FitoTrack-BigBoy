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

package de.tadris.fitness.util.export.gpx;

import android.annotation.SuppressLint;
import android.os.Build;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.ser.ToXmlGenerator;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

import de.tadris.fitness.BuildConfig;
import de.tadris.fitness.data.HeartRateSample;
import de.tadris.fitness.data.RouteSample;
import de.tadris.fitness.data.Workout;
import de.tadris.fitness.data.WorkoutData;
import de.tadris.fitness.util.export.IWorkoutExporter;
import de.tadris.fitness.util.export.gpx.model.Bounds;
import de.tadris.fitness.util.export.gpx.model.Gpx;
import de.tadris.fitness.util.export.gpx.model.GpxTpxExtension;
import de.tadris.fitness.util.export.gpx.model.Metadata;
import de.tadris.fitness.util.export.gpx.model.Track;
import de.tadris.fitness.util.export.gpx.model.TrackPoint;
import de.tadris.fitness.util.export.gpx.model.TrackPointExtensions;
import de.tadris.fitness.util.export.gpx.model.TrackSegment;

public class GpxExporter implements IWorkoutExporter {

    @SuppressLint("SimpleDateFormat") // This has nothing to do with localization
    public final SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS");

    public GpxExporter() {
        formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    @Override
    public void exportWorkout(WorkoutData data, OutputStream fileStream) throws IOException {
        XmlMapper mapper = new XmlMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.enable(ToXmlGenerator.Feature.WRITE_XML_DECLARATION);
        mapper.disable(JsonGenerator.Feature.AUTO_CLOSE_TARGET); // don't close output stream
        mapper.writeValue(fileStream, getGpxFromWorkout(data));
    }

    private Gpx getGpxFromWorkout(WorkoutData data) {
        Workout workout = data.getWorkout();
        Track track = getTrackFromWorkout(data, 0);
        ArrayList<Track> tracks = new ArrayList<>();
        tracks.add(track);
        // There is a possibility to add the author element, the user could enter their name etc.
        // in the setting, and it would get exported in the files. Probably unnecessary.
        // Same for copyright element.

        Metadata meta = new Metadata(
                "FitoTrack Export",
                "A GPX file exported with FitoTrack. The file contains one workout in the form of one track.",
                getDateTime(Date.from(Instant.now())),
                calculateBounds(tracks));
        return new Gpx("1.1", app_name_and_version(), meta, tracks);
    }

    private Bounds calculateBounds(List<Track> tracks) {
        double minLat = Double.MAX_VALUE;
        double minLon = Double.MAX_VALUE;
        double maxLat = -Double.MAX_VALUE;
        double maxLon = -Double.MAX_VALUE;

        boolean hasPoints = false;
        for (Track track : tracks) {
            if (track.getTrkseg() == null) continue;
            for (TrackSegment segment : track.getTrkseg()) {
                if (segment.getTrkpt() == null) continue;
                for (TrackPoint point : segment.getTrkpt()) {
                    minLat = Math.min(minLat, point.getLat());
                    minLon = Math.min(minLon, point.getLon());
                    maxLat = Math.max(maxLat, point.getLat());
                    maxLon = Math.max(maxLon, point.getLon());
                    hasPoints = true;
                }
            }
        }

        return hasPoints ? new Bounds(minLat, minLon, maxLat, maxLon) : null;
    }

    private Track getTrackFromWorkout(WorkoutData data, int number) {
        Workout workout = data.getWorkout();
        Track track = new Track();

        track.setNumber(number);
//        track.setName(workout.getComment());
        track.setCmt(workout.getComment());
//        track.setDesc(workout.getComment());
        track.setSrc(Build.MODEL);
        track.setType(workout.getWorkoutTypeId());

        TrackSegment segment = new TrackSegment();
        ArrayList<TrackPoint> trkpt = new ArrayList<>();

        // Heart rate data and samples are sorted by relative time, no need to backtrack
        int hrIndex = 0;
        List<HeartRateSample> hrSamples = data.getHeartRateSamples();

        for (RouteSample sample : data.getSamples()) {
            int hr = 0;
            while (hrIndex < hrSamples.size()) {
                HeartRateSample hrSample = hrSamples.get(hrIndex);
                if (hrSample.getTimestamp() > sample.getTimestamp()) {
                    hr = hrSample.getHeartRate();
                    break;
                }
                hrIndex++;
            }

            trkpt.add(new TrackPoint(
                    sample.getLatitude(),
                    sample.getLongitude(),
                    sample.getElevationMSL(),
                    getDateTime(sample.getTimestamp()),
                    new TrackPointExtensions(new GpxTpxExtension(sample.getSpeed(), hr))
            ));
        }
        segment.setTrkpt(trkpt);

        ArrayList<TrackSegment> segments = new ArrayList<>();
        segments.add(segment);
        track.setTrkseg(segments);

        return track;
    }

    private String getDateTime(long time) {
        return getDateTime(new Date(time));
    }

    private String getDateTime(Date UTC_date) {
        // Why are we adding a 'Z'?
        // Normally we could use the 'X' char to specify the timezone but this is only available in Android 7+
        // Since this minSdkVersion is 21 (Android 5) we cannot use it
        // Solution: add a 'Z'. This indicates a UTC-timestamp and the 'formatter' always returns UTC-timestamps (see constructor)
        return formatter.format(UTC_date) + "Z";
    }

    private String app_name_and_version(){
        return "FitoTrack v" + BuildConfig.VERSION_NAME;
    }
}
