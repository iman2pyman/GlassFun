package com.iman.glassfun

import android.graphics.PointF
import android.graphics.RectF
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour

data class FaceGeometry(val bounds: RectF, val contours: Map<Int, List<PointF>>) {
    fun focusPoint(effect: String): PointF? {
        val types = when (effect) {
            "چشم فضایی", "چشم‌ماهی" -> listOf(FaceContour.LEFT_EYE, FaceContour.RIGHT_EYE)
            "بینی غول‌آسا", "عدسی محدب", "ترکیب ته استکان" -> listOf(FaceContour.NOSE_BRIDGE, FaceContour.NOSE_BOTTOM)
            "گونه بادکنکی" -> listOf(FaceContour.LEFT_CHEEK, FaceContour.RIGHT_CHEEK)
            "دهان عریض" -> listOf(FaceContour.UPPER_LIP_TOP, FaceContour.UPPER_LIP_BOTTOM, FaceContour.LOWER_LIP_TOP, FaceContour.LOWER_LIP_BOTTOM)
            else -> emptyList()
        }
        val points = types.flatMap { contours[it].orEmpty() }
        if (points.isEmpty()) return null
        return PointF(points.map { it.x }.average().toFloat(), points.map { it.y }.average().toFloat())
    }

    companion object {
        fun from(face: Face): FaceGeometry {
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
            return FaceGeometry(RectF(face.boundingBox), contours)
        }
    }
}
