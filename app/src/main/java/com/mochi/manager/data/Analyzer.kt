package com.mochi.manager.data

import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** Colours and totals in the Space Analyzer ring. */
enum class SizeType(val label: String) {
    PICTURE("Picture"), AUDIO("Audio"), VIDEO("Video"), APPS("APPs"), DOCUMENT("Document"), OTHERS("Others"),
}

/** A file or folder in an analyzer list. [note] is a second line such as "3 items" or "From /DCIM". */
data class SizedFile(
    val path: String,
    val name: String,
    val size: Long,
    val modified: Long = 0L,
    val isDirectory: Boolean = false,
    val note: String? = null,
)

data class AnalyzeResult(
    val typeBytes: Map<SizeType, Long>,
    val large: List<SizedFile>,
    val largeTotal: Long,
    val recent: List<SizedFile>,
    val recentTotal: Long,
    /** Folders and files straight under each storage, biggest first. */
    val topLevel: List<SizedFile>,
    /** One entry per scanned storage. */
    val storageSizes: List<SizedFile>,
    val allTotal: Long,
    val appFolders: List<SizedFile>,
    val trash: List<SizedFile>,
    val trashTotal: Long,
)

/** Walks the chosen storages once and collects everything the Analyze tab shows. Blocking. */
object Analyzer {
    const val LARGE_BYTES = 100L * 1024 * 1024
    private const val RECENT_DAYS = 7
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val LIST_CAP = 200

    private val standardDirs = setOf(
        "dcim", "download", "downloads", "pictures", "movies", "music", "documents", "alarms",
        "notifications", "podcasts", "ringtones", "audiobooks", "recordings", "android",
    )
    private val documents = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "ods", "odp", "csv", "md",
    )

    private fun typeOf(name: String): SizeType {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            ext in documents -> SizeType.DOCUMENT
            else -> when (FileLister.categoryOfName(name)) {
                FileCategory.IMAGE -> SizeType.PICTURE
                FileCategory.AUDIO -> SizeType.AUDIO
                FileCategory.VIDEO -> SizeType.VIDEO
                FileCategory.APP -> SizeType.APPS
                FileCategory.TEXT -> SizeType.DOCUMENT
                else -> SizeType.OTHERS
            }
        }
    }

    /** [storages] are (path, title) pairs. [isActive] lets the caller cancel the walk. */
    fun analyze(
        storages: List<Pair<String, String>>,
        isActive: () -> Boolean,
        onProgress: (Int) -> Unit,
    ): AnalyzeResult {
        val typeBytes = LongArray(SizeType.entries.size)
        val large = ArrayList<SizedFile>()
        var largeTotal = 0L
        val cutoff = System.currentTimeMillis() - RECENT_DAYS * DAY_MS
        val recent = ArrayList<SizedFile>()
        var recentTotal = 0L
        val top = HashMap<String, Long>()
        val topIsDir = HashSet<String>()
        val storageSizes = ArrayList<SizedFile>()
        var count = 0

        for ((rawRoot, title) in storages) {
            val root = rawRoot.trimEnd('/')
            var rootTotal = 0L
            val start: Path = Paths.get(root)
            Files.walkFileTree(
                start,
                object : SimpleFileVisitor<Path>() {
                    override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (!isActive()) return FileVisitResult.TERMINATE
                        if (dir != start && dir.fileName?.toString() == Trash.DIR_NAME) {
                            return FileVisitResult.SKIP_SUBTREE
                        }
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (!attrs.isRegularFile) return FileVisitResult.CONTINUE
                        val size = attrs.size()
                        val path = file.toString()
                        val name = file.fileName.toString()
                        val modified = attrs.lastModifiedTime().toMillis()
                        val relative = path.removePrefix(root).trimStart('/')
                        val first = relative.substringBefore('/')
                        val key = "$root/$first"

                        typeBytes[typeOf(name).ordinal] += size
                        rootTotal += size
                        top[key] = (top[key] ?: 0L) + size
                        if (relative.contains('/')) topIsDir.add(key)

                        if (size >= LARGE_BYTES) {
                            large.add(SizedFile(path, name, size, modified))
                            largeTotal += size
                        }
                        val hidden = relative.startsWith(".") || relative.contains("/.")
                        if (modified >= cutoff && !hidden && !relative.startsWith("Android/")) {
                            recent.add(SizedFile(path, name, size, modified))
                            recentTotal += size
                        }
                        count++
                        if (count % 1500 == 0) {
                            onProgress(count)
                            if (!isActive()) return FileVisitResult.TERMINATE
                        }
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult =
                        FileVisitResult.CONTINUE
                },
            )
            storageSizes.add(SizedFile(root, title, rootTotal, isDirectory = true, note = root))
        }
        onProgress(count)

        val topLevel = top.map { (path, size) ->
            SizedFile(path, File(path).name, size, isDirectory = path in topIsDir)
        }.sortedByDescending { it.size }

        val appFolders = topLevel
            .filter { it.isDirectory && !it.name.startsWith(".") && it.name.lowercase() !in standardDirs }
            .map {
                val items = File(it.path).list()?.size ?: 0
                it.copy(note = if (items == 1) "1 item" else "$items items")
            }

        val trashEntries = Trash.list(storages.map { it.first })
        val trash = trashEntries.map { entry ->
            val size = if (entry.stored.isDirectory) {
                entry.stored.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                entry.stored.length()
            }
            SizedFile(
                entry.id, entry.name, size, entry.deletedAt, entry.isDirectory,
                note = "From " + (File(entry.originalPath).parent ?: "/"),
            )
        }

        return AnalyzeResult(
            typeBytes = SizeType.entries.associateWith { typeBytes[it.ordinal] },
            large = large.sortedByDescending { it.size }.take(LIST_CAP),
            largeTotal = largeTotal,
            recent = recent.sortedByDescending { it.modified }.take(LIST_CAP),
            recentTotal = recentTotal,
            topLevel = topLevel.take(LIST_CAP),
            storageSizes = storageSizes.sortedBy { it.name },
            allTotal = storageSizes.sumOf { it.size },
            appFolders = appFolders.take(LIST_CAP),
            trash = trash,
            trashTotal = trash.sumOf { it.size },
        )
    }
}
