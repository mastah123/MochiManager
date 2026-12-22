package com.mochi.manager.ui.cleaner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.Cleaner
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.JunkGroup
import com.mochi.manager.data.JunkKind
import com.mochi.manager.ui.theme.LocalMochi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the Cleaner tab shows. Lives as long as the app, so closing the tab keeps the result. */
class CleanerState {
    var scanning by mutableStateOf(false)
    var groups by mutableStateOf<List<JunkGroup>?>(null)
    val unchecked = mutableStateListOf<JunkKind>()
    var message by mutableStateOf<String?>(null)
    var cleaning by mutableStateOf(false)

    fun selected(): List<JunkGroup> = groups.orEmpty().filter { it.kind !in unchecked }
}

@Composable
fun CleanerScreen(
    state: CleanerState,
    roots: List<String>,
    hasAccess: Boolean,
    onChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }

    fun scan() {
        state.scanning = true
        state.message = null
        scope.launch {
            val result = withContext(Dispatchers.IO) { Cleaner.scan(roots) { true } }
            state.unchecked.clear()
            state.unchecked.addAll(JunkKind.entries.filter { !it.checkedByDefault })
            state.groups = result
            state.scanning = false
        }
    }

    LaunchedEffect(hasAccess) {
        if (hasAccess && state.groups == null && !state.scanning) scan()
    }

    val accent = LocalMochi.current.accent
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val groups = state.groups
        val picked = state.selected()
        val pickedBytes = picked.sumOf { it.total }
        val pickedCount = picked.sumOf { it.items.size }
        when {
            !hasAccess -> Center("Allow All files access to clean junk.")
            state.scanning || groups == null -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = accent)
                Text("Looking for junk files…", fontSize = 16.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 16.dp))
            }
            else -> {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(LocalMochi.current.tiles[4]),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.CleaningServices, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                    Text(
                        FileOps.formatSize(groups.sumOf { it.total }),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        if (groups.isEmpty()) "No junk found" else "of junk found",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    state.message?.let {
                        Text(it, fontSize = 14.sp, color = accent, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    items(groups, key = { it.kind.name }) { group ->
                        GroupCard(group, group.kind !in state.unchecked) { on ->
                            if (on) state.unchecked.remove(group.kind) else state.unchecked.add(group.kind)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { scan() }) { Text("Scan again") }
                    Button(
                        onClick = { confirm = true },
                        enabled = pickedCount > 0 && !state.cleaning,
                        modifier = Modifier.weight(1f),
                    ) { Text(if (pickedCount > 0) "Clean ${FileOps.formatSize(pickedBytes)}" else "Clean") }
                }
            }
        }
        if (confirm) {
            val count = picked.sumOf { it.items.size }
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("Delete $count item${if (count == 1) "" else "s"}?") },
                text = { Text("They are deleted for good and do not go to the Recycle Bin.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirm = false
                        state.cleaning = true
                        val items = picked.flatMap { it.items }
                        scope.launch {
                            val (n, freed) = withContext(Dispatchers.IO) { Cleaner.delete(items) }
                            state.cleaning = false
                            state.message = "Cleaned $n item${if (n == 1) "" else "s"}, freed ${FileOps.formatSize(freed)}"
                            onChanged()
                            scan()
                        }
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun Center(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 16.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(24.dp))
    }
}

@Composable
private fun GroupCard(group: JunkGroup, checked: Boolean, onChecked: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LocalMochi.current.card)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = onChecked)
            Column(Modifier.weight(1f)) {
                Text(group.kind.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(group.kind.blurb, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
                Text(FileOps.formatSize(group.total), fontSize = 15.sp, color = LocalMochi.current.accent)
                Text("${group.items.size} item${if (group.items.size == 1) "" else "s"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            Icon(
                Icons.Filled.KeyboardArrowDown, null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 4.dp).graphicsLayer { rotationZ = if (open) 180f else 0f },
            )
        }
        if (open) {
            group.items.take(30).forEach { item ->
                Row(Modifier.fillMaxWidth().padding(start = 52.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)) {
                    Text(
                        item.path,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (item.size > 0) Text(FileOps.formatSize(item.size), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (group.items.size > 30) {
                Text("and ${group.items.size - 30} more", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(start = 52.dp, bottom = 8.dp, top = 4.dp))
            }
        }
    }
}
