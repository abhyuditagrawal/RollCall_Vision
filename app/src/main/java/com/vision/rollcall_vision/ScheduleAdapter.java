package com.vision.rollcall_vision;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder> {

    private List<ScheduleItem> scheduleList;

    public ScheduleAdapter(List<ScheduleItem> scheduleList) {
        this.scheduleList = scheduleList;
    }

    @NonNull
    @Override
    public ScheduleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_schedule, parent, false);
        return new ScheduleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ScheduleViewHolder holder, int position) {
        ScheduleItem item = scheduleList.get(position);
        holder.bind(item, position);
    }

    @Override
    public int getItemCount() {
        return scheduleList.size();
    }

    // ✨ MOVED TO CORRECT LOCATION - Outside ViewHolder class
    public void updateSchedule(List<ScheduleItem> newSchedule) {
        this.scheduleList.clear();
        this.scheduleList.addAll(newSchedule);
        notifyDataSetChanged();
    }

    class ScheduleViewHolder extends RecyclerView.ViewHolder {
        private TextView dayText, timeText;
        private EditText subjectEdit, roomEdit;

        public ScheduleViewHolder(@NonNull View itemView) {
            super(itemView);
            dayText = itemView.findViewById(R.id.dayText);
            timeText = itemView.findViewById(R.id.timeText);
            subjectEdit = itemView.findViewById(R.id.subjectEdit);
            roomEdit = itemView.findViewById(R.id.roomEdit);
        }

        public void bind(ScheduleItem item, int position) {
            dayText.setText(item.getDay());
            timeText.setText(item.getTime());
            subjectEdit.setText(item.getSubject());
            roomEdit.setText(item.getRoom());

            // Add text change listeners to update the model
            subjectEdit.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    item.setSubject(s.toString());
                }
            });

            roomEdit.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    item.setRoom(s.toString());
                }
            });
        }
    }
}
