package com.mochi.manager.ui.home

import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Folder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.Category
import com.mochi.manager.data.HomeAction
import com.mochi.manager.data.MediaKind
import com.mochi.manager.data.FileLister
import com.mochi.manager.data.NewFilesGroup
import com.mochi.manager.ui.components.FileThumb
import java.io.File
import com.mochi.manager.data.SampleData
import com.mochi.manager.data.StorageInfo
import com.mochi.manager.ui.theme.LocalMochi

@Composable
fun HomeScreen(
    storages: List<StorageInfo>,
    counts: Map<MediaKind, Int>,
    onOpenStorage: (StorageInfo) -> Unit,
    onOpenCategory: (MediaKind) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onAnalyze: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenCleaner: () -> Unit = {},
    onOpenDownloader: () -> Unit = {},
    onOpenPc: () -> Unit = {},
    onOpenLogger: () -> Unit = {},
    logCount: Int = 0,
    binCount: Int = 0,
    newFiles: List<NewFilesGroup> = emptyList(),
    onOpenFolder: (String) -> Unit = {},
    bookmarks: List<String> = emptyList(),
    onOpenBookmark: (String) -> Unit = {},
    onRemoveBookmark: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Two rows show by default; the arrow reveals the rest.
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showNewFiles by rememberSaveable { mutableStateOf(true) }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
    ) {
        item { HomeHeader(storages, onOpenStorage, onAnalyze) }
        item {
            CategoryGrid(
                expanded = expanded,
                onToggle = { expanded = !expanded },
                counts = counts,
                onOpenCategory = onOpenCategory,
                onOpenRecycleBin = onOpenRecycleBin,
                onOpenNotes = onOpenNotes,
                onOpenCleaner = onOpenCleaner,
                onOpenDownloader = onOpenDownloader,
                onOpenPc = onOpenPc,
                onOpenLogger = onOpenLogger,
                logCount = logCount,
                binCount = binCount,
            )
        }
        if (bookmarks.isNotEmpty()) item { BookmarksCard(bookmarks, onOpenBookmark, onRemoveBookmark) }
        item { NewFilesHeader(visible = showNewFiles, onToggle = { showNewFiles = !showNewFiles }) }
        if (showNewFiles) {
            if (newFiles.isEmpty()) {
                item {
                    Text(
                        "No new files yet",
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
            items(newFiles) { group -> NewFilesGroupRow(group, onClick = { onOpenFolder(group.folder) }) }
        }
    }
}

/** Pinned files and folders. Tap to open, X to remove. */
@Composable
private fun BookmarksCard(paths: List<String>, onOpen: (String) -> Unit, onRemove: (String) -> Unit) {
    val accent = LocalMochi.current.accent
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(vertical = 8.dp),
    ) {
        Text(
            "Bookmarks", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        paths.forEach { p ->
            val f = File(p)
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(p) }.padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (f.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile, null, tint = accent)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name.ifEmpty { p }, fontSize = 14.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                    Text(f.parent ?: "", fontSize = 11.sp, maxLines = 1, color = MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = { onRemove(p) }) { Icon(Icons.Filled.Close, "Remove", tint = MaterialTheme.colorScheme.outline) }
            }
        }
    }
}

@Composable
private fun HomeHeader(storages: List<StorageInfo>, onOpenStorage: (StorageInfo) -> Unit, onAnalyze: () -> Unit) {
    val mochi = LocalMochi.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(mochi.headerStart, mochi.headerEnd)))
            .padding(top = 12.dp, bottom = 20.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            storages.forEach { info ->
                StorageCard(info = info, onClick = { onOpenStorage(info) }, modifier = Modifier.weight(1f))
            }
            if (storages.size == 1) Spacer(Modifier.weight(1f))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Space Analyzer",
                    color = mochi.onHeader,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "more files to clean",
                    color = mochi.onHeader.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.5.dp, mochi.onHeader, RoundedCornerShape(50))
                    .clickable(onClick = onAnalyze)
                    .padding(horizontal = 28.dp, vertical = 10.dp),
            ) {
                Text("Analyze", color = mochi.onHeader, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun StorageCard(info: StorageInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val mochi = LocalMochi.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = mochi.card,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { info.fraction },
                        modifier = Modifier.fillMaxSize(),
                        color = mochi.ring,
                        trackColor = mochi.ringTrack,
                        strokeWidth = 8.dp,
                    )
                    Text(
                        "${info.percent}%",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                info.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                info.summary,
                fontSize = 13.sp,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun CategoryGrid(
    expanded: Boolean,
    onToggle: () -> Unit,
    counts: Map<MediaKind, Int>,
    onOpenCategory: (MediaKind) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenCleaner: () -> Unit = {},
    onOpenDownloader: () -> Unit = {},
    onOpenPc: () -> Unit = {},
    onOpenLogger: () -> Unit = {},
    logCount: Int = 0,
    binCount: Int = 0,
) {
    val rows = SampleData.categories.chunked(4)
    val visibleRows = if (expanded) rows else rows.take(2)
    val tiles = LocalMochi.current.tiles

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        visibleRows.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                row.forEachIndexed { colIndex, category ->
                    val kind = category.kind
                    val badge = if (kind != null) {
                        counts[kind]?.takeIf { it > 0 }?.toString()
                    } else if (category.action == HomeAction.RECYCLE_BIN) {
                        binCount.takeIf { it > 0 }?.toString()
                    } else if (category.action == HomeAction.LOGGER) {
                        logCount.takeIf { it > 0 }?.toString()
                    } else {
                        category.badge
                    }
                    CategoryTile(
                        category = category,
                        badge = badge,
                        tileColor = tiles[(rowIndex * 4 + colIndex) % tiles.size],
                        onClick = {
                            if (kind != null) {
                                onOpenCategory(kind)
                            } else if (category.action == HomeAction.RECYCLE_BIN) {
                                onOpenRecycleBin()
                            } else if (category.action == HomeAction.NOTES) {
                                onOpenNotes()
                            } else if (category.action == HomeAction.CLEANER) {
                                onOpenCleaner()
                            } else if (category.action == HomeAction.DOWNLOADER) {
                                onOpenDownloader()
                            } else if (category.action == HomeAction.VIEW_PC) {
                                onOpenPc()
                            } else if (category.action == HomeAction.LOGGER) {
                                onOpenLogger()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconButton(onClick = onToggle) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Show fewer" else "Show more",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: Category,
    badge: String?,
    tileColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tileColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    category.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
            if (badge != null) {
                CountBadge(
                    text = badge,
                    red = category.badgeRed,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (-8).dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            category.label,
            fontSize = 15.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CountBadge(text: String, red: Boolean, modifier: Modifier = Modifier) {
    val mochi = LocalMochi.current
    val background = if (red) mochi.badgeRed else MaterialTheme.colorScheme.surface
    val foreground = if (red) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(background)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NewFilesHeader(visible: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "New Files",
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        Spacer(Modifier.width(12.dp))
        Icon(
            if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
            contentDescription = if (visible) "Hide new files" else "Show new files",
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onToggle),
        )
    }
}

@Composable
private fun NewFilesGroupRow(group: NewFilesGroup, onClick: () -> Unit) {
    val mochi = LocalMochi.current
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = if (group.highlight) mochi.accent else MaterialTheme.colorScheme.outline
    val timeColor = if (group.highlight) mochi.accent else MaterialTheme.colorScheme.outline
    val tiles = mochi.tiles

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 20.dp),
    ) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight()
                .drawBehind {
                    val x = 5.dp.toPx()
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                    drawCircle(dotColor, radius = 5.dp.toPx(), center = Offset(x, 14.dp.toPx()))
                },
        )
        Column(modifier = Modifier.weight(1f).padding(bottom = 16.dp)) {
            Text(group.time, color = timeColor, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = mochi.card,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clickable(onClick = onClick),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            group.title,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(4) { index ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                val path = group.paths.getOrNull(index)
                                if (path != null) {
                                    FileThumb(path, FileLister.categoryOfName(File(path).name))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
