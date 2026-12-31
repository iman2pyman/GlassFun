package com.iman.glassfun

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions

/** On-device ML Kit face detector. The bundled model works offline after installation. */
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

    fun detectLargestFace(bitmap: Bitmap, onResult: (FaceGeometry?) -> Unit, onError: (Exception) -> Unit = {}) {
        detector.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { faces ->
                onResult(faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }?.let { FaceGeometry.from(it) })
            }
            .addOnFailureListener { error -> onError(error) }
    }

    override fun close() = detector.close()
}
