package com.mochi.manager.data

import android.content.Context
import com.mochi.manager.ui.theme.Accent
import com.mochi.manager.ui.theme.AppTheme
import com.mochi.manager.ui.theme.ThemeDef
import com.mochi.manager.ui.theme.isDark
import com.mochi.manager.ui.theme.ThemeMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Settings that survive closing the app. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** On: Delete moves items to the Recycle Bin. Off: Delete is permanent. */
    var recycleBin by mutableStateOf(prefs.getBoolean(KEY_RECYCLE, true))
        private set

    /** The fixed Local page can be closed and brought back. */
    var showLocal by mutableStateOf(prefs.getBoolean(KEY_LOCAL, true))
        private set

    fun updateShowLocal(show: Boolean) {
        showLocal = show
        prefs.edit().putBoolean(KEY_LOCAL, show).apply()
    }

    /** Show files and folders whose names start with a dot. */
    var showHidden by mutableStateOf(prefs.getBoolean(KEY_HIDDEN, false))
        private set

    var noteWrap by mutableStateOf(prefs.getBoolean(KEY_NOTE_WRAP, true))
        private set

    fun updateNoteWrap(on: Boolean) {
        noteWrap = on
        prefs.edit().putBoolean(KEY_NOTE_WRAP, on).apply()
    }

    fun updateShowHidden(show: Boolean) {
        showHidden = show
        prefs.edit().putBoolean(KEY_HIDDEN, show).apply()
    }

    fun updateRecycleBin(enabled: Boolean) {
        recycleBin = enabled
        prefs.edit().putBoolean(KEY_RECYCLE, enabled).apply()
    }

    var themeMode by mutableStateOf(
        ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) } ?: ThemeMode.SYSTEM,
    )
        private set
    var accent by mutableStateOf(
        Accent.entries.firstOrNull { it.name == prefs.getString(KEY_ACCENT, null) } ?: Accent.LAVENDER,
    )
        private set

    /** Themes the user made or edited: custom ones, and built-in ones whose id is the enum name. */
    var defs by mutableStateOf(loadDefs())
        private set
    var hiddenThemes by mutableStateOf(
        (prefs.getStringSet(KEY_HIDDEN_THEMES, null) ?: emptySet<String>()).toSet(),
    )
        private set
    var themeId by mutableStateOf(initialThemeId())
        private set

    val currentDef: ThemeDef? get() = defs.firstOrNull { it.id == themeId }
    val currentTheme: AppTheme get() = AppTheme.entries.firstOrNull { it.name == themeId } ?: AppTheme.MOCHI

    fun darkFor(system: Boolean): Boolean = currentDef?.isDark() ?: currentTheme.isDark(themeMode, system)

    private fun loadDefs(): List<ThemeDef> = try {
        val arr = org.json.JSONArray(prefs.getString(KEY_THEME_DEFS, "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ThemeDef(
                o.getString("id"), o.getString("name"), o.getInt("header"),
                o.getInt("bg"), o.getInt("card"), o.getInt("accent"), o.getInt("text"),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun initialThemeId(): String {
        val id = prefs.getString(KEY_APP_THEME, null) ?: return "MOCHI"
        val builtin = AppTheme.entries.any { it.name == id } && id !in hiddenThemes
        return if (builtin || defs.any { it.id == id }) id else "MOCHI"
    }

    private fun saveDefs(list: List<ThemeDef>) {
        defs = list
        val arr = org.json.JSONArray()
        list.forEach {
            arr.put(
                org.json.JSONObject()
                    .put("id", it.id).put("name", it.name).put("header", it.header)
                    .put("bg", it.bg).put("card", it.card).put("accent", it.accent).put("text", it.text),
            )
        }
        prefs.edit().putString(KEY_THEME_DEFS, arr.toString()).apply()
    }

    fun selectTheme(id: String) {
        themeId = id
        prefs.edit().putString(KEY_APP_THEME, id).apply()
    }

    fun saveDef(def: ThemeDef) {
        saveDefs(if (defs.any { it.id == def.id }) defs.map { if (it.id == def.id) def else it } else defs + def)
    }

    /** Custom themes are removed; built-in ones are hidden until restored. */
    fun deleteTheme(id: String) {
        if (id == "MOCHI") return
        saveDefs(defs.filter { it.id != id })
        if (AppTheme.entries.any { it.name == id }) {
            hiddenThemes = hiddenThemes + id
            prefs.edit().putStringSet(KEY_HIDDEN_THEMES, hiddenThemes.toMutableSet()).apply()
        }
        if (themeId == id) selectTheme("MOCHI")
    }

    /** Brings back deleted built-in themes and undoes edits to them. Custom themes stay. */
    fun restoreThemes() {
        saveDefs(defs.filter { d -> AppTheme.entries.none { it.name == d.id } })
        hiddenThemes = emptySet()
        prefs.edit().remove(KEY_HIDDEN_THEMES).apply()
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun updateAccent(value: Accent) {
        accent = value
        prefs.edit().putString(KEY_ACCENT, value.name).apply()
    }

    /** Off shows plain icons instead of picture, video and app previews. */
    var thumbnails by mutableStateOf(prefs.getBoolean(KEY_THUMBS, true))
        private set
    /** Off removes the small picture on the front of folders. */
    var folderIcons by mutableStateOf(prefs.getBoolean(KEY_FOLDER_ICONS, true))
        private set

    /** Shows the total size on folders in the list. */
    var folderSizes by mutableStateOf(prefs.getBoolean(KEY_FOLDER_SIZES, true))
        private set

    fun updateFolderSizes(on: Boolean) {
        folderSizes = on
        prefs.edit().putBoolean(KEY_FOLDER_SIZES, on).apply()
    }

    fun updateThumbnails(on: Boolean) {
        thumbnails = on
        prefs.edit().putBoolean(KEY_THUMBS, on).apply()
    }

    fun updateFolderIcons(on: Boolean) {
        folderIcons = on
        prefs.edit().putBoolean(KEY_FOLDER_ICONS, on).apply()
    }

    /** Folders the user starred, in the order added. */
    var favorites by mutableStateOf(
        prefs.getString(KEY_FAVORITES, null)?.split("\n")?.filter { it.isNotEmpty() } ?: emptyList(),
    )
        private set

    fun addFavorites(paths: List<String>) {
        favorites = (favorites + paths).distinct()
        prefs.edit().putString(KEY_FAVORITES, favorites.joinToString("\n")).apply()
    }

    /** Files and folders pinned on Home, in the order added. */
    var bookmarks by mutableStateOf(
        prefs.getString(KEY_BOOKMARKS, null)?.split("\n")?.filter { it.isNotEmpty() } ?: emptyList(),
    )
        private set

    fun addBookmarks(paths: List<String>) {
        bookmarks = (bookmarks + paths).distinct()
        prefs.edit().putString(KEY_BOOKMARKS, bookmarks.joinToString("\n")).apply()
    }

    fun removeBookmark(path: String) {
        bookmarks = bookmarks - path
        prefs.edit().putString(KEY_BOOKMARKS, bookmarks.joinToString("\n")).apply()
    }

    fun removeFavorite(path: String) {
        favorites = favorites - path
        prefs.edit().putString(KEY_FAVORITES, favorites.joinToString("\n")).apply()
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
        const val KEY_NOTE_WRAP = "noteWrap"
        const val KEY_THEME = "themeMode"
        const val KEY_ACCENT = "accent"
        const val KEY_APP_THEME = "appTheme"
        const val KEY_THEME_DEFS = "themeDefs"
        const val KEY_HIDDEN_THEMES = "hiddenThemes"
        const val KEY_THUMBS = "thumbnails"
        const val KEY_FOLDER_ICONS = "folderIcons"
        const val KEY_FOLDER_SIZES = "folderSizes"
        const val KEY_FAVORITES = "favorites"
        const val KEY_BOOKMARKS = "bookmarks"
        const val KEY_SORT = "sortKey"
        const val KEY_ASC = "sortAsc"
        const val KEY_RECYCLE = "recycleBin"
        const val KEY_LOCAL = "showLocal"
    }
}
