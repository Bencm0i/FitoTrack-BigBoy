/*
 * Copyright (c) 2021 Jannis Scheibe <jannis@tadris.de>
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

package de.tadris.fitness.ui.dialog;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import de.tadris.fitness.R;
import de.tadris.fitness.data.RecordingType;
import de.tadris.fitness.data.WorkoutType;
import de.tadris.fitness.data.WorkoutTypeManager;
import de.tadris.fitness.ui.FitoTrackActivity;
import de.tadris.fitness.ui.adapter.WorkoutTypeAdapter;
import de.tadris.fitness.ui.settings.EditWorkoutTypeActivity;
import de.tadris.fitness.util.Icon;

public class SelectWorkoutTypeDialog implements WorkoutTypeAdapter.WorkoutTypeAdapterListener {

    protected static final String ID_ADD = "_add";

    private Activity context;
    private WorkoutTypeSelectListener listener;
    protected List<WorkoutType> options;
    private Dialog dialog;

    public SelectWorkoutTypeDialog(FitoTrackActivity context, WorkoutTypeSelectListener listener) {
        this.context = context;
        this.listener = listener;
        this.options = WorkoutTypeManager.getInstance().getAllTypesSorted(context);

        this.options.add(0, new WorkoutType(ID_ADD, context.getString(R.string.workoutTypeAdd), 0, context.getThemePrimaryColor(), Icon.ADD.name, 0, RecordingType.GPS.id));
    }

    public void show() {
        AlertDialog.Builder builderSingle = new AlertDialog.Builder(context);

        RecyclerView recyclerView = new RecyclerView(context);
        WorkoutTypeAdapter adapter = new WorkoutTypeAdapter(options, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);

        builderSingle.setView(recyclerView);
        dialog = builderSingle.create();
        dialog.show();
    }

    @Override
    public void onItemSelect(int pos, WorkoutType type) {
        dialog.dismiss();
        if (type.id.equals(ID_ADD)) {
            openAddCustomWorkoutActivity();
        } else {
            listener.onSelectWorkoutType(type);
        }
    }

    @Override
    public void onHintSelect(int pos, WorkoutType type) {
        new AlertDialog.Builder(dialog.getContext())
                .setTitle(type.title)
                .setMessage(assignHintsForActivities(type.id, dialog.getContext()))
                .setPositiveButton(R.string.okay, null)
                .show();
    }

    private String assignHintsForActivities(String activityId, Context context){
        switch(activityId){
            case "running":
                return context.getString(R.string.runningRecordingHint);
            case "treadmill":
                return context.getString(R.string.treadmillRecordingHint);
            case "rope_skipping":
                return context.getString(R.string.ropeSkippingRecordingHint);
            case "trampoline_jumping":
                return context.getString(R.string.trampolineJumpingRecordingHint);
            case "push-ups":
                return context.getString(R.string.pushUpsRecordingHint);
            default:
                return "";
        }
    }

    private void openAddCustomWorkoutActivity() {
        context.startActivity(new Intent(context, EditWorkoutTypeActivity.class));
    }

    public interface WorkoutTypeSelectListener {
        void onSelectWorkoutType(WorkoutType workoutType);
    }
}
