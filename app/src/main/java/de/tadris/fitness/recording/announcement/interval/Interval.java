package de.tadris.fitness.recording.announcement.interval;

public class Interval {

    private int lengthInSeconds;
    private String name;

    public Interval(int lengthInSeconds, String name) {
        this.lengthInSeconds = lengthInSeconds;
        this.name = name;
    }

    int getLengthInSeconds() {
        return lengthInSeconds;
    }

    public String getName() {
        return name;
    }
}
