package com.vision.rollcall_vision;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FileManager {
    private static final String TAG = "FileManager";
    private Context context;

    public FileManager(Context context) {
        this.context = context;
    }

    public String saveImageToInternalStorage(Uri imageUri, int userId) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(context.getContentResolver(), imageUri);
            return saveImageToInternalStorage(bitmap, userId);
        } catch (IOException e) {
            Log.e(TAG, "Error saving image from URI: " + e.getMessage());
            return null;
        }
    }

    public String saveImageToInternalStorage(Bitmap bitmap, int userId) {
        try {
            File directory = new File(context.getFilesDir(), "user_" + userId + "/timetables");
            if (!directory.exists()) {
                boolean created = directory.mkdirs();
                Log.d(TAG, "Directory created: " + created);
            }

            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String fileName = "timetable_" + timeStamp + ".jpg";
            File file = new File(directory, fileName);

            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.flush();
            fos.close();

            Log.d(TAG, "Image saved to: " + file.getAbsolutePath());
            return file.getAbsolutePath();
        } catch (IOException e) {
            Log.e(TAG, "Error saving bitmap: " + e.getMessage());
            return null;
        }
    }

    public File getTimetableImage(String imagePath) {
        return new File(imagePath);
    }

    public Bitmap getTimetableBitmap(String imagePath) {
        if (imagePath != null && !imagePath.isEmpty()) {
            File file = new File(imagePath);
            if (file.exists()) {
                return BitmapFactory.decodeFile(imagePath);
            }
        }
        return null;
    }

    public boolean deleteTimetableImage(String imagePath) {
        if (imagePath != null && !imagePath.isEmpty()) {
            File file = new File(imagePath);
            if (file.exists()) {
                boolean deleted = file.delete();
                Log.d(TAG, "Image deleted: " + deleted);
                return deleted;
            }
        }
        return false;
    }

    public File[] getUserTimetableImages(int userId) {
        File directory = new File(context.getFilesDir(), "user_" + userId + "/timetables");
        if (directory.exists()) {
            return directory.listFiles();
        }
        return new File[0];
    }
}
