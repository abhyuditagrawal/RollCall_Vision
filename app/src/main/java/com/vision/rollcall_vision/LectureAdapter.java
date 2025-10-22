package com.vision.rollcall_vision;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class LectureAdapter extends RecyclerView.Adapter<LectureAdapter.LectureViewHolder> {

    private List<ScheduleItem> lectures;
    private OnLectureClickListener listener;

    public interface OnLectureClickListener {
        void onLectureClick(ScheduleItem lecture);
    }

    public LectureAdapter(List<ScheduleItem> lectures, OnLectureClickListener listener) {
        this.lectures = lectures;
        this.listener = listener;
    }

    @NonNull
    @Override
    public LectureViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lecture, parent, false);
        return new LectureViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LectureViewHolder holder, int position) {
        ScheduleItem lecture = lectures.get(position);

        holder.courseText.setText(lecture.getCourse());
        holder.timeText.setText(lecture.getTime());
        holder.roomText.setText("Room: " + lecture.getRoom());
        holder.instructorText.setText(lecture.getInstructor());

        holder.lectureCard.setOnClickListener(v -> {
            if (listener != null) {
                listener.onLectureClick(lecture);
            }
        });
    }

    @Override
    public int getItemCount() {
        return lectures.size();
    }

    static class LectureViewHolder extends RecyclerView.ViewHolder {
        CardView lectureCard;
        TextView courseText;
        TextView timeText;
        TextView roomText;
        TextView instructorText;

        public LectureViewHolder(@NonNull View itemView) {
            super(itemView);
            lectureCard = itemView.findViewById(R.id.lectureCard);
            courseText = itemView.findViewById(R.id.courseText);
            timeText = itemView.findViewById(R.id.timeText);
            roomText = itemView.findViewById(R.id.roomText);
            instructorText = itemView.findViewById(R.id.instructorText);
        }
    }
}
