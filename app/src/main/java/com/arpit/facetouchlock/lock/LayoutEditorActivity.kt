package com.arpit.facetouchlock.lock

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.arpit.facetouchlock.data.LockPrefs
import kotlin.math.roundToInt

class LayoutEditorActivity : ComponentActivity() {

    private var customWallpaper: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val prefs = LockPrefs(this)
        val cfg = prefs.snapshotUiConfig()
        if (cfg.wallpaperType == WallpaperType.CUSTOM_GALLERY) {
            customWallpaper = prefs.loadCustomWallpaperBitmap()
        }

        setContent {
            val density = LocalDensity.current.density
            var clockTopDp by remember { mutableFloatStateOf(cfg.clockTopOffsetDp) }
            var scannerBottomDp by remember { mutableFloatStateOf(cfg.scannerBottomOffsetDp) }
            var scannerHorizDp by remember { mutableFloatStateOf(cfg.scannerHorizontalOffsetDp) }

            Box(modifier = Modifier.fillMaxSize()) {
                LockWallpaperBackground(
                    type = cfg.wallpaperType,
                    customBitmap = customWallpaper,
                    dimAlpha = cfg.wallpaperDimAlpha
                )

                // Top instruction badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Drag Clock or Fingerprint Scanner directly",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                // Draggable Clock Box
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = clockTopDp.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                clockTopDp = (clockTopDp + dragAmount.y / density).coerceIn(8f, 220f)
                            }
                        }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("09:35", color = cfg.clockColorPreset.color, fontSize = 54.sp, fontWeight = FontWeight.Bold)
                    Text("Clock Y: ${clockTopDp.roundToInt()} dp", color = Color(0xFF80F0FF), fontSize = 11.sp)
                }

                // Draggable Fingerprint Zone
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = scannerHorizDp.dp)
                        .padding(bottom = scannerBottomDp.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                scannerHorizDp = (scannerHorizDp + dragAmount.x / density).coerceIn(-100f, 100f)
                                scannerBottomDp = (scannerBottomDp - dragAmount.y / density).coerceIn(16f, 280f)
                            }
                        }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FingerprintAnimationCanvas(
                        style = cfg.animStyle,
                        isActive = true,
                        canvasSize = 136.dp,
                        iconSize = cfg.scannerIconSizeDp.dp,
                        showIcon = true,
                        showAnimation = true,
                        iconColor = cfg.scannerIconColorPreset.color,
                        iconOpacity = cfg.scannerIconOpacity
                    )
                    Text(
                        text = "X: ${scannerHorizDp.roundToInt()} · Y: ${scannerBottomDp.roundToInt()} dp",
                        color = Color(0xFF80F0FF),
                        fontSize = 11.sp
                    )
                }

                // Aura Frosted Floating Action Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xCC0D1322))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            clockTopDp = 36f
                            scannerHorizDp = 0f
                            scannerBottomDp = 72f
                        }
                    ) { Text("Center", color = Color.White, fontSize = 13.sp) }

                    Button(
                        modifier = Modifier.weight(1.4f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        onClick = {
                            prefs.clockTopOffsetDp = clockTopDp
                            prefs.scannerBottomOffsetDp = scannerBottomDp
                            prefs.scannerHorizontalOffsetDp = scannerHorizDp
                            finish()
                        }
                    ) { Text("Save Layout", color = Color.Black, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    override fun onDestroy() {
        customWallpaper?.recycle()
        customWallpaper = null
        super.onDestroy()
    }
}
