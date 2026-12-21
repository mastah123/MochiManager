package com.mochi.manager.ui.browser

import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.SortOrder
import com.mochi.manager.data.ViewMode
import com.mochi.manager.data.sortItems
import com.mochi.manager.ui.components.FileThumb
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.mochi.manager.ui.ops.DragAutoScroll
import com.mochi.manager.ui.ops.DragState
import com.mochi.manager.ui.ops.DropTarget
import com.mochi.manager.ui.ops.dropTarget
import androidx.compose.runtime.snapshotFlow
import com.mochi.manager.ui.components.SelectableFileCell
import com.mochi.manager.ui.ops.SelectionState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileItem
import com.mochi.manager.data.FileLister
import com.mochi.manager.tabs.FolderTab
import com.mochi.manager.ui.components.FileIcon
import com.mochi.manager.ui.components.FolderIcon
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface Listing {
    data object Loading : Listing
    data object Unreadable : Listing
    data class Ready(val items: List<FileItem>) : Listing
}

/** One folder tab: breadcrumb on top, folder contents below. */
@Composable
fun BrowserScreen(
    tab: FolderTab,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onNavigate: (String) -> Unit,
    selection: SelectionState,
    drag: DragState,
    refreshTick: Int,
    view: ViewMode,
    sort: SortOrder,
    showHidden: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val usage = remember(tab.rootPath) { usagePercent(tab.rootPath) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        BreadcrumbBar(
            tabId = tab.id,
            drag = drag,
            currentPath = tab.currentPath,
            rootPath = tab.rootPath,
            usagePercent = usage,
            onNavigate = onNavigate,
        )
        if (hasAccess) {
            FolderContent(
                tabId = tab.id,
                path = tab.currentPath,
                onNavigate = onNavigate,
                selection = selection,
                drag = drag,
                refreshTick = refreshTick,
                view = view,
                sort = sort,
                showHidden = showHidden,
            )
        } else {
            PermissionCard(onRequestAccess)
        }
    }
}

private fun usagePercent(path: String): Int {
    val dir = File(path)
    val total = dir.totalSpace
    if (total <= 0L) return 0
    return ((total - dir.freeSpace) * 100.0 / total).roundToInt()
}

@Composable
private fun FolderContent(
    tabId: Long,
    path: String,
    onNavigate: (String) -> Unit,
    selection: SelectionState,
    drag: DragState,
    refreshTick: Int,
    view: ViewMode,
    sort: SortOrder,
    showHidden: Boolean = false,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tick by rememberUpdatedState(refreshTick)
    // Reload when the folder changes (with a spinner) or after a file operation (quietly).
    val listing by produceState<Listing>(Listing.Loading, path, showHidden) {
        value = Listing.Loading
        snapshotFlow { tick }.collect {
            value = withContext(Dispatchers.IO) {
                FileLister.list(path, showHidden)?.let { Listing.Ready(it) } ?: Listing.Unreadable
            }
        }
    }

    when (val state = listing) {
        Listing.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LocalMochi.current.ring)
        }
        Listing.Unreadable -> CenterMessage("Can't open this folder")
        is Listing.Ready -> {
            val items = remember(state, sort) { sortItems(state.items, sort) }
            LaunchedEffect(items) { selection.visible = items.map { it.path } }
            if (items.isEmpty()) {
                CenterMessage("This folder is empty")
            } else {
                key(path) {
                    val gridState = rememberLazyGridState()
                    var gridBounds by remember { mutableStateOf<Rect?>(null) }
                    DragAutoScroll(drag, gridState) { gridBounds }
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(view.columns),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(if (view.isList) 0.dp else 8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { gridBounds = it.boundsInRoot() },
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            end = 8.dp,
                            top = 12.dp,
                            bottom = bottomInset + 16.dp,
                        ),
                    ) {
                        items(items, key = { it.path }) { item ->
                            SelectableFileCell(
                                view = view,
                                item = item,
                                tabId = tabId,
                                drag = drag,
                                markedPaths = { selection.ordered() },
                                selecting = selection.active,
                                selected = item.path in selection.selected,
                                onClick = {
                                    if (selection.active) {
                                        selection.toggle(tabId, item.path)
                                    } else if (item.isDirectory) {
                                        onNavigate(item.path)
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
}

@Composable
internal fun CenterMessage(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@Composable
internal fun PermissionCard(onRequestAccess: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = LocalMochi.current.accent,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Allow file access",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "MochiManager needs access to your files to show your folders. Nothing leaves your phone.",
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRequestAccess) { Text("Allow access") }
    }
}

@Composable
private fun BreadcrumbBar(
    tabId: Long,
    drag: DragState,
    currentPath: String,
    rootPath: String,
    usagePercent: Int,
    onNavigate: (String) -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface
    val crumbs = remember(currentPath) {
        var acc = ""
        currentPath.split('/').filter { it.isNotEmpty() }.map { segment ->
            acc += "/$segment"
            segment to acc
        }
    }
    val scroll = rememberScrollState()
    LaunchedEffect(currentPath, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scroll),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            crumbs.forEachIndexed { index, crumb ->
                val (name, fullPath) = crumb
                val reachable = fullPath.length >= rootPath.length
                val isLast = index == crumbs.lastIndex
                if (index > 0) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = outline,
                        modifier = Modifier.size(20.dp),
                    )
                }
                val crumbTarget = DropTarget.Crumb(tabId, fullPath)
                val hovered = drag.dragging && drag.hover == crumbTarget
                val clipped = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (hovered) LocalMochi.current.accent.copy(alpha = 0.3f) else Color.Transparent)
                Text(
                    name,
                    fontSize = 16.sp,
                    color = when {
                        isLast -> onSurface
                        reachable -> onSurface.copy(alpha = 0.55f)
                        else -> onSurface.copy(alpha = 0.4f)
                    },
                    modifier = (if (reachable && !isLast) clipped.dropTarget(drag, crumbTarget) else clipped)
                        .clickable(enabled = !isLast) { onNavigate(fullPath) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.PieChart,
                contentDescription = null,
                tint = outline,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("$usagePercent%", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = onSurface)
        }
    }
}

@Composable
internal fun FileCell(item: FileItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (item.isDirectory) {
            FolderIcon(overlay = FolderOverlays.forName(item.name))
        } else {
            FileThumb(item.path, item.category)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            item.name,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}
