package com.iman.glassfun

import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.RectF
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour

data class GpuFaceFocus(val centerX: Float, val centerY: Float, val radius: Float)

data class FaceGeometry(
    val bounds: RectF,
    val contours: Map<Int, List<PointF>>,
    val frameWidth: Int = 0,
    val frameHeight: Int = 0,
    val rotationDegrees: Int = 0,
    val analysisToPreview: Matrix? = null,
    val previewWidth: Int = 0,
    val previewHeight: Int = 0
) {
    fun focusPoint(effect: String): PointF? {
        val types = when (effect) {
            "چشم فضایی", "چشم‌ماهی" -> listOf(FaceContour.LEFT_EYE, FaceContour.RIGHT_EYE)
            "بینی غول‌آسا", "عدسی محدب", "ترکیب ته استکان" -> listOf(FaceContour.NOSE_BRIDGE, FaceContour.NOSE_BOTTOM)
            "گونه بادکنکی" -> listOf(FaceContour.LEFT_CHEEK, FaceContour.RIGHT_CHEEK)
            "دهان عریض" -> listOf(FaceContour.UPPER_LIP_TOP, FaceContour.UPPER_LIP_BOTTOM, FaceContour.LOWER_LIP_TOP, FaceContour.LOWER_LIP_BOTTOM)
            else -> emptyList()
        }
        if (effect == "پیشانی غول‌آسا") {
            return PointF(bounds.centerX(), bounds.top + bounds.height() * 0.20f)
        }
        val points = types.flatMap { contours[it].orEmpty() }
        if (points.isEmpty()) return null
        return PointF(points.map { it.x }.average().toFloat(), points.map { it.y }.average().toFloat())
    }

    /** Converts ML Kit's rotation-corrected coordinates into the unrotated camera-buffer UV space. */
    fun toGpuFocus(effect: String): GpuFaceFocus? {
        if (frameWidth <= 0 || frameHeight <= 0) return null
        val rotated = rotationDegrees % 180 != 0
        val displayWidth = if (rotated) frameHeight.toFloat() else frameWidth.toFloat()
        val displayHeight = if (rotated) frameWidth.toFloat() else frameHeight.toFloat()
        val point = focusPoint(effect) ?: PointF(bounds.centerX(), bounds.centerY())
        val nx = (point.x / displayWidth).coerceIn(0f, 1f)
        val ny = (point.y / displayHeight).coerceIn(0f, 1f)
        val raw = when ((rotationDegrees % 360 + 360) % 360) {
            90 -> PointF(ny, 1f - nx)
            180 -> PointF(1f - nx, 1f - ny)
            270 -> PointF(1f - ny, nx)
            else -> PointF(nx, ny)
        }
        val radius = (maxOf(bounds.width() / displayWidth, bounds.height() / displayHeight) * 0.62f).coerceIn(0.08f, 0.8f)
        val previewPoint = PointF(raw.x * frameWidth, raw.y * frameHeight)
        val mapped = analysisToPreview
        if (mapped != null && previewWidth > 0 && previewHeight > 0) {
            val coordinates = floatArrayOf(previewPoint.x, previewPoint.y)
            mapped.mapPoints(coordinates)
            return GpuFaceFocus(
                (coordinates[0] / previewWidth).coerceIn(0f, 1f),
                1f - (coordinates[1] / previewHeight).coerceIn(0f, 1f),
                radius
            )
        }
        return GpuFaceFocus(raw.x, 1f - raw.y, radius)
    }

    companion object {
        fun from(
            face: Face,
            imageWidth: Int = maxOf(1, face.boundingBox.right),
            imageHeight: Int = maxOf(1, face.boundingBox.bottom),
            rotationDegrees: Int = 0,
            analysisToPreview: Matrix? = null,
            previewWidth: Int = 0,
            previewHeight: Int = 0
        ): FaceGeometry {
            val types = listOf(
                FaceContour.FACE, FaceContour.LEFT_EYE, FaceContour.RIGHT_EYE,
                FaceContour.NOSE_BRIDGE, FaceContour.NOSE_BOTTOM,
                FaceContour.UPPER_LIP_TOP, FaceContour.UPPER_LIP_BOTTOM, FaceContour.LOWER_LIP_TOP, FaceContour.LOWER_LIP_BOTTOM,
                FaceContour.LEFT_CHEEK, FaceContour.RIGHT_CHEEK
            )
            val contours = types.mapNotNull { type ->
                face.getContour(type)?.points?.takeIf { it.isNotEmpty() }?.let { points ->
                    type to points.map { PointF(it.x, it.y) }
                }
            }.toMap()
            return FaceGeometry(RectF(face.boundingBox), contours, imageWidth, imageHeight, rotationDegrees, analysisToPreview, previewWidth, previewHeight)
        }
    }
}
