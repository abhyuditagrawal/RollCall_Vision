package com.vision.rollcall_vision;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;

public class ManageRosterActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private FloatingActionButton fabAddStudent;
    private ArrayList<Student> studentList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_roster);

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewStudents);
        fabAddStudent = findViewById(R.id.fabAddStudent);

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Load students (placeholder for now)
        loadStudents();

        // FAB click listener
        fabAddStudent.setOnClickListener(v -> {
            Toast.makeText(this, "Add Student - Coming Soon", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadStudents() {
        // TODO: Load students from database/Firebase
        studentList = new ArrayList<>();

        // Placeholder data
        for (int i = 1; i <= 10; i++) {
            studentList.add(new Student("STU" + i, "Student " + i));
        }

        Toast.makeText(this, "Loaded " + studentList.size() + " students", Toast.LENGTH_SHORT).show();
    }
}
