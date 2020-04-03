package de.tadris.fitness.recording.announcement.interval;

import android.os.Parcel;
import android.os.Parcelable;

public class Interval implements Parcelable {

    private int lengthInSeconds;
    private String name;

    public Interval(int lengthInSeconds, String name) {
        this.lengthInSeconds = lengthInSeconds;
        this.name = name;
    }

    public int getLengthInSeconds() {
        return lengthInSeconds;
    }

    public String getName() {
        return name;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(this.name);
        dest.writeInt(this.lengthInSeconds);
    }

    private Interval(Parcel in){
        this.name = in.readString();
        this.lengthInSeconds = in.readInt();
    }

    public static final Parcelable.Creator CREATOR = new Parcelable.Creator() {
        public Interval createFromParcel(Parcel in) {
            return new Interval(in);
        }

        public Interval[] newArray(int size) {
            return new Interval[size];
        }
    };
}
