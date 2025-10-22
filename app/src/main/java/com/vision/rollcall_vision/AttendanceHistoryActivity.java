package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class AttendanceHistoryActivity extends AppCompatActivity {

    private RecyclerView historyRecyclerView;
    private ProgressBar loadingProgress;
    private TextView emptyText;
    private AttendanceHistoryAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private List<AttendanceSession> sessionList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_history);

        // Initialize views
        historyRecyclerView = findViewById(R.id.historyRecyclerView);
        loadingProgress = findViewById(R.id.loadingProgress);
        emptyText = findViewById(R.id.emptyText);

        // Initialize helpers
        firebaseHelper = new FirebaseHelper();
        sessionManager = new SessionManager(this);
        sessionList = new ArrayList<>();

        // Setup RecyclerView
        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AttendanceHistoryAdapter(sessionList, this::onSessionClick);
        historyRecyclerView.setAdapter(adapter);

        // Load attendance sessions
        loadAttendanceSessions();
    }

    private void loadAttendanceSessions() {
        String userId = sessionManager.getUserId();

        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        showLoading(true);

        firebaseHelper.getUserAttendanceSessions(userId, new FirebaseHelper.OnSessionsLoadedListener() {
            @Override
            public void onSessionsLoaded(List<AttendanceSession> sessions) {
                showLoading(false);
                sessionList.clear();
                sessionList.addAll(sessions);
                adapter.notifyDataSetChanged();

                if (sessions.isEmpty()) {
                    emptyText.setVisibility(View.VISIBLE);
                    historyRecyclerView.setVisibility(View.GONE);
                } else {
                    emptyText.setVisibility(View.GONE);
                    historyRecyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String error) {
                showLoading(false);
                Toast.makeText(AttendanceHistoryActivity.this,
                        "Error: " + error, Toast.LENGTH_SHORT).show();
                emptyText.setVisibility(View.VISIBLE);
                emptyText.setText("Failed to load sessions");
            }
        });
    }

    private void onSessionClick(AttendanceSession session) {
        Intent intent = new Intent(this, SessionDetailActivity.class);
        intent.putExtra("session", session);
        startActivity(intent);
    }

    private void showLoading(boolean show) {
        loadingProgress.setVisibility(show ? View.VISIBLE : View.GONE);
        historyRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload sessions when returning from detail screen
        loadAttendanceSessions();
    }
}
