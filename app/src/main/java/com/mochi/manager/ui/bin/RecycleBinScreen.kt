package com.mochi.manager.ui.bin

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.mochi.manager.data.Trash
import com.mochi.manager.data.TrashEntry
import com.mochi.manager.ui.browser.PermissionCard
import com.mochi.manager.ui.components.CheckCircle
import com.mochi.manager.ui.components.FileIcon
import com.mochi.manager.ui.components.FolderIcon
import com.mochi.manager.ui.ops.BottomAction
import com.mochi.manager.ui.ops.SelectionState
import com.mochi.manager.ui.theme.LocalMochi
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement as Arr
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The Recycle Bin tab: deleted items, newest first, kept for 30 days. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecycleBinScreen(
    tabId: Long,
    hasAccess: Boolean,
    roots: List<String>,
    refreshTick: Int,
    selection: SelectionState,
    onClearAll: () -> Unit,
    onRequestAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries by produceState<List<TrashEntry>?>(null, refreshTick, hasAccess) {
        value = if (hasAccess) withContext(Dispatchers.IO) { Trash.list(roots) } else emptyList()
    }
    val list = entries
    LaunchedEffect(list) { selection.visible = list.orEmpty().map { it.id } }
    val mine = selection.binMode && selection.tabId == tabId
    val dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)

    Column(modifier.fillMaxSize()) {
        if (!hasAccess) {
            PermissionCard(onRequestAccess)
            return@Column
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Recycle Bin", fontSize = 14.sp, color = MaterialTheme.colorScheme.outline)
            TextButton(onClick = onClearAll, enabled = !list.isNullOrEmpty()) { Text("Clear All") }
        }
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalMochi.current.ring)
            }
            list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(96.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large),
                        contentAlignment = Alignment.Center,
                    ) { FolderIcon(Modifier.size(56.dp)) }
                    Spacer(Modifier.height(12.dp))
                    Text("Recycle Bin is empty", color = MaterialTheme.colorScheme.outline, fontSize = 16.sp)
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { entry ->
                    val marked = mine && entry.id in selection.selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (marked) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                            .combinedClickable(
                                onClick = { if (selection.active) selection.toggleBin(tabId, entry.id) },
                                onLongClick = { selection.toggleBin(tabId, entry.id) },
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (entry.isDirectory) {
                            FolderIcon(Modifier.size(44.dp))
                        } else {
                            FileIcon(entry.category, Modifier.size(44.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(
                                entry.name,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "From ${File(entry.originalPath).parent ?: "/"} · " +
                                    dateFormat.format(Date(entry.deletedAt)),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        if (selection.active) CheckCircle(selected = marked)
                    }
                }
            }
        }
    }
}

/** Restore and Delete forever, shown while items are marked in the bin. */
@Composable
fun BinBottomBar(onRestore: () -> Unit, onDeleteForever: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(LocalMochi.current.headerEnd)
            .navigationBarsPadding()
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BottomAction(Icons.Filled.Restore, "Restore", true, onRestore)
        BottomAction(Icons.Filled.DeleteForever, "Delete forever", true, onDeleteForever)
    }
}
