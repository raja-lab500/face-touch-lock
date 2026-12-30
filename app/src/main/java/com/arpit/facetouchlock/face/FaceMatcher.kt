package com.arpit.facetouchlock.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Rect
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class FaceMatcher(context: Context) {

    private var interpreter: Interpreter? = null
    private var tfliteInputSize = 112
    private var tfliteEmbeddingSize = 192

    val activeMode: String
        get() = if (interpreter != null) MODE_TFLITE else MODE_BUILTIN

    init {
        interpreter = tryLoadTflite(context)
    }

    private fun tryLoadTflite(context: Context): Interpreter? {
        return try {
            val afd = context.assets.openFd(MODEL_FILENAME)
            val buffer: MappedByteBuffer = FileInputStream(afd.fileDescriptor).use { fis ->
                fis.channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
            }
            val options = Interpreter.Options().apply { setNumThreads(4) }
            val tflite = Interpreter(buffer, options)
            val inShape = tflite.getInputTensor(0).shape()
            val outShape = tflite.getOutputTensor(0).shape()
            if (inShape.size == 4) tfliteInputSize = inShape[1]
            if (outShape.size == 2) tfliteEmbeddingSize = outShape[1]
            tflite
        } catch (_: Exception) {
            null
        }
    }

    fun extractDescriptor(frameBitmap: Bitmap, face: Face): FloatArray? {
        val alignedFace = extractAlignedInnerFace(frameBitmap, face) ?: return null
        val vector = if (interpreter != null) {
            extractTfliteEmbedding(alignedFace)
        } else {
            extractHogAndPatchDescriptor(alignedFace, face)
        }
        if (alignedFace != frameBitmap) alignedFace.recycle()
        return vector
    }

    fun bestSimilarity(templates: List<FloatArray>, liveVector: FloatArray): Float {
        var best = 0f
        for (tpl in templates) {
            val sim = cosineSimilarity(tpl, liveVector)
            if (sim > best) best = sim
        }
        return best
    }

    private fun extractAlignedInnerFace(bitmap: Bitmap, face: Face): Bitmap? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position

        if (leftEye != null && rightEye != null) {
            val e1 = if (leftEye.x < rightEye.x) leftEye else rightEye
            val e2 = if (leftEye.x < rightEye.x) rightEye else leftEye
            val dx = e2.x - e1.x
            val dy = e2.y - e1.y
            val eyeDist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (eyeDist >= 18f) {
                val angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                val midX = (e1.x + e2.x) / 2f
                val midY = (e1.y + e2.y) / 2f

                val pad = (eyeDist * 1.85f).toInt()
                val sx = max(0, (midX - pad).toInt())
                val sy = max(0, (midY - pad).toInt())
                val ex = min(bitmap.width, (midX + pad).toInt())
                val ey = min(bitmap.height, (midY + pad).toInt())
                val sw = ex - sx
                val sh = ey - sy
                if (sw >= 48 && sh >= 48) {
                    val rough = Bitmap.createBitmap(bitmap, sx, sy, sw, sh)
                    val matrix = Matrix().apply { postRotate(-angleDeg, sw / 2f, sh / 2f) }
                    val rotated = Bitmap.createBitmap(rough, 0, 0, sw, sh, matrix, true)
                    rough.recycle()

                    val cx = rotated.width / 2f
                    val cy = rotated.height / 2f
                    val halfW = eyeDist * 0.92f
                    val topOffset = eyeDist * 0.55f
                    val bottomOffset = eyeDist * 1.32f

                    val fl = max(0, (cx - halfW).toInt())
                    val ft = max(0, (cy - topOffset).toInt())
                    val fr = min(rotated.width, (cx + halfW).toInt())
                    val fb = min(rotated.height, (cy + bottomOffset).toInt())
                    val fw = fr - fl
                    val fh = fb - ft
                    if (fw >= 36 && fh >= 36) {
                        val inner = Bitmap.createBitmap(rotated, fl, ft, fw, fh)
                        rotated.recycle()
                        return inner
                    }
                    rotated.recycle()
                }
            }
        }
        return fallbackCrop(bitmap, face.boundingBox)
    }

    private fun fallbackCrop(bitmap: Bitmap, box: Rect): Bitmap? {
        val insetX = (box.width() * 0.12f).toInt()
        val insetY = (box.height() * 0.10f).toInt()
        val left = max(0, box.left + insetX)
        val top = max(0, box.top + insetY)
        val right = min(bitmap.width, box.right - insetX)
        val bottom = min(bitmap.height, box.bottom - insetY)
        val width = right - left
        val height = bottom - top
        if (width < 36 || height < 36) return null
        return Bitmap.createBitmap(bitmap, left, top, width, height)
    }

    private fun extractTfliteEmbedding(faceBitmap: Bitmap): FloatArray? {
        val tflite = interpreter ?: return null
        val scaled = Bitmap.createScaledBitmap(faceBitmap, tfliteInputSize, tfliteInputSize, true)
        val inputBuffer = ByteBuffer.allocateDirect(4 * tfliteInputSize * tfliteInputSize * 3)
            .order(ByteOrder.nativeOrder())

        val pixels = IntArray(tfliteInputSize * tfliteInputSize)
        scaled.getPixels(pixels, 0, tfliteInputSize, 0, 0, tfliteInputSize, tfliteInputSize)
        for (px in pixels) {
            inputBuffer.putFloat(((Color.red(px) - 127.5f) / 128.0f))
            inputBuffer.putFloat(((Color.green(px) - 127.5f) / 128.0f))
            inputBuffer.putFloat(((Color.blue(px) - 127.5f) / 128.0f))
        }
        if (scaled != faceBitmap) scaled.recycle()

        val output = Array(1) { FloatArray(tfliteEmbeddingSize) }
        tflite.run(inputBuffer, output)
        return l2Normalize(output[0])
    }

    private fun extractHogAndPatchDescriptor(faceBitmap: Bitmap, face: Face): FloatArray {
        val size = 32
        val scaled = Bitmap.createScaledBitmap(faceBitmap, size, size, true)
        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        if (scaled != faceBitmap) scaled.recycle()

        val lum = FloatArray(size * size)
        for (i in pixels.indices) {
            val px = pixels[i]
            lum[i] = 0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)
        }

        val cells = 4
        val cellPx = size / cells
        val bins = 8
        val hog = FloatArray(cells * cells * bins)

        for (y in 1 until size - 1) {
            for (x in 1 until size - 1) {
                val gx = lum[y * size + (x + 1)] - lum[y * size + (x - 1)]
                val gy = lum[(y + 1) * size + x] - lum[(y - 1) * size + x]
                val mag = sqrt(gx * gx + gy * gy)
                var angle = (atan2(gy.toDouble(), gx.toDouble()) * 180.0 / PI).toFloat()
                if (angle < 0f) angle += 180f
                val bin = ((angle / 180f) * bins).toInt().coerceIn(0, bins - 1)
                val cx = x / cellPx
                val cy = y / cellPx
                hog[(cy * cells + cx) * bins + bin] += mag
            }
        }
        for (c in 0 until cells * cells) {
            val offset = c * bins
            var sumSq = 0f
            for (b in 0 until bins) sumSq += hog[offset + b] * hog[offset + b]
            val norm = sqrt(sumSq).coerceAtLeast(1e-4f)
            for (b in 0 until bins) hog[offset + b] /= norm
        }
        val normHog = l2Normalize(hog)

        val pSize = 12
        val patch = FloatArray(pSize * pSize)
        val step = size.toFloat() / pSize
        for (py in 0 until pSize) {
            for (px in 0 until pSize) {
                val sx = (px * step).toInt().coerceIn(0, size - 1)
                val sy = (py * step).toInt().coerceIn(0, size - 1)
                patch[py * pSize + px] = lum[sy * size + sx]
            }
        }
        for (qy in 0..1) {
            for (qx in 0..1) {
                var mean = 0f
                for (dy in 0 until 6) {
                    for (dx in 0 until 6) mean += patch[(qy * 6 + dy) * pSize + (qx * 6 + dx)]
                }
                mean /= 36f
                var varSum = 0f
                for (dy in 0 until 6) {
                    for (dx in 0 until 6) {
                        val d = patch[(qy * 6 + dy) * pSize + (qx * 6 + dx)] - mean
                        varSum += d * d
                    }
                }
                val std = sqrt(varSum / 36f).coerceAtLeast(1f)
                for (dy in 0 until 6) {
                    for (dx in 0 until 6) {
                        val idx = (qy * 6 + dy) * pSize + (qx * 6 + dx)
                        patch[idx] = (patch[idx] - mean) / std
                    }
                }
            }
        }
        val normPatch = l2Normalize(patch)
        val geo = extractGeometry(face)

        val combined = FloatArray(normHog.size + normPatch.size + geo.size)
        var cursor = 0
        for (v in normHog) combined[cursor++] = v * 0.60f
        for (v in normPatch) combined[cursor++] = v * 0.28f
        for (v in geo) combined[cursor++] = v * 0.12f
        return l2Normalize(combined)
    }

    private fun extractGeometry(face: Face): FloatArray {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        val leftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
        val rightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position

        val geo = FloatArray(8)
        if (leftEye != null && rightEye != null) {
            val eyeDist = hypot((rightEye.x - leftEye.x).toDouble(), (rightEye.y - leftEye.y).toDouble())
                .toFloat().coerceAtLeast(1f)
            val midX = (leftEye.x + rightEye.x) / 2f
            val midY = (leftEye.y + rightEye.y) / 2f
            if (nose != null) {
                geo[0] = (nose.x - midX) / eyeDist
                geo[1] = (nose.y - midY) / eyeDist
            }
            if (mouthLeft != null && mouthRight != null) {
                val mouthW = hypot((mouthRight.x - mouthLeft.x).toDouble(), (mouthRight.y - mouthLeft.y).toDouble()).toFloat()
                val mouthMidY = (mouthLeft.y + mouthRight.y) / 2f
                geo[2] = mouthW / eyeDist
                geo[3] = (mouthMidY - midY) / eyeDist
                if (nose != null) geo[4] = (mouthMidY - nose.y) / eyeDist
            }
            if (leftCheek != null && rightCheek != null) {
                val cheekW = hypot((rightCheek.x - leftCheek.x).toDouble(), (rightCheek.y - leftCheek.y).toDouble()).toFloat()
                geo[5] = cheekW / eyeDist
            }
            val box = face.boundingBox
            geo[6] = box.width().toFloat() / eyeDist
            geo[7] = box.width().toFloat() / box.height().coerceAtLeast(1).toFloat()
        }
        return l2Normalize(geo)
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom > 1e-6f) dot / denom else 0f
    }

    private fun l2Normalize(vec: FloatArray): FloatArray {
        var sumSq = 0f
        for (v in vec) sumSq += v * v
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        return FloatArray(vec.size) { i -> vec[i] / norm }
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }

    companion object {
        const val MODEL_FILENAME = "mobilefacenet.tflite"
        const val MODE_TFLITE = "MobileFaceNet (TFLite)"
        const val MODE_BUILTIN = "Eye-Aligned HOG (Built-in)"
    }
}
