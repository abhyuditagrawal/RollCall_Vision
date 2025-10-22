package com.vision.rollcall_vision;

import android.net.Uri;
import android.util.Log;
import androidx.annotation.NonNull;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseHelper {

    private static final String TAG = "FirebaseHelper";
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private DatabaseReference database;

    public FirebaseHelper() {
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
        this.storage = FirebaseStorage.getInstance();
        this.database = FirebaseDatabase.getInstance().getReference();
    }

    // Authentication Methods
    public void signUp(String email, String password, String name, OnAuthCompleteListener listener) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null) {
                            createUserDocument(user.getUid(), name, email, listener);
                        }
                    } else {
                        listener.onFailure(task.getException().getMessage());
                    }
                });
    }

    public void login(String email, String password, OnAuthCompleteListener listener) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        listener.onSuccess(auth.getCurrentUser().getUid());
                    } else {
                        listener.onFailure(task.getException().getMessage());
                    }
                });
    }

    public void logout() {
        auth.signOut();
    }

    public void deleteAccount(OnAuthCompleteListener listener) {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            String userId = user.getUid();
            db.collection("users").document(userId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        user.delete()
                                .addOnSuccessListener(aVoid1 -> listener.onSuccess(null))
                                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
                    })
                    .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
        } else {
            listener.onFailure("No user logged in");
        }
    }

    private void createUserDocument(String userId, String name, String email, OnAuthCompleteListener listener) {
        Map<String, Object> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email);
        user.put("createdAt", System.currentTimeMillis());
        db.collection("users").document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> listener.onSuccess(userId))
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    // User Data Methods
    public void getUserData(String userId, OnUserDataListener listener) {
        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        String email = documentSnapshot.getString("email");
                        listener.onDataLoaded(name, email);
                    } else {
                        listener.onError("User not found");
                    }
                })
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    // Timetable Methods
    public void uploadTimetableImage(String userId, Uri imageUri, OnImageUploadListener listener) {
        StorageReference imageRef = storage.getReference()
                .child("timetables/" + userId + "/" + System.currentTimeMillis() + ".jpg");
        imageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        listener.onSuccess(uri.toString());
                    });
                })
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    public void saveTimetableData(String userId, String imageUrl, String scheduleJson, OnSaveListener listener) {
        Map<String, Object> timetable = new HashMap<>();
        timetable.put("imageUrl", imageUrl);
        timetable.put("scheduleJson", scheduleJson);
        timetable.put("updatedAt", System.currentTimeMillis());
        db.collection("timetables").document(userId)
                .set(timetable)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    public void saveTimetable(String userId, String base64Image, String scheduleJson, OnAuthCompleteListener listener) {
        Map<String, Object> timetable = new HashMap<>();
        timetable.put("imageBase64", base64Image);
        timetable.put("scheduleJson", scheduleJson);
        timetable.put("updatedAt", System.currentTimeMillis());
        db.collection("timetables").document(userId)
                .set(timetable)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Timetable saved successfully for user: " + userId);
                    listener.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving timetable: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    // ============ ✨ NEW: TIMETABLE CLOUD SYNC METHODS ============

    /**
     * Save timetable schedule to Firebase Realtime Database
     */
    public void saveTimetableToCloud(String userId, List<ScheduleItem> scheduleList, OnSaveListener listener) {
        if (userId == null || scheduleList == null || scheduleList.isEmpty()) {
            listener.onFailure("Invalid data");
            return;
        }

        DatabaseReference timetableRef = database.child("timetables").child(userId);

        // Convert schedule list to map
        Map<String, Object> timetableData = new HashMap<>();
        for (int i = 0; i < scheduleList.size(); i++) {
            ScheduleItem item = scheduleList.get(i);
            Map<String, Object> itemData = new HashMap<>();
            itemData.put("day", item.getDay());
            itemData.put("time", item.getTime());
            itemData.put("subject", item.getSubject());
            itemData.put("room", item.getRoom());
            itemData.put("teacher", item.getTeacher());
            timetableData.put("schedule_" + i, itemData);
        }

        timetableData.put("lastUpdated", System.currentTimeMillis());
        timetableData.put("totalItems", scheduleList.size());

        timetableRef.setValue(timetableData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Timetable saved to cloud successfully");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save timetable to cloud: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    /**
     * Load timetable schedule from Firebase Realtime Database
     */
    public void loadTimetableFromCloud(String userId, OnTimetableLoadListener listener) {
        if (userId == null) {
            listener.onFailure("Invalid user ID");
            return;
        }

        DatabaseReference timetableRef = database.child("timetables").child(userId);

        timetableRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    List<ScheduleItem> scheduleList = new ArrayList<>();

                    for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                        // Skip metadata fields
                        if (itemSnapshot.getKey().equals("lastUpdated") ||
                                itemSnapshot.getKey().equals("totalItems")) {
                            continue;
                        }

                        String day = itemSnapshot.child("day").getValue(String.class);
                        String time = itemSnapshot.child("time").getValue(String.class);
                        String subject = itemSnapshot.child("subject").getValue(String.class);
                        String room = itemSnapshot.child("room").getValue(String.class);
                        String teacher = itemSnapshot.child("teacher").getValue(String.class);

                        if (day != null && time != null && subject != null) {
                            ScheduleItem item = new ScheduleItem(day, time, subject, room);
                            item.setTeacher(teacher);
                            scheduleList.add(item);
                        }
                    }

                    Log.d(TAG, "Loaded " + scheduleList.size() + " items from cloud");
                    listener.onSuccess(scheduleList);
                } else {
                    Log.d(TAG, "No timetable found in cloud");
                    listener.onFailure("No timetable found");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Failed to load timetable: " + error.getMessage());
                listener.onFailure(error.getMessage());
            }
        });
    }

    /**
     * Delete timetable from Firebase Realtime Database
     */
    public void deleteTimetableFromCloud(String userId, OnSaveListener listener) {
        if (userId == null) {
            listener.onFailure("Invalid user ID");
            return;
        }

        DatabaseReference timetableRef = database.child("timetables").child(userId);

        timetableRef.removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Timetable deleted from cloud");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete timetable: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    // Attendance Session Methods
    public void saveAttendanceSession(AttendanceSession session, OnSaveListener listener) {
        Map<String, Object> sessionData = new HashMap<>();
        sessionData.put("userId", session.getUserId());
        sessionData.put("userName", session.getUserName());
        sessionData.put("timestamp", session.getTimestamp());
        sessionData.put("totalStudents", session.getTotalStudents());
        sessionData.put("detectedCount", session.getDetectedCount());
        sessionData.put("isMatch", session.isMatch());
        sessionData.put("imageBase64", session.getImageBase64());

        sessionData.put("lectureCourse", session.getLectureCourse());
        sessionData.put("lectureTime", session.getLectureTime());
        sessionData.put("lectureRoom", session.getLectureRoom());
        sessionData.put("lectureInstructor", session.getLectureInstructor());

        List<Map<String, Object>> studentListData = new ArrayList<>();
        for (Student student : session.getStudentList()) {
            Map<String, Object> studentMap = new HashMap<>();
            studentMap.put("studentId", student.getStudentId());
            studentMap.put("name", student.getName());
            studentMap.put("isPresent", student.isPresent());
            studentListData.add(studentMap);
        }
        sessionData.put("studentList", studentListData);

        db.collection("attendance_sessions")
                .add(sessionData)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "Session saved with ID: " + documentReference.getId());
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving session: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    public void getUserAttendanceSessions(String userId, OnSessionsLoadedListener listener) {
        db.collection("attendance_sessions")
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AttendanceSession> sessions = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        try {
                            AttendanceSession session = new AttendanceSession();
                            session.setSessionId(doc.getId());
                            session.setUserId(doc.getString("userId"));
                            session.setUserName(doc.getString("userName"));
                            session.setTimestamp(doc.getLong("timestamp"));
                            session.setTotalStudents(doc.getLong("totalStudents").intValue());
                            session.setDetectedCount(doc.getLong("detectedCount").intValue());
                            session.setMatch(doc.getBoolean("isMatch"));
                            session.setImageBase64(doc.getString("imageBase64"));

                            session.setLectureCourse(doc.getString("lectureCourse"));
                            session.setLectureTime(doc.getString("lectureTime"));
                            session.setLectureRoom(doc.getString("lectureRoom"));
                            session.setLectureInstructor(doc.getString("lectureInstructor"));

                            List<Map<String, Object>> studentListData =
                                    (List<Map<String, Object>>) doc.get("studentList");
                            if (studentListData != null) {
                                List<Student> studentList = new ArrayList<>();
                                for (Map<String, Object> studentMap : studentListData) {
                                    Student student = new Student(
                                            (String) studentMap.get("studentId"),
                                            (String) studentMap.get("name")
                                    );
                                    student.setPresent((Boolean) studentMap.get("isPresent"));
                                    studentList.add(student);
                                }
                                session.setStudentList(studentList);
                            }

                            sessions.add(session);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing session: " + e.getMessage());
                        }
                    }
                    listener.onSessionsLoaded(sessions);
                })
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void deleteAttendanceSession(String sessionId, OnSaveListener listener) {
        db.collection("attendance_sessions")
                .document(sessionId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Session deleted: " + sessionId);
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting session: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    // Callback Interfaces
    public interface OnAuthCompleteListener {
        void onSuccess(String userId);
        void onFailure(String error);
    }

    public interface OnUserDataListener {
        void onDataLoaded(String name, String email);
        void onError(String error);
    }

    public interface OnImageUploadListener {
        void onSuccess(String imageUrl);
        void onFailure(String error);
    }

    public interface OnSaveListener {
        void onSuccess();
        void onFailure(String error);
    }

    public interface OnSessionsLoadedListener {
        void onSessionsLoaded(List<AttendanceSession> sessions);
        void onError(String error);
    }

    // ✨ NEW: Listener for timetable load operations
    public interface OnTimetableLoadListener {
        void onSuccess(List<ScheduleItem> scheduleList);
        void onFailure(String error);
    }
}
