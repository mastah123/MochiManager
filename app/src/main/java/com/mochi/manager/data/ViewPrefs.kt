package com.mochi.manager.data

/** How a folder is drawn. Icons are grids; lists and details are one column. */
enum class ViewMode(
    val label: String,
    val columns: Int,
    val iconW: Int,
    val iconH: Int,
    val textSp: Int,
    val detail: Boolean = false,
) {
    ICON_L("Large Icon", 4, 64, 54, 12),
    ICON_M("Medium Icon", 5, 52, 44, 11),
    ICON_S("Small Icon", 7, 40, 34, 10),
    LIST_L("Large List", 1, 56, 48, 17),
    LIST_M("Medium List", 1, 44, 38, 15),
    LIST_S("Small List", 1, 34, 30, 13),
    DETAIL_L("Large Detail", 1, 56, 48, 16, true),
    DETAIL_M("Medium Detail", 1, 44, 38, 14, true),
    DETAIL_S("Small Detail", 1, 34, 30, 12, true);

    val isList: Boolean get() = columns == 1
}

enum class SortKey(val label: String) { NAME("Name"), TYPE("Type"), SIZE("Size"), MODIFIED("Modified") }

data class SortOrder(val key: SortKey = SortKey.NAME, val ascending: Boolean = true)

/** Folders always come first; [order] sorts inside the folders and inside the files. */
fun sortItems(items: List<FileItem>, order: SortOrder): List<FileItem> {
    val byName = compareBy<FileItem> { it.name.lowercase() }
    val fileCmp: Comparator<FileItem> = when (order.key) {
        SortKey.NAME -> byName
        SortKey.TYPE -> compareBy<FileItem>({ it.name.substringAfterLast('.', "").lowercase() }, { it.name.lowercase() })
        SortKey.SIZE -> compareBy<FileItem>({ it.size }, { it.name.lowercase() })
        SortKey.MODIFIED -> compareBy<FileItem>({ it.modified }, { it.name.lowercase() })
    }
    // Folders have no size or type of their own, so they stay by name then.
    val folderCmp = if (order.key == SortKey.MODIFIED) fileCmp else byName
    fun Comparator<FileItem>.directed() = if (order.ascending) this else this.reversed()
    return items.filter { it.isDirectory }.sortedWith(folderCmp.directed()) +
        items.filter { !it.isDirectory }.sortedWith(fileCmp.directed())
}
