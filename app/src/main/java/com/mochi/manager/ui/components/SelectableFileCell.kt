package com.mochi.manager.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.ViewMode
import java.text.DateFormat
import java.util.Date
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import com.mochi.manager.data.FolderSizes
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileItem
import com.mochi.manager.ui.browser.FolderOverlays
import com.mochi.manager.ui.ops.DragState
import com.mochi.manager.ui.ops.DropTarget
import com.mochi.manager.ui.ops.dropTarget
import com.mochi.manager.ui.theme.LocalMochi

/**
 * A folder or file in the grid.
 *
 * - Tap: open a folder, or toggle the mark while in select mode.
 * - Long-press an unmarked item: mark it.
 * - Long-press a marked item, then move: drag all marked items.
 * Folders are also drop targets and light up when items hover over them.
 */
@Composable
fun SelectableFileCell(
    item: FileItem,
    tabId: Long,
    selecting: Boolean,
    selected: Boolean,
    drag: DragState,
    markedPaths: () -> List<String>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    view: ViewMode = ViewMode.ICON_L,
) {
    val accent = LocalMochi.current.accent
    val hovered = drag.dragging && drag.hover == DropTarget.Folder(tabId, item.path)
    val highlight = when {
        hovered -> accent.copy(alpha = 0.30f)
        selected -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        else -> Color.Transparent
    }

    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentSelected by rememberUpdatedState(selected)
    val currentClick by rememberUpdatedState(onClick)
    val currentLongClick by rememberUpdatedState(onLongClick)
    val currentMarked by rememberUpdatedState(markedPaths)

    val base = modifier
        .clip(RoundedCornerShape(12.dp))
        .background(highlight)
        .onGloballyPositioned { coords = it }
    val withTarget = if (item.isDirectory) base.dropTarget(drag, DropTarget.Folder(tabId, item.path)) else base

    Column(
        modifier = withTarget
            .pointerInput(Unit) {
                detectTapGestures(onTap = { currentClick() })
            }
            .pointerInput(Unit) {
                var dragActive = false
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        val c = coords
                        if (currentSelected && c != null) {
                            dragActive = true
                            drag.start(currentMarked(), item, c.localToRoot(offset))
                        } else {
                            dragActive = false
                            currentLongClick()
                        }
                    },
                    onDrag = { change, _ ->
                        val c = coords
                        if (dragActive && c != null) drag.move(c.localToRoot(change.position))
                    },
                    onDragEnd = {
                        if (dragActive) drag.finish()
                        dragActive = false
                    },
                    onDragCancel = {
                        if (dragActive) drag.cancel()
                        dragActive = false
                    },
                )
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val iconModifier = Modifier.size(view.iconW.dp, view.iconH.dp)
        if (view.isList) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.isDirectory) {
                    FolderIcon(iconModifier, FolderOverlays.forName(item.name))
                } else {
                    FileThumb(item.path, item.category, iconModifier)
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(
                        item.name,
                        fontSize = view.textSp.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (view.detail) {
                        val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(item.modified))
                        val showSizes = LocalFolderSizes.current
                        val dirSize = produceState<Long?>(null, item.path, item.modified, showSizes) {
                            value = if (item.isDirectory && showSizes) FolderSizes.get(item.path, item.modified) else null
                        }.value
                        Text(
                            if (item.isDirectory) (if (dirSize != null) FileOps.formatSize(dirSize) + "  ·  " + date else date)
                            else FileOps.formatSize(item.size) + "  ·  " + date,
                            fontSize = (view.textSp - 4).sp,
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                if (selecting) CheckCircle(selected = selected)
            }
        } else {
            Box {
                if (item.isDirectory) {
                    FolderIcon(iconModifier, FolderOverlays.forName(item.name))
                } else {
                    FileThumb(item.path, item.category, iconModifier)
                }
                if (selecting) {
                    CheckCircle(
                        selected = selected,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                item.name,
                fontSize = view.textSp.sp,
                lineHeight = (view.textSp + 3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
    }
}

@Composable
internal fun CheckCircle(selected: Boolean, modifier: Modifier = Modifier) {
    val tick = LocalMochi.current.tiles[2]
    val base = modifier
        .size(22.dp)
        .clip(CircleShape)
    if (selected) {
        Box(base.background(tick), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
        }
    } else {
        Box(
            base
                .background(Color.White.copy(alpha = 0.9f))
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}
