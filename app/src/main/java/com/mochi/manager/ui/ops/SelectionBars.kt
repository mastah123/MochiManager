package com.mochi.manager.ui.ops

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.theme.LocalMochi

/** Replaces the tab bar while items are marked: count, Select All, Select Interval, Cancel. */
@Composable
fun SelectionTopBar(
    count: Int,
    total: Int,
    onSelectAll: () -> Unit,
    onSelectInterval: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = LocalMochi.current.onHeader
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("$count/$total", color = tint, fontSize = 22.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TopAction(Icons.Filled.CheckBox, "Select All", onSelectAll)
            TopAction(Icons.Filled.SwapHoriz, "Select Interval", onSelectInterval)
            TopAction(Icons.Filled.Close, "Cancel", onCancel)
        }
    }
}

@Composable
private fun TopAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val tint = LocalMochi.current.onHeader
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(label, color = tint.copy(alpha = 0.8f), fontSize = 12.sp)
    }
}

/** Copy, Cut, Delete, Rename and More. Rename only works on a single item. */
@Composable
fun SelectionBottomBar(
    canRename: Boolean,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onProperties: () -> Unit,
    onShare: () -> Unit,
    onSend: () -> Unit = {},
    canOpenWith: Boolean = false,
    onOpenWith: () -> Unit = {},
    canExtract: Boolean = false,
    onExtract: () -> Unit = {},
    onCompress: () -> Unit = {},
    canFavorite: Boolean = false,
    onFavorite: () -> Unit = {},
    onBookmark: () -> Unit = {},
    canCompare: Boolean = false,
    onCompare: () -> Unit = {},
    onOpenAs: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val mochi = LocalMochi.current
    var menuOpen by remember { mutableStateOf(false) }
    var openAsMenu by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(mochi.headerEnd)
            .navigationBarsPadding()
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BottomAction(Icons.Filled.ContentCopy, "Copy", true, onCopy)
        BottomAction(Icons.Filled.ContentCut, "Cut", true, onCut)
        BottomAction(Icons.Filled.Delete, "Delete", true, onDelete)
        BottomAction(Icons.Filled.DriveFileRenameOutline, "Rename", canRename, onRename)
        Box {
            BottomAction(Icons.Filled.MoreVert, "More", true) { menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Add to Favorite") },
                    enabled = canFavorite,
                    onClick = {
                        menuOpen = false
                        onFavorite()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Add to Bookmarks") },
                    onClick = {
                        menuOpen = false
                        onBookmark()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Compare two folders") },
                    enabled = canCompare,
                    onClick = {
                        menuOpen = false
                        onCompare()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Send to nearby phone") },
                    onClick = {
                        menuOpen = false
                        onSend()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Compress") },
                    onClick = {
                        menuOpen = false
                        onCompress()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Extract") },
                    enabled = canExtract,
                    onClick = {
                        menuOpen = false
                        onExtract()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Properties") },
                    onClick = {
                        menuOpen = false
                        onProperties()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Open with") },
                    enabled = canOpenWith,
                    onClick = {
                        menuOpen = false
                        onOpenWith()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Open as ...") },
                    enabled = canOpenWith,
                    onClick = {
                        menuOpen = false
                        openAsMenu = true
                    },
                )
                DropdownMenuItem(
                    text = { Text("Share / Send to") },
                    onClick = {
                        menuOpen = false
                        onShare()
                    },
                )
            }
            DropdownMenu(expanded = openAsMenu, onDismissRequest = { openAsMenu = false }) {
                listOf("text" to "Text", "image" to "Image", "audio" to "Audio", "video" to "Video").forEach { (k, label) ->
                    DropdownMenuItem(text = { Text("Open as $label") }, onClick = { openAsMenu = false; onOpenAs(k) })
                }
            }
        }
    }
}

@Composable
internal fun BottomAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val tint = LocalMochi.current.onHeader.copy(alpha = if (enabled) 1f else 0.35f)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        Text(label, color = tint, fontSize = 12.sp)
    }
}

/** Shown after Copy or Cut, on every page. Tap the count to see the whole clipboard. */
@Composable
fun PasteBar(
    clips: List<Clipboard>,
    canPaste: Boolean,
    onPaste: () -> Unit,
    onNew: () -> Unit,
    onCancel: () -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mochi = LocalMochi.current
    val count = clips.sumOf { it.paths.size }
    val noun = if (count == 1) "item" else "items"
    val what = when {
        clips.all { it.cut } -> "cut"
        clips.none { it.cut } -> "copied"
        else -> "on the clipboard"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(mochi.headerEnd)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .clickable(onClick = onShowAll),
        ) {
            Text("$count $noun $what", color = mochi.onHeader, fontSize = 15.sp)
            if (!canPaste) Text("Open a folder to paste", color = mochi.onHeader.copy(alpha = 0.7f), fontSize = 11.sp)
        }
        TextButton(onClick = onCancel) { Text("Cancel", color = mochi.onHeader) }
        TextButton(onClick = onNew, enabled = canPaste) {
            Text("New", color = mochi.onHeader.copy(alpha = if (canPaste) 1f else 0.4f))
        }
        Button(
            onClick = onPaste,
            enabled = canPaste,
            colors = ButtonDefaults.buttonColors(
                containerColor = mochi.onHeader,
                contentColor = mochi.headerEnd,
                disabledContainerColor = mochi.onHeader.copy(alpha = 0.3f),
                disabledContentColor = mochi.headerEnd.copy(alpha = 0.6f),
            ),
        ) { Text("Paste") }
    }
}
