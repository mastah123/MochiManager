package com.mochi.manager.data

import java.io.File

enum class FileCategory { FOLDER, IMAGE, AUDIO, VIDEO, APP, ARCHIVE, TEXT, OTHER }

data class FileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val category: FileCategory,
    val size: Long = 0L,
    val modified: Long = 0L,
)

object FileLister {
    private val images = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic")
    private val audio = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus")
    private val video = setOf("mp4", "mkv", "webm", "3gp", "avi", "mov")
    private val archives = setOf("zip", "rar", "7z", "tar", "gz")
    private val text = setOf("txt", "md", "json", "xml", "log", "csv", "html", "js", "kt")

    /** Folders first, then files, each sorted by name. Returns null if the folder can't be read. */
    fun list(path: String, showHidden: Boolean = false): List<FileItem>? {
        val children = File(path).listFiles() ?: return null
        return children.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .map {
                val dir = it.isDirectory
                FileItem(
                    it.name, it.path, dir,
                    if (dir) FileCategory.FOLDER else categoryOfName(it.name),
                    if (dir) 0L else it.length(),
                    it.lastModified(),
                )
            }
            .sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            .toList()
    }

    fun categoryOf(file: File): FileCategory =
        if (file.isDirectory) FileCategory.FOLDER else categoryOfName(file.name)

    /** By extension only, with no disk access, so it is cheap for big scans. */
    fun categoryOfName(name: String): FileCategory {
        val extension = name.substringAfterLast('.', "").lowercase()
        return when {
            extension in images -> FileCategory.IMAGE
            extension in audio -> FileCategory.AUDIO
            extension in video -> FileCategory.VIDEO
            extension == "apk" -> FileCategory.APP
            extension in archives -> FileCategory.ARCHIVE
            extension in text -> FileCategory.TEXT
            else -> FileCategory.OTHER
        }
    }
}
