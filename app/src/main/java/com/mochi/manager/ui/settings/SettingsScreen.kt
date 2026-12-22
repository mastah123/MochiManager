package com.mochi.manager.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AppSettings
import com.mochi.manager.ui.theme.Accent
import com.mochi.manager.ui.theme.LocalMochi
import com.mochi.manager.ui.theme.ThemeMode

/** One page for the app's settings: theme first, then the switches. */
@Composable
fun SettingsScreen(settings: AppSettings, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
    ) {
        Header("Theme")
        Text(
            "Light/Dark and Color apply to the Default Theme. Other themes are chosen on the Theme page.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                Choice(mode.label, settings.themeMode == mode, Modifier.weight(1f)) { settings.updateThemeMode(mode) }
            }
        }
        Header("Color")
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Accent.entries.forEach { accent ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { settings.updateAccent(accent) }) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accent.swatch)
                            .then(
                                if (settings.accent == accent) {
                                    Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (settings.accent == accent) {
                            Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    Text(accent.label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Header("General")
        SwitchRow("Recycle Bin", "Delete moves items to the bin for 30 days", settings.recycleBin, settings::updateRecycleBin)
        SwitchRow("Show hidden files", "Files and folders whose names start with a dot", settings.showHidden, settings::updateShowHidden)
        SwitchRow("Thumbnails", "Previews for pictures, videos and apps", settings.thumbnails, settings::updateThumbnails)
        SwitchRow("Show icon on folder", "Small picture on the front of folders", settings.folderIcons, settings::updateFolderIcons)
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        color = LocalMochi.current.accent,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun Choice(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = LocalMochi.current.accent
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 14.sp, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SwitchRow(title: String, note: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(note, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
