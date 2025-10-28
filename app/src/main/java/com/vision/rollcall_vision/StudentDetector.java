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

    private static final int INPUT_SIZE = 640;

    private static final float CONFIDENCE_THRESHOLD = 0.6f;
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

    public List<DetectionResult> detectStudents(Bitmap bitmap) {
        List<DetectionResult> results = new ArrayList<>();

        if (module == null) {
            Log.e(TAG, "Model not loaded");
            return results;
        }

        try {
            LetterboxResult letterbox = letterboxResize(bitmap, INPUT_SIZE);

            float[] inputArray = bitmapToFloatArray(letterbox.bitmap);
            FloatBuffer inputBuffer = Tensor.allocateFloatBuffer(3 * INPUT_SIZE * INPUT_SIZE);
            inputBuffer.put(inputArray);

            Tensor inputTensor = Tensor.fromBlob(inputBuffer, new long[]{1, 3, INPUT_SIZE, INPUT_SIZE});

            Tensor outputTensor = module.forward(IValue.from(inputTensor)).toTensor();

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

    private LetterboxResult letterboxResize(Bitmap bitmap, int targetSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        float scale = Math.min((float) targetSize / width, (float) targetSize / height);

        int newWidth = Math.round(width * scale);
        int newHeight = Math.round(height * scale);

        Bitmap resized = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);

        Bitmap letterboxed = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(letterboxed);
        canvas.drawColor(Color.rgb(114, 114, 114));

        int padX = (targetSize - newWidth) / 2;
        int padY = (targetSize - newHeight) / 2;

        canvas.drawBitmap(resized, padX, padY, null);

        return new LetterboxResult(letterboxed, scale, padX, padY);
    }

    private float[] bitmapToFloatArray(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        float[] output = new float[3 * width * height];

        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            output[i] = ((pixel >> 16) & 0xFF) / 255.0f;
            output[width * height + i] = ((pixel >> 8) & 0xFF) / 255.0f;
            output[2 * width * height + i] = (pixel & 0xFF) / 255.0f;
        }

        return output;
    }

    private List<DetectionResult> parseYOLOv8Output(
            Tensor outputTensor,
            float scale,
            int padX,
            int padY,
            int origWidth,
            int origHeight) {

        List<DetectionResult> detections = new ArrayList<>();

        try {
            long[] shape = outputTensor.shape();
            int channels = (int) shape[1];
            int numDetections = (int) shape[2];

            float[] outputs = outputTensor.getDataAsFloatArray();

            for (int i = 0; i < numDetections; i++) {
                float xCenter = outputs[i];
                float yCenter = outputs[numDetections + i];
                float width = outputs[2 * numDetections + i];
                float height = outputs[3 * numDetections + i];
                float confidence = outputs[4 * numDetections + i];

                if (confidence < CONFIDENCE_THRESHOLD) {
                    continue;
                }

                float left = xCenter - width / 2;
                float top = yCenter - height / 2;
                float right = xCenter + width / 2;
                float bottom = yCenter + height / 2;

                left = (left - padX) / scale;
                top = (top - padY) / scale;
                right = (right - padX) / scale;
                bottom = (bottom - padY) / scale;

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

        return applyNMS(detections);
    }

    private List<DetectionResult> applyNMS(List<DetectionResult> detections) {
        if (detections.isEmpty()) return detections;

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

    private float calculateIoU(RectF box1, RectF box2) {
        float intersectionArea = calculateIntersectionArea(box1, box2);
        if (intersectionArea == 0) return 0;

        float box1Area = (box1.right - box1.left) * (box1.bottom - box1.top);
        float box2Area = (box2.right - box2.left) * (box2.bottom - box2.top);

        return intersectionArea / (box1Area + box2Area - intersectionArea);
    }

    private float calculateIntersectionArea(RectF box1, RectF box2) {
        float left = Math.max(box1.left, box2.left);
        float top = Math.max(box1.top, box2.top);
        float right = Math.min(box1.right, box2.right);
        float bottom = Math.min(box1.bottom, box2.bottom);

        float width = Math.max(0, right - left);
        float height = Math.max(0, bottom - top);

        return width * height;
    }

    public Bitmap drawBoundingBoxes(Bitmap bitmap, List<DetectionResult> detections) {
        Bitmap mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutableBitmap);

        Paint boxPaint = new Paint();
        boxPaint.setColor(Color.GREEN);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(2f);
        boxPaint.setAntiAlias(true);

        Paint textPaint = new Paint();
        textPaint.setColor(Color.GREEN);
        textPaint.setTextSize(10f);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setAntiAlias(true);
        textPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);

        Paint backgroundPaint = new Paint();
        backgroundPaint.setColor(Color.BLACK);
        backgroundPaint.setAlpha(180);
        backgroundPaint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < detections.size(); i++) {
            DetectionResult detection = detections.get(i);

            canvas.drawRect(detection.boundingBox, boxPaint);

            String label = String.format("S%d (%.0f%%)", i + 1, detection.confidence * 100);

            float textWidth = textPaint.measureText(label);
            float textHeight = textPaint.descent() - textPaint.ascent();

            float textX = detection.boundingBox.left + 6;
            float textY = detection.boundingBox.top + textHeight;

            float padding = 4f;
            canvas.drawRect(
                    textX - padding,
                    textY - textHeight + padding,
                    textX + textWidth + padding,
                    textY + padding,
                    backgroundPaint
            );

            canvas.drawText(label, textX, textY, textPaint);
        }

        return mutableBitmap;
    }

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

    public static class DetectionResult {
        public RectF boundingBox;
        public float confidence;

        public DetectionResult(RectF boundingBox, float confidence) {
            this.boundingBox = boundingBox;
            this.confidence = confidence;
        }
    }

    public void release() {
        if (module != null) {
            module = null;
        }
    }
}
