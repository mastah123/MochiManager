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

    fun updateRecycleBin(enabled: Boolean) {
        recycleBin = enabled
        prefs.edit().putBoolean(KEY_RECYCLE, enabled).apply()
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
        const val KEY_RECYCLE = "recycleBin"
        const val KEY_LOCAL = "showLocal"
        const val KEY_CLOUD = "showCloud"
    }
}
