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
import org.pytorch.torchvision.TensorImageUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class StudentDetector {
    private static final String TAG = "StudentDetector";
    private Module module;
    private Context context;

    // Model input size - ADJUST if your model uses different size
    private static final int INPUT_SIZE = 640;

    // Detection thresholds
    private static final float CONFIDENCE_THRESHOLD = 0.5f;
    private static final float NMS_THRESHOLD = 0.4f;

    public StudentDetector(Context context) {
        this.context = context;
        try {
            // Load model from assets
            module = LiteModuleLoader.load(assetFilePath(context, "student_detection.ptl"));
            Log.d(TAG, "Student detection model loaded successfully");
        } catch (IOException e) {
            Log.e(TAG, "Error loading model", e);
        }
    }

    /**
     * Detect students in the given bitmap
     */
    public List<DetectionResult> detectStudents(Bitmap bitmap) {
        List<DetectionResult> results = new ArrayList<>();

        if (module == null) {
            Log.e(TAG, "Model not loaded");
            return results;
        }

        try {
            // Preprocess image
            Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);

            // Convert to tensor
            final Tensor inputTensor = TensorImageUtils.bitmapToFloat32Tensor(
                    resizedBitmap,
                    TensorImageUtils.TORCHVISION_NORM_MEAN_RGB,
                    TensorImageUtils.TORCHVISION_NORM_STD_RGB
            );

            // Run inference
            Tensor outputTensor = module.forward(IValue.from(inputTensor)).toTensor();

            // Get output data
            float[] outputs = outputTensor.getDataAsFloatArray();

            // Parse output
            results = parseDetectionOutput(outputs, bitmap.getWidth(), bitmap.getHeight());

            Log.d(TAG, "Detected " + results.size() + " students");

        } catch (Exception e) {
            Log.e(TAG, "Error during detection", e);
        }

        return results;
    }

    /**
     * Parse detection output
     */
    private List<DetectionResult> parseDetectionOutput(float[] outputs, int originalWidth, int originalHeight) {
        List<DetectionResult> detections = new ArrayList<>();

        // YOLO format: [batch, num_detections, 5 + num_classes]
        // where 5 = x_center, y_center, width, height, confidence

        int numClasses = 1; // Student class
        int outputSize = 5 + numClasses;
        int numDetections = outputs.length / outputSize;

        for (int i = 0; i < numDetections; i++) {
            int offset = i * outputSize;

            float xCenter = outputs[offset];
            float yCenter = outputs[offset + 1];
            float width = outputs[offset + 2];
            float height = outputs[offset + 3];
            float confidence = outputs[offset + 4];

            if (confidence > CONFIDENCE_THRESHOLD) {
                // Convert to corner coordinates
                float left = (xCenter - width / 2);
                float top = (yCenter - height / 2);
                float right = (xCenter + width / 2);
                float bottom = (yCenter + height / 2);

                // Scale to original image size
                float scaleX = (float) originalWidth / INPUT_SIZE;
                float scaleY = (float) originalHeight / INPUT_SIZE;

                RectF rect = new RectF(
                        left * scaleX,
                        top * scaleY,
                        right * scaleX,
                        bottom * scaleY
                );

                detections.add(new DetectionResult(rect, confidence));
            }
        }

        // Apply Non-Maximum Suppression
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
     * Draw bounding boxes on bitmap
     */
    public Bitmap drawBoundingBoxes(Bitmap bitmap, List<DetectionResult> detections) {
        Bitmap mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutableBitmap);

        Paint boxPaint = new Paint();
        boxPaint.setColor(Color.GREEN);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(5f);

        Paint textPaint = new Paint();
        textPaint.setColor(Color.GREEN);
        textPaint.setTextSize(40f);
        textPaint.setStyle(Paint.Style.FILL);

        Paint backgroundPaint = new Paint();
        backgroundPaint.setColor(Color.BLACK);
        backgroundPaint.setAlpha(150);

        for (int i = 0; i < detections.size(); i++) {
            DetectionResult detection = detections.get(i);

            // Draw box
            canvas.drawRect(detection.boundingBox, boxPaint);

            // Draw label with background
            String label = String.format("Student %d (%.0f%%)", i + 1, detection.confidence * 100);
            float textWidth = textPaint.measureText(label);
            float textX = detection.boundingBox.left;
            float textY = detection.boundingBox.top - 10;

            canvas.drawRect(textX, textY - 40, textX + textWidth + 10, textY, backgroundPaint);
            canvas.drawText(label, textX + 5, textY - 10, textPaint);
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
