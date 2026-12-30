package com.arpit.facetouchlock.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IntruderEntry(
    val file: File,
    val timestampLabel: String
)

object IntruderLogger {
    private fun dir(context: Context): File = File(context.filesDir, "intruders").apply { mkdirs() }

    fun saveSnapshot(context: Context, bitmap: Bitmap) {
        try {
            val outDir = dir(context)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(outDir, "intruder_$stamp.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
            val all = outDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
            if (all.size > 15) {
                all.drop(15).forEach { it.delete() }
            }
        } catch (_: Exception) {
        }
    }

    fun listEntries(context: Context): List<IntruderEntry> {
        val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())
        return dir(context)
            .listFiles { f -> f.isFile && f.name.endsWith(".jpg") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f -> IntruderEntry(f, fmt.format(Date(f.lastModified()))) }
            ?: emptyList()
    }

    fun loadThumbnail(file: File): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun clearAll(context: Context) {
        dir(context).listFiles()?.forEach { it.delete() }
    }
}
