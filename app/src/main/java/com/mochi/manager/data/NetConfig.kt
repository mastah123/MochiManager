package com.mochi.manager.data

import android.content.Context
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.SecureRandom

/** Settings shared by the network servers (FTP now; WebDAV and HTTP follow). */
data class ServerConfig(
    val port: Int,
    val root: String,
    val passwordOn: Boolean,
    val user: String,
    val password: String,
    val canDelete: Boolean,
    val canUpload: Boolean,
    val canCreateFolder: Boolean,
    val canRename: Boolean,
    val canEdit: Boolean,
    val canCopy: Boolean,
    val canCompress: Boolean,
    val canExtract: Boolean,
    val keepAwake: Boolean,
)

interface NetServer {
    val running: Boolean
    val address: String
    val error: String?
    fun start(cfg: ServerConfig): Boolean
    fun stop()
}

object NetServers {
    val all: Map<String, NetServer> = mapOf("ftp" to FtpServer, "http" to HttpServer, "webdav" to WebDavServer)

    fun defaultPort(kind: String): Int = when (kind) {
        "ftp" -> 2121
        "http" -> 8080
        "webdav" -> 8081
        else -> 8000
    }
}

/** One server's saved settings, kept in its own SharedPreferences file. */
class ServerPrefs(context: Context, kind: String, defaultPort: Int) {
    private val p = context.getSharedPreferences("net_$kind", Context.MODE_PRIVATE)

    var cfg by mutableStateOf(load(defaultPort))
        private set

    private fun load(defaultPort: Int): ServerConfig {
        val pw = p.getString("password", null)
            ?: String.format("%06d", SecureRandom().nextInt(1_000_000)).also { p.edit().putString("password", it).apply() }
        @Suppress("DEPRECATION")
        val root = p.getString("root", null) ?: Environment.getExternalStorageDirectory().path
        return ServerConfig(
            port = p.getInt("port", defaultPort),
            root = root,
            passwordOn = p.getBoolean("pwOn", true),
            user = p.getString("user", null) ?: "mochi",
            password = pw,
            canDelete = p.getBoolean("del", true),
            canUpload = p.getBoolean("up", true),
            canCreateFolder = p.getBoolean("mkdir", true),
            canRename = p.getBoolean("ren", true),
            canEdit = p.getBoolean("edit", true),
            canCopy = p.getBoolean("copy", true),
            canCompress = p.getBoolean("zip", true),
            canExtract = p.getBoolean("unzip", true),
            keepAwake = p.getBoolean("awake", true),
        )
    }

    fun update(change: (ServerConfig) -> ServerConfig) {
        val c = change(cfg)
        cfg = c
        p.edit()
            .putInt("port", c.port).putString("root", c.root).putBoolean("pwOn", c.passwordOn)
            .putString("user", c.user).putString("password", c.password)
            .putBoolean("del", c.canDelete).putBoolean("up", c.canUpload).putBoolean("mkdir", c.canCreateFolder)
            .putBoolean("ren", c.canRename).putBoolean("edit", c.canEdit)
            .putBoolean("copy", c.canCopy).putBoolean("zip", c.canCompress).putBoolean("unzip", c.canExtract).putBoolean("awake", c.keepAwake)
            .apply()
    }
}
