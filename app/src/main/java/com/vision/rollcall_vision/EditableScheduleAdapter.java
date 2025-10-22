package com.vision.rollcall_vision;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class EditableScheduleAdapter extends RecyclerView.Adapter<EditableScheduleAdapter.ViewHolder> {

    private List<ScheduleItem> scheduleList;
    private OnItemActionListener editListener;
    private OnItemActionListener deleteListener;

    public interface OnItemActionListener {
        void onItemAction(ScheduleItem item, int position);
    }

    public EditableScheduleAdapter(List<ScheduleItem> scheduleList,
                                   OnItemActionListener editListener,
                                   OnItemActionListener deleteListener) {
        this.scheduleList = scheduleList;
        this.editListener = editListener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_schedule_editable, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScheduleItem item = scheduleList.get(position);
        holder.bind(item, position);
    }

    @Override
    public int getItemCount() {
        return scheduleList.size();
    }

    public void updateSchedule(List<ScheduleItem> newSchedule) {
        this.scheduleList = newSchedule;
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private TextView subjectText, timeText, roomText, teacherText;
        private ImageButton editButton, deleteButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            subjectText = itemView.findViewById(R.id.subjectText);
            timeText = itemView.findViewById(R.id.timeText);
            roomText = itemView.findViewById(R.id.roomText);
            teacherText = itemView.findViewById(R.id.teacherText);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }

        public void bind(ScheduleItem item, int position) {
            subjectText.setText(item.getSubject());
            timeText.setText(item.getTime());
            roomText.setText(item.getRoom());

            if (item.getTeacher() != null && !item.getTeacher().isEmpty()) {
                teacherText.setText(item.getTeacher());
                teacherText.setVisibility(View.VISIBLE);
            } else {
                teacherText.setVisibility(View.GONE);
            }

            editButton.setOnClickListener(v -> {
                if (editListener != null) {
                    editListener.onItemAction(item, position);
                }
            });

            deleteButton.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onItemAction(item, position);
                }
            });
        }
    }
}
