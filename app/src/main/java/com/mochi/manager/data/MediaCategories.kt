package com.mochi.manager.data

import android.content.Context
import android.provider.BaseColumns
import android.provider.MediaStore
import java.io.File

/** Home shortcuts that list files by type instead of by folder. */
enum class MediaKind(val label: String, val fileCategory: FileCategory) {
    MUSIC("Music", FileCategory.AUDIO),
    MOVIES("Movies", FileCategory.VIDEO),
    APPS("APP", FileCategory.APP),
    IMAGES("Images", FileCategory.IMAGE),
    DOCS("Documents", FileCategory.TEXT),
    ARCHIVES("Compressed", FileCategory.ARCHIVE);

    /** Tabs store this in place of a folder path. */
    val rootPath: String get() = ROOT_PREFIX + name

    companion object {
        const val ROOT_PREFIX = "category:"

        fun fromRoot(path: String): MediaKind? =
            if (path.startsWith(ROOT_PREFIX)) {
                entries.firstOrNull { it.name == path.removePrefix(ROOT_PREFIX) }
            } else {
                null
            }
    }
}

/** Counts and lists files by type using the system media index. */
object MediaCategories {
    private const val APK_MIME = "application/vnd.android.package-archive"
    private val uri = MediaStore.Files.getContentUri("external")

    private fun selection(kind: MediaKind): Pair<String, Array<String>> {
        val type = MediaStore.Files.FileColumns.MEDIA_TYPE
        return when (kind) {
            MediaKind.MUSIC -> "$type=?" to arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO.toString())
            MediaKind.MOVIES -> "$type=?" to arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
            MediaKind.IMAGES -> "$type=?" to arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString())
            MediaKind.APPS -> "${MediaStore.Files.FileColumns.MIME_TYPE}=?" to arrayOf(APK_MIME)
            MediaKind.ARCHIVES -> {
                val mime = MediaStore.Files.FileColumns.MIME_TYPE
                val data = MediaStore.Files.FileColumns.DATA
                "($mime IN (?,?,?,?,?) OR $data LIKE ? OR $data LIKE ? OR $data LIKE ?)" to arrayOf(
                    "application/zip",
                    "application/x-rar-compressed",
                    "application/vnd.rar",
                    "application/x-7z-compressed",
                    "application/gzip",
                    "%.zip",
                    "%.rar",
                    "%.7z",
                )
            }
            MediaKind.DOCS -> {
                val mime = MediaStore.Files.FileColumns.MIME_TYPE
                "($mime LIKE ? OR $mime LIKE ? OR $mime LIKE ? OR $mime IN (?,?,?,?,?))" to arrayOf(
                    "text/%",
                    "application/vnd.openxmlformats%",
                    "application/vnd.oasis.opendocument%",
                    "application/pdf",
                    "application/msword",
                    "application/vnd.ms-excel",
                    "application/vnd.ms-powerpoint",
                    "application/rtf",
                )
            }
        }
    }

    fun count(context: Context, kind: MediaKind): Int {
        val (where, args) = selection(kind)
        return try {
            context.contentResolver.query(uri, arrayOf(BaseColumns._ID), where, args, null)
                ?.use { it.count } ?: 0
        } catch (e: SecurityException) {
            0
        }
    }

    /** Newest files first. */
    @Suppress("DEPRECATION")
    fun list(context: Context, kind: MediaKind): List<FileItem> {
        val (where, args) = selection(kind)
        val columns = arrayOf(MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DISPLAY_NAME)
        val order = "${MediaStore.Files.FileColumns.DATE_ADDED} DESC"
        val result = mutableListOf<FileItem>()
        try {
            context.contentResolver.query(uri, columns, where, args, order)?.use { cursor ->
                val dataIndex = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val path = cursor.getString(dataIndex) ?: continue
                    if (!File(path).exists()) continue
                    val name = cursor.getString(nameIndex) ?: File(path).name
                    result += FileItem(name, path, false, kind.fileCategory)
                }
            }
        } catch (e: SecurityException) {
            return emptyList()
        }
        return result
    }
}
