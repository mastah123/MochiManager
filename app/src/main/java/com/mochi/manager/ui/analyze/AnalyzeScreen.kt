package com.mochi.manager.ui.analyze

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.mochi.manager.ui.components.CheckCircle
import com.mochi.manager.ui.ops.BottomAction
import com.mochi.manager.ui.ops.SelectionState
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AnalyzeResult
import com.mochi.manager.data.Analyzer
import com.mochi.manager.data.FileLister
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.SizeType
import com.mochi.manager.data.SizedFile
import com.mochi.manager.data.StorageInfo
import com.mochi.manager.ui.browser.PermissionCard
import com.mochi.manager.ui.components.FileThumb
import com.mochi.manager.ui.components.FolderIcon
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The cards that have a Details page. */
enum class AnalyzeDetail(val title: String) {
    LARGE("Large Files"),
    RECENT("Recently Created Files"),
    ALL("All Files"),
    APPS("App Associated Folder"),
    TRASH("Recycle Bin Files"),
    REDUNDANT("Redundant Files"),
    DUPLICATE("Duplicate Files"),
}

/** Lives as long as the Analyze tab, so the scan is not repeated when you switch tabs. */
class AnalyzeState {
    /** 0 is Analyze All, then one entry per storage. */
    var scopeIndex by mutableIntStateOf(0)
    var result by mutableStateOf<AnalyzeResult?>(null)
    var scanned by mutableIntStateOf(0)
    var ticks by mutableIntStateOf(0)
    var reveal by mutableStateOf(false)
    var detail by mutableStateOf<AnalyzeDetail?>(null)
    var comparing by mutableStateOf(false)

    /** Drops deleted items (and anything inside deleted folders) from every list. */
    fun prune(paths: Set<String>) {
        val r = result ?: return
        fun gone(p: String) = paths.any { p == it || p.startsWith("$it/") }
        fun List<SizedFile>.kept() = filter { !gone(it.path) }
        fun List<SizedFile>.removed() = filter { gone(it.path) }.sumOf { it.size }
        val groups = r.dupGroups.map { it.kept() }.filter { it.size >= 2 }
        result = r.copy(
            large = r.large.kept(), largeTotal = r.largeTotal - r.large.removed(),
            recent = r.recent.kept(), recentTotal = r.recentTotal - r.recent.removed(),
            topLevel = r.topLevel.kept(), allTotal = r.allTotal - r.topLevel.removed(),
            appFolders = r.appFolders.kept(),
            redundant = r.redundant.kept(), redundantTotal = r.redundantTotal - r.redundant.removed(),
            dupGroups = groups, dupWasted = groups.sumOf { it[0].size * (it.size - 1) },
        )
    }
}

private val checklist = listOf(
    "Large Files",
    "Recently Created Files",
    "All Files",
    "Redundant Files",
    "Duplicate Files",
    "App Associated Folder",
    "Recycle Bin Files",
)

private val orange = Color(0xFFFF5722)
private val typeColors = mapOf(
    SizeType.PICTURE to Color(0xFF29B6F6),
    SizeType.AUDIO to Color(0xFFFF7043),
    SizeType.VIDEO to Color(0xFF546E7A),
    SizeType.APPS to Color(0xFF8BC34A),
    SizeType.DOCUMENT to Color(0xFFFFCA28),
    SizeType.OTHERS to Color(0xFF9FB1C9),
)

@Composable
fun AnalyzeScreen(
    state: AnalyzeState,
    storages: List<StorageInfo>,
    hasAccess: Boolean,
    refreshTick: Int,
    onRequestAccess: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenFolder: (SizedFile) -> Unit,
    onOpenBin: () -> Unit,
    onOpenCleaner: () -> Unit = {},
    active: Boolean,
    tabId: Long,
    selection: SelectionState,
    modifier: Modifier = Modifier,
) {
    val chosen = if (state.scopeIndex == 0) storages else listOfNotNull(storages.getOrNull(state.scopeIndex - 1))
    LaunchedEffect(state.scopeIndex, refreshTick, hasAccess, storages.size) {
        if (!hasAccess) return@LaunchedEffect
        state.result = null
        state.reveal = false
        state.ticks = 0
        state.scanned = 0
        state.comparing = false
        state.detail = null
        val roots = chosen.map { it.path to it.title }
        val found = withContext(Dispatchers.IO) {
            Analyzer.analyze(
                roots,
                isActive = { isActive },
                onProgress = { state.scanned = it },
                onComparing = { state.comparing = true },
            )
        }
        state.result = found
        repeat(checklist.size) {
            delay(250)
            state.ticks++
        }
        delay(250)
        state.reveal = true
    }
    BackHandler(enabled = active && state.detail != null) { state.detail = null }
    // Marks belong to one list, so changing page clears them.
    LaunchedEffect(state.detail) { selection.clear() }

    Column(modifier.fillMaxSize()) {
        val result = state.result
        when {
            !hasAccess -> PermissionCard(onRequestAccess)
            !state.reveal || result == null -> ScanView(state)
            else -> {
                ResultHeader(state, storages)
                val detail = state.detail
                if (detail == null) {
                    Results(state, result, chosen, onOpenFile, onOpenFolder, onOpenBin, onOpenCleaner)
                } else {
                    DetailList(detail, result, tabId, selection, onOpenFile, onOpenFolder, onOpenBin)
                }
            }
        }
    }
}

@Composable
private fun ScanView(state: AnalyzeState) {
    val mochi = LocalMochi.current
    val sweep by rememberInfiniteTransition(label = "scan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(mochi.headerStart, mochi.headerEnd)))
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Analyze All", color = mochi.onHeader, fontSize = 20.sp)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(mochi.onHeader.copy(alpha = 0.18f))
                    drawCircle(mochi.onHeader.copy(alpha = 0.8f), style = Stroke(2.dp.toPx()))
                    val x = size.width * (0.15f + 0.7f * sweep)
                    drawLine(mochi.onHeader.copy(alpha = 0.7f), Offset(x, size.height * 0.08f), Offset(x, size.height * 0.92f), 3.dp.toPx(), StrokeCap.Round)
                }
                Icon(Icons.Filled.SdCard, contentDescription = null, tint = mochi.onHeader, modifier = Modifier.size(96.dp))
            }
        }
        Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
            Text(
                when {
                    state.comparing && state.result == null -> "Comparing files..."
                    state.scanned > 0 && state.result == null -> "Scanned ${state.scanned} files"
                    else -> "/"
                },
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
        checklist.forEachIndexed { index, label ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (index < state.ticks) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF8BC34A)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                } else {
                    CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.outline)
                }
                Text(label, fontSize = 16.sp, modifier = Modifier.padding(start = 18.dp), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ResultHeader(state: AnalyzeState, storages: List<StorageInfo>) {
    var open by remember { mutableStateOf(false) }
    val blue = LocalMochi.current.ring
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        val detail = state.detail
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (detail != null) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = blue,
                    modifier = Modifier.clickable { state.detail = null }.padding(end = 12.dp),
                )
                Text(detail.title, fontSize = 20.sp, color = blue)
            } else {
                Box {
                    Row(Modifier.clickable { open = true }, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (state.scopeIndex == 0) "Analyze All" else storages.getOrNull(state.scopeIndex - 1)?.title ?: "Analyze",
                            fontSize = 20.sp,
                            color = blue,
                        )
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = blue, modifier = Modifier.padding(start = 8.dp))
                    }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        DropdownMenuItem(text = { Text("Analyze All") }, onClick = { open = false; state.scopeIndex = 0 })
                        storages.forEachIndexed { index, info ->
                            DropdownMenuItem(text = { Text(info.title) }, onClick = { open = false; state.scopeIndex = index + 1 })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Results(
    state: AnalyzeState,
    r: AnalyzeResult,
    chosen: List<StorageInfo>,
    onOpenFile: (String) -> Unit,
    onOpenFolder: (SizedFile) -> Unit,
    onOpenBin: () -> Unit,
    onOpenCleaner: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Ring(r, chosen, state.scopeIndex == 0 && chosen.size > 1) }
        if (r.appFolders.isNotEmpty()) item {
            Card("App Associated Folder", null, "List all folders created by your apps. You can manually delete unnecessary content.",
                r.appFolders.take(2), { state.detail = AnalyzeDetail.APPS }, onOpenFile, onOpenFolder, showNote = true, showSize = false)
        }
        if (r.recent.isNotEmpty()) item {
            Card("Recently Created Files", r.recentTotal, null, r.recent.take(2), { state.detail = AnalyzeDetail.RECENT },
                onOpenFile, onOpenFolder, dateAsNote = true)
        }
        item {
            Card("All Files", r.allTotal, "All files are listed according to the amount of space they occupy. You can view details and delete files as needed.",
                r.storageSizes.take(2), { state.detail = AnalyzeDetail.ALL }, onOpenFile, onOpenFolder)
        }
        item { JunkCard(onOpenCleaner) }
        if (r.large.isNotEmpty()) item {
            Card("Large Files", r.largeTotal, null, r.large.take(2), { state.detail = AnalyzeDetail.LARGE }, onOpenFile, onOpenFolder)
        }
        if (r.redundant.isNotEmpty()) item {
            Card("Redundant Files", null, "Temporary files (.tmp), log files (.log), empty files and folders, and old APK installers. Suggest deleting.",
                emptyList(), { state.detail = AnalyzeDetail.REDUNDANT }, onOpenFile, onOpenFolder, countText = "${r.redundant.size} item(s)")
        }
        if (r.dupGroups.isNotEmpty()) item {
            Card("Duplicate Files", r.dupWasted, "Identical files in different directories. You can delete duplicate files to free up space on your device.",
                emptyList(), { state.detail = AnalyzeDetail.DUPLICATE }, onOpenFile, onOpenFolder)
        }
        if (r.trash.isNotEmpty()) item {
            Card("Recycle Bin Files", r.trashTotal, null, r.trash.take(2), { state.detail = AnalyzeDetail.TRASH }, { onOpenBin() }, { onOpenBin() })
        }
    }
}

@Composable
private fun Ring(r: AnalyzeResult, chosen: List<StorageInfo>, all: Boolean) {
    val mochi = LocalMochi.current
    val gib = 1024.0 * 1024.0 * 1024.0
    val capacity = chosen.sumOf { it.totalGb } * gib
    val used = chosen.sumOf { it.usedGb }
    val percent = if (capacity <= 0) 0 else Math.round(used * gib / capacity * 100).toInt()
    val scanTotal = r.typeBytes.values.sum().toDouble()
    val base = if (capacity > 0) capacity else scanTotal
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                        val stroke = Stroke(12.dp.toPx())
                        drawArc(mochi.ringTrack, -90f, 360f, false, style = stroke)
                        var start = -90f
                        SizeType.entries.forEach { type ->
                            val sweep = if (base > 0) (r.typeBytes[type] ?: 0L).toFloat() / base.toFloat() * 360f else 0f
                            if (sweep > 0.5f) {
                                drawArc(typeColors.getValue(type), start, sweep, false, style = stroke)
                                start += sweep
                            }
                        }
                    }
                    Text("$percent%", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    listOf(
                        SizeType.PICTURE to SizeType.DOCUMENT,
                        SizeType.AUDIO to SizeType.APPS,
                        SizeType.VIDEO to SizeType.OTHERS,
                    ).forEach { (a, b) ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            Legend(a, r, Modifier.weight(1f))
                            Legend(b, r, Modifier.weight(1f))
                        }
                    }
                }
            }
            if (all) {
                Text("*contains internal storage and SD card", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun Legend(type: SizeType, r: AnalyzeResult, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(typeColors.getValue(type)))
        Text(
            "${type.label}: ${FileOps.formatSize(r.typeBytes[type] ?: 0L)}",
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun CardShell(content: @Composable () -> Unit) {
    Surface(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
private fun Card(
    title: String,
    total: Long?,
    blurb: String?,
    items: List<SizedFile>,
    onDetails: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenFolder: (SizedFile) -> Unit,
    showNote: Boolean = false,
    showSize: Boolean = true,
    dateAsNote: Boolean = false,
    countText: String? = null,
) {
    CardShell {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            if (total != null) {
                Text(FileOps.formatSize(total), fontSize = 17.sp, color = orange, modifier = Modifier.padding(start = 14.dp))
            }
            if (countText != null) {
                Text(countText, fontSize = 17.sp, color = orange, modifier = Modifier.padding(start = 14.dp))
            }
        }
        if (blurb != null) {
            Text(blurb, fontSize = 14.sp, color = MaterialTheme.colorScheme.outline, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        items.forEach { SizedRow(it, onOpenFile, onOpenFolder, showNote = showNote || it.note != null, showSize = showSize, dateAsNote = dateAsNote) }
        DetailsButton(onDetails)
    }
}

@Composable
private fun DetailsButton(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 12.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val blue = LocalMochi.current.ring
        Text("Details", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = blue)
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = blue, modifier = Modifier.padding(start = 6.dp).size(20.dp))
    }
}

@Composable
private fun JunkCard(onOpen: () -> Unit) {
    CardShell {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(LocalMochi.current.tiles[4]),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            Column(Modifier.padding(start = 16.dp)) {
                Text("Junk Files", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Scan for Ad junk and more junk files", fontSize = 14.sp, color = MaterialTheme.colorScheme.outline)
            }
        }
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(top = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            val blue = LocalMochi.current.ring
            Text("Clean Now", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = blue)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = blue, modifier = Modifier.padding(start = 6.dp).size(20.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SizedRow(
    item: SizedFile,
    onOpenFile: (String) -> Unit,
    onOpenFolder: (SizedFile) -> Unit,
    showNote: Boolean,
    showSize: Boolean,
    dateAsNote: Boolean,
    selecting: Boolean = false,
    marked: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onToggle: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (marked) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f) else Color.Transparent)
            .combinedClickable(
                onClick = {
                    if (selecting && onToggle != null) onToggle()
                    else if (item.isDirectory) onOpenFolder(item)
                    else onOpenFile(item.path)
                },
                onLongClick = onLongClick,
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 56.dp, height = 48.dp), contentAlignment = Alignment.Center) {
            if (item.isDirectory) {
                FolderIcon(Modifier.size(40.dp))
            } else {
                FileThumb(item.path, FileLister.categoryOfName(item.name))
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(item.name, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            val note = when {
                dateAsNote -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.modified))
                showNote -> if (showSize) item.note ?: item.path else item.path
                else -> item.path
            }
            Text(note, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.outline)
        }
        if (showSize) {
            Text(FileOps.formatSize(item.size), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
        } else if (item.note != null) {
            Text(item.note, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
        }
        if (selecting) CheckCircle(selected = marked, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun DetailList(
    detail: AnalyzeDetail,
    r: AnalyzeResult,
    tabId: Long,
    selection: SelectionState,
    onOpenFile: (String) -> Unit,
    onOpenFolder: (SizedFile) -> Unit,
    onOpenBin: () -> Unit,
) {
    val rows: List<SizedFile> = when (detail) {
        AnalyzeDetail.LARGE -> r.large
        AnalyzeDetail.RECENT -> r.recent
        AnalyzeDetail.ALL -> r.topLevel
        AnalyzeDetail.APPS -> r.appFolders
        AnalyzeDetail.TRASH -> r.trash
        AnalyzeDetail.REDUNDANT -> r.redundant
        AnalyzeDetail.DUPLICATE -> r.dupGroups.flatten()
    }
    val total = when (detail) {
        AnalyzeDetail.LARGE -> r.largeTotal
        AnalyzeDetail.RECENT -> r.recentTotal
        AnalyzeDetail.ALL -> r.allTotal
        AnalyzeDetail.APPS -> null
        AnalyzeDetail.TRASH -> r.trashTotal
        AnalyzeDetail.REDUNDANT -> r.redundantTotal
        AnalyzeDetail.DUPLICATE -> r.dupWasted
    }
    val selectable = detail != AnalyzeDetail.TRASH
    LaunchedEffect(rows) { selection.visible = if (selectable) rows.map { it.path } else emptyList() }
    val inTrash = detail == AnalyzeDetail.TRASH
    val mine = selection.tabId == tabId

    val openFile: (String) -> Unit = if (inTrash) ({ _: String -> onOpenBin() }) else onOpenFile
    val openFolder: (SizedFile) -> Unit = if (inTrash) ({ _: SizedFile -> onOpenBin() }) else onOpenFolder

    @Composable
    fun Row1(item: SizedFile) {
        SizedRow(
            item,
            onOpenFile = openFile,
            onOpenFolder = openFolder,
            showNote = true,
            showSize = detail != AnalyzeDetail.APPS,
            dateAsNote = detail == AnalyzeDetail.RECENT,
            selecting = selectable && selection.active,
            marked = mine && item.path in selection.selected,
            onLongClick = if (selectable) ({ selection.toggle(tabId, item.path) }) else null,
            onToggle = if (selectable) ({ selection.toggle(tabId, item.path) }) else null,
        )
    }

    LazyColumn(
        Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            val label = when (detail) {
                AnalyzeDetail.DUPLICATE -> "${r.dupGroups.size} group(s) · ${FileOps.formatSize(total ?: 0L)} can be freed"
                else -> "${rows.size} item(s)" + (total?.let { " · " + FileOps.formatSize(it) } ?: "")
            }
            Text(label, fontSize = 15.sp, color = orange, modifier = Modifier.padding(vertical = 8.dp))
        }
        if (detail == AnalyzeDetail.DUPLICATE) {
            r.dupGroups.forEachIndexed { index, group ->
                item(key = "g$index") {
                    Text(
                        "${group.size} copies · ${FileOps.formatSize(group[0].size)} each",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }
                items(group, key = { it.path }) { Row1(it) }
            }
        } else {
            items(rows, key = { it.path }) { Row1(it) }
        }
    }
}

/** Delete and Show in folder for items marked in an Analyze list. */
@Composable
fun AnalyzeBottomBar(canShow: Boolean, onDelete: () -> Unit, onShow: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(LocalMochi.current.headerEnd)
            .navigationBarsPadding()
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BottomAction(Icons.Filled.Delete, "Delete", true, onDelete)
        BottomAction(Icons.Filled.FolderOpen, "Show in folder", canShow, onShow)
    }
}
