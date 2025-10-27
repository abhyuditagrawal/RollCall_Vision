package com.vision.rollcall_vision;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "rollcall_vision.db";
    private static final int DATABASE_VERSION = 3;

    // Users table
    private static final String TABLE_USERS = "users";
    private static final String COLUMN_USER_ID = "user_id";
    private static final String COLUMN_USER_NAME = "user_name";
    private static final String COLUMN_USER_EMAIL = "user_email";
    private static final String COLUMN_USER_PASSWORD = "user_password";
    private static final String COLUMN_CREATED_AT = "created_at";

    // Timetables table
    private static final String TABLE_TIMETABLES = "timetables";
    private static final String COLUMN_TIMETABLE_ID = "timetable_id";
    private static final String COLUMN_TIMETABLE_USER_ID = "user_id";
    private static final String COLUMN_TIMETABLE_IMAGE_PATH = "image_path";
    private static final String COLUMN_TIMETABLE_SCHEDULE_JSON = "schedule_json";
    private static final String COLUMN_TIMETABLE_CREATED_AT = "created_at";

    // Schedules table
    private static final String TABLE_SCHEDULES = "schedules";
    private static final String COLUMN_SCHEDULE_ID = "id";
    private static final String COLUMN_SCHEDULE_DAY = "day";
    private static final String COLUMN_SCHEDULE_TIME = "time";
    private static final String COLUMN_SCHEDULE_SUBJECT = "subject";
    private static final String COLUMN_SCHEDULE_ROOM = "room";
    private static final String COLUMN_SCHEDULE_TEACHER = "teacher";

    // SQL to create users table
    private static final String CREATE_USER_TABLE = "CREATE TABLE " + TABLE_USERS + "("
            + COLUMN_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_USER_NAME + " TEXT,"
            + COLUMN_USER_EMAIL + " TEXT UNIQUE,"
            + COLUMN_USER_PASSWORD + " TEXT,"
            + COLUMN_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP"
            + ")";

    // SQL to create timetables table
    private static final String CREATE_TIMETABLE_TABLE = "CREATE TABLE " + TABLE_TIMETABLES + "("
            + COLUMN_TIMETABLE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_TIMETABLE_USER_ID + " INTEGER,"
            + COLUMN_TIMETABLE_IMAGE_PATH + " TEXT,"
            + COLUMN_TIMETABLE_SCHEDULE_JSON + " TEXT,"
            + COLUMN_TIMETABLE_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP,"
            + "FOREIGN KEY(" + COLUMN_TIMETABLE_USER_ID + ") REFERENCES "
            + TABLE_USERS + "(" + COLUMN_USER_ID + ")"
            + ")";

    // SQL to create schedules table
    private static final String CREATE_SCHEDULES_TABLE = "CREATE TABLE " + TABLE_SCHEDULES + "("
            + COLUMN_SCHEDULE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_SCHEDULE_DAY + " TEXT,"
            + COLUMN_SCHEDULE_TIME + " TEXT,"
            + COLUMN_SCHEDULE_SUBJECT + " TEXT,"
            + COLUMN_SCHEDULE_ROOM + " TEXT,"
            + COLUMN_SCHEDULE_TEACHER + " TEXT"
            + ")";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_USER_TABLE);
        db.execSQL(CREATE_TIMETABLE_TABLE);
        db.execSQL(CREATE_SCHEDULES_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Add schedules table
            db.execSQL(CREATE_SCHEDULES_TABLE);
        }
    }

    // Hash password for security
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedPassword = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedPassword) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return password;
        }
    }

    // ============ USER METHODS ============

    /**
     * Add new user
     */
    public long addUser(String name, String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USER_NAME, name);
        values.put(COLUMN_USER_EMAIL, email.toLowerCase());
        values.put(COLUMN_USER_PASSWORD, hashPassword(password));
        long result = db.insert(TABLE_USERS, null, values);
        db.close();
        return result;
    }

    /**
     * Check if user exists
     */
    public boolean checkUser(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String[] columns = {COLUMN_USER_ID};
        String selection = COLUMN_USER_EMAIL + " = ?" + " AND " + COLUMN_USER_PASSWORD + " = ?";
        String[] selectionArgs = {email.toLowerCase(), hashPassword(password)};
        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs, null, null, null);
        int cursorCount = cursor.getCount();
        cursor.close();
        db.close();
        return cursorCount > 0;
    }

    /**
     * Check if email already exists
     */
    public boolean checkEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        String[] columns = {COLUMN_USER_ID};
        String selection = COLUMN_USER_EMAIL + " = ?";
        String[] selectionArgs = {email.toLowerCase()};
        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs, null, null, null);
        int cursorCount = cursor.getCount();
        cursor.close();
        db.close();
        return cursorCount > 0;
    }

    /**
     * Get user details by email
     */
    public User getUserByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        String[] columns = {COLUMN_USER_ID, COLUMN_USER_NAME, COLUMN_USER_EMAIL};
        String selection = COLUMN_USER_EMAIL + " = ?";
        String[] selectionArgs = {email.toLowerCase()};
        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs, null, null, null);
        User user = null;
        if (cursor.moveToFirst()) {
            user = new User();
            int userId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_USER_ID));
            user.setId(String.valueOf(userId));
            user.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USER_NAME)));
            user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USER_EMAIL)));
        }
        cursor.close();
        db.close();
        return user;
    }

    // ============ TIMETABLE METHODS ============

    /**
     * Save timetable
     */
    public long saveTimetable(String userId, String imagePath, String scheduleJson) {
        SQLiteDatabase db = this.getWritableDatabase();
        int userIdInt;
        try {
            userIdInt = Integer.parseInt(userId);
        } catch (NumberFormatException e) {
            db.close();
            return -1;
        }

        db.delete(TABLE_TIMETABLES, COLUMN_TIMETABLE_USER_ID + " = ?", new String[]{String.valueOf(userIdInt)});
        ContentValues values = new ContentValues();
        values.put(COLUMN_TIMETABLE_USER_ID, userIdInt);
        values.put(COLUMN_TIMETABLE_IMAGE_PATH, imagePath);
        values.put(COLUMN_TIMETABLE_SCHEDULE_JSON, scheduleJson);
        long result = db.insert(TABLE_TIMETABLES, null, values);
        db.close();
        return result;
    }

    /**
     * Get user's timetable
     */
    public Timetable getUserTimetable(String userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        int userIdInt;
        try {
            userIdInt = Integer.parseInt(userId);
        } catch (NumberFormatException e) {
            db.close();
            return null;
        }

        String[] columns = {COLUMN_TIMETABLE_ID, COLUMN_TIMETABLE_IMAGE_PATH, COLUMN_TIMETABLE_SCHEDULE_JSON};
        String selection = COLUMN_TIMETABLE_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(userIdInt)};
        String orderBy = COLUMN_TIMETABLE_CREATED_AT + " DESC";
        Cursor cursor = db.query(TABLE_TIMETABLES, columns, selection, selectionArgs, null, null, orderBy, "1");
        Timetable timetable = null;
        if (cursor.moveToFirst()) {
            timetable = new Timetable();
            timetable.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TIMETABLE_ID)));
            timetable.setImagePath(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIMETABLE_IMAGE_PATH)));
            timetable.setScheduleJson(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIMETABLE_SCHEDULE_JSON)));
            timetable.setUserId(String.valueOf(userIdInt));
        }
        cursor.close();
        db.close();
        return timetable;
    }

    // ============ SCHEDULE METHODS ============

    /**
     * Get all schedule items from database
     */
    public List<ScheduleItem> getAllSchedules() {
        List<ScheduleItem> scheduleList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + TABLE_SCHEDULES + " ORDER BY " + COLUMN_SCHEDULE_DAY + ", " + COLUMN_SCHEDULE_TIME;
        Cursor cursor = db.rawQuery(query, null);

        if (cursor.moveToFirst()) {
            do {
                ScheduleItem item = new ScheduleItem(
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCHEDULE_DAY)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCHEDULE_TIME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCHEDULE_SUBJECT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCHEDULE_ROOM))
                );

                int teacherIndex = cursor.getColumnIndex(COLUMN_SCHEDULE_TEACHER);
                if (teacherIndex != -1) {
                    item.setTeacher(cursor.getString(teacherIndex));
                }

                int idIndex = cursor.getColumnIndex(COLUMN_SCHEDULE_ID);
                if (idIndex != -1) {
                    item.setId(cursor.getInt(idIndex));
                }

                scheduleList.add(item);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return scheduleList;
    }

    /**
     * Insert a new schedule item
     */
    public long insertSchedule(String subject, String teacher, String startTime, String endTime, String day) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_SCHEDULE_SUBJECT, subject);
        values.put(COLUMN_SCHEDULE_TEACHER, teacher);
        values.put(COLUMN_SCHEDULE_TIME, startTime);
        values.put(COLUMN_SCHEDULE_DAY, day);
        values.put(COLUMN_SCHEDULE_ROOM, "");

        long result = db.insert(TABLE_SCHEDULES, null, values);
        db.close();

        return result;
    }

    /**
     * Save multiple schedule items at once
     * Clears existing schedules and inserts new ones
     */
    public void saveScheduleItems(List<ScheduleItem> scheduleList) {
        if (scheduleList == null || scheduleList.isEmpty()) {
            return;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        // Clear existing schedules first
        db.delete(TABLE_SCHEDULES, null, null);

        // Insert all new schedule items
        for (ScheduleItem item : scheduleList) {
            ContentValues values = new ContentValues();
            values.put(COLUMN_SCHEDULE_DAY, item.getDay());
            values.put(COLUMN_SCHEDULE_TIME, item.getTime());
            values.put(COLUMN_SCHEDULE_SUBJECT, item.getSubject());
            values.put(COLUMN_SCHEDULE_ROOM, item.getRoom());

            // Handle teacher (might be null)
            if (item.getTeacher() != null) {
                values.put(COLUMN_SCHEDULE_TEACHER, item.getTeacher());
            } else {
                values.put(COLUMN_SCHEDULE_TEACHER, "");
            }

            db.insert(TABLE_SCHEDULES, null, values);
        }

        db.close();
    }

    /**
     * Add a single schedule item
     */
    public long addScheduleItem(ScheduleItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_SCHEDULE_DAY, item.getDay());
        values.put(COLUMN_SCHEDULE_TIME, item.getTime());
        values.put(COLUMN_SCHEDULE_SUBJECT, item.getSubject());
        values.put(COLUMN_SCHEDULE_ROOM, item.getRoom());
        values.put(COLUMN_SCHEDULE_TEACHER, item.getTeacher() != null ? item.getTeacher() : "");

        long result = db.insert(TABLE_SCHEDULES, null, values);
        db.close();

        return result;
    }

    /**
     * Update an existing schedule item
     */
    public int updateScheduleItem(ScheduleItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_SCHEDULE_DAY, item.getDay());
        values.put(COLUMN_SCHEDULE_TIME, item.getTime());
        values.put(COLUMN_SCHEDULE_SUBJECT, item.getSubject());
        values.put(COLUMN_SCHEDULE_ROOM, item.getRoom());
        values.put(COLUMN_SCHEDULE_TEACHER, item.getTeacher() != null ? item.getTeacher() : "");

        int result = db.update(TABLE_SCHEDULES, values, COLUMN_SCHEDULE_ID + " = ?",
                new String[]{String.valueOf(item.getId())});
        db.close();

        return result;
    }

    /**
     * Delete a schedule item
     */
    public void deleteScheduleItem(ScheduleItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_SCHEDULES, COLUMN_SCHEDULE_ID + " = ?",
                new String[]{String.valueOf(item.getId())});
        db.close();
    }

    /**
     * Clear all schedule items
     */
    public void clearAllSchedules() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_SCHEDULES, null, null);
        db.close();
    }

    /**
     * Clear schedule (alias for clearAllSchedules)
     */
    public void clearSchedule() {
        clearAllSchedules();
    }

    // ============ ✨ NEW: DELETE ALL DATA (FOR ACCOUNT DELETION) ============

    /**
     * Delete all data from local database
     * Used when user deletes their account permanently
     */
    public void deleteAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            // Delete all data from all tables
            db.delete(TABLE_SCHEDULES, null, null);
            db.delete(TABLE_TIMETABLES, null, null);
            db.delete(TABLE_USERS, null, null);

            Log.d("DatabaseHelper", "All local data deleted successfully");
        } catch (Exception e) {
            Log.e("DatabaseHelper", "Error deleting all data", e);
        } finally {
            db.close();
        }
    }
}
