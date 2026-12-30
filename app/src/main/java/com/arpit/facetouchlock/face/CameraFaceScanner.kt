package com.arpit.facetouchlock.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Front-camera CameraX analyzer with:
 * - ML Kit Classification Mode enabled (for anti-spoof eye-open / blink liveness checks)
 * - Fast ambient frame luminance measurement (for automatic low-light screen flash boost)
 */
class CameraFaceScanner(private val context: Context) {

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val isProcessing = AtomicBoolean(false)
    private var cameraProvider: ProcessCameraProvider? = null

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
    )

    fun start(
        lifecycleOwner: LifecycleOwner,
        previewSurfaceProvider: Preview.SurfaceProvider? = null,
        onFaceDetected: (Bitmap, Face) -> Unit,
        onNoFace: () -> Unit = {},
        onAmbientLuma: (Float) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                provider.unbindAll()

                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(480, 640))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    processFrame(imageProxy, onFaceDetected, onNoFace, onAmbientLuma)
                }

                if (previewSurfaceProvider != null) {
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewSurfaceProvider)
                    }
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        preview,
                        analysis
                    )
                } else {
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        analysis
                    )
                }
            } catch (e: Exception) {
                onError(e.message ?: "Front camera unavailable")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun processFrame(
        imageProxy: ImageProxy,
        onFaceDetected: (Bitmap, Face) -> Unit,
        onNoFace: () -> Unit,
        onAmbientLuma: (Float) -> Unit
    ) {
        if (!isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val rotatedBitmap = try {
            val raw = imageProxy.toBitmap()
            val degrees = imageProxy.imageInfo.rotationDegrees
            if (degrees != 0) {
                val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
                val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                raw.recycle()
                rotated
            } else {
                raw
            }
        } catch (_: Exception) {
            isProcessing.set(false)
            imageProxy.close()
            return
        }

        onAmbientLuma(estimateFrameLuminance(rotatedBitmap))

        val inputImage = InputImage.fromBitmap(rotatedBitmap, 0)
        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                if (primaryFace != null) {
                    onFaceDetected(rotatedBitmap, primaryFace)
                } else {
                    onNoFace()
                }
            }
            .addOnCompleteListener {
                rotatedBitmap.recycle()
                isProcessing.set(false)
                imageProxy.close()
            }
    }

    private fun estimateFrameLuminance(bitmap: Bitmap): Float {
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        var sum = 0f
        var count = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                sum += 0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count > 0) sum / count else 128f
    }

    fun stop() {
        ContextCompat.getMainExecutor(context).execute {
            cameraProvider?.unbindAll()
        }
    }

    fun release() {
        stop()
        detector.close()
        cameraExecutor.shutdown()
    }
}
