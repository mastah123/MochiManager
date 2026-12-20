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

    /** Paths in the order they appear in the open folder. */
    var visible by mutableStateOf<List<String>>(emptyList())

    val active: Boolean get() = selected.isNotEmpty()

    /** Marked paths in on-screen order. */
    fun ordered(): List<String> = visible.filter { it in selected }

    fun toggle(tab: Long, path: String) {
        val base = if (tabId == tab) selected else emptySet()
        selected = if (path in base) base - path else base + path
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
    }
}
