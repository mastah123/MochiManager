package com.mochi.manager.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Settings that survive closing the app. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** On: Delete moves items to the Recycle Bin. Off: Delete is permanent. */
    var recycleBin by mutableStateOf(prefs.getBoolean(KEY_RECYCLE, true))
        private set

    /** The fixed Local and Cloud Drive pages can be closed and brought back. */
    var showLocal by mutableStateOf(prefs.getBoolean(KEY_LOCAL, true))
        private set
    var showCloud by mutableStateOf(prefs.getBoolean(KEY_CLOUD, true))
        private set

    fun updateShowLocal(show: Boolean) {
        showLocal = show
        prefs.edit().putBoolean(KEY_LOCAL, show).apply()
    }

    fun updateShowCloud(show: Boolean) {
        showCloud = show
        prefs.edit().putBoolean(KEY_CLOUD, show).apply()
    }

    /** Show files and folders whose names start with a dot. */
    var showHidden by mutableStateOf(prefs.getBoolean(KEY_HIDDEN, false))
        private set

    fun updateShowHidden(show: Boolean) {
        showHidden = show
        prefs.edit().putBoolean(KEY_HIDDEN, show).apply()
    }

    fun updateRecycleBin(enabled: Boolean) {
        recycleBin = enabled
        prefs.edit().putBoolean(KEY_RECYCLE, enabled).apply()
    }

    var viewMode by mutableStateOf(
        ViewMode.entries.firstOrNull { it.name == prefs.getString(KEY_VIEW, null) } ?: ViewMode.ICON_L,
    )
        private set
    var sort by mutableStateOf(
        SortOrder(
            SortKey.entries.firstOrNull { it.name == prefs.getString(KEY_SORT, null) } ?: SortKey.NAME,
            prefs.getBoolean(KEY_ASC, true),
        ),
    )
        private set

    fun updateViewMode(mode: ViewMode) {
        viewMode = mode
        prefs.edit().putString(KEY_VIEW, mode.name).apply()
    }

    fun updateSort(order: SortOrder) {
        sort = order
        prefs.edit().putString(KEY_SORT, order.key.name).putBoolean(KEY_ASC, order.ascending).apply()
    }

    /** Folders visited lately, newest first. */
    var history by mutableStateOf(
        (prefs.getString(KEY_HISTORY, "") ?: "").split('\n').filter { it.isNotEmpty() },
    )
        private set

    fun addHistory(path: String) {
        if (history.firstOrNull() == path) return
        history = (listOf(path) + history.filter { it != path }).take(20)
        prefs.edit().putString(KEY_HISTORY, history.joinToString("\n")).apply()
    }

    fun clearHistory() {
        history = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private companion object {
        const val KEY_HISTORY = "history"
        const val KEY_VIEW = "viewMode"
        const val KEY_HIDDEN = "showHidden"
        const val KEY_SORT = "sortKey"
        const val KEY_ASC = "sortAsc"
        const val KEY_RECYCLE = "recycleBin"
        const val KEY_LOCAL = "showLocal"
        const val KEY_CLOUD = "showCloud"
    }
}
