package com.mochi.manager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.ops.DragState
import com.mochi.manager.ui.ops.DropTarget
import com.mochi.manager.ui.ops.dropTarget
import com.mochi.manager.ui.theme.LocalMochi

/** Which 3-dot menu to show: Home's, a folder's (New, View, File Analyzer too), or the short one. */
enum class MoreMenu { HOME, FOLDER, OTHER }

data class TabPill(
    val id: Long,
    val label: String,
    val icon: ImageVector,
    val closable: Boolean,
)

/**
 * Header row: menu, a scrolling bar of pills (fixed Home pill first, then the
 * folder tabs), search and more. Search, menu and more do nothing yet.
 */
@Composable
fun TabTopBar(
    pills: List<TabPill>,
    selectedPage: Int,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    drag: DragState,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    menu: MoreMenu,
    onNew: () -> Unit,
    onRefresh: () -> Unit,
    onView: () -> Unit,
    onWindows: () -> Unit,
    onAnalyzer: () -> Unit,
    onHistory: () -> Unit,
    showHidden: Boolean = false,
    onToggleHidden: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tint = LocalMochi.current.onHeader
    val listState = rememberLazyListState()

    LaunchedEffect(selectedPage, pills.size) {
        if (pills.isNotEmpty()) listState.animateScrollToItem(selectedPage.coerceIn(0, pills.lastIndex))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = tint)
        }
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(pills, key = { _, pill -> pill.id }) { index, pill ->
                PillItem(
                    pill = pill,
                    drag = drag,
                    selected = index == selectedPage,
                    onClick = { onSelect(index) },
                    onClose = { onClose(index) },
                )
            }
        }
        IconButton(onClick = onSearch, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Search, contentDescription = "Search", tint = tint)
        }
        var moreOpen by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { moreOpen = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = tint)
            }
            DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                if (menu == MoreMenu.FOLDER) {
                    DropdownMenuItem(
                        text = { Text("NEW") },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        onClick = { moreOpen = false; onNew() },
                    )
                }
                DropdownMenuItem(
                    text = { Text("REFRESH") },
                    leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                    onClick = { moreOpen = false; onRefresh() },
                )
                if (menu == MoreMenu.FOLDER) {
                    DropdownMenuItem(
                        text = { Text(if (showHidden) "HIDE HIDDEN FILES" else "SHOW HIDDEN FILES") },
                        leadingIcon = {
                            Icon(
                                if (showHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                            )
                        },
                        onClick = { moreOpen = false; onToggleHidden() },
                    )
                    DropdownMenuItem(
                        text = { Text("VIEW") },
                        leadingIcon = { Icon(Icons.Filled.GridView, contentDescription = null) },
                        onClick = { moreOpen = false; onView() },
                    )
                }
                DropdownMenuItem(
                    text = { Text("WINDOWS") },
                    leadingIcon = { Icon(Icons.Filled.Layers, contentDescription = null) },
                    onClick = { moreOpen = false; onWindows() },
                )
                if (menu == MoreMenu.FOLDER) {
                    DropdownMenuItem(
                        text = { Text("FILE ANALYZER") },
                        leadingIcon = { Icon(Icons.Filled.PieChart, contentDescription = null) },
                        onClick = { moreOpen = false; onAnalyzer() },
                    )
                }
                DropdownMenuItem(
                    text = { Text("HISTORY") },
                    leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) },
                    onClick = { moreOpen = false; onHistory() },
                )
            }
        }
    }
}

@Composable
private fun PillItem(
    pill: TabPill,
    drag: DragState,
    selected: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    val tint = LocalMochi.current.onHeader
    val target = DropTarget.Pill(pill.id)
    val hovered = drag.dragging && drag.hover == target
    Row(
        modifier = Modifier
            .dropTarget(drag, target)
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = if (hovered) 0.55f else if (selected) 0.30f else 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(pill.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        if (selected) Spacer(Modifier.width(6.dp))
        if (selected) Text(
            pill.label,
            color = tint.copy(alpha = if (selected) 1f else 0.8f),
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 110.dp),
        )
        if (pill.closable && selected) {
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Filled.Close,
                contentDescription = "Close tab",
                tint = tint.copy(alpha = 0.75f),
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .padding(3.dp),
            )
        }
    }
}
