package com.vision.rollcall_vision;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Log;

import org.pytorch.IValue;
import org.pytorch.LiteModuleLoader;
import org.pytorch.Module;
import org.pytorch.Tensor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

public class StudentDetector {
    private static final String TAG = "StudentDetector";
    private Module module;
    private Context context;

    // Model input size
    private static final int INPUT_SIZE = 640;

    // Detection thresholds - UPDATED TO 0.7
    private static final float CONFIDENCE_THRESHOLD = 0.6f;  // Changed from 0.5f
    private static final float NMS_THRESHOLD = 0.4f;

    public StudentDetector(Context context) {
        this.context = context;
        try {
            module = LiteModuleLoader.load(assetFilePath(context, "student_detection.ptl"));
            Log.d(TAG, "Student detection model loaded successfully");
        } catch (IOException e) {
            Log.e(TAG, "Error loading model", e);
        }
    }

    /**
     * Detect students in the given bitmap using YOLOv8 format
     */
    public List<DetectionResult> detectStudents(Bitmap bitmap) {
        List<DetectionResult> results = new ArrayList<>();

        if (module == null) {
            Log.e(TAG, "Model not loaded");
            return results;
        }

        try {
            // NEW: Apply letterbox preprocessing
            LetterboxResult letterbox = letterboxResize(bitmap, INPUT_SIZE);

            // Convert letterboxed bitmap to tensor
            float[] inputArray = bitmapToFloatArray(letterbox.bitmap);
            FloatBuffer inputBuffer = Tensor.allocateFloatBuffer(3 * INPUT_SIZE * INPUT_SIZE);
            inputBuffer.put(inputArray);

            // Create input tensor [1, 3, 640, 640]
            Tensor inputTensor = Tensor.fromBlob(inputBuffer, new long[]{1, 3, INPUT_SIZE, INPUT_SIZE});

            // Run inference
            Tensor outputTensor = module.forward(IValue.from(inputTensor)).toTensor();

            // NEW: Parse YOLOv8 output format [1, C, N]
            results = parseYOLOv8Output(
                    outputTensor,
                    letterbox.scale,
                    letterbox.padX,
                    letterbox.padY,
                    bitmap.getWidth(),
                    bitmap.getHeight()
            );

            Log.d(TAG, "Detected " + results.size() + " students");

        } catch (Exception e) {
            Log.e(TAG, "Error during detection", e);
        }

        return results;
    }

    /**
     * NEW: Letterbox resize - maintains aspect ratio with padding
     */
    private LetterboxResult letterboxResize(Bitmap bitmap, int targetSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        // Calculate scale to fit within targetSize
        float scale = Math.min((float) targetSize / width, (float) targetSize / height);

        // Calculate new dimensions
        int newWidth = Math.round(width * scale);
        int newHeight = Math.round(height * scale);

        // Resize bitmap
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);

        // Create canvas with target size
        Bitmap letterboxed = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(letterboxed);
        canvas.drawColor(Color.rgb(114, 114, 114)); // Gray padding

        // Calculate padding
        int padX = (targetSize - newWidth) / 2;
        int padY = (targetSize - newHeight) / 2;

        // Draw resized image centered
        canvas.drawBitmap(resized, padX, padY, null);

        return new LetterboxResult(letterboxed, scale, padX, padY);
    }

    /**
     * NEW: Convert bitmap to float array (RGB, normalized to [0,1])
     */
    private float[] bitmapToFloatArray(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        float[] output = new float[3 * width * height];

        // Convert to CHW format (Channel, Height, Width) and normalize
        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            output[i] = ((pixel >> 16) & 0xFF) / 255.0f;  // R
            output[width * height + i] = ((pixel >> 8) & 0xFF) / 255.0f;  // G
            output[2 * width * height + i] = (pixel & 0xFF) / 255.0f;  // B
        }

        return output;
    }

    /**
     * NEW: Parse YOLOv8 output format [1, channels, num_detections]
     */
    private List<DetectionResult> parseYOLOv8Output(
            Tensor outputTensor,
            float scale,
            int padX,
            int padY,
            int origWidth,
            int origHeight) {

        List<DetectionResult> detections = new ArrayList<>();

        try {
            long[] shape = outputTensor.shape();  // [1, C, N]
            int channels = (int) shape[1];
            int numDetections = (int) shape[2];

            float[] outputs = outputTensor.getDataAsFloatArray();

            // Parse each detection
            for (int i = 0; i < numDetections; i++) {
                // YOLOv8 format: data is stored as [x, y, w, h, conf, ...] for each detection
                float xCenter = outputs[i];
                float yCenter = outputs[numDetections + i];
                float width = outputs[2 * numDetections + i];
                float height = outputs[3 * numDetections + i];
                float confidence = outputs[4 * numDetections + i];

                // Apply confidence threshold
                if (confidence < CONFIDENCE_THRESHOLD) {
                    continue;
                }

                // Convert XYWH to XYXY
                float left = xCenter - width / 2;
                float top = yCenter - height / 2;
                float right = xCenter + width / 2;
                float bottom = yCenter + height / 2;

                // Scale back to original image coordinates (account for letterbox)
                left = (left - padX) / scale;
                top = (top - padY) / scale;
                right = (right - padX) / scale;
                bottom = (bottom - padY) / scale;

                // Clamp to image boundaries
                left = Math.max(0, Math.min(left, origWidth - 1));
                top = Math.max(0, Math.min(top, origHeight - 1));
                right = Math.max(0, Math.min(right, origWidth - 1));
                bottom = Math.max(0, Math.min(bottom, origHeight - 1));

                RectF rect = new RectF(left, top, right, bottom);
                detections.add(new DetectionResult(rect, confidence));
            }

        } catch (Exception e) {
            Log.e(TAG, "Error parsing YOLOv8 output", e);
        }

        // Apply NMS
        return applyNMS(detections);
    }

    /**
     * Apply Non-Maximum Suppression
     */
    private List<DetectionResult> applyNMS(List<DetectionResult> detections) {
        if (detections.isEmpty()) return detections;

        // Sort by confidence (descending)
        detections.sort((a, b) -> Float.compare(b.confidence, a.confidence));

        List<DetectionResult> filtered = new ArrayList<>();

        while (!detections.isEmpty()) {
            DetectionResult best = detections.remove(0);
            filtered.add(best);

            detections.removeIf(detection ->
                    calculateIoU(best.boundingBox, detection.boundingBox) > NMS_THRESHOLD
            );
        }

        return filtered;
    }

    /**
     * Calculate Intersection over Union
     */
    private float calculateIoU(RectF box1, RectF box2) {
        float intersectionArea = calculateIntersectionArea(box1, box2);
        if (intersectionArea == 0) return 0;

        float box1Area = (box1.right - box1.left) * (box1.bottom - box1.top);
        float box2Area = (box2.right - box2.left) * (box2.bottom - box2.top);

        return intersectionArea / (box1Area + box2Area - intersectionArea);
    }

    /**
     * Calculate intersection area
     */
    private float calculateIntersectionArea(RectF box1, RectF box2) {
        float left = Math.max(box1.left, box2.left);
        float top = Math.max(box1.top, box2.top);
        float right = Math.min(box1.right, box2.right);
        float bottom = Math.min(box1.bottom, box2.bottom);

        float width = Math.max(0, right - left);
        float height = Math.max(0, bottom - top);

        return width * height;
    }

    /**
     * Draw bounding boxes on bitmap with SMALL, COMPACT text (70% reduction)
     */
    public Bitmap drawBoundingBoxes(Bitmap bitmap, List<DetectionResult> detections) {
        Bitmap mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutableBitmap);

        // ✅ Box paint - 5px thick
        Paint boxPaint = new Paint();
        boxPaint.setColor(Color.GREEN);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(2f);
        boxPaint.setAntiAlias(true);

        // ✅ Text paint - 70% SMALLER (from 28 → 8.4, rounded to 16)
        Paint textPaint = new Paint();
        textPaint.setColor(Color.GREEN);
        textPaint.setTextSize(10f);  // ✅ 70% reduction (was 28f)
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setAntiAlias(true);
        textPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);

        // ✅ Background paint - COMPACT
        Paint backgroundPaint = new Paint();
        backgroundPaint.setColor(Color.BLACK);
        backgroundPaint.setAlpha(180);
        backgroundPaint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < detections.size(); i++) {
            DetectionResult detection = detections.get(i);

            // Draw bounding box
            canvas.drawRect(detection.boundingBox, boxPaint);

            // ✅ Create COMPACT label
            String label = String.format("S%d (%.0f%%)", i + 1, detection.confidence * 100);

            // Measure text dimensions
            float textWidth = textPaint.measureText(label);
            float textHeight = textPaint.descent() - textPaint.ascent();

            // ✅ Position label INSIDE the box at the top
            float textX = detection.boundingBox.left + 6;  // Reduced padding
            float textY = detection.boundingBox.top + textHeight;

            // ✅ Draw COMPACT background rectangle
            float padding = 4f;  // Reduced padding
            canvas.drawRect(
                    textX - padding,
                    textY - textHeight + padding,
                    textX + textWidth + padding,
                    textY + padding,
                    backgroundPaint
            );

            // Draw text on top of background
            canvas.drawText(label, textX, textY, textPaint);
        }

        return mutableBitmap;
    }

    /**
     * Copy model from assets to cache
     */
    private String assetFilePath(Context context, String assetName) throws IOException {
        File file = new File(context.getFilesDir(), assetName);

        if (file.exists() && file.length() > 0) {
            return file.getAbsolutePath();
        }

        try (InputStream is = context.getAssets().open(assetName)) {
            try (OutputStream os = new FileOutputStream(file)) {
                byte[] buffer = new byte[4 * 1024];
                int read;
                while ((read = is.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                }
                os.flush();
            }
            return file.getAbsolutePath();
        }
    }

    /**
     * NEW: Letterbox result class
     */
    private static class LetterboxResult {
        Bitmap bitmap;
        float scale;
        int padX;
        int padY;

        LetterboxResult(Bitmap bitmap, float scale, int padX, int padY) {
            this.bitmap = bitmap;
            this.scale = scale;
            this.padX = padX;
            this.padY = padY;
        }
    }

    /**
     * Detection result class
     */
    public static class DetectionResult {
        public RectF boundingBox;
        public float confidence;

        public DetectionResult(RectF boundingBox, float confidence) {
            this.boundingBox = boundingBox;
            this.confidence = confidence;
        }
    }

    /**
     * Release model resources
     */
    public void release() {
        if (module != null) {
            module = null;
        }
    }
}
