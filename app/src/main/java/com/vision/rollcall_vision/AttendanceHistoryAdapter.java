package com.vision.rollcall_vision;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceHistoryAdapter extends RecyclerView.Adapter<AttendanceHistoryAdapter.HistoryViewHolder> {

    private List<AttendanceSession> sessions;
    private OnSessionClickListener listener;

    public interface OnSessionClickListener {
        void onSessionClick(AttendanceSession session);
    }

    public AttendanceHistoryAdapter(List<AttendanceSession> sessions, OnSessionClickListener listener) {
        this.sessions = sessions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_attendance_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        AttendanceSession session = sessions.get(position);

        // Format date
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        Date date = new Date(session.getTimestamp());

        holder.dateText.setText(dateFormat.format(date));
        holder.timeText.setText(timeFormat.format(date));
        holder.courseText.setText(session.getLectureCourse() != null ?
                session.getLectureCourse() : "Attendance Session");
        holder.studentCountText.setText(session.getTotalStudents() + " students");

        // Set match/mismatch status
        if (session.isMatch()) {
            holder.statusText.setText("Match");
            holder.statusText.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), R.color.successGreen));
        } else {
            holder.statusText.setText("Mismatch");
            holder.statusText.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), R.color.errorRed));
        }

        holder.detectedCountText.setText(session.getDetectedCount() + " detected");

        holder.sessionCard.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSessionClick(session);
            }
        });
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        CardView sessionCard;
        TextView dateText;
        TextView timeText;
        TextView courseText;
        TextView studentCountText;
        TextView statusText;
        TextView detectedCountText;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            sessionCard = itemView.findViewById(R.id.sessionCard);
            dateText = itemView.findViewById(R.id.dateText);
            timeText = itemView.findViewById(R.id.timeText);
            courseText = itemView.findViewById(R.id.courseText);
            studentCountText = itemView.findViewById(R.id.studentCountText);
            statusText = itemView.findViewById(R.id.statusText);
            detectedCountText = itemView.findViewById(R.id.detectedCountText);
        }
    }
}
