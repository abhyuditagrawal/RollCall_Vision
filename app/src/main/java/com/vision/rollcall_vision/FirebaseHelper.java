package com.vision.rollcall_vision;

import android.net.Uri;
import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseHelper {
    private static final String TAG = "FirebaseHelper";

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;
    private final FirebaseStorage storage;

    // Firestore Collections
    private static final String USERS_COLLECTION = "users";
    private static final String TIMETABLES_COLLECTION = "timetables";
    private static final String ATTENDANCE_COLLECTION = "attendance_sessions";

    public FirebaseHelper() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        Log.d(TAG, "FirebaseHelper initialized");
    }

    // ==================== AUTHENTICATION ====================

    public interface AuthCallback {
        void onSuccess(String userId);
        void onFailure(String error);
    }

    /**
     * Sign up a new user with email and password
     */
    public void signUpUser(String name, String email, String password, AuthCallback callback) {
        Log.d(TAG, "Attempting to sign up user: " + email);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            String userId = firebaseUser.getUid();
                            Log.d(TAG, "User created in Firebase Auth: " + userId);

                            // Save additional user data to Firestore
                            saveUserToFirestore(userId, name, email, callback);
                        }
                    } else {
                        String error = task.getException() != null ?
                                task.getException().getMessage() : "Sign up failed";
                        Log.e(TAG, "Sign up failed: " + error);
                        callback.onFailure(error);
                    }
                });
    }

    /**
     * Save user data to Firestore
     */
    private void saveUserToFirestore(String userId, String name, String email, AuthCallback callback) {
        Map<String, Object> user = new HashMap<>();
        user.put("userId", userId);
        user.put("name", name);
        user.put("email", email);
        user.put("createdAt", System.currentTimeMillis());

        db.collection(USERS_COLLECTION).document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User data saved to Firestore: " + userId);
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving user to Firestore: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Login user with email and password
     */
    public void loginUser(String email, String password, AuthCallback callback) {
        Log.d(TAG, "Attempting to login user: " + email);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            Log.d(TAG, "Login successful: " + user.getUid());
                            callback.onSuccess(user.getUid());
                        }
                    } else {
                        String error = task.getException() != null ?
                                task.getException().getMessage() : "Login failed";
                        Log.e(TAG, "Login failed: " + error);
                        callback.onFailure(error);
                    }
                });
    }

    /**
     * Logout current user
     */
    public void logoutUser() {
        mAuth.signOut();
        Log.d(TAG, "User logged out");
    }

    /**
     * Get currently logged in user
     */
    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    /**
     * Check if user is logged in
     */
    public boolean isUserLoggedIn() {
        return mAuth.getCurrentUser() != null;
    }

    /**
     * Get current user ID
     */
    public String getCurrentUserId() {
        FirebaseUser user = mAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    // ==================== FIRESTORE DATABASE ====================

    public interface DataCallback {
        void onSuccess(DocumentSnapshot document);
        void onFailure(String error);
    }

    /**
     * Get user data from Firestore
     */
    public void getUserData(String userId, DataCallback callback) {
        Log.d(TAG, "Fetching user data for: " + userId);

        db.collection(USERS_COLLECTION).document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Log.d(TAG, "User data retrieved successfully");
                        callback.onSuccess(documentSnapshot);
                    } else {
                        Log.w(TAG, "User document does not exist");
                        callback.onFailure("User data not found");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching user data: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Save timetable data to Firestore
     */
    public void saveTimetable(String userId, String imageUrl, String scheduleJson, AuthCallback callback) {
        Log.d(TAG, "Saving timetable for user: " + userId);

        Map<String, Object> timetable = new HashMap<>();
        timetable.put("userId", userId);
        timetable.put("imageUrl", imageUrl);
        timetable.put("scheduleJson", scheduleJson);
        timetable.put("createdAt", System.currentTimeMillis());
        timetable.put("updatedAt", System.currentTimeMillis());

        db.collection(TIMETABLES_COLLECTION).document(userId)
                .set(timetable)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Timetable saved successfully");
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving timetable: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Get timetable data from Firestore
     */
    public void getTimetable(String userId, DataCallback callback) {
        Log.d(TAG, "Fetching timetable for user: " + userId);

        db.collection(TIMETABLES_COLLECTION).document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Log.d(TAG, "Timetable retrieved successfully");
                        callback.onSuccess(documentSnapshot);
                    } else {
                        Log.w(TAG, "Timetable document does not exist");
                        callback.onFailure("Timetable not found");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching timetable: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    // ==================== FIREBASE STORAGE ====================

    public interface UploadCallback {
        void onSuccess(String downloadUrl);
        void onProgress(int progress);
        void onFailure(String error);
    }

    /**
     * Upload image to Firebase Storage
     */
    public void uploadTimetableImage(Uri imageUri, String userId, UploadCallback callback) {
        Log.d(TAG, "Uploading timetable image for user: " + userId);

        String fileName = "timetable_" + System.currentTimeMillis() + ".jpg";
        StorageReference imageRef = storage.getReference()
                .child("timetables")
                .child(userId)
                .child(fileName);

        UploadTask uploadTask = imageRef.putFile(imageUri);

        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
            Log.d(TAG, "Upload progress: " + (int) progress + "%");
            callback.onProgress((int) progress);
        }).addOnSuccessListener(taskSnapshot -> {
            // Get download URL
            imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                String downloadUrl = uri.toString();
                Log.d(TAG, "Image uploaded successfully: " + downloadUrl);
                callback.onSuccess(downloadUrl);
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Error getting download URL: " + e.getMessage());
                callback.onFailure(e.getMessage());
            });
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Error uploading image: " + e.getMessage());
            callback.onFailure(e.getMessage());
        });
    }

    /**
     * Get Storage reference for timetable images
     */
    public StorageReference getTimetableStorageRef(String userId) {
        return storage.getReference()
                .child("timetables")
                .child(userId);
    }

    // ==================== ACCOUNT DELETION ====================

    /**
     * Delete user account completely (Authentication + Firestore data)
     */
    public void deleteUserAccount(AuthCallback callback) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            callback.onFailure("No user logged in");
            return;
        }

        String userId = user.getUid();
        Log.d(TAG, "Starting account deletion for user: " + userId);

        // Step 1: Delete user data from Firestore
        deleteUserData(userId, new AuthCallback() {
            @Override
            public void onSuccess(String id) {
                // Step 2: Delete timetable data
                deleteTimetableData(userId, new AuthCallback() {
                    @Override
                    public void onSuccess(String id) {
                        // Step 3: Delete Firebase Authentication account
                        user.delete().addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Log.d(TAG, "User account deleted successfully");
                                callback.onSuccess(userId);
                            } else {
                                String error = task.getException() != null ?
                                        task.getException().getMessage() : "Failed to delete account";
                                Log.e(TAG, "Failed to delete auth account: " + error);
                                callback.onFailure(error);
                            }
                        });
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.w(TAG, "Failed to delete timetable data, continuing: " + error);
                        // Continue to delete auth account even if timetable deletion fails
                        user.delete().addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                callback.onSuccess(userId);
                            } else {
                                callback.onFailure(task.getException().getMessage());
                            }
                        });
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                Log.w(TAG, "Failed to delete user data, continuing: " + error);
                // Continue even if user data deletion fails
                deleteTimetableData(userId, new AuthCallback() {
                    @Override
                    public void onSuccess(String id) {
                        user.delete().addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                callback.onSuccess(userId);
                            } else {
                                callback.onFailure(task.getException().getMessage());
                            }
                        });
                    }

                    @Override
                    public void onFailure(String error) {
                        user.delete().addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                callback.onSuccess(userId);
                            } else {
                                callback.onFailure(task.getException().getMessage());
                            }
                        });
                    }
                });
            }
        });
    }

    /**
     * Delete user data from Firestore
     */
    private void deleteUserData(String userId, AuthCallback callback) {
        db.collection(USERS_COLLECTION).document(userId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User data deleted from Firestore");
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting user data: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Delete timetable data from Firestore
     */
    private void deleteTimetableData(String userId, AuthCallback callback) {
        db.collection(TIMETABLES_COLLECTION).document(userId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Timetable data deleted from Firestore");
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting timetable data: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    // ==================== ATTENDANCE SESSIONS ====================

    /**
     * Save attendance session to Firestore
     */
    public void saveAttendanceSession(AttendanceSession session, AuthCallback callback) {
        Log.d(TAG, "Saving attendance session for user: " + session.getUserId());

        Map<String, Object> sessionData = new HashMap<>();
        sessionData.put("userId", session.getUserId());
        sessionData.put("userName", session.getUserName());
        sessionData.put("timestamp", session.getTimestamp());
        sessionData.put("totalStudents", session.getTotalStudents());
        sessionData.put("detectedCount", session.getDetectedCount());
        sessionData.put("isMatch", session.isMatch());
        sessionData.put("imageBase64", session.getImageBase64());

        // Convert student list to map
        List<Map<String, Object>> studentListData = new ArrayList<>();
        if (session.getStudentList() != null) {
            for (Student student : session.getStudentList()) {
                Map<String, Object> studentMap = new HashMap<>();
                studentMap.put("studentId", student.getStudentId());
                studentMap.put("name", student.getName());
                studentMap.put("isPresent", student.isPresent());
                studentListData.add(studentMap);
            }
        }
        sessionData.put("studentList", studentListData);

        db.collection(ATTENDANCE_COLLECTION)
                .add(sessionData)
                .addOnSuccessListener(documentReference -> {
                    String sessionId = documentReference.getId();
                    Log.d(TAG, "Attendance session saved with ID: " + sessionId);
                    callback.onSuccess(sessionId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving attendance session: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Get all attendance sessions for a user
     */
    public void getAttendanceSessions(String userId, AttendanceListCallback callback) {
        Log.d(TAG, "Fetching attendance sessions for user: " + userId);

        db.collection(ATTENDANCE_COLLECTION)
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AttendanceSession> sessions = new ArrayList<>();

                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        AttendanceSession session = new AttendanceSession();
                        session.setSessionId(document.getId());
                        session.setUserId(document.getString("userId"));
                        session.setUserName(document.getString("userName"));

                        Long timestamp = document.getLong("timestamp");
                        session.setTimestamp(timestamp != null ? timestamp : 0L);

                        Long totalStudents = document.getLong("totalStudents");
                        session.setTotalStudents(totalStudents != null ? totalStudents.intValue() : 0);

                        Long detectedCount = document.getLong("detectedCount");
                        session.setDetectedCount(detectedCount != null ? detectedCount.intValue() : 0);

                        Boolean isMatch = document.getBoolean("isMatch");
                        session.setMatch(isMatch != null ? isMatch : false);

                        session.setImageBase64(document.getString("imageBase64"));

                        // Parse student list
                        List<Map<String, Object>> studentListData = (List<Map<String, Object>>) document.get("studentList");
                        if (studentListData != null) {
                            List<Student> studentList = new ArrayList<>();
                            for (Map<String, Object> studentMap : studentListData) {
                                Student student = new Student();
                                student.setStudentId((String) studentMap.get("studentId"));
                                student.setName((String) studentMap.get("name"));
                                Boolean present = (Boolean) studentMap.get("isPresent");
                                student.setPresent(present != null ? present : false);
                                studentList.add(student);
                            }
                            session.setStudentList(studentList);
                        }

                        sessions.add(session);
                    }

                    Log.d(TAG, "Retrieved " + sessions.size() + " attendance sessions");
                    callback.onSuccess(sessions);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching attendance sessions: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Callback for attendance list operations
     */
    public interface AttendanceListCallback {
        void onSuccess(List<AttendanceSession> sessions);
        void onFailure(String error);
    }
}
