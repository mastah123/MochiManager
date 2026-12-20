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
import com.mochi.manager.data.AppSettings
import com.mochi.manager.ui.search.SearchScreen
import com.mochi.manager.ui.search.SearchTopBar
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.SpecialRoots
import com.mochi.manager.data.Trash
import com.mochi.manager.ui.bin.BinBottomBar
import com.mochi.manager.ui.bin.RecycleBinScreen
import com.mochi.manager.ui.ops.ConfirmDialog
import com.mochi.manager.ui.ops.itemsLabel
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.mochi.manager.tabs.PageIds
import com.mochi.manager.ui.cloud.CloudScreen
import com.mochi.manager.ui.menu.SideMenu
import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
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
    val settings = remember { AppSettings(context) }
    val volumeRoots = remember(storages, tabs.localRoot) {
        (listOf(tabs.localRoot) + storages.map { it.path }).distinct()
    }
    // Items older than 30 days leave the Recycle Bin when the app opens.
    LaunchedEffect(hasAccess) {
        if (hasAccess) withContext(Dispatchers.IO) { Trash.purgeExpired(volumeRoots) }
    }
    val tabList = tabs.tabs
    val density = LocalContext.current.resources.displayMetrics.density
    // Pages: Home, opened tabs, then the fixed Local and Cloud Drive pages.
    val pagerState = rememberPagerState(
        initialPage = 0, // always start on Home; the opened tabs are still restored
        pageCount = { tabList.size + 3 },
    )
    val scope = rememberCoroutineScope()
    var openRequest by remember { mutableIntStateOf(0) }

    val selection = remember { SelectionState() }
    val drag = remember { DragState() }
    var menuOpen by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var clipboard by remember { mutableStateOf<Clipboard?>(null) }
    var dialog by remember { mutableStateOf<OpDialog?>(null) }
    // Bumped after every file operation so open folders reload.
    var refreshTick by remember { mutableIntStateOf(0) }

    val tabCount = tabList.size
    val localPage = tabCount + 1
    val cloudPage = tabCount + 2
    val localTab = FolderTab(PageIds.LOCAL, tabs.localRoot, tabs.localPath, "Local")
    val currentPage = pagerState.currentPage
    val currentTab: FolderTab? = when {
        currentPage in 1..tabCount -> tabList[currentPage - 1]
        currentPage == localPage -> localTab
        else -> null
    }
    val currentIsFolder = currentTab != null && !SpecialRoots.isVirtual(currentTab.rootPath)
    val inBin = currentTab?.rootPath == SpecialRoots.RECYCLE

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
                is DropTarget.Pill -> if (target.id == PageIds.LOCAL) {
                    tabs.localPath
                } else {
                    tabList.firstOrNull { it.id == target.id }
                        ?.takeIf { !SpecialRoots.isVirtual(it.rootPath) }
                        ?.currentPath
                }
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
            val target = when {
                hovered.id == PageIds.HOME -> 0
                hovered.id == PageIds.LOCAL -> localPage
                hovered.id == PageIds.CLOUD -> cloudPage
                index >= 0 -> index + 1
                else -> -1
            }
            if (target >= 0 && target != pagerState.currentPage) pagerState.animateScrollToPage(target)
        }
    }

    fun openRecycleBin() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.RECYCLE }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1) }
        } else {
            tabs.open(SpecialRoots.RECYCLE, "Recycle Bin")
            openRequest++
        }
    }

    // The pager passes on the swipe it can't use at either end. The jump happens once
    // the finger is up and the pager has settled: starting it mid-drag is cancelled by
    // the drag itself, which is why the loop used to do nothing.
    val loopConnection = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || drag.dragging) return Offset.Zero
                val last = pagerState.pageCount - 1
                val page = pagerState.currentPage
                val x = available.x
                if ((x > 0f && page == 0) || (x < 0f && page == last)) pulled += x else pulled = 0f
                return Offset.Zero
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val last = pagerState.pageCount - 1
                val page = pagerState.currentPage
                val far = abs(pulled) > 24 * density
                if (far && pulled > 0f && page == 0) pagerState.animateScrollToPage(last)
                else if (far && pulled < 0f && page == last) pagerState.animateScrollToPage(0)
                pulled = 0f
                return Velocity.Zero
            }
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

    // Back goes up one folder. At a tab's top level it closes the tab; the
    // fixed Local and Cloud Drive pages go back to Home instead.
    BackHandler(enabled = currentPage != 0) {
        val tab = currentTab
        if (tab == null) {
            scope.launch { pagerState.animateScrollToPage(0) }
        } else {
            val parent = File(tab.currentPath).parent
            val isLocal = tab.id == PageIds.LOCAL
            if (tab.currentPath != tab.rootPath && parent != null) {
                if (isLocal) tabs.navigateLocal(parent) else tabs.navigate(tab.id, parent)
            } else if (isLocal) {
                scope.launch { pagerState.animateScrollToPage(0) }
            } else {
                closeTab(tab.id)
            }
        }
    }
    // Declared last so these win: Back closes the menu, then leaves select mode.
    BackHandler(enabled = selection.active) { selection.clear() }
    BackHandler(enabled = menuOpen) { menuOpen = false }
    BackHandler(enabled = searching && !menuOpen) { searching = false }

    val pills = buildList {
        add(TabPill(-1L, "Home", Icons.Filled.Home, closable = false))
        tabList.forEach { tab ->
            add(
                TabPill(
                    id = tab.id,
                    label = tabLabel(tab),
                    icon = when {
                        tab.rootPath == SpecialRoots.RECYCLE -> Icons.Filled.Delete
                        MediaKind.fromRoot(tab.rootPath) != null -> Icons.Filled.Folder
                        tab.currentPath == tab.rootPath -> Icons.Filled.SdCard
                        else -> Icons.Filled.Folder
                    },
                    closable = true,
                ),
            )
        }
        add(TabPill(PageIds.LOCAL, "Local", Icons.Filled.SdCard, closable = false))
        add(TabPill(PageIds.CLOUD, "Cloud Drive", Icons.Filled.Cloud, closable = false))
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
            // While dragging, the tab bar comes back so items can be dropped on a tab.
            if (searching) {
                SearchTopBar(
                    query = query,
                    onQueryChange = { query = it },
                    onClose = { searching = false },
                )
            } else if (selection.active && !drag.dragging) {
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
                    onMenu = { menuOpen = true },
                    onSearch = {
                        selection.clear()
                        query = ""
                        searching = true
                    },
                )
            }
        }
        if (searching) {
            SearchScreen(
                query = query,
                roots = volumeRoots,
                hasAccess = hasAccess,
                onOpen = { item ->
                    if (item.isDirectory) {
                        searching = false
                        tabs.open(item.path, item.name)
                        openRequest++
                    } else {
                        FileOpener.open(context, item.path, chooser = false)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        } else HorizontalPager(
            state = pagerState,
            // While dragging, swiping is off and every tab stays alive so the
            // gesture survives a tab switch.
            userScrollEnabled = !drag.dragging,
            beyondViewportPageCount = if (drag.dragging) tabList.size else 0,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                // Swiping past either end loops around: right on Home goes to the
                // last tab, left on the last tab goes to Home.
                .nestedScroll(loopConnection),
            key = { page ->
                when {
                    page == 0 -> PageIds.HOME
                    page <= tabList.size -> tabList[page - 1].id
                    page == tabList.size + 1 -> PageIds.LOCAL
                    else -> PageIds.CLOUD
                }
            },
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
                    onOpenRecycleBin = { openRecycleBin() },
                )
            } else if (page == tabList.size + 1) {
                BrowserScreen(
                    tab = localTab,
                    hasAccess = hasAccess,
                    onRequestAccess = onRequestAccess,
                    onNavigate = { path -> tabs.navigateLocal(path) },
                    selection = selection,
                    drag = drag,
                    refreshTick = refreshTick,
                )
            } else if (page == tabList.size + 2) {
                CloudScreen()
            } else {
                val tab = tabList.getOrNull(page - 1)
                val kind = tab?.let { MediaKind.fromRoot(it.rootPath) }
                if (tab != null && tab.rootPath == SpecialRoots.RECYCLE) {
                    RecycleBinScreen(
                        tabId = tab.id,
                        hasAccess = hasAccess,
                        roots = volumeRoots,
                        refreshTick = refreshTick,
                        selection = selection,
                        onClearAll = { dialog = OpDialog.ClearBin },
                        onRequestAccess = onRequestAccess,
                    )
                } else if (tab != null && kind != null) {
                    CategoryScreen(
                        kind = kind,
                        tabId = tab.id,
                        hasAccess = hasAccess,
                        onRequestAccess = onRequestAccess,
                        selection = selection,
                        drag = drag,
                        refreshTick = refreshTick,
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
        if (drag.dragging) {
            // No bottom bar while dragging, so the whole screen is a drop area.
        } else if (selection.active && inBin) {
            BinBottomBar(
                onRestore = {
                    val ids = selection.ordered()
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            Trash.restore(Trash.list(volumeRoots).filter { it.id in ids })
                        }
                        selection.clear()
                        refreshTick++
                        report("Restored", result)
                    }
                },
                onDeleteForever = { dialog = OpDialog.DeleteForever(selection.ordered()) },
            )
        } else if (selection.active) {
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
                canOpenWith = selection.ordered().singleOrNull()?.let { File(it).isFile } == true,
                onOpenWith = {
                    selection.ordered().singleOrNull()?.let { FileOpener.open(context, it, chooser = true) }
                },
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
    SideMenu(
        open = menuOpen,
        onOpen = { menuOpen = true },
        onClose = { menuOpen = false },
        recycleBin = settings.recycleBin,
        onRecycleBinChange = settings::updateRecycleBin,
        onOpenRecycleBin = {
            menuOpen = false
            openRecycleBin()
        },
    )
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
            toBin = settings.recycleBin,
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                val toBin = settings.recycleBin
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        if (toBin) Trash.moveToTrash(open.paths, volumeRoots) else FileOps.delete(open.paths)
                    }
                    selection.clear()
                    refreshTick++
                    report(if (toBin) "Moved to Recycle Bin:" else "Deleted", result)
                }
            },
        )
        is OpDialog.DeleteForever -> ConfirmDialog(
            title = "Delete ${itemsLabel(open.ids.size)} forever?",
            message = "This can't be undone.",
            confirmLabel = "Delete",
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        Trash.deleteForever(Trash.list(volumeRoots).filter { it.id in open.ids })
                    }
                    selection.clear()
                    refreshTick++
                    report("Deleted", result)
                }
            },
        )
        OpDialog.ClearBin -> ConfirmDialog(
            title = "Clear the Recycle Bin?",
            message = "Everything in it is deleted forever. This can't be undone.",
            confirmLabel = "Clear All",
            onDismiss = { dialog = null },
            onConfirm = {
                dialog = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) { Trash.clearAll(volumeRoots) }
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
