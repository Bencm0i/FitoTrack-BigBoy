package de.tadris.fitness.recording.announcement.interval;

import java.util.ArrayList;
import java.util.List;

import de.tadris.fitness.recording.WorkoutRecorder;

public class IntervalAnnouncement {

    private List<Interval> intervals = new ArrayList<>();

    private Interval currentInterval;

    private IntervalTextToSpeech intervalTextToSpeech;

    private long accumulatedIntervalLength;
    private boolean isIntervalsFinishedAnnounced = false;

    public IntervalAnnouncement(
            List<Interval> intervals,
            IntervalTextToSpeech intervalTextToSpeech) {
        this.intervals = intervals;
        this.intervalTextToSpeech = intervalTextToSpeech;

        currentInterval = intervals.get(0);
        setTotalAccumulatedLength(intervals);

        //@todo this is not audible
        this.intervalTextToSpeech.speak(currentInterval.getName());
    }

    public void speak(WorkoutRecorder recorder) {

        if (allIntervalsAreExecuted(recorder)) {
            if (!isIntervalsFinishedAnnounced) {
                intervalTextToSpeech.speak("last interval finished");
                isIntervalsFinishedAnnounced = true;
            }
            return;
        }

        Interval calculatedInterval = getCurrentInterval(recorder);
        assert calculatedInterval != null;

        if (currentInterval.equals(calculatedInterval)) {
            return;
        }
        intervalTextToSpeech.speak(calculatedInterval.getName());
        currentInterval = calculatedInterval;

    }

    private boolean allIntervalsAreExecuted(WorkoutRecorder recorder) {
        return recorder.getDuration() > accumulatedIntervalLength * 1000;
    }

    private void setTotalAccumulatedLength(List<Interval> intervals) {
        for (Interval interval : intervals) {
            accumulatedIntervalLength += interval.getLengthInSeconds();
        }
    }

    private Interval getCurrentInterval(WorkoutRecorder recorder) {
        long runningSinceMilli = recorder.getDuration();
        long currentIntervalEndsAt = 0;
        for (Interval interval : intervals) {
            currentIntervalEndsAt += interval.getLengthInSeconds() * 1000;
            if (runningSinceMilli < currentIntervalEndsAt) {
                return interval;
            }
        }
        return null;
    }


}





