package com.vision.rollcall_vision;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "rollcall_vision.db";
    private static final int DATABASE_VERSION = 1;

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

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_USER_TABLE);
        db.execSQL(CREATE_TIMETABLE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TIMETABLES);
        onCreate(db);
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
            return password; // Fallback (not recommended for production)
        }
    }

    // Add new user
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

    // Check if user exists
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

    // Check if email already exists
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

    // Get user details by email
    public User getUserByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        String[] columns = {COLUMN_USER_ID, COLUMN_USER_NAME, COLUMN_USER_EMAIL};
        String selection = COLUMN_USER_EMAIL + " = ?";
        String[] selectionArgs = {email.toLowerCase()};

        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs, null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            user = new User();
            // FIX: Convert int to String for Firebase compatibility
            int userId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_USER_ID));
            user.setId(String.valueOf(userId));  // ← FIXED: Convert int to String
            user.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USER_NAME)));
            user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USER_EMAIL)));
        }
        cursor.close();
        db.close();
        return user;
    }

    // Save timetable - Updated to accept String userId
    public long saveTimetable(String userId, String imagePath, String scheduleJson) {
        SQLiteDatabase db = this.getWritableDatabase();

        // Convert String userId to int for SQLite
        int userIdInt;
        try {
            userIdInt = Integer.parseInt(userId);
        } catch (NumberFormatException e) {
            // If conversion fails, return -1
            db.close();
            return -1;
        }

        // Delete existing timetable for user (keep only latest)
        db.delete(TABLE_TIMETABLES, COLUMN_TIMETABLE_USER_ID + " = ?", new String[]{String.valueOf(userIdInt)});

        ContentValues values = new ContentValues();
        values.put(COLUMN_TIMETABLE_USER_ID, userIdInt);
        values.put(COLUMN_TIMETABLE_IMAGE_PATH, imagePath);
        values.put(COLUMN_TIMETABLE_SCHEDULE_JSON, scheduleJson);

        long result = db.insert(TABLE_TIMETABLES, null, values);
        db.close();
        return result;
    }

    // Get user's timetable - Updated to accept String userId
    public Timetable getUserTimetable(String userId) {
        SQLiteDatabase db = this.getReadableDatabase();

        // Convert String userId to int for SQLite
        int userIdInt;
        try {
            userIdInt = Integer.parseInt(userId);
        } catch (NumberFormatException e) {
            // If conversion fails, return null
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
            timetable.setUserId(String.valueOf(userIdInt));  // Convert to String
        }
        cursor.close();
        db.close();
        return timetable;
    }
}
