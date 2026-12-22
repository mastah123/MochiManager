package com.mochi.manager.ui.logger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberNew
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ActionLog
import com.mochi.manager.data.LogEntry
import com.mochi.manager.data.LogKind
import com.mochi.manager.ui.theme.LocalMochi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** What you did and what showed up on the phone in the last 30 days, grouped by day. */
@Composable
fun LoggerScreen(
    refreshTick: Int,
    hasAccess: Boolean,
    onOpen: (String) -> Unit,
    onCleared: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var entries by remember { mutableStateOf<List<LogEntry>?>(null) }
    var filter by remember { mutableStateOf<LogKind?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val accent = LocalMochi.current.accent

    LaunchedEffect(refreshTick, reload, hasAccess) {
        entries = withContext(Dispatchers.IO) { if (hasAccess) ActionLog.all(context) else ActionLog.stored() }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("All", filter == null) { filter = null }
                LogKind.entries.forEach { kind -> Chip(kind.label, filter == kind) { filter = kind } }
            }
            TextButton(onClick = { confirm = true }) { Text("Clear All", color = accent) }
        }
        val shown = entries?.filter { filter == null || it.kind == filter }
        when {
            shown == null -> Box(Modifier.fillMaxSize())
            shown.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nothing logged yet", fontSize = 16.sp, color = MaterialTheme.colorScheme.outline)
            }
            else -> {
                val groups = shown.groupBy { dayStart(it.time) }.toList().sortedByDescending { it.first }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                    groups.forEach { (day, list) ->
                        item(key = "h$day") {
                            Text(
                                dayLabel(day),
                                fontSize = 14.sp,
                                color = accent,
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp),
                            )
                        }
                        items(list, key = { "${it.time}${it.kind}${it.title}" }) { entry ->
                            EntryRow(entry, onOpen)
                        }
                    }
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Clear the Logger?") },
            text = { Text("This only clears the list. Your files are not touched.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    ActionLog.clear()
                    reload++
                    onCleared()
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalMochi.current.accent
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(label, fontSize = 14.sp, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun EntryRow(entry: LogEntry, onOpen: (String) -> Unit) {
    val tiles = LocalMochi.current.tiles
    val (icon, tint) = when (entry.kind) {
        LogKind.ACTION -> Icons.Filled.History to tiles[0]
        LogKind.RECEIVED -> Icons.Filled.Download to tiles[2]
        LogKind.NEW -> Icons.Filled.FiberNew to tiles[3]
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = entry.path != null) { entry.path?.let(onOpen) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(tint), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(entry.title, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            entry.path?.let {
                Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.time)),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

private fun dayStart(time: Long): Long = Calendar.getInstance().apply {
    timeInMillis = time
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun dayLabel(day: Long): String {
    val today = dayStart(System.currentTimeMillis())
    return when (day) {
        today -> "Today"
        dayStart(today - 1) -> "Yesterday"
        else -> SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(Date(day))
    }
}
