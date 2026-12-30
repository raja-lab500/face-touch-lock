package com.arpit.facetouchlock.lock

import android.content.Context
import android.graphics.Bitmap
import com.arpit.facetouchlock.data.LockPrefs
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import java.io.FileOutputStream

object DepthWallpaperProcessor {

    fun generateForegroundCutout(
        context: Context,
        sourceBitmap: Bitmap,
        onComplete: (Boolean, String) -> Unit
    ) {
        try {
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()
            val segmenter = SubjectSegmentation.getClient(options)
            val inputImage = InputImage.fromBitmap(sourceBitmap, 0)

            segmenter.process(inputImage)
                .addOnSuccessListener { result ->
                    val fg = result.foregroundBitmap
                    if (fg != null) {
                        try {
                            val outFile = LockPrefs(context).depthForegroundFile()
                            FileOutputStream(outFile).use { out ->
                                fg.compress(Bitmap.CompressFormat.PNG, 95, out)
                            }
                            onComplete(true, "Depth cutout ready!")
                        } catch (e: Exception) {
                            onComplete(false, "Failed to save cutout: ${e.message}")
                        }
                    } else {
                        onComplete(false, "No clear foreground subject detected")
                    }
                    segmenter.close()
                }
                .addOnFailureListener { e ->
                    segmenter.close()
                    onComplete(false, e.localizedMessage ?: "Depth model downloading — try again in a moment")
                }
        } catch (e: Exception) {
            onComplete(false, e.localizedMessage ?: "Depth segmentation unavailable")
        }
    }
}
