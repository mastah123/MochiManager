package com.mochi.manager.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Ids of the pages that are always there. Opened folder tabs get positive ids. */
object PageIds {
    const val HOME = -1L
    const val LOCAL = -3L
    const val CLOUD = -4L
}

/**
 * Open folder tabs. The pager is laid out as Home, the opened tabs (newest
 * first, right next to Home), then the fixed Local and Cloud Drive pages.
 */
class TabsState(
    private val store: TabStore,
    /** Where the fixed Local tab starts: the root of internal storage. */
    val localRoot: String,
) {
    val tabs = mutableStateListOf<FolderTab>()

    /** Folder shown in the fixed Local tab. */
    var localPath by mutableStateOf(localRoot)
        private set

    /** Page that was selected when the app was last closed. */
    var savedPage: Int = 0
        private set

    private var selectedPage = 0
    private var nextId = 1L

    init {
        store.load()?.let { snapshot ->
            tabs.addAll(snapshot.tabs)
            nextId = snapshot.nextId
            savedPage = snapshot.selectedPage.coerceIn(0, snapshot.tabs.size + 2)
            selectedPage = savedPage
        }
        store.loadLocalPath()?.takeIf { File(it).isDirectory }?.let { localPath = it }
    }

    /** Always creates a new tab, even if the same folder is already open. */
    fun open(rootPath: String, label: String) {
        tabs.add(0, FolderTab(nextId++, rootPath, rootPath, label))
        save()
    }

    fun navigate(id: Long, path: String) {
        val index = tabs.indexOfFirst { it.id == id }
        if (index >= 0) {
            tabs[index] = tabs[index].copy(currentPath = path)
            save()
        }
    }

    fun navigateLocal(path: String) {
        localPath = path
        store.saveLocalPath(path)
    }

    fun close(id: Long) {
        tabs.removeAll { it.id == id }
        save()
    }

    fun closeAll() {
        tabs.clear()
        save()
    }

    fun saveSelected(page: Int) {
        selectedPage = page
        save()
    }

    private fun save() {
        store.save(tabs.toList(), selectedPage, nextId)
    }
}
