package com.iman.glassfun

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions

/**
 * On-device face detector. The bundled ML Kit model works offline after installation.
 * Detection is asynchronous so image processing never blocks the UI thread.
 */
class FaceDetectionEngine(context: Context) : AutoCloseable {
    private val detector: FaceDetector

    init {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.08f)
            .enableTracking()
            .build()
        detector = FaceDetection.getClient(options)
    }

    fun detectLargestFace(bitmap: Bitmap, onResult: (RectF?) -> Unit, onError: (Exception) -> Unit = {}) {
        val image = InputImage.fromBitmap(bitmap, 0)
        detector.process(image)
            .addOnSuccessListener { faces ->
                val largest = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                onResult(largest?.boundingBox?.let { RectF(it) })
            }
            .addOnFailureListener { error -> onError(error) }
    }

    override fun close() {
        detector.close()
    }
}
