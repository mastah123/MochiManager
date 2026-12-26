package com.mochi.manager.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.SpecialRoots
import com.mochi.manager.ui.theme.LocalMochi

private class HubTool(val root: String, val name: String, val about: String, val icon: ImageVector)
private class HubGroup(val title: String, val tools: List<HubTool>)

private val groups = listOf(
    HubGroup("Image tools", listOf(
        HubTool(SpecialRoots.IMGEDIT, "Image Editor", "Crop, rotate and adjust a picture", Icons.Filled.Edit),
        HubTool(SpecialRoots.IMGCONVERT, "Image Convert", "Change format, quality and size", Icons.Filled.Transform),
        HubTool(SpecialRoots.STITCH, "Photo Stitch", "Join pictures into one long image", Icons.Filled.ViewQuilt),
        HubTool(SpecialRoots.EXIFTOOL, "EXIF", "See or remove picture details", Icons.Filled.Image),
        HubTool(SpecialRoots.SIMILAR, "Similar Photos", "Find look-alike pictures", Icons.Filled.PhotoLibrary),
    )),
    HubGroup("Document tools", listOf(
        HubTool(SpecialRoots.PDFTOOL, "PDF Tools", "Merge, split and make PDFs", Icons.Filled.PictureAsPdf),
        HubTool(SpecialRoots.NOTES, "Note Editor", "Write and edit text files", Icons.Filled.EditNote),
        HubTool(SpecialRoots.TEXTTOOLS, "Text Tools", "Count, clean, convert and compare text", Icons.Filled.TextFields),
    )),
    HubGroup("File tools", listOf(
        HubTool(SpecialRoots.BATCHRENAME, "Batch Rename", "Rename many files at once", Icons.Filled.Tag),
        HubTool(SpecialRoots.CHECKSUM, "Checksum", "MD5, SHA-1 and SHA-256 of a file", Icons.Filled.Calculate),
        HubTool(SpecialRoots.FOLDERSYNC, "Folder Compare", "Compare two folders and sync them", Icons.Filled.Compare),
        HubTool(SpecialRoots.ORGANIZE, "Auto Organize", "Sort a folder by type or month", Icons.Filled.AutoFixHigh),
        HubTool(SpecialRoots.DUPFILES, "Duplicate Files", "Find files that are the same", Icons.Filled.ContentCopy),
    )),
    HubGroup("Storage tools", listOf(
        HubTool(SpecialRoots.ANALYZE, "File Analyzer", "See what takes the space", Icons.Filled.Analytics),
        HubTool(SpecialRoots.TREEMAP, "Storage Map", "A map of your biggest folders", Icons.Filled.Storage),
        HubTool(SpecialRoots.BIGFILES, "Big and Old Files", "Find files to clear out", Icons.Filled.FindInPage),
        HubTool(SpecialRoots.CLEANER, "Cleaner", "Clear junk and empty folders", Icons.Filled.CleaningServices),
        HubTool(SpecialRoots.RECYCLE, "Recycle Bin", "Restore deleted files", Icons.Filled.DeleteForever),
    )),
    HubGroup("Security", listOf(
        HubTool(SpecialRoots.VAULT, "Encrypted Vault", "Lock files with a password", Icons.Filled.Lock),
        HubTool(SpecialRoots.PRIVATE, "Private Folder", "A hidden folder behind your PIN", Icons.Filled.VisibilityOff),
        HubTool(SpecialRoots.SHREDDER, "Shredder", "Delete files for good", Icons.Filled.DeleteForever),
    )),
    HubGroup("Codes and apps", listOf(
        HubTool(SpecialRoots.QR, "QR Maker and Reader", "Make a code or read one from a picture", Icons.Filled.QrCode),
        HubTool(SpecialRoots.APPS, "App Manager", "Back up and remove apps", Icons.Filled.Apps),
        HubTool(SpecialRoots.LOGGER, "Logger", "Watch the app log", Icons.Filled.Timeline),
        HubTool(SpecialRoots.PC, "View on PC", "Open your files on a computer", Icons.Filled.Tv),
    )),
)

@Composable
fun ToolsHubScreen(onOpen: (root: String, label: String) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = groups.map { g ->
        HubGroup(g.title, if (q.isEmpty()) g.tools else g.tools.filter { it.name.lowercase().contains(q) || it.about.lowercase().contains(q) })
    }.filter { it.tools.isNotEmpty() }
    val accent = LocalMochi.current.accent
    LazyColumn(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text("Search tools") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
        }
        if (shown.isEmpty()) {
            item { Text("No tool matches that.", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline) }
        }
        shown.forEach { g ->
            item(key = "h-" + g.title) {
                Text(g.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = accent, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
            }
            items(g.tools, key = { it.root }) { t ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
                        .clickable { onOpen(t.root, t.name) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(t.icon, null, tint = accent)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(t.name, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(t.about, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}
