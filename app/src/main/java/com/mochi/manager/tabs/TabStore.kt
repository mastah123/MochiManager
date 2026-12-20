package com.mochi.manager.tabs

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One open folder tab. [rootPath] is its top level, [currentPath] is where it is now. */
data class FolderTab(
    val id: Long,
    val rootPath: String,
    val currentPath: String,
    val rootLabel: String,
)

data class TabsSnapshot(
    val tabs: List<FolderTab>,
    val selectedPage: Int,
    val nextId: Long,
)

/** Keeps the open tabs between app launches. */
class TabStore(context: Context) {
    private val prefs = context.getSharedPreferences("tabs", Context.MODE_PRIVATE)

    fun load(): TabsSnapshot? {
        val raw = prefs.getString(KEY, null) ?: return null
        return try {
            val json = JSONObject(raw)
            val array = json.getJSONArray("tabs")
            val tabs = (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                FolderTab(
                    id = item.getLong("id"),
                    rootPath = item.getString("root"),
                    currentPath = item.getString("path"),
                    rootLabel = item.getString("label"),
                )
            }
            TabsSnapshot(tabs, json.getInt("selected"), json.getLong("nextId"))
        } catch (e: Exception) {
            null
        }
    }

    fun save(tabs: List<FolderTab>, selectedPage: Int, nextId: Long) {
        val array = JSONArray()
        tabs.forEach { tab ->
            array.put(
                JSONObject()
                    .put("id", tab.id)
                    .put("root", tab.rootPath)
                    .put("path", tab.currentPath)
                    .put("label", tab.rootLabel),
            )
        }
        val json = JSONObject()
            .put("selected", selectedPage)
            .put("nextId", nextId)
            .put("tabs", array)
        prefs.edit().putString(KEY, json.toString()).apply()
    }

    fun loadLocalPath(): String? = prefs.getString(LOCAL_KEY, null)

    fun saveLocalPath(path: String) {
        prefs.edit().putString(LOCAL_KEY, path).apply()
    }

    private companion object {
        const val KEY = "state"
        const val LOCAL_KEY = "localPath"
    }
}
