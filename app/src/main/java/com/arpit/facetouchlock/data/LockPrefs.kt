package com.arpit.facetouchlock.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.arpit.facetouchlock.lock.ClockStyle
import com.arpit.facetouchlock.lock.CornerShortcutAction
import com.arpit.facetouchlock.lock.DateFormatStyle
import com.arpit.facetouchlock.lock.FingerprintAnimationStyle
import com.arpit.facetouchlock.lock.FingerprintIconStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.arpit.facetouchlock.lock.LockColorPreset
import com.arpit.facetouchlock.lock.ThemePreset
import com.arpit.facetouchlock.lock.WallpaperType
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

data class LockUiConfig(
    val animStyle: FingerprintAnimationStyle,
    val wallpaperType: WallpaperType,
    val wallpaperDimAlpha: Float,
    val showBatteryStatus: Boolean,
    val showLockIcon: Boolean,
    val showClock: Boolean,
    val clockStyle: ClockStyle,
    val clockScale: Float,
    val clockTopOffsetDp: Float,
    val use24HourFormat: Boolean,
    val clockColorPreset: LockColorPreset,
    val showDate: Boolean,
    val dateFormatStyle: DateFormatStyle,
    val customOwnerText: String,
    val showNotifications: Boolean,
    val maxNotifications: Int,
    val notifCardOpacity: Float,
    val showFingerprintIcon: Boolean,
    val showFingerprintAnimation: Boolean,
    val showStatusHint: Boolean,
    val scannerBottomOffsetDp: Float,
    val scannerHorizontalOffsetDp: Float,
    val scannerIconSizeDp: Float,
    val scannerIconOpacity: Float,
    val scannerIconColorPreset: LockColorPreset,
    val leftShortcutAction: CornerShortcutAction,
    val rightShortcutAction: CornerShortcutAction,
    val swipeUpPinEnabled: Boolean,
    val doubleTapSleepEnabled: Boolean,
    val hapticFeedbackEnabled: Boolean,
    val showMediaPlayer: Boolean,
    val showChargingAnim: Boolean,
    val unlockSoundEnabled: Boolean,
    val intruderSelfieEnabled: Boolean,
    val showOriginIsland: Boolean,
    val depthWallpaperEnabled: Boolean,
    val pocketModeEnabled: Boolean,
    val showStepCounter: Boolean,
    val fingerprintIconStyle: FingerprintIconStyle,
    val showGreeting: Boolean,
    val stickyNoteText: String,
    val showBatteryRing: Boolean,
    val shakeFlashlightEnabled: Boolean,
    val showQuickDock: Boolean,
    val quickDockApps: List<String>
)

class LockPrefs(private val context: Context) {
    private val prefs = context.getSharedPreferences("face_touch_lock_prefs", Context.MODE_PRIVATE)

    var cooperateWithSystemLock: Boolean
        get() = prefs.getBoolean(KEY_COOPERATE_SYSTEM_LOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_COOPERATE_SYSTEM_LOCK, value).apply()

    var appLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, value).apply()

    var lockedAppPackages: Set<String>
        get() = prefs.getStringSet(KEY_LOCKED_APPS, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_LOCKED_APPS, value.toSet()).apply()

    fun toggleLockedApp(pkg: String): Set<String> {
        val next = lockedAppPackages.toMutableSet()
        if (!next.add(pkg)) next.remove(pkg)
        lockedAppPackages = next
        return next
    }

    var isLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LOCK_ENABLED, value).apply()

    var backupPin: String
        get() = prefs.getString(KEY_BACKUP_PIN, "1234") ?: "1234"
        set(value) = prefs.edit().putString(KEY_BACKUP_PIN, value).apply()

    var matchThreshold: Float
        get() = prefs.getFloat(KEY_THRESHOLD, 0.72f)
        set(value) = prefs.edit().putFloat(KEY_THRESHOLD, value).apply()

    // Top Status & Clock
    var showBatteryStatus: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BATTERY, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_BATTERY, value).apply()

    var showLockIcon: Boolean
        get() = prefs.getBoolean(KEY_SHOW_LOCK_ICON, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_LOCK_ICON, value).apply()

    var showClock: Boolean
        get() = prefs.getBoolean(KEY_SHOW_CLOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_CLOCK, value).apply()

    var clockStyle: ClockStyle
        get() {
            val saved = prefs.getString(KEY_CLOCK_STYLE, ClockStyle.MOTO_STACKED.name)
            return ClockStyle.entries.firstOrNull { it.name == saved } ?: ClockStyle.MOTO_STACKED
        }
        set(value) = prefs.edit().putString(KEY_CLOCK_STYLE, value.name).apply()

    var clockScale: Float
        get() = prefs.getFloat(KEY_CLOCK_SCALE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_CLOCK_SCALE, value).apply()

    var clockTopOffsetDp: Float
        get() = prefs.getFloat(KEY_CLOCK_TOP_DP, 34f)
        set(value) = prefs.edit().putFloat(KEY_CLOCK_TOP_DP, value).apply()

    var use24HourFormat: Boolean
        get() = prefs.getBoolean(KEY_USE_24H, true)
        set(value) = prefs.edit().putBoolean(KEY_USE_24H, value).apply()

    var clockColorPreset: LockColorPreset
        get() {
            val saved = prefs.getString(KEY_CLOCK_COLOR, LockColorPreset.WHITE.name)
            return LockColorPreset.entries.firstOrNull { it.name == saved } ?: LockColorPreset.WHITE
        }
        set(value) = prefs.edit().putString(KEY_CLOCK_COLOR, value.name).apply()

    var showDate: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DATE, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_DATE, value).apply()

    var dateFormatStyle: DateFormatStyle
        get() {
            val saved = prefs.getString(KEY_DATE_FORMAT, DateFormatStyle.SHORT.name)
            return DateFormatStyle.entries.firstOrNull { it.name == saved } ?: DateFormatStyle.SHORT
        }
        set(value) = prefs.edit().putString(KEY_DATE_FORMAT, value.name).apply()

    var customOwnerText: String
        get() = prefs.getString(KEY_OWNER_TEXT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_OWNER_TEXT, value).apply()

    // Notifications
    var showNotifications: Boolean
        get() = prefs.getBoolean(KEY_SHOW_NOTIFS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_NOTIFS, value).apply()

    var maxNotifications: Int
        get() = prefs.getInt(KEY_MAX_NOTIFS, 3).coerceIn(1, 5)
        set(value) = prefs.edit().putInt(KEY_MAX_NOTIFS, value.coerceIn(1, 5)).apply()

    var notifCardOpacity: Float
        get() = prefs.getFloat(KEY_NOTIF_OPACITY, 0.42f)
        set(value) = prefs.edit().putFloat(KEY_NOTIF_OPACITY, value).apply()

    // Fingerprint Zone
    var showFingerprintIcon: Boolean
        get() = prefs.getBoolean(KEY_SHOW_FP_ICON, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_FP_ICON, value).apply()

    var showFingerprintAnimation: Boolean
        get() = prefs.getBoolean(KEY_SHOW_FP_ANIM, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_FP_ANIM, value).apply()

    var showStatusHint: Boolean
        get() = prefs.getBoolean(KEY_SHOW_HINT, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_HINT, value).apply()

    var scannerBottomOffsetDp: Float
        get() = prefs.getFloat(KEY_SCANNER_BOTTOM_DP, 72f)
        set(value) = prefs.edit().putFloat(KEY_SCANNER_BOTTOM_DP, value).apply()

    var scannerHorizontalOffsetDp: Float
        get() = prefs.getFloat(KEY_SCANNER_HORIZ_DP, 0f)
        set(value) = prefs.edit().putFloat(KEY_SCANNER_HORIZ_DP, value).apply()

    var scannerIconSizeDp: Float
        get() = prefs.getFloat(KEY_SCANNER_SIZE_DP, 54f)
        set(value) = prefs.edit().putFloat(KEY_SCANNER_SIZE_DP, value).apply()

    var scannerIconOpacity: Float
        get() = prefs.getFloat(KEY_SCANNER_OPACITY, 0.88f)
        set(value) = prefs.edit().putFloat(KEY_SCANNER_OPACITY, value).apply()

    var scannerIconColorPreset: LockColorPreset
        get() {
            val saved = prefs.getString(KEY_SCANNER_COLOR, LockColorPreset.WHITE.name)
            return LockColorPreset.entries.firstOrNull { it.name == saved } ?: LockColorPreset.WHITE
        }
        set(value) = prefs.edit().putString(KEY_SCANNER_COLOR, value.name).apply()

    var animationStyle: FingerprintAnimationStyle
        get() {
            val saved = prefs.getString(KEY_ANIMATION_STYLE, FingerprintAnimationStyle.LIQUID_WAVE.name)
            return FingerprintAnimationStyle.entries.firstOrNull { it.name == saved }
                ?: FingerprintAnimationStyle.LIQUID_WAVE
        }
        set(value) = prefs.edit().putString(KEY_ANIMATION_STYLE, value.name).apply()

    // Corner Shortcuts (independently customizable or removable via NONE)
    var leftShortcutAction: CornerShortcutAction
        get() {
            val saved = prefs.getString(KEY_LEFT_SHORTCUT, CornerShortcutAction.PHONE.name)
            return CornerShortcutAction.entries.firstOrNull { it.name == saved } ?: CornerShortcutAction.PHONE
        }
        set(value) = prefs.edit().putString(KEY_LEFT_SHORTCUT, value.name).apply()

    var rightShortcutAction: CornerShortcutAction
        get() {
            val saved = prefs.getString(KEY_RIGHT_SHORTCUT, CornerShortcutAction.CAMERA.name)
            return CornerShortcutAction.entries.firstOrNull { it.name == saved } ?: CornerShortcutAction.CAMERA
        }
        set(value) = prefs.edit().putString(KEY_RIGHT_SHORTCUT, value.name).apply()

    // Wallpaper
    var wallpaperType: WallpaperType
        get() {
            val saved = prefs.getString(KEY_WALLPAPER_TYPE, WallpaperType.CRIMSON_FLUID.name)
            return WallpaperType.entries.firstOrNull { it.name == saved } ?: WallpaperType.CRIMSON_FLUID
        }
        set(value) = prefs.edit().putString(KEY_WALLPAPER_TYPE, value.name).apply()

    var wallpaperDimAlpha: Float
        get() = prefs.getFloat(KEY_WALLPAPER_DIM, 0.0f)
        set(value) = prefs.edit().putFloat(KEY_WALLPAPER_DIM, value).apply()

    // Smart Features & Gestures
    var lowLightBoostEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOW_LIGHT_BOOST, true)
        set(value) = prefs.edit().putBoolean(KEY_LOW_LIGHT_BOOST, value).apply()

    var blinkAntiSpoofEnabled: Boolean
        get() = prefs.getBoolean(KEY_BLINK_ANTISPOOF, false)
        set(value) = prefs.edit().putBoolean(KEY_BLINK_ANTISPOOF, value).apply()

    var swipeUpPinEnabled: Boolean
        get() = prefs.getBoolean(KEY_SWIPE_UP_PIN, true)
        set(value) = prefs.edit().putBoolean(KEY_SWIPE_UP_PIN, value).apply()

    var doubleTapSleepEnabled: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_TAP_SLEEP, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_TAP_SLEEP, value).apply()

    var showMediaPlayer: Boolean
        get() = prefs.getBoolean(KEY_SHOW_MEDIA, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_MEDIA, value).apply()

    var showChargingAnim: Boolean
        get() = prefs.getBoolean(KEY_SHOW_CHARGING, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_CHARGING, value).apply()

    var unlockSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_UNLOCK_SOUND, false)
        set(value) = prefs.edit().putBoolean(KEY_UNLOCK_SOUND, value).apply()

    var showOriginIsland: Boolean
        get() = prefs.getBoolean(KEY_ORIGIN_ISLAND, true)
        set(value) = prefs.edit().putBoolean(KEY_ORIGIN_ISLAND, value).apply()

    var depthWallpaperEnabled: Boolean
        get() = prefs.getBoolean(KEY_DEPTH_WALLPAPER, true)
        set(value) = prefs.edit().putBoolean(KEY_DEPTH_WALLPAPER, value).apply()

    var pocketModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_POCKET_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_POCKET_MODE, value).apply()

    var showStepCounter: Boolean
        get() = prefs.getBoolean(KEY_SHOW_STEPS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_STEPS, value).apply()

    var showGreeting: Boolean
        get() = prefs.getBoolean(KEY_SHOW_GREETING, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_GREETING, value).apply()

    var stickyNoteText: String
        get() = prefs.getString(KEY_STICKY_NOTE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_STICKY_NOTE, value).apply()

    var showBatteryRing: Boolean
        get() = prefs.getBoolean(KEY_BATTERY_RING, true)
        set(value) = prefs.edit().putBoolean(KEY_BATTERY_RING, value).apply()

    var shakeFlashlightEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHAKE_TORCH, true)
        set(value) = prefs.edit().putBoolean(KEY_SHAKE_TORCH, value).apply()

    var showQuickDock: Boolean
        get() = prefs.getBoolean(KEY_SHOW_QUICK_DOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_QUICK_DOCK, value).apply()

    var quickDockApps: List<String>
        get() {
            val raw = prefs.getString(KEY_QUICK_DOCK_APPS, "") ?: ""
            return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        }
        set(value) = prefs.edit().putString(KEY_QUICK_DOCK_APPS, value.distinct().take(4).joinToString(",")).apply()

    fun toggleQuickDockApp(pkg: String): List<String> {
        val current = quickDockApps.toMutableList()
        if (current.contains(pkg)) {
            current.remove(pkg)
        } else {
            if (current.size >= 4) current.removeAt(0)
            current.add(pkg)
        }
        quickDockApps = current
        return current
    }

    var fingerprintIconStyle: FingerprintIconStyle
        get() {
            val saved = prefs.getString(KEY_FP_ICON_STYLE, FingerprintIconStyle.CLASSIC.name)
            return FingerprintIconStyle.entries.firstOrNull { it.name == saved } ?: FingerprintIconStyle.CLASSIC
        }
        set(value) = prefs.edit().putString(KEY_FP_ICON_STYLE, value.name).apply()

    fun recordHardwareStepCount(totalSinceBoot: Int): Int {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedDay = prefs.getString(KEY_STEPS_DAY, "") ?: ""
        var baseline = prefs.getInt(KEY_STEPS_BASE, -1)
        if (savedDay != today || baseline < 0 || totalSinceBoot < baseline) {
            baseline = totalSinceBoot
            prefs.edit().putString(KEY_STEPS_DAY, today).putInt(KEY_STEPS_BASE, baseline).apply()
        }
        val todaySteps = (totalSinceBoot - baseline).coerceAtLeast(0)
        prefs.edit().putInt(KEY_STEPS_TODAY, todaySteps).apply()
        return todaySteps
    }

    fun getTodaySteps(): Int {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return if (prefs.getString(KEY_STEPS_DAY, "") == today) prefs.getInt(KEY_STEPS_TODAY, 0) else 0
    }

    fun depthForegroundFile(): File = File(context.filesDir, "custom_wallpaper_fg.png")

    fun hasDepthForeground(): Boolean = depthForegroundFile().exists()

    fun loadDepthForegroundBitmap(): Bitmap? {
        val f = depthForegroundFile()
        if (!f.exists()) return null
        return try { BitmapFactory.decodeFile(f.absolutePath) } catch (_: Exception) { null }
    }

    fun removeDepthForeground() {
        val f = depthForegroundFile()
        if (f.exists()) f.delete()
    }

    fun customFpIconFile(): File = File(context.filesDir, "custom_fp_icon.png")

    fun hasCustomFpIcon(): Boolean = customFpIconFile().exists()

    fun saveCustomFpIconFromUri(uri: Uri): Boolean {
        return try {
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return false
            val scaled = Bitmap.createScaledBitmap(bmp, 256, 256, true)
            FileOutputStream(customFpIconFile()).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
            fingerprintIconStyle = FingerprintIconStyle.CUSTOM_PNG
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadCustomFpIconBitmap(): Bitmap? {
        val f = customFpIconFile()
        if (!f.exists()) return null
        return try { BitmapFactory.decodeFile(f.absolutePath) } catch (_: Exception) { null }
    }

    fun removeCustomFpIcon() {
        val f = customFpIconFile()
        if (f.exists()) f.delete()
        if (fingerprintIconStyle == FingerprintIconStyle.CUSTOM_PNG) {
            fingerprintIconStyle = FingerprintIconStyle.CLASSIC
        }
    }

    var intruderSelfieEnabled: Boolean
        get() = prefs.getBoolean(KEY_INTRUDER_SELFIE, true)
        set(value) = prefs.edit().putBoolean(KEY_INTRUDER_SELFIE, value).apply()

    var hapticFeedbackEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    fun snapshotUiConfig(): LockUiConfig = LockUiConfig(
        animStyle = animationStyle,
        wallpaperType = wallpaperType,
        wallpaperDimAlpha = wallpaperDimAlpha,
        showBatteryStatus = showBatteryStatus,
        showLockIcon = showLockIcon,
        showClock = showClock,
        clockStyle = clockStyle,
        clockScale = clockScale,
        clockTopOffsetDp = clockTopOffsetDp,
        use24HourFormat = use24HourFormat,
        clockColorPreset = clockColorPreset,
        showDate = showDate,
        dateFormatStyle = dateFormatStyle,
        customOwnerText = customOwnerText,
        showNotifications = showNotifications,
        maxNotifications = maxNotifications,
        notifCardOpacity = notifCardOpacity,
        showFingerprintIcon = showFingerprintIcon,
        showFingerprintAnimation = showFingerprintAnimation,
        showStatusHint = showStatusHint,
        scannerBottomOffsetDp = scannerBottomOffsetDp,
        scannerHorizontalOffsetDp = scannerHorizontalOffsetDp,
        scannerIconSizeDp = scannerIconSizeDp,
        scannerIconOpacity = scannerIconOpacity,
        scannerIconColorPreset = scannerIconColorPreset,
        leftShortcutAction = leftShortcutAction,
        rightShortcutAction = rightShortcutAction,
        swipeUpPinEnabled = swipeUpPinEnabled,
        doubleTapSleepEnabled = doubleTapSleepEnabled,
        hapticFeedbackEnabled = hapticFeedbackEnabled,
        showMediaPlayer = showMediaPlayer,
        showChargingAnim = showChargingAnim,
        unlockSoundEnabled = unlockSoundEnabled,
        intruderSelfieEnabled = intruderSelfieEnabled,
        showOriginIsland = showOriginIsland,
        depthWallpaperEnabled = depthWallpaperEnabled,
        pocketModeEnabled = pocketModeEnabled,
        showStepCounter = showStepCounter,
        fingerprintIconStyle = fingerprintIconStyle,
        showGreeting = showGreeting,
        stickyNoteText = stickyNoteText,
        showBatteryRing = showBatteryRing,
        shakeFlashlightEnabled = shakeFlashlightEnabled,
        showQuickDock = showQuickDock,
        quickDockApps = quickDockApps
    )

    fun applyThemePreset(preset: ThemePreset) {
        when (preset) {
            ThemePreset.AURA_GLASS -> {
                wallpaperType = WallpaperType.AURA_LIQUID
                wallpaperDimAlpha = 0.05f
                clockStyle = ClockStyle.AURA_BOLD
                clockScale = 1.0f
                clockTopOffsetDp = 36f
                clockColorPreset = LockColorPreset.WHITE
                showClock = true
                showDate = true
                showLockIcon = true
                showBatteryStatus = true
                showMediaPlayer = true
                showChargingAnim = true
                showFingerprintIcon = true
                showFingerprintAnimation = true
                animationStyle = FingerprintAnimationStyle.LIQUID_WAVE
                scannerIconColorPreset = LockColorPreset.WHITE
                scannerIconOpacity = 0.90f
                leftShortcutAction = CornerShortcutAction.FLASHLIGHT
                rightShortcutAction = CornerShortcutAction.CAMERA
            }
            ThemePreset.SOLAR_DUSK -> {
                wallpaperType = WallpaperType.SOLAR_DUSK
                wallpaperDimAlpha = 0.08f
                clockStyle = ClockStyle.CYBER_SPLIT
                clockScale = 1.0f
                clockTopOffsetDp = 38f
                clockColorPreset = LockColorPreset.GOLD
                showClock = true
                showDate = true
                showLockIcon = true
                showBatteryStatus = true
                showMediaPlayer = true
                showChargingAnim = true
                showFingerprintIcon = true
                showFingerprintAnimation = true
                showBatteryRing = true
                animationStyle = FingerprintAnimationStyle.PRISM
                scannerIconColorPreset = LockColorPreset.GOLD
                scannerIconOpacity = 0.92f
                leftShortcutAction = CornerShortcutAction.FLASHLIGHT
                rightShortcutAction = CornerShortcutAction.CAMERA
            }
            ThemePreset.MINIMAL_DARK -> {
                wallpaperType = WallpaperType.PURE_OLED
                wallpaperDimAlpha = 0.0f
                clockStyle = ClockStyle.MINIMAL_COMPACT
                clockScale = 1.0f
                clockTopOffsetDp = 48f
                clockColorPreset = LockColorPreset.WHITE
                showClock = true
                showDate = true
                showLockIcon = false
                showBatteryStatus = false
                showMediaPlayer = true
                showChargingAnim = true
                showFingerprintIcon = true
                showFingerprintAnimation = true
                animationStyle = FingerprintAnimationStyle.HALO
                scannerIconColorPreset = LockColorPreset.WHITE
                scannerIconOpacity = 0.72f
                leftShortcutAction = CornerShortcutAction.NONE
                rightShortcutAction = CornerShortcutAction.NONE
            }
            ThemePreset.NEON_CYBER -> {
                wallpaperType = WallpaperType.NEON_MESH
                wallpaperDimAlpha = 0.12f
                clockStyle = ClockStyle.FROSTED_PILL
                clockScale = 1.05f
                clockTopOffsetDp = 34f
                clockColorPreset = LockColorPreset.CYAN
                showClock = true
                showDate = true
                showLockIcon = true
                showBatteryStatus = true
                showMediaPlayer = true
                showChargingAnim = true
                showFingerprintIcon = true
                showFingerprintAnimation = true
                animationStyle = FingerprintAnimationStyle.QUANTUM
                scannerIconColorPreset = LockColorPreset.CYAN
                scannerIconOpacity = 0.95f
                leftShortcutAction = CornerShortcutAction.PHONE
                rightShortcutAction = CornerShortcutAction.CAMERA
            }
            ThemePreset.STEALTH -> {
                wallpaperType = WallpaperType.PURE_OLED
                wallpaperDimAlpha = 0.0f
                clockStyle = ClockStyle.MINIMAL_COMPACT
                clockScale = 0.85f
                clockTopOffsetDp = 42f
                clockColorPreset = LockColorPreset.WHITE
                showClock = true
                showDate = false
                showLockIcon = false
                showBatteryStatus = false
                showMediaPlayer = false
                showChargingAnim = false
                showFingerprintIcon = false
                showFingerprintAnimation = false
                showStatusHint = false
                leftShortcutAction = CornerShortcutAction.NONE
                rightShortcutAction = CornerShortcutAction.NONE
            }
        }
    }

    fun resetCustomizationsToDefaults() {
        prefs.edit()
            .putBoolean(KEY_SHOW_BATTERY, true)
            .putBoolean(KEY_SHOW_LOCK_ICON, true)
            .putBoolean(KEY_SHOW_CLOCK, true)
            .putString(KEY_CLOCK_STYLE, ClockStyle.MOTO_STACKED.name)
            .putFloat(KEY_CLOCK_SCALE, 1.0f)
            .putFloat(KEY_CLOCK_TOP_DP, 34f)
            .putBoolean(KEY_USE_24H, true)
            .putString(KEY_CLOCK_COLOR, LockColorPreset.WHITE.name)
            .putBoolean(KEY_SHOW_DATE, true)
            .putString(KEY_DATE_FORMAT, DateFormatStyle.SHORT.name)
            .putString(KEY_OWNER_TEXT, "")
            .putBoolean(KEY_SHOW_NOTIFS, true)
            .putInt(KEY_MAX_NOTIFS, 3)
            .putFloat(KEY_NOTIF_OPACITY, 0.42f)
            .putBoolean(KEY_SHOW_FP_ICON, true)
            .putBoolean(KEY_SHOW_FP_ANIM, true)
            .putBoolean(KEY_SHOW_HINT, true)
            .putFloat(KEY_SCANNER_BOTTOM_DP, 72f)
            .putFloat(KEY_SCANNER_HORIZ_DP, 0f)
            .putFloat(KEY_SCANNER_SIZE_DP, 54f)
            .putFloat(KEY_SCANNER_OPACITY, 0.88f)
            .putString(KEY_SCANNER_COLOR, LockColorPreset.WHITE.name)
            .putString(KEY_ANIMATION_STYLE, FingerprintAnimationStyle.LIQUID_WAVE.name)
            .putString(KEY_LEFT_SHORTCUT, CornerShortcutAction.PHONE.name)
            .putString(KEY_RIGHT_SHORTCUT, CornerShortcutAction.CAMERA.name)
            .putString(KEY_WALLPAPER_TYPE, WallpaperType.CRIMSON_FLUID.name)
            .putFloat(KEY_WALLPAPER_DIM, 0.0f)
            .putBoolean(KEY_LOW_LIGHT_BOOST, true)
            .putBoolean(KEY_BLINK_ANTISPOOF, false)
            .putBoolean(KEY_SWIPE_UP_PIN, true)
            .putBoolean(KEY_DOUBLE_TAP_SLEEP, true)
            .putBoolean(KEY_HAPTICS, true)
            .apply()
    }

    var enrolledMode: String
        get() = prefs.getString(KEY_ENROLLED_MODE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ENROLLED_MODE, value).apply()

    fun hasEnrolledFace(): Boolean = !prefs.getString(KEY_FACE_BANK, null).isNullOrBlank()

    fun saveFaceTemplates(vectors: List<FloatArray>, mode: String) {
        val serialized = vectors.joinToString(";") { vec -> vec.joinToString(",") }
        prefs.edit()
            .putString(KEY_FACE_BANK, serialized)
            .putString(KEY_ENROLLED_MODE, mode)
            .apply()
    }

    fun getFaceTemplates(): List<FloatArray> {
        val raw = prefs.getString(KEY_FACE_BANK, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return try {
            raw.split(";").mapNotNull { entry ->
                if (entry.isBlank()) null
                else entry.split(",").map { it.toFloat() }.toFloatArray()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearFaceTemplates() {
        prefs.edit()
            .remove(KEY_FACE_BANK)
            .remove(KEY_ENROLLED_MODE)
            .apply()
    }

    fun customWallpaperFile(): File = File(context.filesDir, "custom_wallpaper.jpg")

    fun hasCustomWallpaper(): Boolean = customWallpaperFile().exists()

    fun removeCustomWallpaper() {
        val f = customWallpaperFile()
        if (f.exists()) f.delete()
        removeDepthForeground()
        if (wallpaperType == WallpaperType.CUSTOM_GALLERY) {
            wallpaperType = WallpaperType.CRIMSON_FLUID
        }
    }

    fun saveCustomWallpaperFromUri(uri: Uri): Boolean {
        return try {
            val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, optsBounds)
            }
            val maxDim = max(optsBounds.outWidth, optsBounds.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 1600).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return false

            FileOutputStream(customWallpaperFile()).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            bmp.recycle()
            wallpaperType = WallpaperType.CUSTOM_GALLERY
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadCustomWallpaperBitmap(): Bitmap? {
        val file = customWallpaperFile()
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val KEY_COOPERATE_SYSTEM_LOCK = "cooperate_system_lock"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_LOCKED_APPS = "locked_app_packages"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BACKUP_PIN = "backup_pin"
        private const val KEY_THRESHOLD = "match_threshold"
        private const val KEY_SHOW_BATTERY = "show_battery"
        private const val KEY_SHOW_LOCK_ICON = "show_lock_icon"
        private const val KEY_SHOW_CLOCK = "show_clock"
        private const val KEY_CLOCK_STYLE = "clock_style"
        private const val KEY_CLOCK_SCALE = "clock_scale"
        private const val KEY_CLOCK_TOP_DP = "clock_top_dp"
        private const val KEY_USE_24H = "use_24h"
        private const val KEY_CLOCK_COLOR = "clock_color"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_DATE_FORMAT = "date_format"
        private const val KEY_OWNER_TEXT = "owner_text"
        private const val KEY_SHOW_NOTIFS = "show_notifs"
        private const val KEY_MAX_NOTIFS = "max_notifs"
        private const val KEY_NOTIF_OPACITY = "notif_opacity"
        private const val KEY_SHOW_FP_ICON = "show_fp_icon"
        private const val KEY_SHOW_FP_ANIM = "show_fp_anim"
        private const val KEY_SHOW_HINT = "show_hint"
        private const val KEY_SCANNER_BOTTOM_DP = "scanner_bottom_dp"
        private const val KEY_SCANNER_HORIZ_DP = "scanner_horiz_dp"
        private const val KEY_SCANNER_SIZE_DP = "scanner_size_dp"
        private const val KEY_SCANNER_OPACITY = "scanner_opacity"
        private const val KEY_SCANNER_COLOR = "scanner_color"
        private const val KEY_ANIMATION_STYLE = "animation_style"
        private const val KEY_LEFT_SHORTCUT = "left_shortcut"
        private const val KEY_RIGHT_SHORTCUT = "right_shortcut"
        private const val KEY_WALLPAPER_TYPE = "wallpaper_type"
        private const val KEY_WALLPAPER_DIM = "wallpaper_dim"
        private const val KEY_LOW_LIGHT_BOOST = "low_light_boost"
        private const val KEY_BLINK_ANTISPOOF = "blink_antispoof"
        private const val KEY_SWIPE_UP_PIN = "swipe_up_pin"
        private const val KEY_DOUBLE_TAP_SLEEP = "double_tap_sleep"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_SHOW_MEDIA = "show_media"
        private const val KEY_SHOW_CHARGING = "show_charging"
        private const val KEY_UNLOCK_SOUND = "unlock_sound"
        private const val KEY_INTRUDER_SELFIE = "intruder_selfie"
        private const val KEY_ORIGIN_ISLAND = "origin_island"
        private const val KEY_DEPTH_WALLPAPER = "depth_wallpaper"
        private const val KEY_POCKET_MODE = "pocket_mode"
        private const val KEY_SHOW_STEPS = "show_steps"
        private const val KEY_FP_ICON_STYLE = "fp_icon_style"
        private const val KEY_STEPS_DAY = "steps_day"
        private const val KEY_STEPS_BASE = "steps_base"
        private const val KEY_STEPS_TODAY = "steps_today"
        private const val KEY_SHOW_GREETING = "show_greeting"
        private const val KEY_STICKY_NOTE = "sticky_note"
        private const val KEY_BATTERY_RING = "battery_ring"
        private const val KEY_SHAKE_TORCH = "shake_torch"
        private const val KEY_SHOW_QUICK_DOCK = "show_quick_dock"
        private const val KEY_QUICK_DOCK_APPS = "quick_dock_apps"
        private const val KEY_FACE_BANK = "face_template_bank_v2"
        private const val KEY_ENROLLED_MODE = "enrolled_mode"
    }
}
