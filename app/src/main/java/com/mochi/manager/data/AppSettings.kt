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

    fun updateRecycleBin(enabled: Boolean) {
        recycleBin = enabled
        prefs.edit().putBoolean(KEY_RECYCLE, enabled).apply()
    }

    private companion object {
        const val KEY_RECYCLE = "recycleBin"
    }
}
