package com.mochi.manager.ui.windows

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.components.TabPill
import com.mochi.manager.ui.theme.LocalMochi

/** Header while the window list is open: back arrow and "Windows". */
@Composable
fun WindowsTopBar(onBack: () -> Unit) {
    val tint = LocalMochi.current.onHeader
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tint)
        }
        Text("Windows", color = tint, fontSize = 22.sp, modifier = Modifier.padding(start = 12.dp))
    }
}

/** Every open page as a card: tap to switch, X to close. New, Default and Clear All sit at the bottom. */
@Composable
fun WindowsScreen(
    pills: List<TabPill>,
    currentPage: Int,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onNew: () -> Unit,
    onDefault: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mochi = LocalMochi.current
    Column(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(pills, key = { _, pill -> pill.id }) { index, pill ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onSelect(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            pill.icon,
                            contentDescription = null,
                            tint = mochi.ring,
                            modifier = Modifier.size(64.dp),
                        )
                        if (pill.closable) {
                            IconButton(
                                onClick = { onClose(index) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(40.dp),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.outline)
                            }
                        }
                        if (index == currentPage) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(mochi.tiles[2]),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = "Current", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        pill.label,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
            }
        }
        Surface(tonalElevation = 2.dp, border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(60.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onNew, modifier = Modifier.weight(1f)) { Text("New", fontSize = 20.sp) }
                TextButton(onClick = onDefault, modifier = Modifier.weight(1f)) { Text("Default", fontSize = 20.sp) }
                TextButton(onClick = onClearAll, modifier = Modifier.weight(1f)) { Text("Clear All", fontSize = 20.sp) }
            }
        }
    }
}

/** One place in the history list. */
data class HistoryEntry(val path: String, val label: String, val isStorage: Boolean)

/** Places visited lately; tap one to open it in a new tab. */
@Composable
fun HistoryDialog(
    entries: List<HistoryEntry>,
    onOpen: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("History") },
        text = {
            if (entries.isEmpty()) {
                Text("No history yet", color = MaterialTheme.colorScheme.outline)
            } else {
                LazyColumn(Modifier.height(360.dp)) {
                    items(entries, key = { it.path }) { entry ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(entry) }
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (entry.isStorage) Icons.Filled.SdCard else Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                entry.label,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 16.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClear, enabled = entries.isNotEmpty()) { Text("Clear") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
