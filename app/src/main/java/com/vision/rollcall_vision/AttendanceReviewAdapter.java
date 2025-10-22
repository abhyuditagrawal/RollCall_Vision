package com.vision.rollcall_vision;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AttendanceReviewAdapter extends RecyclerView.Adapter<AttendanceReviewAdapter.ViewHolder> {

    private List<Student> studentList;
    private OnStudentClickListener listener;

    public interface OnStudentClickListener {
        void onStudentClicked(Student student, int position);
    }

    public AttendanceReviewAdapter(List<Student> studentList, OnStudentClickListener listener) {
        this.studentList = studentList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_attendance_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Student student = studentList.get(position);

        holder.studentIdText.setText(student.getStudentId());
        holder.studentNameText.setText(student.getName());
        holder.attendanceCheckbox.setChecked(student.isPresent());

        // ✨ CHANGE ENTIRE CARD COLOR based on present/absent
        if (student.isPresent()) {
            // Present - GREEN card
            holder.studentCard.setCardBackgroundColor(Color.parseColor("#4CAF50"));
        } else {
            // Absent - RED card
            holder.studentCard.setCardBackgroundColor(Color.parseColor("#F44336"));
        }

        // Handle clicks on the entire card
        View.OnClickListener clickListener = v -> {
            if (listener != null) {
                listener.onStudentClicked(student, position);
            }
        };

        holder.studentCard.setOnClickListener(clickListener);
        holder.attendanceCheckbox.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CardView studentCard;
        TextView studentIdText;
        TextView studentNameText;
        CheckBox attendanceCheckbox;

        ViewHolder(View itemView) {
            super(itemView);
            studentCard = itemView.findViewById(R.id.studentCard);
            studentIdText = itemView.findViewById(R.id.studentIdText);
            studentNameText = itemView.findViewById(R.id.studentNameText);
            attendanceCheckbox = itemView.findViewById(R.id.attendanceCheckbox);
        }
    }
}
