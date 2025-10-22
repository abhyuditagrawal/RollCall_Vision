package com.vision.rollcall_vision;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StudentListAdapter extends RecyclerView.Adapter<StudentListAdapter.StudentViewHolder> {

    private List<Student> studentList;

    public StudentListAdapter(List<Student> studentList) {
        this.studentList = studentList;
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student, parent, false);
        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        Student student = studentList.get(position);

        holder.studentIdText.setText(student.getStudentId());
        holder.studentNameText.setText(student.getName());

        if (student.isPresent()) {
            holder.statusText.setText("Present");
            holder.statusText.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), R.color.successGreen));
        } else {
            holder.statusText.setText("Absent");
            holder.statusText.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), R.color.errorRed));
        }
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {
        TextView studentIdText;
        TextView studentNameText;
        TextView statusText;

        public StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            studentIdText = itemView.findViewById(R.id.studentIdText);
            studentNameText = itemView.findViewById(R.id.studentNameText);
            statusText = itemView.findViewById(R.id.statusText);
        }
    }
}
