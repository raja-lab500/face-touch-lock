package com.arpit.facetouchlock.lock

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import com.arpit.facetouchlock.data.IntruderLogger
import com.arpit.facetouchlock.data.LockPrefs
import com.arpit.facetouchlock.service.LockMediaInfo
import com.arpit.facetouchlock.service.MediaAction
import com.arpit.facetouchlock.data.LockUiConfig
import com.arpit.facetouchlock.face.CameraFaceScanner
import com.arpit.facetouchlock.face.FaceMatcher
import com.arpit.facetouchlock.service.LockDeviceAdminReceiver
import com.arpit.facetouchlock.service.LockNotifItem
import com.arpit.facetouchlock.service.LockNotificationListener
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.StickyNote2
import java.util.Calendar
import java.util.Locale
import kotlin.math.sqrt

class LockScreenActivity : ComponentActivity() {

    private lateinit var prefs: LockPrefs
    private lateinit var faceMatcher: FaceMatcher
    private lateinit var cameraScanner: CameraFaceScanner

    private var customWallpaperBitmap by mutableStateOf<Bitmap?>(null)
    private var customForegroundBitmap by mutableStateOf<Bitmap?>(null)
    private var customFpIconBitmap by mutableStateOf<Bitmap?>(null)
    private var isPocketCovered by mutableStateOf(false)
    private var todaySteps by mutableStateOf(0)
    private var sensorManager: SensorManager? = null
    private var lastShakeMs = 0L

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    if (!prefs.shakeFlashlightEnabled || isPocketCovered) return
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val gForce = sqrt((x * x + y * y + z * z).toDouble()).toFloat() / SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (gForce > 2.65f && now - lastShakeMs > 900L) {
                        lastShakeMs = now
                        toggleFlashlight()
                    }
                }
                Sensor.TYPE_PROXIMITY -> {
                    val maxRange = event.sensor.maximumRange.coerceAtLeast(3f)
                    val dist = event.values.firstOrNull() ?: maxRange
                    isPocketCovered = prefs.pocketModeEnabled && dist < 3f && dist < maxRange
                }
                Sensor.TYPE_STEP_COUNTER -> {
                    val total = event.values.firstOrNull()?.toInt() ?: return
                    todaySteps = prefs.recordHardwareStepCount(total)
                }
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }
    private var uiConfig by mutableStateOf<LockUiConfig?>(null)
    private var scanState by mutableStateOf(ScanState.IDLE)
    private var statusHint by mutableStateOf("")
    private var showStockPinScreen by mutableStateOf(false)
    private var isUnlocked by mutableStateOf(false)
    private var lowLightFlashActive by mutableStateOf(false)
    private var torchEnabled by mutableStateOf(false)
    private var liveBatteryPct by mutableStateOf(100)
    private var liveIsCharging by mutableStateOf(false)
    private var failedAttempts = 0

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) liveBatteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                liveIsCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
    }

    private var touchStartMs = 0L

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT && prefs.cooperateWithSystemLock) {
                cameraScanner.stop()
                restoreBrightness()
                finish()
                @Suppress("DEPRECATION")
                overridePendingTransition(0, android.R.anim.fade_out)
            }
        }
    }
    private var sawEyesClosedDuringScan = false
    private var savedOriginalBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureTrueFullScreenCutout()
        prefs = LockPrefs(this)
        faceMatcher = FaceMatcher(this)
        cameraScanner = CameraFaceScanner(this)

        reloadConfig()
        ContextCompat.registerReceiver(
            this,
            userPresentReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val initBat = readBatteryInfo()
        liveBatteryPct = initBat.first
        liveIsCharging = initBat.second

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (showStockPinScreen) showStockPinScreen = false
            }
        })

        setContent {
            val config = uiConfig ?: prefs.snapshotUiConfig()
            val notifications by LockNotificationListener.notifications.collectAsState()
            val mediaInfo by LockNotificationListener.mediaInfo.collectAsState()

            LockScreenUi(
                config = config,
                customWallpaper = customWallpaperBitmap,
                customForeground = customForegroundBitmap,
                customFpIcon = customFpIconBitmap,
                isPocketCovered = isPocketCovered,
                todaySteps = todaySteps,
                notifications = notifications,
                mediaInfo = mediaInfo,
                batteryPct = liveBatteryPct,
                isCharging = liveIsCharging,
                lowLightFlashActive = lowLightFlashActive,
                torchEnabled = torchEnabled,
                scanState = scanState,
                isUnlocked = isUnlocked,
                statusHint = statusHint,
                showStockPinScreen = showStockPinScreen,
                expectedPin = prefs.backupPin,
                onSensorPressStart = { startSilentFaceScan() },
                onSensorPressEnd = { stopSilentFaceScan() },
                onSwipeUpForPin = { if (config.swipeUpPinEnabled) showStockPinScreen = true },
                onCancelPin = { showStockPinScreen = false },
                onPinSuccess = { unlockDevice() },
                onDoubleTapSleep = { if (config.doubleTapSleepEnabled) tryLockScreenNow() },
                onCornerAction = { action -> handleCornerShortcut(action) },
                quickDockItems = config.quickDockApps.map { pkg ->
                    val lbl = try {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                    } catch (_: Exception) { pkg.substringAfterLast('.') }
                    pkg to lbl
                },
                onLaunchQuickApp = { pkg ->
                    try {
                        packageManager.getLaunchIntentForPackage(pkg)?.let { launch ->
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(launch)
                        }
                    } catch (_: Exception) {}
                }
            )
        }
    }

    private fun reloadConfig() {
        val cfg = prefs.snapshotUiConfig()
        uiConfig = cfg
        todaySteps = prefs.getTodaySteps()
        if (cfg.wallpaperType == WallpaperType.IPS_DEEP_BLACK && !lowLightFlashActive) {
            window.attributes = window.attributes.apply { screenBrightness = 0.22f }
        } else if (!lowLightFlashActive) {
            window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
        }
        customWallpaperBitmap?.recycle()
        customForegroundBitmap?.recycle()
        customFpIconBitmap?.recycle()
        customWallpaperBitmap = if (cfg.wallpaperType == WallpaperType.CUSTOM_GALLERY) {
            prefs.loadCustomWallpaperBitmap()
        } else null
        customForegroundBitmap = if (cfg.wallpaperType == WallpaperType.CUSTOM_GALLERY && cfg.depthWallpaperEnabled) {
            prefs.loadDepthForegroundBitmap()
        } else null
        customFpIconBitmap = if (cfg.fingerprintIconStyle == FingerprintIconStyle.CUSTOM_PNG) {
            prefs.loadCustomFpIconBitmap()
        } else null
    }

    private fun handleCornerShortcut(action: CornerShortcutAction) {
        when (action) {
            CornerShortcutAction.NONE -> Unit
            CornerShortcutAction.PHONE -> {
                try { startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
            }
            CornerShortcutAction.CAMERA -> {
                try { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
            }
            CornerShortcutAction.MESSAGES -> {
                try {
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_MESSAGING)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (_: Exception) {}
            }
            CornerShortcutAction.FLASHLIGHT -> toggleFlashlight()
        }
    }

    private fun toggleFlashlight() {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val backId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: return
            val next = !torchEnabled
            cm.setTorchMode(backId, next)
            torchEnabled = next
            if (prefs.hapticFeedbackEnabled) vibratePulse(15L, 90)
        } catch (_: Exception) {
        }
    }

    private fun readBatteryInfo(): Pair<Int, Boolean> {
        return try {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            pct to bm.isCharging
        } catch (_: Exception) {
            100 to false
        }
    }

    private fun tryLockScreenNow() {
        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = ComponentName(this, LockDeviceAdminReceiver::class.java)
            if (dpm.isAdminActive(admin)) {
                dpm.lockNow()
            }
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        isCurrentlyVisible = true
        reloadConfig()
        try {
            val sm = (sensorManager ?: (getSystemService(Context.SENSOR_SERVICE) as SensorManager).also { sensorManager = it })
            if (prefs.pocketModeEnabled) {
                sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
                    sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_NORMAL)
                }
            }
            if (prefs.showStepCounter) {
                sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let {
                    sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
                }
            }
            if (prefs.shakeFlashlightEnabled) {
                sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
                }
            }
        } catch (_: Exception) {}
        if (isUnlocked) {
            isUnlocked = false
            scanState = ScanState.IDLE
            showStockPinScreen = false
            statusHint = ""
        }
    }

    override fun onPause() {
        isCurrentlyVisible = false
        isPocketCovered = false
        try { sensorManager?.unregisterListener(sensorListener) } catch (_: Exception) {}
        try { unregisterReceiver(userPresentReceiver) } catch (_: Exception) {}
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        restoreBrightness()
        super.onPause()
    }

    private fun configureTrueFullScreenCutout() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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

    private fun startSilentFaceScan() {
        if (isUnlocked) return
        touchStartMs = System.currentTimeMillis()
        sawEyesClosedDuringScan = false
        scanState = ScanState.SCANNING
        if (prefs.hapticFeedbackEnabled) vibratePulse(14L, 85)

        val templates = prefs.getFaceTemplates()
        if (templates.isEmpty()) {
            statusHint = "No face enrolled — swipe up for PIN"
            return
        }
        statusHint = if (prefs.blinkAntiSpoofEnabled) "Blink once to verify" else "" 

        val threshold = prefs.matchThreshold
        val requireBlink = prefs.blinkAntiSpoofEnabled

        cameraScanner.start(
            lifecycleOwner = this,
            previewSurfaceProvider = null,
            onAmbientLuma = { luma ->
                if (scanState == ScanState.SCANNING && luma < 54f) {
                    activateLowLightBoost()
                }
            },
            onFaceDetected = { bitmap, face ->
                if (isUnlocked || scanState != ScanState.SCANNING) return@start

                val leftOpen = face.leftEyeOpenProbability ?: 0.8f
                val rightOpen = face.rightEyeOpenProbability ?: 0.8f
                val avgEyeOpen = (leftOpen + rightOpen) / 2f

                if (requireBlink) {
                    if (avgEyeOpen < 0.35f) {
                        sawEyesClosedDuringScan = true
                        return@start
                    }
                    if (!sawEyesClosedDuringScan) {
                        if (System.currentTimeMillis() - touchStartMs > 3200L) {
                            runOnUiThread {
                                scanState = ScanState.FAILED
                                statusHint = "Blink to verify liveness"
                                if (prefs.hapticFeedbackEnabled) vibrateError()
                                restoreBrightness()
                                cameraScanner.stop()
                            }
                        }
                        return@start
                    }
                }

                val liveVector = faceMatcher.extractDescriptor(bitmap, face) ?: return@start
                val bestSim = faceMatcher.bestSimilarity(templates, liveVector)

                if (bestSim >= threshold) {
                    runOnUiThread { unlockDevice() }
                } else if (System.currentTimeMillis() - touchStartMs > 2800L) {
                    failedAttempts++
                    if (prefs.intruderSelfieEnabled && failedAttempts >= 2) {
                        IntruderLogger.saveSnapshot(this, bitmap)
                    }
                    runOnUiThread {
                        scanState = ScanState.FAILED
                        statusHint = "Not recognized — swipe up for PIN"
                        if (prefs.hapticFeedbackEnabled) vibrateError()
                        restoreBrightness()
                        cameraScanner.stop()
                    }
                }
            },
            onNoFace = {
                if (scanState == ScanState.SCANNING && System.currentTimeMillis() - touchStartMs > 2800L) {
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
                runOnUiThread {
                    scanState = ScanState.FAILED
                    statusHint = msg
                    restoreBrightness()
                }
            }
        )
    }

    private fun stopSilentFaceScan() {
        if (isUnlocked) return
        cameraScanner.stop()
        restoreBrightness()
        if (scanState == ScanState.SCANNING) {
            val heldMs = System.currentTimeMillis() - touchStartMs
            val minVisualHold = (360L - heldMs).coerceAtLeast(0L)
            window.decorView.postDelayed({
                if (!isUnlocked && scanState == ScanState.SCANNING) {
                    scanState = ScanState.IDLE
                }
            }, minVisualHold)
            if (heldMs < 650L) {
                if (prefs.hasEnrolledFace()) {
                    statusHint = "Hold your finger on the sensor a little longer"
                }
                window.decorView.postDelayed({
                    if (scanState == ScanState.IDLE) statusHint = ""
                }, 1700L)
            } else {
                statusHint = ""
            }
        }
    }

    private fun unlockDevice() {
        if (isUnlocked) return
        isUnlocked = true
        scanState = ScanState.MATCHED
        statusHint = ""
        cameraScanner.stop()
        restoreBrightness()
        failedAttempts = 0
        if (prefs.hapticFeedbackEnabled) vibratePulse(28L, 210)
        if (prefs.unlockSoundEnabled) SoundChime.playUnlockChime()
        window.decorView.postDelayed({
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (prefs.cooperateWithSystemLock && km.isKeyguardLocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        finish()
                        @Suppress("DEPRECATION")
                        overridePendingTransition(0, android.R.anim.fade_out)
                    }
                    override fun onDismissCancelled() {
                        isUnlocked = false
                        scanState = ScanState.IDLE
                    }
                    override fun onDismissError() {
                        finish()
                    }
                })
            } else {
                finish()
                @Suppress("DEPRECATION")
                overridePendingTransition(0, android.R.anim.fade_out)
            }
        }, 230L)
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
        customWallpaperBitmap?.recycle()
        customWallpaperBitmap = null
        customForegroundBitmap?.recycle()
        customForegroundBitmap = null
        customFpIconBitmap?.recycle()
        customFpIconBitmap = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isCurrentlyVisible: Boolean = false
    }
}

enum class ScanState { IDLE, SCANNING, MATCHED, FAILED }

@Composable
private fun LockScreenUi(
    config: LockUiConfig,
    customWallpaper: Bitmap?,
    customForeground: Bitmap?,
    customFpIcon: Bitmap?,
    isPocketCovered: Boolean,
    todaySteps: Int,
    notifications: List<LockNotifItem>,
    mediaInfo: LockMediaInfo?,
    batteryPct: Int,
    isCharging: Boolean,
    lowLightFlashActive: Boolean,
    torchEnabled: Boolean,
    scanState: ScanState,
    isUnlocked: Boolean,
    statusHint: String,
    showStockPinScreen: Boolean,
    expectedPin: String,
    onSensorPressStart: () -> Unit,
    onSensorPressEnd: () -> Unit,
    onSwipeUpForPin: () -> Unit,
    onCancelPin: () -> Unit,
    onPinSuccess: () -> Unit,
    onDoubleTapSleep: () -> Unit,
    onCornerAction: (CornerShortcutAction) -> Unit,
    quickDockItems: List<Pair<String, String>>,
    onLaunchQuickApp: (String) -> Unit
) {
    var hourText by remember { mutableStateOf("09") }
    var minText by remember { mutableStateOf("30") }
    var singleTime by remember { mutableStateOf("9:30") }
    var currentDate by remember { mutableStateOf("") }

    LaunchedEffect(config.use24HourFormat, config.dateFormatStyle) {
        val hFmt = SimpleDateFormat(if (config.use24HourFormat) "HH" else "hh", Locale.getDefault())
        val mFmt = SimpleDateFormat("mm", Locale.getDefault())
        val sFmt = SimpleDateFormat(if (config.use24HourFormat) "H:mm" else "h:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat(config.dateFormatStyle.pattern, Locale.getDefault())
        while (true) {
            val now = Date()
            hourText = hFmt.format(now)
            minText = mFmt.format(now)
            singleTime = sFmt.format(now)
            currentDate = dateFmt.format(now)
            delay(1000L)
        }
    }

    val unlockScale by animateFloatAsState(
        targetValue = if (isUnlocked) 1.06f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "unlock_scale"
    )
    val unlockAlpha by animateFloatAsState(
        targetValue = if (isUnlocked) 0f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "unlock_alpha"
    )

    val textShadow = Shadow(color = Color.Black.copy(alpha = 0.45f), offset = Offset(0f, 3f), blurRadius = 12f)
    val clockColor = config.clockColorPreset.color
    val scannerIconSize = config.scannerIconSizeDp.dp
    val canvasDim = (config.scannerIconSizeDp * 4.8f).coerceIn(200f, 320f).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .scale(unlockScale)
            .alpha(unlockAlpha)
            .pointerInput(showStockPinScreen, config.swipeUpPinEnabled) {
                if (!showStockPinScreen && config.swipeUpPinEnabled) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -35f) onSwipeUpForPin()
                    }
                }
            }
            .pointerInput(showStockPinScreen, config.doubleTapSleepEnabled) {
                if (!showStockPinScreen && config.doubleTapSleepEnabled) {
                    detectTapGestures(onDoubleTap = { onDoubleTapSleep() })
                }
            }
    ) {
        LockWallpaperBackground(
            type = config.wallpaperType,
            customBitmap = customWallpaper,
            dimAlpha = config.wallpaperDimAlpha
        )

        AnimatedVisibility(
            visible = lowLightFlashActive,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color.White.copy(alpha = 0.32f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        AnimatedVisibility(
            visible = !showStockPinScreen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Center Punch-Hole Origin Island
                if (config.showOriginIsland) {
                    AuraDynamicPill(
                        scanState = scanState,
                        isCharging = isCharging,
                        batteryPct = batteryPct,
                        mediaInfo = mediaInfo,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    )
                }

                // Optional Top-Right Battery Status
                if (config.showBatteryStatus) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                            contentDescription = "Battery",
                            tint = clockColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "$batteryPct%",
                            style = TextStyle(color = clockColor.copy(alpha = 0.85f), fontSize = 12.sp, shadow = textShadow)
                        )
                    }
                }

                // Top Clock, Date, Owner Signature & Live Notifications (every item individually removable)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = config.clockTopOffsetDp.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (config.showLockIcon) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = "Lock status",
                            tint = clockColor.copy(alpha = 0.88f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (config.showGreeting) {
                        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        val greeting = when (hour) {
                            in 5..11 -> "Good Morning"
                            in 12..16 -> "Good Afternoon"
                            in 17..20 -> "Good Evening"
                            else -> "Good Night"
                        }
                        Text(
                            text = greeting,
                            style = TextStyle(color = clockColor.copy(alpha = 0.76f), fontSize = 13.sp, letterSpacing = 0.8.sp, shadow = textShadow)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    if (config.showClock) {
                        val s = config.clockScale.coerceIn(0.6f, 1.4f)
                        when (config.clockStyle) {
                            ClockStyle.AURA_BOLD -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = hourText,
                                        style = TextStyle(
                                            color = clockColor,
                                            fontSize = (82f * s).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-2).sp,
                                            shadow = textShadow
                                        )
                                    )
                                    Text(
                                        text = ":",
                                        style = TextStyle(
                                            color = Color(0xFF7DD3FC),
                                            fontSize = (72f * s).sp,
                                            fontWeight = FontWeight.Light,
                                            shadow = textShadow
                                        ),
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    Text(
                                        text = minText,
                                        style = TextStyle(
                                            color = clockColor.copy(alpha = 0.92f),
                                            fontSize = (82f * s).sp,
                                            fontWeight = FontWeight.Light,
                                            letterSpacing = (-2).sp,
                                            shadow = textShadow
                                        )
                                    )
                                }
                            }
                            ClockStyle.FROSTED_PILL -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
                                        .padding(horizontal = 24.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "$hourText:$minText",
                                        style = TextStyle(
                                            color = clockColor,
                                            fontSize = (62f * s).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 2.sp,
                                            shadow = textShadow
                                        )
                                    )
                                }
                            }
                            ClockStyle.CYBER_SPLIT -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = hourText,
                                        style = TextStyle(
                                            color = clockColor,
                                            fontSize = (74f * s).sp,
                                            fontWeight = FontWeight.Black,
                                            shadow = textShadow
                                        )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height((48f * s).dp)
                                            .background(Color(0xFF38BDF8).copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                    )
                                    Text(
                                        text = minText,
                                        style = TextStyle(
                                            color = Color(0xFF7DD3FC),
                                            fontSize = (74f * s).sp,
                                            fontWeight = FontWeight.Thin,
                                            shadow = textShadow
                                        )
                                    )
                                }
                            }
                            ClockStyle.MOTO_STACKED -> {
                                Text(
                                    text = hourText,
                                    style = TextStyle(
                                        color = clockColor,
                                        fontSize = (90f * s).sp,
                                        fontWeight = FontWeight.Normal,
                                        lineHeight = (86f * s).sp,
                                        shadow = textShadow
                                    )
                                )
                                Text(
                                    text = minText,
                                    style = TextStyle(
                                        color = clockColor,
                                        fontSize = (90f * s).sp,
                                        fontWeight = FontWeight.Normal,
                                        lineHeight = (86f * s).sp,
                                        shadow = textShadow
                                    )
                                )
                            }
                            ClockStyle.CLASSIC_SINGLE -> {
                                Text(
                                    text = singleTime,
                                    style = TextStyle(
                                        color = clockColor,
                                        fontSize = (74f * s).sp,
                                        fontWeight = FontWeight.Light,
                                        letterSpacing = 1.sp,
                                        shadow = textShadow
                                    )
                                )
                            }
                            ClockStyle.MINIMAL_COMPACT -> {
                                Text(
                                    text = singleTime,
                                    style = TextStyle(
                                        color = clockColor,
                                        fontSize = (46f * s).sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 2.sp,
                                        shadow = textShadow
                                    )
                                )
                            }
                        }
                    }

                    if (config.showDate) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentDate,
                            style = TextStyle(color = clockColor.copy(alpha = 0.90f), fontSize = 17.sp, shadow = textShadow)
                        )
                    }

                    if (config.customOwnerText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = config.customOwnerText.trim(),
                            style = TextStyle(color = clockColor.copy(alpha = 0.78f), fontSize = 13.sp, shadow = textShadow),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Removable Frosted Sticky Note Card
                    if (config.stickyNoteText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.StickyNote2, contentDescription = null, tint = Color(0xFFFFE082), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = config.stickyNoteText.trim(),
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Offline Step Counter Pill
                    if (config.showStepCounter && todaySteps > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black.copy(alpha = 0.36f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = Color(0xFF80F0FF), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$todaySteps steps", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                        }
                    }

                    // Aura Live Charging Halo Pill
                    if (config.showChargingAnim && isCharging) {
                        Spacer(modifier = Modifier.height(10.dp))
                        AuraChargingPill(batteryPct = batteryPct)
                    }

                    // Aura Atomic Media Player Pill
                    if (config.showMediaPlayer && mediaInfo != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AuraMediaCard(media = mediaInfo)
                    }

                    if (config.showNotifications && notifications.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            notifications.take(config.maxNotifications).forEach { notif ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.Black.copy(alpha = config.notifCardOpacity.coerceIn(0.15f, 0.8f)))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = notif.title,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (notif.text.isNotEmpty()) {
                                            Text(
                                                text = notif.text,
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (notifications.size > config.maxNotifications) {
                                Text(
                                    text = "+${notifications.size - config.maxNotifications} more notifications",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }

                // Depth Wallpaper Foreground Subject Cutout (overlaps clock for Aura / HyperOS depth effect)
                if (config.depthWallpaperEnabled && config.wallpaperType == WallpaperType.CUSTOM_GALLERY && customForeground != null) {
                    val fgImg = remember(customForeground) { customForeground.asImageBitmap() }
                    Image(
                        bitmap = fgImg,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Customizable Fingerprint Sensor Zone (X/Y position, size, opacity, color, icon/anim/hint toggles)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = config.scannerHorizontalOffsetDp.dp)
                        .padding(bottom = config.scannerBottomOffsetDp.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Optional Quick Launch Mini-Dock (up to 4 pinned apps)
                    if (config.showQuickDock && quickDockItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.Black.copy(alpha = 0.42f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickDockItems.forEach { (pkg, label) ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable { onLaunchQuickApp(pkg) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Apps, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(label.take(10), color = Color.White, fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = config.showStatusHint && statusHint.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = statusHint,
                            style = TextStyle(
                                color = if (scanState == ScanState.FAILED) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.92f),
                                fontSize = 13.sp,
                                shadow = textShadow
                            ),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(canvasDim)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    onSensorPressStart()
                                    waitForUpOrCancellation()
                                    onSensorPressEnd()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FingerprintAnimationCanvas(
                            style = config.animStyle,
                            isActive = scanState == ScanState.SCANNING,
                            isMatched = scanState == ScanState.MATCHED,
                            isFailed = scanState == ScanState.FAILED,
                            canvasSize = canvasDim,
                            iconSize = scannerIconSize,
                            showIcon = config.showFingerprintIcon,
                            showAnimation = config.showFingerprintAnimation,
                            iconColor = config.scannerIconColorPreset.color,
                            iconOpacity = config.scannerIconOpacity,
                            iconStyle = config.fingerprintIconStyle,
                            customIconBitmap = customFpIcon,
                            showBatteryRing = config.showBatteryRing,
                            batteryPct = batteryPct,
                            isCharging = isCharging
                        )
                    }
                }

                // Independent Left & Right Corner Shortcuts (each can be removed or customized)
                if (config.leftShortcutAction != CornerShortcutAction.NONE || config.rightShortcutAction != CornerShortcutAction.NONE) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 26.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (config.leftShortcutAction != CornerShortcutAction.NONE) {
                            CornerShortcutButton(
                                action = config.leftShortcutAction,
                                torchEnabled = torchEnabled,
                                onClick = { onCornerAction(config.leftShortcutAction) }
                            )
                        } else {
                            Spacer(modifier = Modifier.size(44.dp))
                        }

                        if (config.rightShortcutAction != CornerShortcutAction.NONE) {
                            CornerShortcutButton(
                                action = config.rightShortcutAction,
                                torchEnabled = torchEnabled,
                                onClick = { onCornerAction(config.rightShortcutAction) }
                            )
                        } else {
                            Spacer(modifier = Modifier.size(44.dp))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showStockPinScreen,
            enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(tween(180))
        ) {
            StockAndroidPinScreen(
                expectedPin = expectedPin,
                onPinMatched = onPinSuccess,
                onCancel = onCancelPin
            )
        }

        // Pocket Mode Shield (blocks accidental touches when proximity sensor is covered)
        AnimatedVisibility(
            visible = isPocketCovered,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF5000000))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false).consume()
                            waitForUpOrCancellation()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Pocket Mode Active", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Keep the top proximity sensor uncovered to wake", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun CornerShortcutButton(
    action: CornerShortcutAction,
    torchEnabled: Boolean,
    onClick: () -> Unit
) {
    val icon = when (action) {
        CornerShortcutAction.PHONE -> Icons.Default.Phone
        CornerShortcutAction.CAMERA -> Icons.Default.CameraAlt
        CornerShortcutAction.MESSAGES -> Icons.Default.Message
        CornerShortcutAction.FLASHLIGHT -> if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff
        CornerShortcutAction.NONE -> Icons.Default.Phone
    }
    val activeTorch = action == CornerShortcutAction.FLASHLIGHT && torchEnabled
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (activeTorch) Color.White.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.32f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = action.label,
            tint = if (activeTorch) Color.Black else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StockAndroidPinScreen(
    expectedPin: String,
    onPinMatched: () -> Unit,
    onCancel: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE141820))
            .padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = if (wrong) "Wrong PIN" else "Enter PIN",
            color = if (wrong) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.78f),
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = if (i < entered.length) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(42.dp))

        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { digit ->
                    StockPinKey(digit) {
                        wrong = false
                        if (entered.length < 4) {
                            entered += digit
                            if (entered.length == 4) {
                                if (entered == expectedPin) onPinMatched()
                                else { wrong = true; entered = "" }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A0D12), contentColor = Color.White),
                modifier = Modifier.size(76.dp)
            ) {
                Icon(Icons.Default.Backspace, contentDescription = "Backspace")
            }

            StockPinKey("0") {
                wrong = false
                if (entered.length < 4) {
                    entered += "0"
                    if (entered.length == 4) {
                        if (entered == expectedPin) onPinMatched()
                        else { wrong = true; entered = "" }
                    }
                }
            }

            Button(
                onClick = {
                    if (entered == expectedPin) onPinMatched()
                    else { wrong = true; entered = "" }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A0D12), contentColor = Color.White),
                modifier = Modifier.size(76.dp)
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Submit")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        TextButton(onClick = onCancel) {
            Text("Cancel", color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp)
        }
    }
}

@Composable
private fun StockPinKey(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282E38), contentColor = Color.White),
        modifier = Modifier.size(76.dp)
    ) {
        Text(text = label, fontSize = 26.sp, fontWeight = FontWeight.Normal)
    }
}


@Composable
private fun AuraChargingPill(batteryPct: Int) {
    val pulse = rememberInfiniteTransition(label = "charging_pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    ).value

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF00E676).copy(alpha = 0.16f + 0.10f * pulse))
            .border(1.dp, Color(0xFF00E676).copy(alpha = 0.55f * pulse), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Bolt,
            contentDescription = "Charging",
            tint = Color(0xFF69F0AE),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Charging · $batteryPct%",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AuraMediaCard(media: LockMediaInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.46f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0xFF38BDF8).copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(media.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (media.artist.isNotEmpty()) {
                Text(media.artist, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(
            imageVector = Icons.Default.SkipPrevious,
            contentDescription = "Previous",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable { LockNotificationListener.sendMediaAction(MediaAction.PREV) }
                .padding(3.dp)
        )
        Icon(
            imageVector = if (media.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = "Play/Pause",
            tint = Color.White,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
                .clickable { LockNotificationListener.sendMediaAction(MediaAction.PLAY_PAUSE) }
                .padding(5.dp)
        )
        Icon(
            imageVector = Icons.Default.SkipNext,
            contentDescription = "Next",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable { LockNotificationListener.sendMediaAction(MediaAction.NEXT) }
                .padding(3.dp)
        )
    }
}


@Composable
private fun AuraDynamicPill(
    scanState: ScanState,
    isCharging: Boolean,
    batteryPct: Int,
    mediaInfo: LockMediaInfo?,
    modifier: Modifier = Modifier
) {
    val targetWidth = when {
        scanState == ScanState.SCANNING -> 186.dp
        scanState == ScanState.MATCHED -> 156.dp
        scanState == ScanState.FAILED -> 166.dp
        mediaInfo != null -> 178.dp
        isCharging -> 148.dp
        else -> 88.dp
    }
    val pillWidth by animateDpAsState(targetValue = targetWidth, animationSpec = tween(220), label = "island_w")
    val borderColor = when (scanState) {
        ScanState.SCANNING -> Color(0xFF00E5FF)
        ScanState.MATCHED -> Color(0xFF00E676)
        ScanState.FAILED -> Color(0xFFFF5252)
        ScanState.IDLE -> if (isCharging) Color(0xFF69F0AE).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
    }

    Row(
        modifier = modifier
            .width(pillWidth)
            .height(28.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xEE000000))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (scanState) {
            ScanState.SCANNING -> {
                Icon(Icons.Default.Face, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(14.dp))
                Text("Scanning face...", color = Color.White, fontSize = 11.sp, maxLines = 1)
            }
            ScanState.MATCHED -> {
                Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color(0xFF00E676), modifier = Modifier.size(14.dp))
                Text("Unlocked", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            ScanState.FAILED -> {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFFF8A80), modifier = Modifier.size(14.dp))
                Text("Try again", color = Color(0xFFFF8A80), fontSize = 11.sp)
            }
            ScanState.IDLE -> {
                if (mediaInfo != null) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(mediaInfo.title, color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else if (isCharging) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF69F0AE), modifier = Modifier.size(13.dp))
                    Text("Charging $batteryPct%", color = Color(0xFF69F0AE), fontSize = 10.sp)
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
            }
        }
    }
}
