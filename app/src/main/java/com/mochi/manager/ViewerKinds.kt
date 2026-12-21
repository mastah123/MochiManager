package com.mochi.manager

import java.io.File

/** Which files our own viewers handle. */
object ViewerKinds {
    val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
    val textExt = setOf(
        "txt", "log", "md", "json", "xml", "csv", "ini", "conf", "properties",
        "html", "css", "js", "kt", "java", "py", "sh", "yml", "yaml",
    )

    fun isImage(path: String) = File(path).extension.lowercase() in imageExt
    fun isText(path: String) = File(path).extension.lowercase() in textExt
}
