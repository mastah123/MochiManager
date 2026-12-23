package com.mochi.manager.ui.ops

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What is marked in the current tab, plus the order of the items on screen. */
class SelectionState {
    var tabId by mutableStateOf<Long?>(null)
        private set
    var selected by mutableStateOf<Set<String>>(emptySet())
        private set

    /** True while the marks are Recycle Bin entries (ids) rather than paths. */
    var binMode by mutableStateOf(false)
        private set

    /** Paths in the order they appear in the open folder. */
    var visible by mutableStateOf<List<String>>(emptyList())

    val active: Boolean get() = selected.isNotEmpty()

    /** Marked paths: those on screen in screen order, then any marked in other tabs. */
    fun ordered(): List<String> {
        val onScreen = visible.filter { it in selected }
        if (binMode) return onScreen
        val shown = visible.toSet()
        return onScreen + selected.filter { it !in shown }
    }

    /** Marks stay when you swipe to another tab, so items can be gathered from several. */
    fun toggle(tab: Long, path: String) {
        val base = if (binMode) emptySet() else selected
        binMode = false
        selected = if (path in base) base - path else base + path
        tabId = if (selected.isEmpty()) null else tab
    }

    fun toggleBin(tab: Long, id: String) {
        val base = if (binMode && tabId == tab) selected else emptySet()
        selected = if (id in base) base - id else base + id
        binMode = selected.isNotEmpty()
        tabId = if (selected.isEmpty()) null else tab
    }

    fun selectAll() {
        selected = visible.toSet()
    }

    /** Marks everything between the first and the last marked item. */
    fun selectInterval() {
        val marked = visible.indices.filter { visible[it] in selected }
        if (marked.size >= 2) {
            selected = visible.subList(marked.first(), marked.last() + 1).toSet()
        }
    }

    fun clear() {
        selected = emptySet()
        tabId = null
        binMode = false
    }
}
