package com.mochi.manager

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.theme.MochiManagerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Read-only text viewer: name on top, selectable text. Editing lives in the Note Editor. */
class TextViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT))
        val path = intent.getStringExtra("path") ?: run { finish(); return }
        setContent {
            val prefs = com.mochi.manager.data.AppSettings(this)
            val dark = when (prefs.themeMode) {
                com.mochi.manager.ui.theme.ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                com.mochi.manager.ui.theme.ThemeMode.LIGHT -> false
                com.mochi.manager.ui.theme.ThemeMode.DARK -> true
            }
            MochiManagerTheme(darkTheme = dark, accent = prefs.accent) {
                val file = File(path)
                var text by remember { mutableStateOf<String?>(null) }
                var cut by remember { mutableStateOf(false) }
                LaunchedEffect(path) {
                    withContext(Dispatchers.IO) {
                        try {
                            val limit = 2 * 1024 * 1024
                            val bytes = file.inputStream().use { s ->
                                val buf = ByteArray(limit + 1)
                                var total = 0
                                while (total < buf.size) {
                                    val n = s.read(buf, total, buf.size - total)
                                    if (n < 0) break
                                    total += n
                                }
                                buf.copyOf(total)
                            }
                            cut = bytes.size > limit
                            text = String(bytes, 0, minOf(bytes.size, limit), Charsets.UTF_8)
                        } catch (_: Exception) {
                            text = ""
                        }
                    }
                }
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    Text(
                        file.name + if (cut) "  (first 2 MB)" else "",
                        color = Color.White,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                    Box(Modifier.fillMaxSize().navigationBarsPadding()) {
                        val shown = text
                        if (shown != null) {
                            SelectionContainer {
                                Text(
                                    shown,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
