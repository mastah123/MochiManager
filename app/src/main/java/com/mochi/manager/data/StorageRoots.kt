package com.mochi.manager.data

import android.content.Context
import android.os.Environment
import java.io.File
import java.util.Locale

data class StorageInfo(
    val title: String,
    val tabLabel: String,
    val path: String,
    val usedGb: Double,
    val totalGb: Double,
) {
    val fraction: Float
        get() = if (totalGb <= 0.0) 0f else (usedGb / totalGb).toFloat().coerceIn(0f, 1f)
    val percent: Int get() = Math.round(fraction * 100)
    val summary: String get() = String.format(Locale.US, "%.2f GB / %.2f GB", usedGb, totalGb)
}

/** Finds the phone's storage volumes and their real usage. */
object StorageRoots {
    private const val GIB = 1024.0 * 1024.0 * 1024.0

    fun detect(context: Context): List<StorageInfo> {
        val list = mutableListOf<StorageInfo>()
        @Suppress("DEPRECATION")
        list += build("Internal Storage", "Local", Environment.getExternalStorageDirectory())
        sdCardRoot(context)?.let { list += build("SD card", "SD card", it) }
        return list
    }

    private fun build(title: String, label: String, dir: File): StorageInfo {
        val total = dir.totalSpace
        val free = dir.freeSpace
        return StorageInfo(title, label, dir.path, (total - free) / GIB, total / GIB)
    }

    private fun sdCardRoot(context: Context): File? {
        // Entry 0 is the primary storage; later entries are SD cards and other volumes.
        return context.getExternalFilesDirs(null)
            .drop(1)
            .filterNotNull()
            .firstNotNullOfOrNull { dir ->
                dir.path.substringBefore("/Android/data", "")
                    .takeIf { it.isNotEmpty() }
                    ?.let { File(it) }
            }
    }
}
