package com.mochi.manager

import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mochi.manager.data.FileAccess
import com.mochi.manager.tabs.TabStore
import com.mochi.manager.tabs.TabsState
import com.mochi.manager.ui.MochiApp
import com.mochi.manager.ui.theme.MochiManagerTheme

class MainActivity : ComponentActivity() {
    // Bumped whenever the app comes back to the front, so the permission
    // check and storage numbers refresh after returning from Settings.
    private var resumeCount by mutableIntStateOf(0)

    private val legacyPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { resumeCount++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        @Suppress("DEPRECATION")
        val localRoot = Environment.getExternalStorageDirectory().path
        val tabs = TabsState(TabStore(this), localRoot)
        setContent {
            MochiManagerTheme {
                val hasAccess = remember(resumeCount) { FileAccess.hasAccess(this@MainActivity) }
                MochiApp(
                    tabs = tabs,
                    hasAccess = hasAccess,
                    refreshKey = resumeCount,
                    onRequestAccess = { FileAccess.request(this@MainActivity, legacyPermission) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeCount++
    }
}
