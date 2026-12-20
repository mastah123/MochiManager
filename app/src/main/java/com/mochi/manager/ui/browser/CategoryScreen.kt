package com.mochi.manager.ui.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileItem
import androidx.compose.runtime.LaunchedEffect
import com.mochi.manager.ui.components.SelectableFileCell
import com.mochi.manager.ui.ops.DragState
import com.mochi.manager.ui.ops.SelectionState
import java.io.File
import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.MediaCategories
import com.mochi.manager.data.MediaKind
import com.mochi.manager.ui.theme.LocalMochi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A tab that lists every file of one type (Music, Movies, APP, Images), newest first. */
@Composable
fun CategoryScreen(
    kind: MediaKind,
    tabId: Long,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    selection: SelectionState,
    drag: DragState,
    refreshTick: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val files by produceState<List<FileItem>?>(null, kind, hasAccess, refreshTick) {
        // Files deleted or moved can linger in MediaStore for a while, so check they still exist.
        value = if (hasAccess) {
            withContext(Dispatchers.IO) { MediaCategories.list(context, kind).filter { File(it.path).exists() } }
        } else {
            emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        val list = files
        if (!hasAccess) {
            PermissionCard(onRequestAccess)
        } else if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalMochi.current.ring)
            }
        } else {
            LaunchedEffect(list) { selection.visible = list.map { it.path } }
            Text(
                "${kind.label} · ${list.size} files",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
            if (list.isEmpty()) {
                CenterMessage("No ${kind.label.lowercase()} files found")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = 8.dp,
                        top = 4.dp,
                        bottom = bottomInset + 16.dp,
                    ),
                ) {
                    items(list, key = { it.path }) { item ->
                        SelectableFileCell(
                            item = item,
                            tabId = tabId,
                            drag = drag,
                            markedPaths = { selection.ordered() },
                            selecting = selection.active,
                            selected = item.path in selection.selected,
                            onClick = {
                                if (selection.active) {
                                    selection.toggle(tabId, item.path)
                                } else {
                                    FileOpener.open(context, item.path, chooser = false)
                                }
                            },
                            onLongClick = { selection.toggle(tabId, item.path) },
                        )
                    }
                }
            }
        }
    }
}
