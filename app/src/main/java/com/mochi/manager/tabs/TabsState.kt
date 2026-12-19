package com.mochi.manager.tabs

import androidx.compose.runtime.mutableStateListOf

/**
 * Open folder tabs. Page 0 of the pager is the fixed Home page, so tab N
 * lives on page N + 1. New tabs always go right next to Home (index 0).
 */
class TabsState(private val store: TabStore) {
    val tabs = mutableStateListOf<FolderTab>()

    /** Page that was selected when the app was last closed. */
    var savedPage: Int = 0
        private set

    private var selectedPage = 0
    private var nextId = 1L

    init {
        store.load()?.let { snapshot ->
            tabs.addAll(snapshot.tabs)
            nextId = snapshot.nextId
            savedPage = snapshot.selectedPage.coerceIn(0, snapshot.tabs.size)
            selectedPage = savedPage
        }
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

    fun close(id: Long) {
        tabs.removeAll { it.id == id }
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
