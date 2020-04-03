package de.tadris.fitness.activity.interval;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


import java.util.ArrayList;

import de.tadris.fitness.R;
import de.tadris.fitness.activity.FitoTrackActivity;
import de.tadris.fitness.activity.RecordWorkoutActivity;
import de.tadris.fitness.data.WorkoutType;
import de.tadris.fitness.recording.announcement.interval.Interval;

public class HydrateIntervalsActivity extends FitoTrackActivity {

    private RecyclerView.Adapter mAdapter;

    private ArrayList<Interval> intervals = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hydrate_intervals);

        RecyclerView recyclerView = findViewById(R.id.interval_list);
        recyclerView.setHasFixedSize(true);

        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);

        mAdapter = new IntervalRecyclerViewAdapter(intervals);
        recyclerView.setAdapter(mAdapter);

        findViewById(R.id.workoutListRecordRunning).setOnClickListener(v -> startRecording(WorkoutType.RUNNING));
        findViewById(R.id.buttonAddInterval).setOnClickListener(v -> addInterval());
    }

    private void addInterval() {
        AlertDialog.Builder alertDialogBuilder = new AlertDialog.Builder(HydrateIntervalsActivity.this, R.style.MyDialogTheme);
        alertDialogBuilder.setTitle(getString(R.string.add_interval));

        View alertDialogView = getLayoutInflater().inflate(R.layout.popup_add_interval, null);
        alertDialogBuilder.setView(alertDialogView);
        alertDialogBuilder.setPositiveButton(getString(R.string.add_interval), (dialog, which) -> {
            EditText intervalNameInput = alertDialogView.findViewById(R.id.intervalName);
            EditText intervalLengthInMinutesInput = alertDialogView.findViewById(R.id.lengthInMinutes);
            String intervalName = intervalNameInput.getText().toString();
            int lengthInMinutes = Integer.parseInt(intervalLengthInMinutesInput.getText().toString());

            Interval newInterval = new Interval(lengthInMinutes * 60, intervalName);
            intervals.add(newInterval);
            mAdapter.notifyDataSetChanged();
        });
        alertDialogBuilder.setNegativeButton(getString(R.string.cancel), (dialog, which) -> dialog.cancel());

        final AlertDialog alertDialog = alertDialogBuilder.create();
        alertDialog.show();
    }

    private void startRecording(WorkoutType activity) {
        RecordWorkoutActivity.ACTIVITY = activity;
        final Intent intent = new Intent(this, RecordWorkoutActivity.class);
        intent.putParcelableArrayListExtra("intervals", intervals);
        new Handler().postDelayed(() -> startActivity(intent), 300);
    }

}
