package com.iman.glassfun

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import android.graphics.Matrix
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.atomic.AtomicBoolean

/** Extracts lightweight live facial geometry for the GPU preview stage. */
class LiveFaceAnalyzer(private val onFaceGeometry: (FaceGeometry?) -> Unit) : ImageAnalysis.Analyzer, AutoCloseable {
    private val processing = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    @Volatile private var previewMatrixValues: FloatArray? = null
    @Volatile private var previewWidth: Int = 0
    @Volatile private var previewHeight: Int = 0
    private val detector: FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.08f)
            .build()
    )

    fun updatePreviewTransform(sensorToPreviewBuffer: Matrix, width: Int, height: Int) {
        previewMatrixValues = FloatArray(9).also(sensorToPreviewBuffer::getValues)
        previewWidth = width
        previewHeight = height
    }

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || !processing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }
        try {
            val previewValues = previewMatrixValues?.clone()
            val targetPreviewWidth = previewWidth
            val targetPreviewHeight = previewHeight
            detector.process(InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees))
                .addOnSuccessListener { faces ->
                    if (!closed.get()) {
                        val geometry = faces.maxByOrNull {
                            it.boundingBox.width() * it.boundingBox.height()
                        }?.let { face ->
                            var analysisToPreview: Matrix? = null
                            if (previewValues != null && targetPreviewWidth > 0 && targetPreviewHeight > 0) {
                                val sensorToAnalysis = Matrix(imageProxy.imageInfo.sensorToBufferTransformMatrix)
                                val analysisToSensor = Matrix()
                                if (sensorToAnalysis.invert(analysisToSensor)) {
                                    val sensorToPreview = Matrix().apply { setValues(previewValues) }
                                    analysisToPreview = Matrix().apply { setConcat(sensorToPreview, analysisToSensor) }
                                }
                            }
                            FaceGeometry.from(
                                face,
                                imageProxy.width,
                                imageProxy.height,
                                imageProxy.imageInfo.rotationDegrees,
                                analysisToPreview,
                                targetPreviewWidth,
                                targetPreviewHeight
                            )
                        }
                        onFaceGeometry(geometry)
                    }
                }
                .addOnFailureListener { if (!closed.get()) onFaceGeometry(null) }
                .addOnCompleteListener {
                    processing.set(false)
                    imageProxy.close()
                }
        } catch (_: Exception) {
            processing.set(false)
            imageProxy.close()
            if (!closed.get()) onFaceGeometry(null)
        }
    }

    override fun close() {
        closed.set(true)
        detector.close()
    }
}
