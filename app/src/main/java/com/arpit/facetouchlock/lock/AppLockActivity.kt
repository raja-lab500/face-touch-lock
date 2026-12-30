package com.arpit.facetouchlock.lock

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.arpit.facetouchlock.data.LockPrefs
import com.arpit.facetouchlock.face.CameraFaceScanner
import com.arpit.facetouchlock.face.FaceMatcher
import com.arpit.facetouchlock.service.LockScreenService

class AppLockActivity : ComponentActivity() {

    private lateinit var prefs: LockPrefs
    private lateinit var faceMatcher: FaceMatcher
    private lateinit var cameraScanner: CameraFaceScanner

    private var targetPkg: String = ""
    private var appLabel: String = "Protected App"

    private var scanState by mutableStateOf(ScanState.IDLE)
    private var statusHint by mutableStateOf("Touch sensor to unlock app")
    private var showPinPad by mutableStateOf(false)
    private var lowLightFlashActive by mutableStateOf(false)
    private var isUnlocked by mutableStateOf(false)

    private var touchStartMs = 0L
    private var sawEyesClosedDuringScan = false
    private var savedOriginalBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        prefs = LockPrefs(this)
        faceMatcher = FaceMatcher(this)
        cameraScanner = CameraFaceScanner(this)

        targetPkg = intent.getStringExtra(EXTRA_LOCKED_PACKAGE).orEmpty()
        appLabel = intent.getStringExtra(EXTRA_APP_LABEL).orEmpty().ifBlank { "Protected App" }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (showPinPad) {
                    showPinPad = false
                } else {
                    goHome()
                }
            }
        })

        val cfg = prefs.snapshotUiConfig()
        val customFpBmp = if (cfg.fingerprintIconStyle == FingerprintIconStyle.CUSTOM_PNG) prefs.loadCustomFpIconBitmap() else null

        setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xF2080C16), Color(0xF50B1120), Color(0xF805070D))
                        )
                    )
                    .pointerInput(showPinPad) {
                        if (!showPinPad) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -35f) showPinPad = true
                            }
                        }
                    }
            ) {
                AnimatedVisibility(visible = lowLightFlashActive, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.22f), Color.Transparent)
                                )
                            )
                    )
                }

                if (!showPinPad) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 96.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .background(Color.White.copy(alpha = 0.10f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = cfg.clockColorPreset.color,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = appLabel,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Locked by FaceTouch",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    }

                    val iconSize = cfg.scannerIconSizeDp.dp
                    val canvasDim = (cfg.scannerIconSizeDp * 4.6f).coerceIn(200f, 300f).dp
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = cfg.scannerBottomOffsetDp.dp.coerceAtLeast(48.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (statusHint.isNotEmpty()) {
                            Text(
                                text = statusHint,
                                color = if (scanState == ScanState.FAILED) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(canvasDim)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        startFaceScan()
                                        waitForUpOrCancellation()
                                        stopFaceScan()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            FingerprintAnimationCanvas(
                                style = cfg.animStyle,
                                isActive = scanState == ScanState.SCANNING,
                                isMatched = scanState == ScanState.MATCHED,
                                isFailed = scanState == ScanState.FAILED,
                                canvasSize = canvasDim,
                                iconSize = iconSize,
                                showIcon = cfg.showFingerprintIcon,
                                showAnimation = cfg.showFingerprintAnimation,
                                iconColor = cfg.scannerIconColorPreset.color,
                                iconOpacity = cfg.scannerIconOpacity,
                                iconStyle = cfg.fingerprintIconStyle,
                                customIconBitmap = customFpBmp
                            )
                        }
                        TextButton(onClick = { showPinPad = true }) {
                            Text("Use Backup PIN", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        }
                    }
                } else {
                    AppLockPinPad(
                        expectedPin = prefs.backupPin,
                        onMatched = { unlockApp() },
                        onCancel = { showPinPad = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isCurrentlyVisible = true
    }

    override fun onPause() {
        isCurrentlyVisible = false
        restoreBrightness()
        super.onPause()
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }

    private fun activateLowLightBoost() {
        if (lowLightFlashActive || !prefs.lowLightBoostEnabled) return
        runOnUiThread {
            lowLightFlashActive = true
            savedOriginalBrightness = window.attributes.screenBrightness
            window.attributes = window.attributes.apply { screenBrightness = 0.88f }
        }
    }

    private fun restoreBrightness() {
        if (!lowLightFlashActive) return
        runOnUiThread {
            lowLightFlashActive = false
            window.attributes = window.attributes.apply { screenBrightness = savedOriginalBrightness }
        }
    }

    private fun startFaceScan() {
        if (isUnlocked) return
        val templates = prefs.getFaceTemplates()
        if (templates.isEmpty()) {
            statusHint = "No face enrolled — use PIN"
            return
        }
        touchStartMs = System.currentTimeMillis()
        sawEyesClosedDuringScan = false
        scanState = ScanState.SCANNING
        statusHint = if (prefs.blinkAntiSpoofEnabled) "Blink once to verify" else "Scanning..."
        if (prefs.hapticFeedbackEnabled) vibratePulse(12L, 75)

        val threshold = prefs.matchThreshold
        val requireBlink = prefs.blinkAntiSpoofEnabled

        cameraScanner.start(
            lifecycleOwner = this,
            previewSurfaceProvider = null,
            onAmbientLuma = { luma ->
                if (scanState == ScanState.SCANNING && luma < 54f) activateLowLightBoost()
            },
            onFaceDetected = { bitmap, face ->
                if (isUnlocked || scanState != ScanState.SCANNING) return@start
                val avgEyeOpen = ((face.leftEyeOpenProbability ?: 0.8f) + (face.rightEyeOpenProbability ?: 0.8f)) / 2f
                if (requireBlink) {
                    if (avgEyeOpen < 0.35f) { sawEyesClosedDuringScan = true; return@start }
                    if (!sawEyesClosedDuringScan) return@start
                }
                val live = faceMatcher.extractDescriptor(bitmap, face) ?: return@start
                if (faceMatcher.bestSimilarity(templates, live) >= threshold) {
                    runOnUiThread { unlockApp() }
                } else if (System.currentTimeMillis() - touchStartMs > 2600L) {
                    runOnUiThread {
                        scanState = ScanState.FAILED
                        statusHint = "Not recognized — try again or use PIN"
                        if (prefs.hapticFeedbackEnabled) vibrateError()
                        restoreBrightness()
                        cameraScanner.stop()
                    }
                }
            },
            onNoFace = {
                if (scanState == ScanState.SCANNING && System.currentTimeMillis() - touchStartMs > 2600L) {
                    runOnUiThread {
                        scanState = ScanState.FAILED
                        statusHint = "Look at phone while touching"
                        if (prefs.hapticFeedbackEnabled) vibrateError()
                        restoreBrightness()
                        cameraScanner.stop()
                    }
                }
            },
            onError = { msg ->
                runOnUiThread { scanState = ScanState.FAILED; statusHint = msg; restoreBrightness() }
            }
        )
    }

    private fun stopFaceScan() {
        if (isUnlocked) return
        cameraScanner.stop()
        restoreBrightness()
        if (scanState == ScanState.SCANNING) {
            scanState = ScanState.IDLE
            statusHint = "Hold your finger a little longer"
        }
    }

    private fun unlockApp() {
        if (isUnlocked) return
        isUnlocked = true
        scanState = ScanState.MATCHED
        statusHint = ""
        cameraScanner.stop()
        restoreBrightness()
        if (prefs.hapticFeedbackEnabled) vibratePulse(25L, 200)
        if (targetPkg.isNotBlank()) {
            LockScreenService.markAppUnlocked(targetPkg)
        }
        window.decorView.postDelayed({
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, android.R.anim.fade_out)
        }, 180L)
    }

    private fun vibratePulse(durationMs: Long, amplitude: Int) {
        getVibrator()?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }

    private fun vibrateError() {
        getVibrator()?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 32, 48, 32), -1))
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun onDestroy() {
        isCurrentlyVisible = false
        restoreBrightness()
        cameraScanner.release()
        faceMatcher.close()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_LOCKED_PACKAGE = "extra_locked_package"
        const val EXTRA_APP_LABEL = "extra_app_label"

        @Volatile
        var isCurrentlyVisible: Boolean = false
    }
}

@Composable
private fun AppLockPinPad(
    expectedPin: String,
    onMatched: () -> Unit,
    onCancel: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = if (wrong) "Wrong PIN" else "Enter Backup PIN",
            color = if (wrong) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.8f),
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(if (i < entered.length) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(36.dp))
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { d ->
                    Button(
                        onClick = {
                            wrong = false
                            if (entered.length < 4) {
                                entered += d
                                if (entered.length == 4) {
                                    if (entered == expectedPin) onMatched()
                                    else { wrong = true; entered = "" }
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF242A36), contentColor = Color.White),
                        modifier = Modifier.size(72.dp)
                    ) { Text(d, fontSize = 24.sp) }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A0D12), contentColor = Color.White),
                modifier = Modifier.size(72.dp)
            ) { Icon(Icons.Default.Backspace, contentDescription = "Backspace") }

            Button(
                onClick = {
                    wrong = false
                    if (entered.length < 4) {
                        entered += "0"
                        if (entered.length == 4) {
                            if (entered == expectedPin) onMatched()
                            else { wrong = true; entered = "" }
                        }
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF242A36), contentColor = Color.White),
                modifier = Modifier.size(72.dp)
            ) { Text("0", fontSize = 24.sp) }

            Button(
                onClick = { if (entered == expectedPin) onMatched() else { wrong = true; entered = "" } },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A0D12), contentColor = Color.White),
                modifier = Modifier.size(72.dp)
            ) { Icon(Icons.Default.ArrowForward, contentDescription = "Submit") }
        }
        Spacer(modifier = Modifier.height(20.dp))
        TextButton(onClick = onCancel) {
            Text("Back to Scanner", color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp)
        }
    }
}
