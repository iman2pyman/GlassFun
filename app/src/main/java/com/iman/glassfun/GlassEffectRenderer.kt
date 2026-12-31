package com.iman.glassfun

import android.graphics.Bitmap
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lightweight CPU image-warping fallback for entry-level devices.
 * Coordinates are normalized to the source bitmap dimensions.
 */
object GlassEffectRenderer {
    fun render(source: Bitmap, effect: String, intensity: Float, faceBounds: RectF? = null, faceGeometry: FaceGeometry? = null): Bitmap {
        if (effect == "طبیعی" || intensity <= 0f) return source.copy(Bitmap.Config.ARGB_8888, true)

        val input = source.copy(Bitmap.Config.ARGB_8888, false)
        val width = input.width
        val height = input.height
        if (width < 2 || height < 2) return input.copy(Bitmap.Config.ARGB_8888, true)

        val src = IntArray(width * height)
        input.getPixels(src, 0, width, 0, 0, width, height)
        val out = IntArray(src.size)
        val face = faceBounds?.let { RectF(it).apply { intersect(0f, 0f, width.toFloat(), height.toFloat()) } }
        val cx = face?.centerX() ?: width * 0.5f
        val cy = face?.centerY() ?: height * 0.48f
        val radius = face?.let { min(it.width(), it.height()) * 0.58f } ?: (min(width, height) * 0.34f)
        val amount = intensity.coerceIn(0f, 1f)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val dx = (x - cx) / radius
                val dy = (y - cy) / radius
                val r2 = dx * dx + dy * dy
                var sx = x.toFloat()
                var sy = y.toFloat()

                when (effect) {
                    "چشم فضایی", "بینی غول‌آسا", "گونه بادکنکی", "دهان عریض",
                    "صورت دراز", "پیشانی غول‌آسا", "چشم‌ماهی", "صورت فشرده",
                    "عدسی محدب", "شیشه موج‌دار", "تصویر دوتایی", "ترکیب ته استکان" -> {
                        val local = max(0f, 1f - r2)
                        val radial = when (effect) {
                            "چشم فضایی" -> -0.42f
                            "بینی غول‌آسا" -> -0.62f
                            "گونه بادکنکی" -> -0.48f
                            "دهان عریض" -> 0.30f
                            "صورت دراز" -> 0.22f
                            "پیشانی غول‌آسا" -> -0.36f
                            "چشم‌ماهی" -> -0.72f
                            "صورت فشرده" -> 0.48f
                            "عدسی محدب" -> -0.38f
                            "شیشه موج‌دار" -> 0.10f
                            "تصویر دوتایی" -> 0.06f
                            else -> -0.52f
                        } * amount

                        val verticalFocus = when (effect) {
                            "چشم فضایی" -> 0.34f
                            "بینی غول‌آسا" -> 0.54f
                            "گونه بادکنکی" -> 0.62f
                            "دهان عریض" -> 0.72f
                            "پیشانی غول‌آسا" -> 0.18f
                            else -> 0.50f
                        }
                        val focusY = if (face != null) {
                            face.top + face.height() * verticalFocus - cy
                        } else {
                            (verticalFocus - 0.48f) * height
                        }
                        val focusX = if (effect == "گونه بادکنکی") {
                            if (x < cx) -(face?.width() ?: width.toFloat()) * 0.16f else (face?.width() ?: width.toFloat()) * 0.16f
                        } else 0f
                        val featureFocus = faceGeometry?.focusPoint(effect)
                        val targetX = featureFocus?.x ?: (cx + focusX)
                        val targetY = featureFocus?.y ?: (cy + focusY)
                        val fx = x - targetX
                        val fy = y - targetY
                        val fr = sqrt((fx * fx + fy * fy).toDouble()).toFloat() / radius
                        val influence = max(0f, 1f - fr) * amount
                        val scale = 1f + radial * influence
                        sx = targetX + fx * scale
                        sy = targetY + fy * scale

                        if (effect == "صورت دراز") sy = cy + (y - cy) * (1f + 0.45f * influence)
                        if (effect == "صورت فشرده") sy = cy + (y - cy) * (1f - 0.38f * influence)
                        if (effect == "دهان عریض") sx = cx + (x - cx) * (1f + 0.55f * influence)
                        if (effect == "شیشه موج‌دار" || effect == "ترکیب ته استکان") {
                            val wave = kotlin.math.sin(y * 0.055f + x * 0.018f) * 10f * amount * influence
                            sx += wave
                            sy += kotlin.math.cos(x * 0.045f) * 5f * amount * influence
                        }
                        if (effect == "تصویر دوتایی") sx += kotlin.math.sin(y * 0.025f) * 9f * amount * influence
                    }
                }

                val ix = min(width - 1, max(0, sx.toInt()))
                val iy = min(height - 1, max(0, sy.toInt()))
                out[y * width + x] = src[iy * width + ix]
            }
        }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            it.setPixels(out, 0, width, 0, 0, width, height)
        }
    }
}
