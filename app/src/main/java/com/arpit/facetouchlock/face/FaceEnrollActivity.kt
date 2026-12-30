package com.arpit.facetouchlock.face

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.arpit.facetouchlock.data.LockPrefs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class FaceEnrollActivity : ComponentActivity() {

    private lateinit var prefs: LockPrefs
    private lateinit var faceMatcher: FaceMatcher
    private lateinit var cameraScanner: CameraFaceScanner

    private val capturedSamples = mutableListOf<FloatArray>()
    private var lastSampleTimeMs = 0L

    private var sampleCount by mutableIntStateOf(0)
    private var isScanning by mutableStateOf(false)
    private var isComplete by mutableStateOf(false)
    private var faceDetectedNow by mutableStateOf(false)
    private var liveMatchPct by mutableIntStateOf(0)
    private var guidanceText by mutableStateOf("Center your face in the circle")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LockPrefs(this)
        faceMatcher = FaceMatcher(this)
        cameraScanner = CameraFaceScanner(this)

        setContent {
            FaceEnrollScreen(
                progress = sampleCount.toFloat() / TARGET_SAMPLES.toFloat(),
                isScanning = isScanning,
                isComplete = isComplete,
                faceDetected = faceDetectedNow,
                liveMatchPct = liveMatchPct,
                guidanceText = guidanceText,
                onPreviewReady = { previewView -> startCameraPreview(previewView) },
                onStartCapture = {
                    capturedSamples.clear()
                    sampleCount = 0
                    isComplete = false
                    isScanning = true
                    guidanceText = "Look straight, then tilt slightly left & right"
                },
                onDone = { finish() }
            )
        }
    }

    private fun startCameraPreview(previewView: PreviewView) {
        cameraScanner.start(
            lifecycleOwner = this,
            previewSurfaceProvider = previewView.surfaceProvider,
            onFaceDetected = { bitmap, face ->
                runOnUiThread { faceDetectedNow = true }

                if (isComplete && capturedSamples.isNotEmpty()) {
                    val live = faceMatcher.extractDescriptor(bitmap, face) ?: return@start
                    val sim = faceMatcher.bestSimilarity(capturedSamples, live)
                    runOnUiThread { liveMatchPct = (sim * 100f).roundToInt().coerceIn(0, 100) }
                    return@start
                }

                if (!isScanning) return@start
                val now = System.currentTimeMillis()
                if (now - lastSampleTimeMs < 350L) return@start

                val descriptor = faceMatcher.extractDescriptor(bitmap, face) ?: return@start
                lastSampleTimeMs = now
                capturedSamples.add(descriptor)
                val count = capturedSamples.size

                runOnUiThread {
                    sampleCount = count
                    vibrateTick()
                    if (count >= TARGET_SAMPLES) {
                        prefs.saveFaceTemplates(capturedSamples, faceMatcher.activeMode)
                        isScanning = false
                        isComplete = true
                        guidanceText = "Enrolled! Live match test active below."
                    } else {
                        guidanceText = when (count) {
                            1, 2 -> "Hold steady... ${(count * 100) / TARGET_SAMPLES}%"
                            3, 4 -> "Slightly turn head left/right... ${(count * 100) / TARGET_SAMPLES}%"
                            else -> "Almost done... ${(count * 100) / TARGET_SAMPLES}%"
                        }
                    }
                }
            },
            onNoFace = {
                runOnUiThread {
                    faceDetectedNow = false
                    liveMatchPct = 0
                    if (isScanning && !isComplete) guidanceText = "Move your face into the frame"
                }
            },
            onError = { msg -> runOnUiThread { guidanceText = "Camera error: $msg" } }
        )
    }

    private fun vibrateTick() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(VibrationEffect.createOneShot(18L, 120))
    }

    override fun onDestroy() {
        cameraScanner.release()
        faceMatcher.close()
        super.onDestroy()
    }

    companion object {
        private const val TARGET_SAMPLES = 6
    }
}

@Composable
private fun FaceEnrollScreen(
    progress: Float,
    isScanning: Boolean,
    isComplete: Boolean,
    faceDetected: Boolean,
    liveMatchPct: Int,
    guidanceText: String,
    onPreviewReady: (PreviewView) -> Unit,
    onStartCapture: () -> Unit,
    onDone: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 240),
        label = "enroll_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060911))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 36.dp)
        ) {
            Text("Set Up Face Unlock", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = guidanceText,
                color = when {
                    isComplete -> Color(0xFF00E676)
                    faceDetected -> Color(0xFF00E5FF)
                    else -> Color(0xFFB0BEC5)
                },
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            if (isComplete) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Live Match Score: $liveMatchPct%",
                    color = if (liveMatchPct >= 72) Color(0xFF00E676) else Color(0xFFFFB74D),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(modifier = Modifier.size(290.dp), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        post { onPreviewReady(this) }
                    }
                },
                modifier = Modifier.size(240.dp).clip(CircleShape)
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val innerR = size.minDimension * 0.43f
                val outerR = size.minDimension * 0.49f
                val ticks = 40
                val filledTicks = (ticks * animatedProgress).toInt()
                for (i in 0 until ticks) {
                    val angle = -PI.toFloat() / 2f + (i.toFloat() / ticks) * (2f * PI.toFloat())
                    val start = Offset(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR)
                    val end = Offset(center.x + cos(angle) * outerR, center.y + sin(angle) * outerR)
                    val tickColor = when {
                        isComplete -> Color(0xFF00E676)
                        i < filledTicks -> Color(0xFF00E5FF)
                        faceDetected -> Color.White.copy(alpha = 0.45f)
                        else -> Color.White.copy(alpha = 0.16f)
                    }
                    drawLine(color = tickColor, start = start, end = end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            if (isComplete && liveMatchPct >= 72) {
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color(0xFF00E676), modifier = Modifier.size(38.dp))
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isComplete) {
                Button(
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    onClick = onStartCapture
                ) {
                    Text(if (isScanning) "Scanning..." else "Start Face Scan", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                    onClick = onDone
                ) {
                    Text("Done", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = if (isComplete) onStartCapture else onDone
            ) {
                Text(if (isComplete) "Re-Scan Face" else "Cancel", color = Color.White)
            }
        }
    }
}
