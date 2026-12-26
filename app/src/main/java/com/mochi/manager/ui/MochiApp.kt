package com.mochi.manager.ui

import androidx.compose.material.icons.filled.AutoFixHigh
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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import com.mochi.manager.ui.notes.NoteEditorScreen
import com.mochi.manager.ui.notes.NoteState
import com.mochi.manager.ui.components.MoreMenu
import com.mochi.manager.ui.cleaner.CleanerScreen
import com.mochi.manager.ui.cleaner.CleanerState
import com.mochi.manager.data.ActionLog
import com.mochi.manager.data.LogKind
import com.mochi.manager.ui.logger.LoggerScreen
import com.mochi.manager.ui.pc.PcScreen
import com.mochi.manager.ui.settings.SettingsScreen
import com.mochi.manager.ui.settings.ThemeScreen
import com.mochi.manager.ui.net.FtpClientScreen
import com.mochi.manager.ui.net.NetInfoScreen
import com.mochi.manager.ui.net.NetToolsScreen
import com.mochi.manager.data.Sender
import com.mochi.manager.ui.net.SenderIncomingDialog
import com.mochi.manager.ui.net.SenderScreen
import com.mochi.manager.ui.stitch.StitchScreen
import com.mochi.manager.ui.tools.ExifScreen
import com.mochi.manager.ui.tools.ToolsHubScreen
import com.mochi.manager.ui.tools.BatchRenameScreen
import com.mochi.manager.ui.tools.ChecksumScreen
import com.mochi.manager.ui.tools.ShredderScreen
import com.mochi.manager.ui.tools.FolderSyncScreen
import com.mochi.manager.ui.tools.QrScreen
import com.mochi.manager.ui.tools.VaultScreen
import com.mochi.manager.ui.tools.TextToolsScreen
import com.mochi.manager.ui.tools.SimilarScreen
import com.mochi.manager.ui.tools.AppManagerScreen
import com.mochi.manager.ui.tools.BigFilesScreen
import com.mochi.manager.ui.tools.DupFilesScreen
import com.mochi.manager.ui.tools.TreeMapScreen
import com.mochi.manager.ui.tools.PrivateScreen
import com.mochi.manager.ui.tools.OrganizeScreen
import com.mochi.manager.data.FolderPrefill
import com.mochi.manager.ui.tools.Tinted
import com.mochi.manager.ui.tools.ImgConvertScreen
import com.mochi.manager.ui.tools.PdfToolsScreen
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Info
import com.mochi.manager.ui.net.ServerScreen
import com.mochi.manager.ui.ops.CreateDialog
import com.mochi.manager.ui.ops.ZipDialog
import com.mochi.manager.ui.ops.PasswordDialog
import com.mochi.manager.ui.ops.NewDialog
import com.mochi.manager.ui.ops.DownloadDialog
import com.mochi.manager.ui.ops.OpenNoteDialog
import com.mochi.manager.ui.ops.ViewDialog
import androidx.compose.material.icons.filled.PieChart
import com.mochi.manager.ui.analyze.AnalyzeScreen
import com.mochi.manager.ui.analyze.AnalyzeBottomBar
import com.mochi.manager.ui.analyze.AnalyzeState
import com.mochi.manager.ui.windows.HistoryDialog
import com.mochi.manager.ui.windows.HistoryEntry
import com.mochi.manager.ui.windows.WindowsScreen
import com.mochi.manager.ui.windows.WindowsTopBar
import com.mochi.manager.ui.search.SearchScreen
import com.mochi.manager.ui.search.SearchTopBar
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.NewFiles
import com.mochi.manager.data.NewFilesGroup
import com.mochi.manager.data.ZipOps
import com.mochi.manager.data.SpecialRoots
import com.mochi.manager.data.Trash
import com.mochi.manager.ui.bin.BinBottomBar
import com.mochi.manager.ui.components.MiniPlayer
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
import com.mochi.manager.ui.ops.ClipboardPanel
import com.mochi.manager.ui.zip.ZipViewerScreen
import androidx.compose.material.icons.filled.FolderZip
import com.mochi.manager.ui.ops.ConflictDialog
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.mochi.manager.tabs.PageIds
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
import kotlinx.coroutines.flow.collectLatest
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
    settings: AppSettings,
    onRequestAccess: () -> Unit,
) {
    val context = LocalContext.current
    val mochi = LocalMochi.current
    // Bumped by Refresh in the Home menu to reload storage numbers and counts.
    var homeTick by remember { mutableIntStateOf(0) }
    val storages = remember(refreshKey, homeTick) { StorageRoots.detect(context) }
    val counts by produceState(emptyMap<MediaKind, Int>(), refreshKey, hasAccess, homeTick) {
        value = if (hasAccess) {
            withContext(Dispatchers.IO) {
                MediaKind.entries.associateWith { MediaCategories.count(context, it) }
            }
        } else {
            emptyMap()
        }
    }
    val volumeRoots = remember(storages, tabs.localRoot) {
        (listOf(tabs.localRoot) + storages.map { it.path }).distinct()
    }
    // Items older than 30 days leave the Recycle Bin when the app opens.
    LaunchedEffect(hasAccess) {
        if (hasAccess) withContext(Dispatchers.IO) { Trash.purgeExpired(volumeRoots) }
    }
    val tabList = tabs.tabs
    val density = LocalContext.current.resources.displayMetrics.density
    // Real pages, in order: Home, opened tabs, then Local (it can be closed).
    val pageIds = buildList {
        add(PageIds.HOME)
        tabList.forEach { add(it.id) }
        if (settings.showLocal) add(PageIds.LOCAL)
    }
    val realCount = pageIds.size
    // With more than one page the pager gets a copy of the last page in front and a copy
    // of Home behind. Swiping onto a copy looks like looping; once it settles, the pager
    // jumps to the real page, which looks identical.
    val loop = realCount > 1
    val off = if (loop) 1 else 0
    fun toReal(p: Int): Int = if (!loop) p else when (p) {
        0 -> realCount - 1
        realCount + 1 -> 0
        else -> p - 1
    }
    val pagerState = rememberPagerState(
        initialPage = off, // always start on Home; the opened tabs are still restored
        pageCount = { realCount + 2 * off },
    )
    val scope = rememberCoroutineScope()
    var openRequest by remember { mutableIntStateOf(0) }

    val selection = remember { SelectionState() }
    val drag = remember { DragState() }
    var menuOpen by remember { mutableStateOf(false) }
    val analyze = remember { AnalyzeState() }
    val notes = remember { NoteState().also { it.restoreDraft(context.filesDir) } }
    val cleaner = remember { CleanerState() }
    var searching by remember { mutableStateOf(false) }
    var windowsOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // Each Copy or Cut adds one block. Copied blocks stay after a paste, so they can go to several folders.
    var clips by remember { mutableStateOf<List<Clipboard>>(emptyList()) }
    var clipOpen by remember { mutableStateOf(false) }
    var pasteBarHidden by remember { mutableStateOf(false) }
    var pendingNext by remember { mutableStateOf<Pair<Clipboard, String>?>(null) }
    var lastBack by remember { mutableStateOf(0L) }
    var dialog by remember { mutableStateOf<OpDialog?>(null) }
    // Bumped after every file operation so open folders reload.
    var refreshTick by remember { mutableIntStateOf(0) }
    // How many items sit in the Recycle Bin, for the Home tile.
    val newFiles by produceState(emptyList<NewFilesGroup>(), hasAccess, homeTick, refreshTick) {
        value = if (hasAccess) withContext(Dispatchers.IO) { NewFiles.load(context) } else emptyList()
    }
    val logCount by produceState(0, hasAccess, homeTick, refreshTick) {
        value = withContext(Dispatchers.IO) { if (hasAccess) ActionLog.todayCount(context) else ActionLog.stored().size }
    }
    val binCount by produceState(0, hasAccess, homeTick, refreshTick) {
        value = if (hasAccess) withContext(Dispatchers.IO) { Trash.list(volumeRoots).size } else 0
    }

    val tabCount = tabList.size
    val localPage = pageIds.indexOf(PageIds.LOCAL)
    val localTab = FolderTab(PageIds.LOCAL, tabs.localRoot, tabs.localPath, "Local")
    val currentPage = toReal(pagerState.currentPage)
    // Slide to a page by its id once it exists (used when a closed page is reopened).
    var gotoId by remember { mutableStateOf<Long?>(null) }
    val currentTab: FolderTab? = when {
        currentPage in 1..tabCount -> tabList[currentPage - 1]
        currentPage == localPage -> localTab
        else -> null
    }
    val currentIsFolder = currentTab != null && !SpecialRoots.isVirtual(currentTab.rootPath)
    val inBin = currentTab?.rootPath == SpecialRoots.RECYCLE
    val inAnalyze = currentTab?.rootPath == SpecialRoots.ANALYZE

    // A new tab is added next to Home; once it is composed, slide over to it.
    LaunchedEffect(openRequest) {
        if (openRequest > 0) pagerState.animateScrollToPage(1 + off)
    }
    LaunchedEffect(gotoId, realCount) {
        val id = gotoId ?: return@LaunchedEffect
        val real = pageIds.indexOf(id)
        if (real >= 0) {
            gotoId = null
            pagerState.animateScrollToPage(real + off)
        }
    }
    // Landed on a copy: jump to the real page it stands for.
    LaunchedEffect(pagerState, loop, realCount) {
        if (!loop) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }.collect { p ->
            if (p == 0) pagerState.scrollToPage(realCount) else if (p == realCount + 1) pagerState.scrollToPage(1)
        }
    }
    LaunchedEffect(pagerState, loop) {
        snapshotFlow { toReal(pagerState.currentPage) }.collect { tabs.saveSelected(it) }
    }
    // Remember folders as they are visited, for History in the Home menu.
    LaunchedEffect(currentTab?.currentPath, currentIsFolder) {
        val path = currentTab?.currentPath
        if (currentIsFolder && path != null) settings.addHistory(path)
    }
    // Marks belong to one folder in one tab, so leaving it clears them
    // (except while dragging, when hovering a pill may switch tabs).
    // Marks stay when you swipe to another tab (so items can be gathered from several),
    // but go when you open another folder in the same tab, or when they are Recycle Bin marks.
    var lastPage by remember { mutableStateOf(-1) }
    var lastPath by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentPage, currentTab?.currentPath) {
        if (drag.dragging) return@LaunchedEffect
        val pathNow = currentTab?.currentPath
        val navigated = lastPage == currentPage && lastPath != pathNow
        lastPage = currentPage
        lastPath = pathNow
        if (selection.binMode || inBin || navigated) selection.clear()
    }
    // The scan keeps going while another tab is showing, because it runs here and not in the page.
    val analyzeOpen = tabList.any { it.rootPath == SpecialRoots.ANALYZE }
    LaunchedEffect(analyzeOpen, analyze.scopeIndex, homeTick, hasAccess, storages.size) {
        if (analyzeOpen) analyze.scan(storages, hasAccess)
    }
    // Close the panel when nothing is left in it.
    LaunchedEffect(clips.isEmpty()) { if (clips.isEmpty()) clipOpen = false }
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
        // Released over empty space: offer to move the items into the folder on screen.
        drag.onEmptyDrop = { paths ->
            val tab = currentTab
            if (tab != null && currentIsFolder) {
                val dest = tab.currentPath
                val movable = paths.filter {
                    File(it).parent != dest && it != dest && !dest.startsWith(it + File.separator)
                }
                if (movable.isNotEmpty()) dialog = OpDialog.Move(movable, dest)
            }
        }
    }
    // Holding items over a pill for a moment switches to that tab.
    val hovered = drag.hover
    LaunchedEffect(hovered) {
        if (hovered is DropTarget.Pill) {
            delay(600)
            val target = pageIds.indexOf(hovered.id)
            if (target >= 0 && target != currentPage) pagerState.animateScrollToPage(target + off)
        }
    }

    fun openRecycleBin() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.RECYCLE }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.RECYCLE, "Recycle Bin")
            openRequest++
        }
    }

    fun openNotes() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.NOTES }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.NOTES, "Note Editor")
            openRequest++
        }
    }

    fun openFtp() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.FTP }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.FTP, "FTP Server")
            openRequest++
        }
    }

    fun openSpecial(root: String, label: String) {
        val existing = tabList.indexOfFirst { it.rootPath == root }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(root, label)
            openRequest++
        }
    }

    fun openNetInfo() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.NETINFO }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.NETINFO, "Network Info")
            openRequest++
        }
    }

    fun openTheme() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.THEME }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.THEME, "Theme")
            openRequest++
        }
    }

    fun openSettings() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.SETTINGS }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.SETTINGS, "Settings")
            openRequest++
        }
    }

    // Keep unsaved note text on disk, half a second after the last change.
    LaunchedEffect(notes) {
        snapshotFlow { listOf(notes.value.text, notes.name, notes.path, notes.dirty) }.collectLatest { s ->
            delay(500)
            withContext(Dispatchers.IO) {
                notes.writeDraft(context.filesDir, s[0] as String, s[1] as String, s[2] as String?, s[3] as Boolean)
            }
        }
    }

    fun openLogger() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.LOGGER }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.LOGGER, "Logger")
            openRequest++
        }
    }

    fun openPc() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.PC }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.PC, "View on PC")
            openRequest++
        }
    }

    fun openCleaner() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.CLEANER }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.CLEANER, "Cleaner")
            openRequest++
        }
    }

    fun openAnalyze() {
        val existing = tabList.indexOfFirst { it.rootPath == SpecialRoots.ANALYZE }
        if (existing >= 0) {
            scope.launch { pagerState.animateScrollToPage(existing + 1 + off) }
        } else {
            tabs.open(SpecialRoots.ANALYZE, "Analyze")
            openRequest++
        }
    }

    // Closing Local only hides the page; Windows > Default brings it back.
    fun hidePage(id: Long) {
        scope.launch {
            if (pageIds.getOrNull(currentPage) == id) pagerState.scrollToPage(off)
            if (id == PageIds.LOCAL) settings.updateShowLocal(false)
        }
    }

    fun showPage(id: Long) {
        if (id == PageIds.LOCAL) settings.updateShowLocal(true)
        gotoId = id
    }

    fun closeTab(id: Long) {
        scope.launch {
            val index = tabList.indexOfFirst { it.id == id }
            if (index >= 0 && index + 1 == currentPage) pagerState.scrollToPage(off)
            tabs.close(id)
        }
    }

    fun closePage(page: Int) {
        when {
            page in 1..tabCount -> closeTab(tabList[page - 1].id)
            page == localPage -> hidePage(PageIds.LOCAL)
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

    fun loadNote(path: String): Boolean {
        val error = notes.load(File(path))
        if (error != null) {
            toast(error)
            return false
        }
        openNotes()
        return true
    }
    DisposableEffect(Unit) {
        FileOpener.textHandler = { path ->
            if (notes.dirty && notes.path != path) {
                dialog = OpDialog.OpenNote(path)
                true
            } else if (notes.path == path) {
                openNotes()
                true
            } else {
                loadNote(path)
            }
        }
        FileOpener.zipHandler = { path ->
            openSpecial(SpecialRoots.ZIP_PREFIX + path, File(path).name)
            true
        }
        onDispose {
            FileOpener.textHandler = null
            FileOpener.zipHandler = null
        }
    }

    // doPaste and startPaste call each other, and local functions can't, so one goes through this.
    var startPasteRef: (Clipboard, String, Boolean) -> Unit = { _, _, _ -> }

    fun doPaste(cb: Clipboard, dest: String, policy: FileOps.Conflict) {
        scope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.paste(cb.paths, dest, cb.cut, policy) }
            // Moved items are gone from where they were; copied ones stay for the next paste.
            if (cb.cut) clips = clips.filterNot { g -> g.cut && g.paths.all { it in cb.paths } }
            refreshTick++
            report(if (cb.cut) "Moved" else "Copied", result)
            val next = pendingNext
            pendingNext = null
            if (next != null) startPasteRef(next.first, next.second, true)
        }
    }

    fun startPaste(cb: Clipboard, dest: String, chain: Boolean = false) {
        if (!chain) pendingNext = null
        scope.launch {
            val names = withContext(Dispatchers.IO) { FileOps.conflictNames(cb.paths, dest, cb.cut) }
            if (names.isEmpty()) {
                doPaste(cb, dest, FileOps.Conflict.KEEP_BOTH)
            } else {
                dialog = OpDialog.Conflict(names, cb.paths, dest, cb.cut)
            }
        }
    }

    startPasteRef = { c, d, ch -> startPaste(c, d, ch) }

    /** Pastes the given clipboard blocks into the open folder: copies first, then cuts. */
    fun pasteInto(groups: List<Clipboard>) {
        val tab = currentTab
        if (!currentIsFolder || tab == null) {
            toast("Open a folder to paste into")
            return
        }
        val copies = groups.filter { !it.cut }.flatMap { it.paths }.distinct()
        val cuts = groups.filter { it.cut }.flatMap { it.paths }.distinct()
        val first = if (copies.isNotEmpty()) Clipboard(copies, cut = false) else null
        val second = if (cuts.isNotEmpty()) Clipboard(cuts, cut = true) else null
        clipOpen = false
        if (first != null && second != null) {
            pendingNext = second to tab.currentPath
            startPaste(first, tab.currentPath, chain = true)
        } else {
            val only = first ?: second
            if (only != null) startPaste(only, tab.currentPath)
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
    // the fixed Local page goes back to Home instead.
    BackHandler(enabled = currentPage != 0) {
        val tab = currentTab
        if (tab == null) {
            scope.launch { pagerState.animateScrollToPage(off) }
        } else {
            val parent = File(tab.currentPath).parent
            val isLocal = tab.id == PageIds.LOCAL
            if (tab.currentPath != tab.rootPath && parent != null) {
                if (isLocal) tabs.navigateLocal(parent) else tabs.navigate(tab.id, parent)
            } else if (isLocal) {
                scope.launch { pagerState.animateScrollToPage(off) }
            } else {
                closeTab(tab.id)
            }
        }
    }
    // Declared last so these win: Back closes the menu, then leaves select mode.
    BackHandler(enabled = selection.active) { selection.clear() }
    BackHandler(enabled = menuOpen) { menuOpen = false }
    BackHandler(enabled = clipOpen && !menuOpen) { clipOpen = false }
    // On Home with nothing else open, Back needs a second press within two seconds to leave.
    BackHandler(enabled = currentPage == 0 && !menuOpen && !clipOpen && !searching && !windowsOpen && !selection.active) {
        val now = System.currentTimeMillis()
        if (now - lastBack < 2000) {
            (context as? android.app.Activity)?.finish()
        } else {
            lastBack = now
            toast("Press back again to exit")
        }
    }
    BackHandler(enabled = searching && !menuOpen) { searching = false }
    BackHandler(enabled = windowsOpen && !menuOpen) { windowsOpen = false }

    val pills = buildList {
        add(TabPill(-1L, "Home", Icons.Filled.Home, closable = false))
        tabList.forEach { tab ->
            add(
                TabPill(
                    id = tab.id,
                    label = tabLabel(tab),
                    icon = when {
                        tab.rootPath == SpecialRoots.RECYCLE -> Icons.Filled.Delete
                        tab.rootPath == SpecialRoots.ANALYZE -> Icons.Filled.PieChart
                        tab.rootPath == SpecialRoots.NOTES -> Icons.Filled.EditNote
                        tab.rootPath == SpecialRoots.SETTINGS -> Icons.Filled.Settings
                        tab.rootPath == SpecialRoots.THEME -> Icons.Filled.Palette
                        tab.rootPath == SpecialRoots.FTP -> Icons.Filled.Dns
                        tab.rootPath == SpecialRoots.NETINFO -> Icons.Filled.NetworkCheck
                        tab.rootPath == SpecialRoots.HTTP -> Icons.Filled.Language
                        tab.rootPath.startsWith(SpecialRoots.ZIP_PREFIX) -> Icons.Filled.FolderZip
                        tab.rootPath == SpecialRoots.WEBDAV -> Icons.Filled.FolderShared
                        tab.rootPath == SpecialRoots.FTPCLIENT -> Icons.Filled.CloudDownload
                        tab.rootPath == SpecialRoots.NETTOOLS -> Icons.Filled.Build
                        tab.rootPath == SpecialRoots.TOOLS -> Icons.Filled.Build
                        tab.rootPath == SpecialRoots.SENDER -> Icons.Filled.Share
                        tab.rootPath == SpecialRoots.STITCH -> Icons.Filled.ViewAgenda
                        tab.rootPath == SpecialRoots.IMGCONVERT -> Icons.Filled.Transform
                        tab.rootPath == SpecialRoots.PDFTOOL -> Icons.Filled.PictureAsPdf
                        tab.rootPath == SpecialRoots.IMGEDIT -> Icons.Filled.Crop
                        tab.rootPath == SpecialRoots.EXIFTOOL -> Icons.Filled.Info
                        tab.rootPath == SpecialRoots.BATCHRENAME -> Icons.Filled.DriveFileRenameOutline
                        tab.rootPath == SpecialRoots.CHECKSUM -> Icons.Filled.Fingerprint
                        tab.rootPath == SpecialRoots.SHREDDER -> Icons.Filled.DeleteForever
                        tab.rootPath == SpecialRoots.FOLDERSYNC -> Icons.Filled.Sync
                        tab.rootPath == SpecialRoots.QR -> Icons.Filled.QrCode2
                        tab.rootPath == SpecialRoots.VAULT -> Icons.Filled.Lock
                        tab.rootPath == SpecialRoots.TEXTTOOLS -> Icons.Filled.TextFields
                        tab.rootPath == SpecialRoots.SIMILAR -> Icons.Filled.PhotoLibrary
                        tab.rootPath == SpecialRoots.APPS -> Icons.Filled.Android
                        tab.rootPath == SpecialRoots.BIGFILES -> Icons.Filled.Search
                        tab.rootPath == SpecialRoots.DUPFILES -> Icons.Filled.FileCopy
                        tab.rootPath == SpecialRoots.TREEMAP -> Icons.Filled.GridView
                        tab.rootPath == SpecialRoots.PRIVATE -> Icons.Filled.Security
                        tab.rootPath == SpecialRoots.ORGANIZE -> Icons.Filled.AutoFixHigh
                        tab.rootPath == SpecialRoots.CLEANER -> Icons.Filled.CleaningServices
                        tab.rootPath == SpecialRoots.PC -> Icons.Filled.Computer
                        tab.rootPath == SpecialRoots.LOGGER -> Icons.Filled.History
                        MediaKind.fromRoot(tab.rootPath) != null -> Icons.Filled.Folder
                        tab.currentPath == tab.rootPath -> Icons.Filled.SdCard
                        else -> Icons.Filled.Folder
                    },
                    closable = true,
                ),
            )
        }
        if (settings.showLocal) add(TabPill(PageIds.LOCAL, "Local", Icons.Filled.SdCard, closable = true))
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
            if (windowsOpen) {
                WindowsTopBar(onBack = { windowsOpen = false })
            } else if (searching) {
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
                    selectedPage = currentPage,
                    onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page + off) } },
                    onClose = ::closePage,
                    menu = when {
                        currentPage == 0 -> MoreMenu.HOME
                        currentIsFolder -> MoreMenu.FOLDER
                        else -> MoreMenu.OTHER
                    },
                    onNew = { dialog = OpDialog.New },
                    onView = { dialog = OpDialog.View },
                    onAnalyzer = { openAnalyze() },
                    onRefresh = {
                        homeTick++
                        refreshTick++
                    },
                    onWindows = {
                        selection.clear()
                        windowsOpen = true
                    },
                    onHistory = { historyOpen = true },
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
        if (windowsOpen) {
            WindowsScreen(
                pills = pills,
                currentPage = currentPage,
                onSelect = { page ->
                    windowsOpen = false
                    scope.launch { pagerState.scrollToPage(page + off) }
                },
                onClose = ::closePage,
                onNew = {
                    windowsOpen = false
                    val first = storages.firstOrNull()
                    tabs.open(first?.path ?: tabs.localRoot, first?.tabLabel ?: "Internal")
                    openRequest++
                },
                onDefault = {
                    scope.launch {
                        pagerState.scrollToPage(off)
                        tabs.closeAll()
                        settings.updateShowLocal(true)
                    }
                },
                onClearAll = {
                    scope.launch {
                        pagerState.scrollToPage(off)
                        tabs.closeAll()
                        settings.updateShowLocal(false)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        } else if (searching) {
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
            beyondViewportPageCount = if (drag.dragging) realCount else 0,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            key = { p ->
                val id = pageIds.getOrNull(toReal(p)) ?: p.toLong()
                if (loop && (p == 0 || p == realCount + 1)) id + 100_000_000L else id
            },
        ) { pagerPage ->
            val page = toReal(pagerPage)
            if (page == 0) {
                HomeScreen(
                    storages = storages,
                    counts = counts,
                    binCount = binCount,
                    newFiles = newFiles,
                    onOpenFolder = { folder ->
                        tabs.open(folder, File(folder).name.ifEmpty { folder })
                        openRequest++
                    },
                    onOpenStorage = { info ->
                        tabs.open(info.path, info.tabLabel)
                        openRequest++
                    },
                    onOpenCategory = { kind ->
                        tabs.open(kind.rootPath, kind.label)
                        openRequest++
                    },
                    onAnalyze = { openAnalyze() },
                    onOpenNotes = { openNotes() },
                    onOpenCleaner = { openCleaner() },
                    onOpenPc = { openPc() },
                    onOpenLogger = { openLogger() },
                    logCount = logCount,
                    onOpenDownloader = {
                        val clip = (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                            .primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                        dialog = OpDialog.Download(if (clip.startsWith("http://") || clip.startsWith("https://")) clip else "")
                    },
                    onOpenRecycleBin = { openRecycleBin() },
                    bookmarks = settings.bookmarks,
                    onOpenBookmark = { p ->
                        val f = File(p)
                        when {
                            f.isDirectory -> { tabs.open(p, f.name.ifEmpty { p }); openRequest++ }
                            f.isFile -> FileOpener.open(context, p, chooser = false)
                            else -> toast("That bookmark is gone")
                        }
                    },
                    onRemoveBookmark = { settings.removeBookmark(it) },
                )
            } else if (page == localPage) {
                BrowserScreen(
                    tab = localTab,
                    hasAccess = hasAccess,
                    onRequestAccess = onRequestAccess,
                    onNavigate = { path -> tabs.navigateLocal(path) },
                    selection = selection,
                    drag = drag,
                    refreshTick = refreshTick,
                    view = settings.viewMode,
                    sort = settings.sort,
                )
            } else {
                val tab = tabList.getOrNull(page - 1)
                val kind = tab?.let { MediaKind.fromRoot(it.rootPath) }
                if (tab != null && tab.rootPath == SpecialRoots.LOGGER) {
                    LoggerScreen(
                        refreshTick = refreshTick,
                        hasAccess = hasAccess,
                        onOpen = { path ->
                            val f = File(path)
                            if (f.isDirectory) {
                                tabs.open(path, f.name.ifEmpty { path })
                                openRequest++
                            } else if (f.isFile) {
                                FileOpener.open(context, path, chooser = false)
                            } else {
                                toast("That file is gone")
                            }
                        },
                        onCleared = { homeTick++ },
                    )
                } else if (tab != null && tab.rootPath == SpecialRoots.PC) {
                    PcScreen(roots = volumeRoots)
                } else if (tab != null && tab.rootPath == SpecialRoots.CLEANER) {
                    CleanerScreen(
                        state = cleaner,
                        roots = volumeRoots,
                        hasAccess = hasAccess,
                        onChanged = {
                            refreshTick++
                            homeTick++
                        },
                    )
                } else if (tab != null && tab.rootPath == SpecialRoots.SETTINGS) {
                    SettingsScreen(settings)
                } else if (tab != null && tab.rootPath == SpecialRoots.THEME) {
                    ThemeScreen(settings)
                } else if (tab != null && tab.rootPath == SpecialRoots.FTP) {
                    ServerScreen(kind = "ftp", title = "FTP Server", hasAccess = hasAccess)
                } else if (tab != null && tab.rootPath == SpecialRoots.NETINFO) {
                    NetInfoScreen()
                } else if (tab != null && tab.rootPath == SpecialRoots.HTTP) {
                    ServerScreen(kind = "http", title = "HTTP Server", hasAccess = hasAccess)
                } else if (tab != null && tab.rootPath == SpecialRoots.WEBDAV) {
                    ServerScreen(kind = "webdav", title = "WebDAV", hasAccess = hasAccess)
                } else if (tab != null && tab.rootPath == SpecialRoots.IMGCONVERT) {
                    Tinted { ImgConvertScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.PDFTOOL) {
                    Tinted { PdfToolsScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.EXIFTOOL) {
                    Tinted { ExifScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.BATCHRENAME) {
                    Tinted { BatchRenameScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.CHECKSUM) {
                    Tinted { ChecksumScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.SHREDDER) {
                    Tinted { ShredderScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.FOLDERSYNC) {
                    Tinted { FolderSyncScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.QR) {
                    Tinted { QrScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.VAULT) {
                    Tinted { VaultScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.TEXTTOOLS) {
                    Tinted { TextToolsScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.SIMILAR) {
                    Tinted { SimilarScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.APPS) {
                    Tinted { AppManagerScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.BIGFILES) {
                    Tinted { BigFilesScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.DUPFILES) {
                    Tinted { DupFilesScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.TREEMAP) {
                    Tinted { TreeMapScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.PRIVATE) {
                    Tinted { PrivateScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.ORGANIZE) {
                    Tinted { OrganizeScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.STITCH) {
                    Tinted { StitchScreen(active = currentTab?.rootPath == SpecialRoots.STITCH, hasAccess = hasAccess) }
                } else if (tab != null && tab.rootPath == SpecialRoots.SENDER) {
                    Tinted { SenderScreen() }
                } else if (tab != null && tab.rootPath == SpecialRoots.TOOLS) {
                    Tinted { ToolsHubScreen(onOpen = { r, l -> openSpecial(r, l) }) }
                } else if (tab != null && tab.rootPath == SpecialRoots.NETTOOLS) {
                    Tinted { NetToolsScreen(active = currentTab?.rootPath == SpecialRoots.NETTOOLS) }
                } else if (tab != null && tab.rootPath == SpecialRoots.FTPCLIENT) {
                    FtpClientScreen(hasAccess = hasAccess)
                } else if (tab != null && tab.rootPath.startsWith(SpecialRoots.ZIP_PREFIX)) {
                    ZipViewerScreen(
                        zipPath = tab.rootPath.removePrefix(SpecialRoots.ZIP_PREFIX),
                        active = currentTab?.id == tab.id,
                        onExtracted = {
                            refreshTick++
                            homeTick++
                        },
                    )
                } else if (tab != null && tab.rootPath == SpecialRoots.NOTES) {
                    NoteEditorScreen(
                        state = notes,
                        active = currentTab?.rootPath == SpecialRoots.NOTES,
                        onSave = { dialog = OpDialog.SaveNote },
                        wrap = settings.noteWrap,
                    )
                } else if (tab != null && tab.rootPath == SpecialRoots.ANALYZE) {
                    AnalyzeScreen(
                        state = analyze,
                        storages = storages,
                        hasAccess = hasAccess,
                        refreshTick = homeTick,
                        onRequestAccess = onRequestAccess,
                        onOpenFile = { FileOpener.open(context, it, chooser = false) },
                        onOpenFolder = { item ->
                            tabs.open(item.path, item.name)
                            openRequest++
                        },
                        onOpenBin = { openRecycleBin() },
                        onOpenCleaner = { openCleaner() },
                        active = currentTab?.rootPath == SpecialRoots.ANALYZE,
                        tabId = tab.id,
                        selection = selection,
                    )
                } else if (tab != null && tab.rootPath == SpecialRoots.RECYCLE) {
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
                        view = settings.viewMode,
                        sort = settings.sort,
                        showHidden = settings.showHidden,
                    )
                }
            }
        }
        if (!drag.dragging) MiniPlayer()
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
        } else if (selection.active && inAnalyze) {
            AnalyzeBottomBar(
                canShow = selection.selected.size == 1,
                onDelete = { dialog = OpDialog.Delete(selection.ordered()) },
                onShow = {
                    selection.ordered().singleOrNull()?.let { path ->
                        val parent = File(path).parent
                        if (parent != null) {
                            selection.clear()
                            tabs.open(parent, File(parent).name.ifEmpty { parent })
                            openRequest++
                        }
                    }
                },
            )
        } else if (selection.active) {
            SelectionBottomBar(
                canRename = selection.selected.size == 1,
                onCopy = {
                    pasteBarHidden = false
                    clips = clips + Clipboard(selection.ordered(), cut = false)
                    toast("${selection.selected.size} copied")
                    selection.clear()
                },
                onCut = {
                    pasteBarHidden = false
                    clips = clips + Clipboard(selection.ordered(), cut = true)
                    toast("${selection.selected.size} cut")
                    selection.clear()
                },
                onDelete = { dialog = OpDialog.Delete(selection.ordered()) },
                onRename = { selection.ordered().singleOrNull()?.let { dialog = OpDialog.Rename(it) } },
                onProperties = { dialog = OpDialog.Properties(selection.ordered()) },
                onShare = { share(selection.ordered()) },
                onSend = {
                    Sender.addPaths(selection.ordered())
                    Sender.mode = 0
                    selection.clear()
                    openSpecial(SpecialRoots.SENDER, "Sender")
                },
                canOpenWith = selection.ordered().singleOrNull()?.let { File(it).isFile } == true,
                onOpenWith = {
                    selection.ordered().singleOrNull()?.let { FileOpener.open(context, it, chooser = true) }
                },
                canExtract = selection.ordered().singleOrNull()
                    ?.let { File(it).isFile && ZipOps.isArchive(it) } == true,
                onExtract = {
                    selection.ordered().singleOrNull()?.let { zipPath ->
                        selection.clear()
                        val zip = File(zipPath)
                        val dest = ZipOps.freeFolder(zip)
                        toast("Extracting…")
                        scope.launch {
                            val error = withContext(Dispatchers.IO) { ZipOps.extract(zip, dest) }
                            refreshTick++
                            if (error == ZipOps.NEED_PASSWORD) dialog = OpDialog.ExtractPassword(zip.path)
                            else toast(error ?: "Extracted to ${dest.name}")
                        }
                    }
                },
                onCompress = { dialog = OpDialog.Zip(selection.ordered()) },
                onBookmark = {
                    settings.addBookmarks(selection.ordered())
                    selection.clear()
                    toast("Added to Bookmarks")
                },
                canCompare = selection.ordered().let { l -> l.size == 2 && l.all { File(it).isDirectory } },
                onCompare = {
                    val l = selection.ordered()
                    selection.clear()
                    FolderPrefill.set(l[0], l[1])
                    openSpecial(SpecialRoots.FOLDERSYNC, "Folder Compare")
                },
                onOpenAs = { kind ->
                    selection.ordered().singleOrNull()?.let { FileOpener.openAs(context, it, kind) }
                },
                canFavorite = selection.ordered().any { File(it).isDirectory },
                onFavorite = {
                    val folders = selection.ordered().filter { File(it).isDirectory }
                    settings.addFavorites(folders)
                    selection.clear()
                    toast("Added to Favorite")
                },
            )
        } else if (clips.isNotEmpty() && !pasteBarHidden) {
            PasteBar(
                clips = clips,
                canPaste = currentIsFolder && currentTab != null,
                onPaste = { pasteInto(clips) },
                onNew = { currentTab?.let { dialog = OpDialog.Create(folder = true, parent = it.currentPath) } },
                // Cancel only hides the bar; the items stay on the clipboard (swipe left to see them).
                onCancel = { pasteBarHidden = true },
                onShowAll = { clipOpen = true },
            )
        }
    }
    DragGhost(drag)
    SenderIncomingDialog()
    ClipboardPanel(
        open = clipOpen,
        onOpen = { clipOpen = true },
        onClose = { clipOpen = false },
        clips = clips,
        onClearOne = { i -> clips = clips.filterIndexed { idx, _ -> idx != i } },
        onPasteOne = { i -> clips.getOrNull(i)?.let { pasteInto(listOf(it)) } },
        onClearAll = { clips = emptyList() },
        onPasteAll = { pasteInto(clips) },
    )
    SideMenu(
        open = menuOpen,
        onOpen = { menuOpen = true },
        onClose = { menuOpen = false },
        settings = settings,
        onOpenRecycleBin = {
            menuOpen = false
            openRecycleBin()
        },
        onOpenSettings = {
            menuOpen = false
            openSettings()
        },
        onOpenTheme = {
            menuOpen = false
            openTheme()
        },
        onOpenAnalyzer = {
            menuOpen = false
            openAnalyze()
        },
        onOpenNotes = {
            menuOpen = false
            openNotes()
        },
        onOpenCleaner = {
            menuOpen = false
            openCleaner()
        },
        onOpenPc = {
            menuOpen = false
            openPc()
        },
        onOpenFtp = {
            menuOpen = false
            openFtp()
        },
        onOpenNet = { root, label ->
            menuOpen = false
            openSpecial(root, label)
        },
        onOpenNetInfo = {
            menuOpen = false
            openNetInfo()
        },
        onOpenLogger = {
            menuOpen = false
            openLogger()
        },
        onOpenFolder = { folder ->
            menuOpen = false
            if (File(folder).isDirectory) {
                tabs.open(folder, File(folder).name.ifEmpty { folder })
                openRequest++
            } else {
                toast("That folder is gone")
            }
        },
    )
    }

    if (historyOpen) {
        HistoryDialog(
            entries = settings.history.map { path ->
                val storage = storages.firstOrNull { it.path == path }
                HistoryEntry(
                    path = path,
                    label = when {
                        path == "/" -> "Device"
                        storage != null -> "%s (%.2f GB/%.2f GB)".format(storage.title, storage.usedGb, storage.totalGb)
                        else -> File(path).name.ifEmpty { path }
                    },
                    isStorage = path == "/" || storage != null,
                )
            },
            onOpen = { entry ->
                historyOpen = false
                tabs.open(entry.path, File(entry.path).name.ifEmpty { entry.label })
                openRequest++
            },
            onClear = { settings.clearHistory() },
            onDismiss = { historyOpen = false },
        )
    }

    when (val open = dialog) {
        null -> Unit
        OpDialog.New -> NewDialog(
            onFolder = { dialog = currentTab?.let { OpDialog.Create(true, it.currentPath) } },
            onTextFile = { dialog = currentTab?.let { OpDialog.Create(false, it.currentPath) } },
            onDismiss = { dialog = null },
        )
        is OpDialog.Create -> CreateDialog(
            folder = open.folder,
            onDismiss = { dialog = null },
            onConfirm = { name ->
                val error = FileOps.create(open.parent, name, open.folder)
                if (error == null) {
                    dialog = null
                    refreshTick++
                    toast(if (open.folder) "Folder created" else "File created")
                }
                error
            },
        )
        OpDialog.SaveNote -> CreateDialog(
            folder = false,
            title = "Save as",
            initial = notes.suggestedName,
            hint = if (notes.path == null) "Saved in Documents/Notes" else null,
            onDismiss = { dialog = null },
            onConfirm = { name ->
                val dir = notes.path?.let { File(it).parentFile } ?: File(tabs.localRoot, "Documents/Notes")
                val error = notes.save(dir, name)
                if (error == null) {
                    dialog = null
                    refreshTick++
                    toast("Saved " + File(notes.path ?: name).name)
                }
                error
            },
        )
        is OpDialog.ExtractPassword -> PasswordDialog(
            title = "Password for ${File(open.path).name}",
            onDismiss = { dialog = null },
            onConfirm = { pw ->
                dialog = null
                val zip = File(open.path)
                val dest = ZipOps.freeFolder(zip)
                toast("Extracting…")
                scope.launch {
                    val error = withContext(Dispatchers.IO) { ZipOps.extract(zip, dest, pw) }
                    refreshTick++
                    toast(error ?: "Extracted to ${dest.name}")
                }
            },
        )
        is OpDialog.Zip -> ZipDialog(
            initial = (if (open.paths.size == 1) File(open.paths[0]).nameWithoutExtension else "Archive") + ".zip",
            onDismiss = { dialog = null },
            onConfirm = { raw, pw ->
                val error = FileOps.validateName(raw.trim())
                if (error != null) return@ZipDialog error
                val name = raw.trim().let { if (it.endsWith(".zip", true)) it else "$it.zip" }
                val target = File(File(open.paths[0]).parentFile, name)
                if (target.exists()) return@ZipDialog "That name is already used here"
                dialog = null
                selection.clear()
                toast("Compressing…")
                scope.launch {
                    val result = withContext(Dispatchers.IO) { ZipOps.compress(open.paths, target, pw.ifEmpty { null }) }
                    refreshTick++
                    toast(result ?: "Created $name")
                }
                null
            },
        )
        is OpDialog.Download -> DownloadDialog(
            initialUrl = open.url,
            onDismiss = { dialog = null },
            onStart = { url, rawName ->
                val uri = runCatching { android.net.Uri.parse(url) }.getOrNull()
                if (uri == null || (uri.scheme != "http" && uri.scheme != "https") || uri.host.isNullOrEmpty()) {
                    return@DownloadDialog "Enter an address starting with http:// or https://"
                }
                val fileName = rawName.ifEmpty { android.webkit.URLUtil.guessFileName(url, null, null) }
                if (fileName.contains('/')) return@DownloadDialog "A name can't contain /"
                try {
                    val request = android.app.DownloadManager.Request(uri)
                        .setTitle(fileName)
                        .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, fileName)
                    (context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as android.app.DownloadManager).enqueue(request)
                    dialog = null
                    ActionLog.add(LogKind.RECEIVED, "Downloading $fileName", File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), fileName).path)
                    toast("Downloading $fileName. Progress is in the notifications.")
                    null
                } catch (e: Exception) {
                    "Couldn't start this download"
                }
            },
        )
        is OpDialog.OpenNote -> OpenNoteDialog(
            onYes = {
                dialog = null
                loadNote(open.path)
            },
            onNo = { dialog = null },
        )
        OpDialog.View -> ViewDialog(
            view = settings.viewMode,
            sort = settings.sort,
            onView = settings::updateViewMode,
            onSort = settings::updateSort,
            onDismiss = { dialog = null },
        )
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
                    analyze.prune(open.paths.toSet())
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
            onDismiss = {
                dialog = null
                pendingNext = null
            },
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
