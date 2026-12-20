package com.mochi.manager.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.MediaCategories
import com.mochi.manager.data.MediaKind
import com.mochi.manager.data.StorageRoots
import com.mochi.manager.tabs.FolderTab
import com.mochi.manager.tabs.TabsState
import com.mochi.manager.ui.browser.BrowserScreen
import com.mochi.manager.ui.browser.CategoryScreen
import com.mochi.manager.ui.components.TabPill
import com.mochi.manager.ui.components.TabTopBar
import com.mochi.manager.ui.home.HomeScreen
import com.mochi.manager.ui.ops.Clipboard
import com.mochi.manager.ui.ops.ConflictDialog
import androidx.compose.runtime.SideEffect
import com.mochi.manager.ui.ops.DeleteDialog
import com.mochi.manager.ui.ops.DragGhost
import com.mochi.manager.ui.ops.DragState
import com.mochi.manager.ui.ops.DropTarget
import com.mochi.manager.ui.ops.MoveDialog
import kotlinx.coroutines.delay
import com.mochi.manager.ui.ops.OpDialog
import com.mochi.manager.ui.ops.PasteBar
import com.mochi.manager.ui.ops.PropertiesDialog
import com.mochi.manager.ui.ops.RenameDialog
import com.mochi.manager.ui.ops.SelectionBottomBar
import com.mochi.manager.ui.ops.SelectionState
import com.mochi.manager.ui.ops.SelectionTopBar
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Page 0 is the fixed Home page. Every folder tab is one page to its right,
 * newest first, so swiping right always leads back toward Home.
 */
@Composable
fun MochiApp(
    tabs: TabsState,
    hasAccess: Boolean,
    refreshKey: Int,
    onRequestAccess: () -> Unit,
) {
    val context = LocalContext.current
    val mochi = LocalMochi.current
    val storages = remember(refreshKey) { StorageRoots.detect(context) }
    val counts by produceState(emptyMap<MediaKind, Int>(), refreshKey, hasAccess) {
        value = if (hasAccess) {
            withContext(Dispatchers.IO) {
                MediaKind.entries.associateWith { MediaCategories.count(context, it) }
            }
        } else {
            emptyMap()
        }
    }
    val tabList = tabs.tabs
    val pagerState = rememberPagerState(
        initialPage = tabs.savedPage.coerceIn(0, tabList.size),
        pageCount = { tabList.size + 1 },
    )
    val scope = rememberCoroutineScope()
    var openRequest by remember { mutableIntStateOf(0) }

    val selection = remember { SelectionState() }
    val drag = remember { DragState() }
    var clipboard by remember { mutableStateOf<Clipboard?>(null) }
    var dialog by remember { mutableStateOf<OpDialog?>(null) }
    // Bumped after every file operation so open folders reload.
    var refreshTick by remember { mutableIntStateOf(0) }

    val currentTab = tabList.getOrNull(pagerState.currentPage - 1)
    val currentIsFolder = currentTab != null && MediaKind.fromRoot(currentTab.rootPath) == null

    // A new tab is added next to Home; once it is composed, slide over to it.
    LaunchedEffect(openRequest) {
        if (openRequest > 0) pagerState.animateScrollToPage(1)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { tabs.saveSelected(it) }
    }
    // Marks belong to one folder in one tab, so leaving it clears them
    // (except while dragging, when hovering a pill may switch tabs).
    LaunchedEffect(pagerState.currentPage, currentTab?.currentPath) {
        if (!drag.dragging) selection.clear()
    }
    // What each drop target stands for, and what to do when items land on one.
    SideEffect {
        drag.resolve = { target ->
            when (target) {
                is DropTarget.Folder -> target.path
                is DropTarget.Crumb -> target.path
                is DropTarget.Pill -> tabList.firstOrNull { it.id == target.id }
                    ?.takeIf { MediaKind.fromRoot(it.rootPath) == null }
                    ?.currentPath
            }
        }
        drag.onDrop = { paths, dest -> dialog = OpDialog.Move(paths, dest) }
    }
    // Holding items over a pill for a moment switches to that tab.
    val hovered = drag.hover
    LaunchedEffect(hovered) {
        if (hovered is DropTarget.Pill) {
            delay(600)
            val index = tabList.indexOfFirst { it.id == hovered.id }
            val page = when {
                hovered.id == -1L -> 0
                index >= 0 -> index + 1
                else -> -1
            }
            if (page >= 0 && page != pagerState.currentPage) pagerState.animateScrollToPage(page)
        }
    }

    fun closeTab(id: Long) {
        scope.launch {
            val index = tabList.indexOfFirst { it.id == id }
            if (index >= 0 && index + 1 == pagerState.currentPage) pagerState.scrollToPage(0)
            tabs.close(id)
        }
    }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun report(verb: String, result: FileOps.Result) {
        toast(
            buildString {
                append("$verb ${result.done} item${if (result.done == 1) "" else "s"}")
                if (result.skipped > 0) append(", skipped ${result.skipped}")
                if (result.failed > 0) append(", ${result.failed} failed")
            },
        )
    }

    fun doPaste(cb: Clipboard, dest: String, policy: FileOps.Conflict) {
        scope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.paste(cb.paths, dest, cb.cut, policy) }
            clipboard = null
            refreshTick++
            report(if (cb.cut) "Moved" else "Copied", result)
        }
    }

    fun startPaste(cb: Clipboard, dest: String) {
        scope.launch {
            val names = withContext(Dispatchers.IO) { FileOps.conflictNames(cb.paths, dest, cb.cut) }
            if (names.isEmpty()) {
                doPaste(cb, dest, FileOps.Conflict.KEEP_BOTH)
            } else {
                dialog = OpDialog.Conflict(names, cb.paths, dest, cb.cut)
            }
        }
    }

    fun share(paths: List<String>) {
        val files = paths.map(::File).filter { it.isFile }
        if (files.isEmpty()) {
            toast("Folders can't be shared")
            return
        }
        try {
            val uris = ArrayList(
                files.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) },
            )
            val send = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
            send.type = "*/*"
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            toast("Couldn't share these files")
        }
    }

    // Back goes up one folder; at the tab's top level it closes the tab.
    BackHandler(enabled = currentTab != null) {
        currentTab?.let { tab ->
            val parent = File(tab.currentPath).parent
            if (tab.currentPath != tab.rootPath && parent != null) {
                tabs.navigate(tab.id, parent)
            } else {
                closeTab(tab.id)
            }
        }
    }
    // Declared last so it wins: Back leaves select mode first.
    BackHandler(enabled = selection.active) { selection.clear() }

    val pills = buildList {
        add(TabPill(-1L, "Home", Icons.Filled.Home, closable = false))
        tabList.forEach { tab ->
            add(
                TabPill(
                    id = tab.id,
                    label = tabLabel(tab),
                    icon = when {
                        MediaKind.fromRoot(tab.rootPath) != null -> Icons.Filled.Folder
                        tab.currentPath == tab.rootPath -> Icons.Filled.SdCard
                        else -> Icons.Filled.Folder
                    },
                    closable = true,
                ),
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(mochi.headerStart)
                .statusBarsPadding(),
        ) {
            if (selection.active) {
                SelectionTopBar(
                    count = selection.selected.size,
                    total = selection.visible.size,
                    onSelectAll = selection::selectAll,
                    onSelectInterval = selection::selectInterval,
                    onCancel = selection::clear,
                )
            } else {
                TabTopBar(
                    pills = pills,
                    selectedPage = pagerState.currentPage,
                    onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                    onClose = { page -> tabList.getOrNull(page - 1)?.let { closeTab(it.id) } },
                    drag = drag,
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            // While dragging, swiping is off and every tab stays alive so the
            // gesture survives a tab switch.
            userScrollEnabled = !drag.dragging,
            beyondViewportPageCount = if (drag.dragging) tabList.size else 0,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            key = { page -> if (page == 0) -1L else tabList.getOrNull(page - 1)?.id ?: (-2L - page) },
        ) { page ->
            if (page == 0) {
                HomeScreen(
                    storages = storages,
                    counts = counts,
                    onOpenStorage = { info ->
                        tabs.open(info.path, info.tabLabel)
                        openRequest++
                    },
                    onOpenCategory = { kind ->
                        tabs.open(kind.rootPath, kind.label)
                        openRequest++
                    },
                )
            } else {
                val tab = tabList.getOrNull(page - 1)
                val kind = tab?.let { MediaKind.fromRoot(it.rootPath) }
                if (tab != null && kind != null) {
                    CategoryScreen(
                        kind = kind,
                        hasAccess = hasAccess,
                        onRequestAccess = onRequestAccess,
                    )
                } else if (tab != null) {
                    BrowserScreen(
                        tab = tab,
                        hasAccess = hasAccess,
                        onRequestAccess = onRequestAccess,
                        onNavigate = { path -> tabs.navigate(tab.id, path) },
                        selection = selection,
                        drag = drag,
                        refreshTick = refreshTick,
                    )
                }
            }
        }
        val cb = clipboard
        if (selection.active) {
            SelectionBottomBar(
                canRename = selection.selected.size == 1,
                onCopy = {
                    clipboard = Clipboard(selection.ordered(), cut = false)
                    toast("${selection.selected.size} copied")
                    selection.clear()
                },
                onCut = {
                    clipboard = Clipboard(selection.ordered(), cut = true)
                    toast("${selection.selected.size} cut")
                    selection.clear()
                },
                onDelete = { dialog = OpDialog.Delete(selection.ordered()) },
                onRename = { selection.ordered().singleOrNull()?.let { dialog = OpDialog.Rename(it) } },
                onProperties = { dialog = OpDialog.Properties(selection.ordered()) },
                onShare = { share(selection.ordered()) },
            )
        } else if (cb != null && currentIsFolder && currentTab != null) {
            PasteBar(
                clipboard = cb,
                onPaste = { startPaste(cb, currentTab.currentPath) },
                onCancel = { clipboard = null },
            )
        }
    }
    DragGhost(drag)
    }

    when (val open = dialog) {
        null -> Unit
        is OpDialog.Move -> MoveDialog(
            count = open.paths.size,
            destName = File(open.dest).name.ifEmpty { open.dest },
            onYes = {
                dialog = null
                selection.clear()
                startPaste(Clipboard(open.paths, cut = true), open.dest)
            },
            onNo = {
                dialog = null
                selection.clear()
            },
        )
        is OpDialog.Delete -> DeleteDialog(
            count = open.paths.size,
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) { FileOps.delete(open.paths) }
                    selection.clear()
                    refreshTick++
                    report("Deleted", result)
                }
            },
        )
        is OpDialog.Rename -> RenameDialog(
            path = open.path,
            onDismiss = { dialog = null },
            onConfirm = { newName ->
                val error = FileOps.rename(open.path, newName)
                if (error == null) {
                    dialog = null
                    selection.clear()
                    refreshTick++
                }
                error
            },
        )
        is OpDialog.Conflict -> ConflictDialog(
            names = open.names,
            onDismiss = { dialog = null },
            onChoose = { policy ->
                dialog = null
                doPaste(Clipboard(open.paths, open.cut), open.dest, policy)
            },
        )
        is OpDialog.Properties -> PropertiesDialog(
            paths = open.paths,
            onDismiss = { dialog = null },
        )
    }
}

private fun tabLabel(tab: FolderTab): String =
    if (tab.currentPath == tab.rootPath) {
        tab.rootLabel
    } else {
        File(tab.currentPath).name.ifEmpty { tab.rootLabel }
    }
