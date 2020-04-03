package de.tadris.fitness.activity.interval;

import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import de.tadris.fitness.R;
import de.tadris.fitness.recording.announcement.interval.Interval;

import java.util.List;

/**
 * {@link RecyclerView.Adapter} that can display a {@link Interval} and makes a call to the
 */
public class IntervalRecyclerViewAdapter extends RecyclerView.Adapter<IntervalRecyclerViewAdapter.ViewHolder> {

    private final List<Interval> intervalList;

    public IntervalRecyclerViewAdapter(List<Interval> items) {
        intervalList = items;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.fragment_interval, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(final ViewHolder holder, int position) {
        holder.mInterval = intervalList.get(position);
        holder.mNameView.setText(intervalList.get(position).getName());
        holder.mLengthView.setText(""+intervalList.get(position).getLengthInSeconds() / 60 + " min");

        holder.mView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
            }
        });
    }

    @Override
    public int getItemCount() {
        return intervalList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        public final View mView;
        public final TextView mNameView, mLengthView;
        public Interval mInterval;

        public ViewHolder(View view) {
            super(view);
            mView = view;
            mNameView = (TextView) view.findViewById(R.id.name);
            mLengthView = (TextView) view.findViewById(R.id.lengthInSeconds);

        }

        @Override
        public String toString() {
            return super.toString() + " '" + mNameView.getText() + "'";
        }
    }
}
