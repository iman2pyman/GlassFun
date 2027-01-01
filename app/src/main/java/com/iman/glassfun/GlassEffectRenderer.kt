package com.iman.glassfun

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * CPU image warping for still images. Every effect has a dedicated deformation
 * so its visible direction matches the effect name.
 */
object GlassEffectRenderer {
    fun render(
        source: Bitmap,
        effect: String,
        intensity: Float,
        faceBounds: RectF? = null,
        faceGeometry: FaceGeometry? = null
    ): Bitmap {
        if (effect == "طبیعی" || intensity <= 0f) return source.copy(Bitmap.Config.ARGB_8888, true)

        val input = source.copy(Bitmap.Config.ARGB_8888, false)
        val width = input.width
        val height = input.height
        if (width < 2 || height < 2) return input.copy(Bitmap.Config.ARGB_8888, true)

        val src = IntArray(width * height)
        input.getPixels(src, 0, width, 0, 0, width, height)
        val out = IntArray(src.size)
        val face = faceBounds?.let {
            RectF(it).apply { intersect(0f, 0f, width.toFloat(), height.toFloat()) }
        }
        val cx = face?.centerX() ?: width * 0.5f
        val cy = face?.centerY() ?: height * 0.48f
        val radius = face?.let { min(it.width(), it.height()) * 0.62f }
            ?: (min(width, height) * 0.38f)
        val amount = intensity.coerceIn(0f, 1f) * 1.5f
        val focus = faceGeometry?.focusPoint(effect)
        val targetX = focus?.x ?: cx
        val targetY = focus?.y ?: when (effect) {
            "پیشانی غول‌آسا" -> face?.let { it.top + it.height() * 0.20f } ?: height * 0.30f
            else -> cy
        }

        fun sample(x: Float, y: Float): Int {
            val ix = x.toInt().coerceIn(0, width - 1)
            val iy = y.toInt().coerceIn(0, height - 1)
            return src[iy * width + ix]
        }

        for (y in 0 until height) {
            for (x in 0 until width) {
                val px = x.toFloat()
                val py = y.toFloat()
                val dx = px - targetX
                val dy = py - targetY
                val distance = sqrt(dx * dx + dy * dy) / radius.coerceAtLeast(1f)
                val influence = (1f - distance).coerceIn(0f, 1f).let { it * it } * amount
                var sx = px
                var sy = py

                when (effect) {
                    "دهان عریض" -> {
                        // Pull source pixels toward the lip center: the output mouth grows.
                        sx = targetX + dx * (1f - 0.78f * influence)
                        sy = targetY + dy * (1f - 0.12f * influence)
                    }
                    "پیشانی غول‌آسا" -> {
                        // Expand only the upper-face region around the forehead focus.
                        sx = targetX + dx * (1f - 0.62f * influence)
                        sy = targetY + dy * (1f - 0.42f * influence)
                    }
                    "صورت دراز" -> {
                        val local = (1f - (py - cy).let { kotlin.math.abs(it) } / radius).coerceIn(0f, 1f) * amount
                        sy = cy + (py - cy) * (1f - 0.48f * local)
                    }
                    "صورت فشرده" -> {
                        val local = (1f - kotlin.math.abs(py - cy) / radius).coerceIn(0f, 1f) * amount
                        sy = cy + (py - cy) * (1f + 0.52f * local)
                    }
                    "چشم فضایی" -> {
                        val eyeFocus = faceGeometry?.focusPoint(effect)
                        val ex = eyeFocus?.x ?: cx
                        val ey = eyeFocus?.y ?: (face?.top?.plus((face.height() * 0.36f)) ?: cy)
                        val ddx = px - ex
                        val ddy = py - ey
                        val local = (1f - sqrt(ddx * ddx + ddy * ddy) / (radius * 0.62f)).coerceIn(0f, 1f) * amount
                        sx = ex + ddx * (1f - 0.58f * local)
                        sy = ey + ddy * (1f - 0.58f * local)
                    }
                    "بینی غول‌آسا", "عدسی محدب" -> {
                        sx = targetX + dx * (1f - 0.62f * influence)
                        sy = targetY + dy * (1f - 0.62f * influence)
                    }
                    "گونه بادکنکی" -> {
                        val cheekOffset = (face?.width() ?: width.toFloat()) * 0.19f
                        val leftX = cx - cheekOffset
                        val rightX = cx + cheekOffset
                        val leftD = sqrt((px - leftX) * (px - leftX) + (py - targetY) * (py - targetY))
                        val rightD = sqrt((px - rightX) * (px - rightX) + (py - targetY) * (py - targetY))
                        val cheekInfluence = (1f - min(leftD, rightD) / (radius * 0.52f)).coerceIn(0f, 1f) * amount
                        val cheekX = if (leftD < rightD) leftX else rightX
                        sx = cheekX + (px - cheekX) * (1f - 0.58f * cheekInfluence)
                        sy = targetY + (py - targetY) * (1f - 0.48f * cheekInfluence)
                    }
                    "چشم‌ماهی" -> {
                        val scale = 1f - 0.72f * influence
                        sx = cx + (px - cx) * scale
                        sy = cy + (py - cy) * scale
                    }
                    "شیشه موج‌دار", "ترکیب ته استکان" -> {
                        val wave = kotlin.math.sin(py * 0.055f + px * 0.018f) * 13f * amount * influence
                        sx += wave
                        sy += kotlin.math.cos(px * 0.045f) * 7f * amount * influence
                    }
                    "تصویر دوتایی" -> {
                        val offset = (width * 0.035f * amount).coerceAtLeast(2f)
                        val base = sample(px, py)
                        val ghost = sample(px - offset, py)
                        val a = android.graphics.Color.alpha(base)
                        val red = (android.graphics.Color.red(base) * 0.52f + android.graphics.Color.red(ghost) * 0.48f).toInt()
                        val green = (android.graphics.Color.green(base) * 0.52f + android.graphics.Color.green(ghost) * 0.48f).toInt()
                        val blue = (android.graphics.Color.blue(base) * 0.52f + android.graphics.Color.blue(ghost) * 0.48f).toInt()
                        out[y * width + x] = android.graphics.Color.argb(a, red, green, blue)
                        continue
                    }
                }

                out[y * width + x] = sample(sx, sy)
            }
        }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            it.setPixels(out, 0, width, 0, 0, width, height)
        }
    }
}
