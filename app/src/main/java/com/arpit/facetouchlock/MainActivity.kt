package com.arpit.facetouchlock

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.arpit.facetouchlock.data.IntruderEntry
import com.arpit.facetouchlock.data.IntruderLogger
import com.arpit.facetouchlock.data.LockPrefs
import com.arpit.facetouchlock.face.FaceEnrollActivity
import com.arpit.facetouchlock.face.FaceMatcher
import com.arpit.facetouchlock.lock.ClockStyle
import com.arpit.facetouchlock.lock.CornerShortcutAction
import com.arpit.facetouchlock.lock.DateFormatStyle
import com.arpit.facetouchlock.lock.DepthWallpaperProcessor
import com.arpit.facetouchlock.lock.FingerprintAnimationCanvas
import com.arpit.facetouchlock.lock.FingerprintAnimationStyle
import com.arpit.facetouchlock.lock.FingerprintIconStyle
import com.arpit.facetouchlock.lock.LayoutEditorActivity
import com.arpit.facetouchlock.lock.LockColorPreset
import com.arpit.facetouchlock.lock.LockScreenActivity
import com.arpit.facetouchlock.lock.LockWallpaperBackground
import com.arpit.facetouchlock.lock.ThemePreset
import com.arpit.facetouchlock.lock.WallpaperType
import com.arpit.facetouchlock.service.LockDeviceAdminReceiver
import com.arpit.facetouchlock.service.LockScreenService
import kotlin.math.roundToInt

private enum class StudioTab(val label: String) {
    DESIGN("Design"),
    SCANNER("Scanner"),
    SECURITY("Security"),
    TOOLS("Tools")
}

class MainActivity : ComponentActivity() {

    private lateinit var prefs: LockPrefs
    private lateinit var faceMatcher: FaceMatcher

    private var overlayPermissionState by mutableStateOf(false)
    private var notifAccessGranted by mutableStateOf(false)
    private var deviceAdminGranted by mutableStateOf(false)
    private var usageAccessGranted by mutableStateOf(false)
    private var enrolledState by mutableStateOf(false)
    private var enrolledModeLabel by mutableStateOf("")
    private var customWallpaperBitmap by mutableStateOf<Bitmap?>(null)
    private var customFpIconBitmap by mutableStateOf<Bitmap?>(null)
    private var hasDepthCutout by mutableStateOf(false)
    private var installedApps by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var intruderEntries by mutableStateOf<List<IntruderEntry>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LockPrefs(this)
        faceMatcher = FaceMatcher(this)
        refreshState()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AuraStudioDashboard()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun refreshState() {
        overlayPermissionState = Settings.canDrawOverlays(this)
        enrolledState = prefs.hasEnrolledFace()
        enrolledModeLabel = prefs.enrolledMode

        val enabledListeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        notifAccessGranted = enabledListeners.contains(packageName)

        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(this, LockDeviceAdminReceiver::class.java)
        deviceAdminGranted = dpm.isAdminActive(admin)
        usageAccessGranted = LockScreenService.hasUsageStatsPermission(this)
        intruderEntries = IntruderLogger.listEntries(this)

        if (installedApps.isEmpty()) {
            installedApps = loadLaunchableApps()
        }
        customWallpaperBitmap = if (prefs.hasCustomWallpaper()) prefs.loadCustomWallpaperBitmap() else null
        customFpIconBitmap = if (prefs.hasCustomFpIcon()) prefs.loadCustomFpIconBitmap() else null
        hasDepthCutout = prefs.hasDepthForeground()
    }

    private fun loadLaunchableApps(): List<Pair<String, String>> {
        return try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            packageManager.queryIntentActivities(mainIntent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == packageName) return@mapNotNull null
                    val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty().ifBlank { pkg }
                    pkg to label
                }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun syncServiceState() {
        if (prefs.isLockEnabled || prefs.appLockEnabled) LockScreenService.start(this)
        else LockScreenService.stop(this)
    }

    @Composable
    private fun AuraStudioDashboard() {
        var activeTab by remember { mutableStateOf(StudioTab.DESIGN) }

        var hasCameraPerm by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            )
        }
        var isLockEnabled by remember { mutableStateOf(prefs.isLockEnabled) }
        var cooperateSystemLock by remember { mutableStateOf(prefs.cooperateWithSystemLock) }
        var appLockEnabled by remember { mutableStateOf(prefs.appLockEnabled) }
        var lockedApps by remember { mutableStateOf(prefs.lockedAppPackages) }
        var appSearchQuery by remember { mutableStateOf("") }
        var showAppPicker by remember { mutableStateOf(false) }
        var threshold by remember { mutableFloatStateOf(prefs.matchThreshold) }
        var pinInput by remember { mutableStateOf(prefs.backupPin) }

        // Design states
        var showBattery by remember { mutableStateOf(prefs.showBatteryStatus) }
        var showLockIcon by remember { mutableStateOf(prefs.showLockIcon) }
        var showClock by remember { mutableStateOf(prefs.showClock) }
        var showGreeting by remember { mutableStateOf(prefs.showGreeting) }
        var selectedClock by remember { mutableStateOf(prefs.clockStyle) }
        var clockScale by remember { mutableFloatStateOf(prefs.clockScale) }
        var clockTopDp by remember { mutableFloatStateOf(prefs.clockTopOffsetDp) }
        var use24Hour by remember { mutableStateOf(prefs.use24HourFormat) }
        var clockColor by remember { mutableStateOf(prefs.clockColorPreset) }
        var showDate by remember { mutableStateOf(prefs.showDate) }
        var dateFormat by remember { mutableStateOf(prefs.dateFormatStyle) }
        var ownerText by remember { mutableStateOf(prefs.customOwnerText) }
        var stickyNote by remember { mutableStateOf(prefs.stickyNoteText) }
        var showNotifications by remember { mutableStateOf(prefs.showNotifications) }
        var maxNotifs by remember { mutableIntStateOf(prefs.maxNotifications) }
        var notifOpacity by remember { mutableFloatStateOf(prefs.notifCardOpacity) }
        var selectedWallpaper by remember { mutableStateOf(prefs.wallpaperType) }
        var wallpaperDim by remember { mutableFloatStateOf(prefs.wallpaperDimAlpha) }
        var depthWallpaper by remember { mutableStateOf(prefs.depthWallpaperEnabled) }
        var depthBusy by remember { mutableStateOf(false) }

        // Scanner states
        var showFpIcon by remember { mutableStateOf(prefs.showFingerprintIcon) }
        var showFpAnim by remember { mutableStateOf(prefs.showFingerprintAnimation) }
        var showBatteryRing by remember { mutableStateOf(prefs.showBatteryRing) }
        var showHint by remember { mutableStateOf(prefs.showStatusHint) }
        var scannerBottomDp by remember { mutableFloatStateOf(prefs.scannerBottomOffsetDp) }
        var scannerHorizDp by remember { mutableFloatStateOf(prefs.scannerHorizontalOffsetDp) }
        var scannerSizeDp by remember { mutableFloatStateOf(prefs.scannerIconSizeDp) }
        var scannerOpacity by remember { mutableFloatStateOf(prefs.scannerIconOpacity) }
        var scannerColor by remember { mutableStateOf(prefs.scannerIconColorPreset) }
        var selectedStyle by remember { mutableStateOf(prefs.animationStyle) }
        var fpIconStyle by remember { mutableStateOf(prefs.fingerprintIconStyle) }

        // Tools & Shortcuts states
        var leftShortcut by remember { mutableStateOf(prefs.leftShortcutAction) }
        var rightShortcut by remember { mutableStateOf(prefs.rightShortcutAction) }
        var showDynamicPill by remember { mutableStateOf(prefs.showOriginIsland) }
        var showMediaPlayer by remember { mutableStateOf(prefs.showMediaPlayer) }
        var showChargingAnim by remember { mutableStateOf(prefs.showChargingAnim) }
        var showSteps by remember { mutableStateOf(prefs.showStepCounter) }
        var showQuickDock by remember { mutableStateOf(prefs.showQuickDock) }
        var quickDockApps by remember { mutableStateOf(prefs.quickDockApps) }
        var showDockPicker by remember { mutableStateOf(false) }
        var shakeFlashlight by remember { mutableStateOf(prefs.shakeFlashlightEnabled) }
        var lowLightBoost by remember { mutableStateOf(prefs.lowLightBoostEnabled) }
        var blinkAntiSpoof by remember { mutableStateOf(prefs.blinkAntiSpoofEnabled) }
        var swipeUpPin by remember { mutableStateOf(prefs.swipeUpPinEnabled) }
        var doubleTapSleep by remember { mutableStateOf(prefs.doubleTapSleepEnabled) }
        var hapticsEnabled by remember { mutableStateOf(prefs.hapticFeedbackEnabled) }
        var unlockSound by remember { mutableStateOf(prefs.unlockSoundEnabled) }
        var intruderSelfie by remember { mutableStateOf(prefs.intruderSelfieEnabled) }
        var pocketMode by remember { mutableStateOf(prefs.pocketModeEnabled) }

        fun reloadUiFromPrefs() {
            showBattery = prefs.showBatteryStatus
            showLockIcon = prefs.showLockIcon
            showClock = prefs.showClock
            showGreeting = prefs.showGreeting
            selectedClock = prefs.clockStyle
            clockScale = prefs.clockScale
            clockTopDp = prefs.clockTopOffsetDp
            use24Hour = prefs.use24HourFormat
            clockColor = prefs.clockColorPreset
            showDate = prefs.showDate
            dateFormat = prefs.dateFormatStyle
            ownerText = prefs.customOwnerText
            stickyNote = prefs.stickyNoteText
            showNotifications = prefs.showNotifications
            maxNotifs = prefs.maxNotifications
            notifOpacity = prefs.notifCardOpacity
            selectedWallpaper = prefs.wallpaperType
            wallpaperDim = prefs.wallpaperDimAlpha
            depthWallpaper = prefs.depthWallpaperEnabled
            showFpIcon = prefs.showFingerprintIcon
            showFpAnim = prefs.showFingerprintAnimation
            showBatteryRing = prefs.showBatteryRing
            showHint = prefs.showStatusHint
            scannerBottomDp = prefs.scannerBottomOffsetDp
            scannerHorizDp = prefs.scannerHorizontalOffsetDp
            scannerSizeDp = prefs.scannerIconSizeDp
            scannerOpacity = prefs.scannerIconOpacity
            scannerColor = prefs.scannerIconColorPreset
            selectedStyle = prefs.animationStyle
            fpIconStyle = prefs.fingerprintIconStyle
            leftShortcut = prefs.leftShortcutAction
            rightShortcut = prefs.rightShortcutAction
            showDynamicPill = prefs.showOriginIsland
            showMediaPlayer = prefs.showMediaPlayer
            showChargingAnim = prefs.showChargingAnim
            showSteps = prefs.showStepCounter
            showQuickDock = prefs.showQuickDock
            quickDockApps = prefs.quickDockApps
            shakeFlashlight = prefs.shakeFlashlightEnabled
            lowLightBoost = prefs.lowLightBoostEnabled
            blinkAntiSpoof = prefs.blinkAntiSpoofEnabled
            swipeUpPin = prefs.swipeUpPinEnabled
            doubleTapSleep = prefs.doubleTapSleepEnabled
            hapticsEnabled = prefs.hapticFeedbackEnabled
            unlockSound = prefs.unlockSoundEnabled
            intruderSelfie = prefs.intruderSelfieEnabled
            pocketMode = prefs.pocketModeEnabled
        }

        val permLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
            hasCameraPerm = results[Manifest.permission.CAMERA] == true ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        }

        val galleryPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            if (uri != null) {
                val saved = prefs.saveCustomWallpaperFromUri(uri)
                if (saved) {
                    val loadedBmp = prefs.loadCustomWallpaperBitmap()
                    customWallpaperBitmap = loadedBmp
                    selectedWallpaper = WallpaperType.CUSTOM_GALLERY
                    Toast.makeText(this, "Custom wallpaper applied!", Toast.LENGTH_SHORT).show()
                    if (depthWallpaper && loadedBmp != null) {
                        depthBusy = true
                        DepthWallpaperProcessor.generateForegroundCutout(this, loadedBmp) { ok, msg ->
                            depthBusy = false
                            hasDepthCutout = ok
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val fpIconPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            if (uri != null) {
                if (prefs.saveCustomFpIconFromUri(uri)) {
                    customFpIconBitmap = prefs.loadCustomFpIconBitmap()
                    fpIconStyle = FingerprintIconStyle.CUSTOM_PNG
                    Toast.makeText(this, "Custom fingerprint PNG applied!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Could not load PNG icon", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF050812), Color(0xFF080D1B), Color(0xFF04060D))))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Clean Header Row + Live Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("FaceTouch Lock", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Aura Studio · v8.1", color = Color(0xFF7DD3FC), fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isLockEnabled || appLockEnabled) Color(0xFF00E676).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (isLockEnabled || appLockEnabled) Color(0xFF00E676).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.15f),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isLockEnabled || appLockEnabled) "Armed" else "Standby",
                        color = if (isLockEnabled || appLockEnabled) Color(0xFF69F0AE) else Color(0xFF90A4AE),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Live Interactive Phone Mockup + Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(138.dp)
                        .height(248.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                ) {
                    LockWallpaperBackground(
                        type = selectedWallpaper,
                        customBitmap = customWallpaperBitmap,
                        dimAlpha = wallpaperDim
                    )
                    if (showDynamicPill) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .width(44.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.85f))
                                .border(0.6.dp, Color(0xFF38BDF8).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        )
                    }
                    if (showBattery) {
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.BatteryStd, contentDescription = null, tint = clockColor.color.copy(alpha = 0.85f), modifier = Modifier.size(8.dp))
                            Text("84%", color = clockColor.color.copy(alpha = 0.85f), fontSize = 7.sp)
                        }
                    }

                    val previewTopPad = (clockTopDp * 0.36f).coerceIn(14f, 56f).dp
                    Column(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = previewTopPad),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showLockIcon) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = clockColor.color.copy(alpha = 0.85f), modifier = Modifier.size(8.dp))
                        }
                        if (showGreeting) {
                            Text("Good Evening", color = clockColor.color.copy(alpha = 0.7f), fontSize = 6.sp)
                        }
                        if (showClock) {
                            val s = clockScale.coerceIn(0.6f, 1.4f)
                            when (selectedClock) {
                                ClockStyle.AURA_BOLD -> Text("09:35", color = clockColor.color, fontSize = (24f * s).sp, fontWeight = FontWeight.ExtraBold)
                                ClockStyle.FROSTED_PILL -> {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("09:35", color = clockColor.color, fontSize = (18f * s).sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                ClockStyle.CYBER_SPLIT -> Text("09 | 35", color = clockColor.color, fontSize = (22f * s).sp, fontWeight = FontWeight.Black)
                                ClockStyle.MOTO_STACKED -> {
                                    Text("09", color = clockColor.color, fontSize = (24f * s).sp, lineHeight = (22f * s).sp)
                                    Text("35", color = clockColor.color, fontSize = (24f * s).sp, lineHeight = (22f * s).sp)
                                }
                                ClockStyle.CLASSIC_SINGLE -> Text("09:35", color = clockColor.color, fontSize = (22f * s).sp, fontWeight = FontWeight.Light)
                                ClockStyle.MINIMAL_COMPACT -> Text("09:35", color = clockColor.color, fontSize = (15f * s).sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (showDate) {
                            Text(dateFormat.label, color = clockColor.color.copy(alpha = 0.8f), fontSize = 7.sp)
                        }
                        if (stickyNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(stickyNote.take(14), color = Color.White, fontSize = 6.sp, maxLines = 1)
                            }
                        }
                    }

                    val previewBottomPad = ((scannerBottomDp / 240f) * 64f).coerceIn(4f, 68f).dp
                    val previewHoriz = (scannerHorizDp * 0.34f).dp
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(x = previewHoriz)
                            .padding(bottom = previewBottomPad)
                    ) {
                        FingerprintAnimationCanvas(
                            style = selectedStyle,
                            isActive = showFpAnim,
                            canvasSize = 82.dp,
                            iconSize = (scannerSizeDp * 0.38f).dp,
                            showIcon = showFpIcon,
                            showAnimation = showFpAnim,
                            iconColor = scannerColor.color,
                            iconOpacity = scannerOpacity,
                            iconStyle = fpIconStyle,
                            customIconBitmap = customFpIconBitmap,
                            showBatteryRing = showBatteryRing,
                            batteryPct = 84,
                            isCharging = false
                        )
                    }

                    if (leftShortcut != CornerShortcutAction.NONE || rightShortcut != CornerShortcutAction.NONE) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PreviewCornerDot(leftShortcut)
                            PreviewCornerDot(rightShortcut)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                        shape = RoundedCornerShape(14.dp),
                        onClick = { startActivity(Intent(this@MainActivity, LockScreenActivity::class.java)) }
                    ) {
                        Text("Preview Lock", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(14.dp),
                        onClick = { startActivity(Intent(this@MainActivity, LayoutEditorActivity::class.java)) }
                    ) {
                        Text("Drag & Drop", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(14.dp),
                        enabled = hasCameraPerm,
                        onClick = { startActivity(Intent(this@MainActivity, FaceEnrollActivity::class.java)) }
                    ) {
                        Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (enrolledState) "Re-Enroll Face" else "Enroll Face", fontSize = 12.sp)
                    }
                    Text(
                        text = if (enrolledState) "Face Ready ($enrolledModeLabel)" else "Face Not Enrolled",
                        color = if (enrolledState) Color(0xFF69F0AE) else Color(0xFFFFB74D),
                        fontSize = 11.sp
                    )
                }
            }

            // Sleek 4-Tab Pill Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0E1424))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0xFF38BDF8) else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) Color.Black else Color(0xFFB0BEC5),
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // ================= TAB 1: DESIGN =================
            if (activeTab == StudioTab.DESIGN) {
                SectionCard("One-Tap Theme Presets") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    prefs.applyThemePreset(preset)
                                    reloadUiFromPrefs()
                                    Toast.makeText(this@MainActivity, "${preset.label} applied!", Toast.LENGTH_SHORT).show()
                                },
                                label = { Text(preset.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                SectionCard("Wallpaper & Depth Effect") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WallpaperType.entries.forEach { wp ->
                            FilterChip(
                                selected = selectedWallpaper == wp,
                                onClick = {
                                    if (wp == WallpaperType.CUSTOM_GALLERY && !prefs.hasCustomWallpaper()) {
                                        galleryPicker.launch("image/*")
                                    } else {
                                        selectedWallpaper = wp; prefs.wallpaperType = wp
                                    }
                                },
                                label = { Text(wp.label, fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Wallpaper Dimming: ${(wallpaperDim * 100).roundToInt()}%", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = wallpaperDim, onValueChange = { wallpaperDim = it; prefs.wallpaperDimAlpha = it }, valueRange = 0f..0.70f)

                    ToggleRow("Depth Effect (Clock Behind Subject)", "ML Kit puts your photo's foreground over the clock", depthWallpaper) {
                        depthWallpaper = it; prefs.depthWallpaperEnabled = it
                    }
                    if (prefs.hasCustomWallpaper() && depthWallpaper) {
                        OutlinedButton(
                            enabled = !depthBusy,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val bmp = customWallpaperBitmap ?: prefs.loadCustomWallpaperBitmap()
                                if (bmp != null) {
                                    depthBusy = true
                                    DepthWallpaperProcessor.generateForegroundCutout(this@MainActivity, bmp) { ok, msg ->
                                        depthBusy = false
                                        hasDepthCutout = ok
                                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Text(if (depthBusy) "Generating..." else if (hasDepthCutout) "Depth Cutout Ready (Re-Generate)" else "Generate Depth Cutout", fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(modifier = Modifier.weight(1f), onClick = { galleryPicker.launch("image/*") }) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Gallery Photo", fontSize = 12.sp)
                        }
                        if (prefs.hasCustomWallpaper()) {
                            OutlinedButton(onClick = {
                                prefs.removeCustomWallpaper()
                                customWallpaperBitmap = null
                                hasDepthCutout = false
                                selectedWallpaper = prefs.wallpaperType
                                Toast.makeText(this@MainActivity, "Gallery photo removed", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remove", fontSize = 12.sp)
                            }
                        }
                    }
                }

                SectionCard("Clock, Greeting & Sticky Note") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClockStyle.entries.forEach { cs ->
                            FilterChip(selected = selectedClock == cs, onClick = { selectedClock = cs; prefs.clockStyle = cs }, label = { Text(cs.label, fontSize = 11.sp) })
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow("24-Hour Clock Format", "Off uses 12-hour format", use24Hour) { use24Hour = it; prefs.use24HourFormat = it }
                    Text("Clock Size: ${(clockScale * 100).roundToInt()}%", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = clockScale, onValueChange = { clockScale = it; prefs.clockScale = it }, valueRange = 0.6f..1.4f)
                    Text("Clock Top Position: ${clockTopDp.roundToInt()} dp", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = clockTopDp, onValueChange = { clockTopDp = it; prefs.clockTopOffsetDp = it }, valueRange = 8f..140f)
                    Text("Clock & Text Color", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchRow(selected = clockColor) { clockColor = it; prefs.clockColorPreset = it }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFormatStyle.entries.forEach { df ->
                            FilterChip(selected = dateFormat == df, onClick = { dateFormat = df; prefs.dateFormatStyle = df }, label = { Text(df.label, fontSize = 11.sp) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ownerText,
                        onValueChange = { ownerText = it; prefs.customOwnerText = it },
                        label = { Text("Signature Line (blank = removed)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = stickyNote,
                        onValueChange = { stickyNote = it; prefs.stickyNoteText = it },
                        label = { Text("Lock-Screen Sticky Note (blank = removed)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SectionCard("Show or Remove Any Element") {
                    ToggleRow("Dynamic Cutout Pill", "Expanding pill around top punch-hole", showDynamicPill) { showDynamicPill = it; prefs.showOriginIsland = it }
                    ToggleRow("Time-Aware Greeting", "Good Morning / Evening above clock", showGreeting) { showGreeting = it; prefs.showGreeting = it }
                    ToggleRow("Top Battery Percentage", "Battery icon & % in top-right", showBattery) { showBattery = it; prefs.showBatteryStatus = it }
                    ToggleRow("Lock Padlock Icon", "Padlock icon above clock", showLockIcon) { showLockIcon = it; prefs.showLockIcon = it }
                    ToggleRow("Clock Display", "Turn off to remove clock completely", showClock) { showClock = it; prefs.showClock = it }
                    ToggleRow("Date Line", "Turn off to remove date", showDate) { showDate = it; prefs.showDate = it }
                    ToggleRow("Media Player Card", "Now Playing controls on lock screen", showMediaPlayer) { showMediaPlayer = it; prefs.showMediaPlayer = it }
                    ToggleRow("Live Notifications", "Frosted notification pills", showNotifications) { showNotifications = it; prefs.showNotifications = it }
                    ToggleRow("Charging Halo Pill", "Glowing pill when plugged in", showChargingAnim) { showChargingAnim = it; prefs.showChargingAnim = it }
                    ToggleRow("Offline Step Counter Pill", "Daily steps from built-in sensor", showSteps) { showSteps = it; prefs.showStepCounter = it }
                }
            }

            // ================= TAB 2: SCANNER =================
            if (activeTab == StudioTab.SCANNER) {
                SectionCard("13-Style Optical Animations (${selectedStyle.label})") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FingerprintAnimationStyle.entries.chunked(4).forEach { rowStyles ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowStyles.forEach { style ->
                                    val isSelected = style == selectedStyle
                                    Column(
                                        modifier = Modifier.weight(1f).clickable { selectedStyle = style; prefs.animationStyle = style },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF070B14))
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            FingerprintAnimationCanvas(style = style, isActive = true, canvasSize = 56.dp, iconSize = 14.dp)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(style.label, color = if (isSelected) Color.White else Color(0xFF90A4AE), fontSize = 10.sp)
                                    }
                                }
                                repeat(4 - rowStyles.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                SectionCard("Fingerprint Icon Pack & Custom PNG") {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FingerprintIconStyle.entries.forEach { st ->
                            FilterChip(
                                selected = fpIconStyle == st,
                                onClick = {
                                    if (st == FingerprintIconStyle.CUSTOM_PNG && !prefs.hasCustomFpIcon()) {
                                        fpIconPicker.launch("image/*")
                                    } else {
                                        fpIconStyle = st; prefs.fingerprintIconStyle = st
                                    }
                                },
                                label = { Text(st.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(modifier = Modifier.weight(1f), onClick = { fpIconPicker.launch("image/*") }) {
                            Text("Upload Custom PNG", fontSize = 12.sp)
                        }
                        if (prefs.hasCustomFpIcon()) {
                            OutlinedButton(onClick = {
                                prefs.removeCustomFpIcon()
                                customFpIconBitmap = null
                                fpIconStyle = prefs.fingerprintIconStyle
                            }) { Text("Remove PNG", fontSize = 12.sp) }
                        }
                    }
                }

                SectionCard("Position, Size, Battery Ring & Visibility") {
                    ToggleRow("Show Fingerprint Icon", "Off enables invisible stealth touch zone", showFpIcon) { showFpIcon = it; prefs.showFingerprintIcon = it }
                    ToggleRow("Show Optical Animation", "Turn off glow & ripples on touch", showFpAnim) { showFpAnim = it; prefs.showFingerprintAnimation = it }
                    ToggleRow("Circular Battery Ring", "Thin battery arc around the fingerprint icon", showBatteryRing) { showBatteryRing = it; prefs.showBatteryRing = it }
                    ToggleRow("Show Status Hints", "Prompts like 'Hold finger longer'", showHint) { showHint = it; prefs.showStatusHint = it }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Vertical Height: ${scannerBottomDp.roundToInt()} dp", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = scannerBottomDp, onValueChange = { scannerBottomDp = it; prefs.scannerBottomOffsetDp = it }, valueRange = 16f..240f)
                    Text("Horizontal Offset: ${scannerHorizDp.roundToInt()} dp", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = scannerHorizDp, onValueChange = { scannerHorizDp = it; prefs.scannerHorizontalOffsetDp = it }, valueRange = -80f..80f)
                    Text("Sensor Size: ${scannerSizeDp.roundToInt()} dp", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = scannerSizeDp, onValueChange = { scannerSizeDp = it; prefs.scannerIconSizeDp = it }, valueRange = 36f..76f)
                    Text("Icon Opacity: ${(scannerOpacity * 100).roundToInt()}%", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = scannerOpacity, onValueChange = { scannerOpacity = it; prefs.scannerIconOpacity = it }, valueRange = 0.25f..1.0f)
                    Text("Icon Color", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchRow(selected = scannerColor) { scannerColor = it; prefs.scannerIconColorPreset = it }
                }
            }

            // ================= TAB 3: SECURITY =================
            if (activeTab == StudioTab.SECURITY) {
                SectionCard("Permissions (${faceMatcher.activeMode})") {
                    PermissionRow("Camera & Steps", hasCameraPerm, "Grant") {
                        val perms = buildList {
                            add(Manifest.permission.CAMERA)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(Manifest.permission.ACTIVITY_RECOGNITION)
                        }.toTypedArray()
                        permLauncher.launch(perms)
                    }
                    PermissionRow("Overlay (Instant Wake)", overlayPermissionState, "Open") {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    }
                    PermissionRow("Notification & Media Access", notifAccessGranted, "Enable") {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                    PermissionRow("Double-Tap to Sleep", deviceAdminGranted, "Enable") {
                        val admin = ComponentName(this@MainActivity, LockDeviceAdminReceiver::class.java)
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Allows double-tapping empty lock screen space to turn off the screen.")
                        }
                        startActivity(intent)
                    }
                    PermissionRow("Usage Access (App Locker)", usageAccessGranted, "Enable") {
                        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }
                }

                SectionCard("Lock Screen, System Lock & App Locker") {
                    ToggleRow("Always Active on Lock/Wake", "Shows in-display scanner on wake", isLockEnabled) { enabled ->
                        if (enabled && (!hasCameraPerm || !enrolledState)) {
                            Toast.makeText(this@MainActivity, "Grant camera permission and enroll face first", Toast.LENGTH_SHORT).show()
                            return@ToggleRow
                        }
                        isLockEnabled = enabled
                        prefs.isLockEnabled = enabled
                        syncServiceState()
                    }
                    ToggleRow("Work With Moto System Lock", "Auto-dismisses when side fingerprint unlocks & hands off cleanly", cooperateSystemLock) {
                        cooperateSystemLock = it; prefs.cooperateWithSystemLock = it
                    }
                    ToggleRow("App Locker Mode (${lockedApps.size} apps)", "Protect apps with in-display fingerprint + face unlock", appLockEnabled) { enabled ->
                        if (enabled && (!hasCameraPerm || !enrolledState)) {
                            Toast.makeText(this@MainActivity, "Grant camera permission and enroll face first", Toast.LENGTH_SHORT).show()
                            return@ToggleRow
                        }
                        if (enabled && !usageAccessGranted) {
                            Toast.makeText(this@MainActivity, "Enable Usage Access above first", Toast.LENGTH_LONG).show()
                            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            return@ToggleRow
                        }
                        appLockEnabled = enabled
                        prefs.appLockEnabled = enabled
                        syncServiceState()
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { showAppPicker = !showAppPicker }) {
                        Text(if (showAppPicker) "Hide Protected Apps" else "Choose Protected Apps (${lockedApps.size} selected)")
                    }
                    if (showAppPicker) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = appSearchQuery,
                            onValueChange = { appSearchQuery = it },
                            label = { Text("Search apps...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        installedApps.filter { appSearchQuery.isBlank() || it.second.contains(appSearchQuery, ignoreCase = true) }.take(40).forEach { (pkg, label) ->
                            ToggleRow(label, pkg, lockedApps.contains(pkg)) { lockedApps = prefs.toggleLockedApp(pkg) }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Face Match Strictness: ${(threshold * 100).roundToInt()}%", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = threshold, onValueChange = { threshold = it; prefs.matchThreshold = it }, valueRange = 0.55f..0.90f)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                            label = { Text("4-Digit Backup PIN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(enabled = pinInput.length == 4, onClick = {
                            prefs.backupPin = pinInput
                            Toast.makeText(this@MainActivity, "PIN saved", Toast.LENGTH_SHORT).show()
                        }) { Text("Save") }
                    }
                }

                SectionCard("Intruder Selfie Log (${intruderEntries.size})") {
                    if (intruderEntries.isEmpty()) {
                        Text("No failed unlock attempts recorded yet.", color = Color(0xFF90A4AE), fontSize = 12.sp)
                    } else {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            intruderEntries.take(8).forEach { entry ->
                                val bmp = remember(entry.file.absolutePath) { IntruderLogger.loadThumbnail(entry.file) }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Intruder snapshot",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(entry.timestampLabel, color = Color(0xFFB0BEC5), fontSize = 10.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            IntruderLogger.clearAll(this@MainActivity)
                            intruderEntries = emptyList()
                        }) { Text("Clear All Snapshots", fontSize = 12.sp) }
                    }
                }
            }

            // ================= TAB 4: TOOLS =================
            if (activeTab == StudioTab.TOOLS) {
                SectionCard("Quick Launch App Dock (Up to 4 Apps)") {
                    ToggleRow("Show Quick Launch Dock", "Frosted mini-dock above the fingerprint scanner", showQuickDock) {
                        showQuickDock = it; prefs.showQuickDock = it
                    }
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { showDockPicker = !showDockPicker }) {
                        Text(if (showDockPicker) "Hide Dock Picker" else "Pin Dock Apps (${quickDockApps.size}/4 pinned)")
                    }
                    if (showDockPicker) {
                        Spacer(modifier = Modifier.height(6.dp))
                        installedApps.take(35).forEach { (pkg, label) ->
                            ToggleRow(label, pkg, quickDockApps.contains(pkg)) {
                                quickDockApps = prefs.toggleQuickDockApp(pkg)
                            }
                        }
                    }
                }

                SectionCard("Corner Shortcuts & Notifications") {
                    Text("Bottom-Left Corner", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CornerShortcutAction.entries.forEach { act ->
                            FilterChip(selected = leftShortcut == act, onClick = { leftShortcut = act; prefs.leftShortcutAction = act }, label = { Text(act.label, fontSize = 11.sp) })
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Bottom-Right Corner", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CornerShortcutAction.entries.forEach { act ->
                            FilterChip(selected = rightShortcut == act, onClick = { rightShortcut = act; prefs.rightShortcutAction = act }, label = { Text(act.label, fontSize = 11.sp) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Max Notifications: $maxNotifs", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = maxNotifs.toFloat(), onValueChange = { maxNotifs = it.roundToInt(); prefs.maxNotifications = maxNotifs }, valueRange = 1f..5f, steps = 3)
                    Text("Notification Card Darkness: ${(notifOpacity * 100).roundToInt()}%", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Slider(value = notifOpacity, onValueChange = { notifOpacity = it; prefs.notifCardOpacity = it }, valueRange = 0.15f..0.75f)
                }

                SectionCard("Smart Gestures, Sensors & Reset") {
                    ToggleRow("Shake-to-Flashlight (Moto Chop)", "Shake phone on lock screen to toggle rear torch", shakeFlashlight) { shakeFlashlight = it; prefs.shakeFlashlightEnabled = it }
                    ToggleRow("Pocket Mode (Proximity Shield)", "Blocks accidental touches when covered", pocketMode) { pocketMode = it; prefs.pocketModeEnabled = it }
                    ToggleRow("Low-Light Screen Flash Boost", "Brightens top screen in dark rooms", lowLightBoost) { lowLightBoost = it; prefs.lowLightBoostEnabled = it }
                    ToggleRow("Anti-Spoof Blink Check", "Requires a quick blink to block photos", blinkAntiSpoof) { blinkAntiSpoof = it; prefs.blinkAntiSpoofEnabled = it }
                    ToggleRow("Intruder Selfie Capture", "Saves front-cam photo after 2 failed attempts", intruderSelfie) { intruderSelfie = it; prefs.intruderSelfieEnabled = it }
                    ToggleRow("Swipe Up for Backup PIN", "Allow swiping up for PIN pad", swipeUpPin) { swipeUpPin = it; prefs.swipeUpPinEnabled = it }
                    ToggleRow("Double-Tap to Sleep", "Double-tap empty space to turn off display", doubleTapSleep) { doubleTapSleep = it; prefs.doubleTapSleepEnabled = it }
                    ToggleRow("Haptic Vibration Feedback", "Vibrate on touch, unlock, or error", hapticsEnabled) { hapticsEnabled = it; prefs.hapticFeedbackEnabled = it }
                    ToggleRow("Crystal Unlock Sound Chime", "Plays subtle chime on unlock", unlockSound) { unlockSound = it; prefs.unlockSoundEnabled = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            prefs.resetCustomizationsToDefaults()
                            reloadUiFromPrefs()
                            Toast.makeText(this@MainActivity, "All visual customizations reset", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset All Customizations")
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    @Composable
    private fun PreviewCornerDot(action: CornerShortcutAction) {
        if (action == CornerShortcutAction.NONE) {
            Spacer(modifier = Modifier.size(16.dp))
            return
        }
        val icon = when (action) {
            CornerShortcutAction.PHONE -> Icons.Default.Phone
            CornerShortcutAction.CAMERA -> Icons.Default.CameraAlt
            CornerShortcutAction.FLASHLIGHT -> Icons.Default.FlashlightOn
            CornerShortcutAction.MESSAGES -> Icons.Default.Message
            CornerShortcutAction.NONE -> Icons.Default.Phone
        }
        Box(
            modifier = Modifier.size(16.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(9.dp))
        }
    }

    @Composable
    private fun ColorSwatchRow(selected: LockColorPreset, onSelect: (LockColorPreset) -> Unit) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LockColorPreset.entries.forEach { preset ->
                val isSel = preset == selected
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(preset.color)
                        .border(
                            width = if (isSel) 2.5.dp else 1.dp,
                            color = if (isSel) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(preset) }
                )
            }
        }
    }

    @Composable
    private fun PermissionRow(label: String, granted: Boolean, actionLabel: String, onClick: () -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (granted) "$label: Active" else "$label: Off",
                color = if (granted) Color(0xFF69F0AE) else Color(0xFFFFB74D),
                fontSize = 12.sp
            )
            OutlinedButton(onClick = onClick) { Text(if (granted) "Manage" else actionLabel, fontSize = 11.sp) }
        }
    }

    @Composable
    private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, color = Color.White, fontSize = 13.sp)
                Text(subtitle, color = Color(0xFF90A4AE), fontSize = 11.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }

    @Composable
    private fun SectionCard(title: String, content: @Composable () -> Unit) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1424)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }

    override fun onDestroy() {
        faceMatcher.close()
        customWallpaperBitmap?.recycle()
        customFpIconBitmap?.recycle()
        super.onDestroy()
    }
}
