package com.mochi.manager.ui.ops

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.SortKey
import com.mochi.manager.data.SortOrder
import com.mochi.manager.data.ViewMode
import com.mochi.manager.ui.theme.LocalMochi

/** "New": pick what to create. Only folders and text files for now. */
@Composable
fun NewDialog(onFolder: () -> Unit, onTextFile: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New") },
        text = {
            Column {
                Text("Folder", fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable(onClick = onFolder).padding(vertical = 14.dp))
                Text("Text file", fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable(onClick = onTextFile).padding(vertical = 14.dp))
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Asks for a name; [onConfirm] returns an error to show, or null when it worked. */
@Composable
fun CreateDialog(
    folder: Boolean,
    onConfirm: (String) -> String?,
    onDismiss: () -> Unit,
    title: String? = null,
    initial: String? = null,
    hint: String? = null,
) {
    var name by remember { mutableStateOf(initial ?: if (folder) "New folder" else "New file.txt") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title ?: if (folder) "New folder" else "New text file") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                singleLine = true,
                isError = error != null,
                supportingText = (error ?: hint)?.let { message -> { Text(message) } },
            )
        },
        confirmButton = { TextButton(onClick = { error = onConfirm(name) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** View (nine layouts) and Sort (four keys, up or down). Choosing one applies it. */
@Composable
fun ViewDialog(
    view: ViewMode,
    sort: SortOrder,
    onView: (ViewMode) -> Unit,
    onSort: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = LocalMochi.current.accent
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("View") },
        text = {
            Column {
                ViewMode.entries.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { mode ->
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .then(if (mode == view) Modifier.border(1.dp, accent, RoundedCornerShape(4.dp)) else Modifier)
                                    .clickable { onView(mode); onDismiss() }
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val icon = when {
                                    mode.detail -> Icons.Filled.ViewAgenda
                                    mode.isList -> Icons.Filled.ViewList
                                    else -> Icons.Filled.GridView
                                }
                                val size = when (mode.name.last()) { 'L' -> 30.dp; 'M' -> 24.dp; else -> 18.dp }
                                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(size))
                                }
                                Text(mode.label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Sort", fontSize = 14.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.align(Alignment.CenterHorizontally))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SortKey.entries.forEach { key ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(key.label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            listOf(true, false).forEach { ascending ->
                                val on = sort.key == key && sort.ascending == ascending
                                Box(
                                    Modifier
                                        .padding(top = 6.dp)
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .then(if (on) Modifier.border(1.dp, accent, RoundedCornerShape(4.dp)) else Modifier)
                                        .clickable { onSort(SortOrder(key, ascending)); onDismiss() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(sortIcon(key), contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(22.dp))
                                    Icon(
                                        if (ascending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                        contentDescription = if (ascending) "Ascending" else "Descending",
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

private fun sortIcon(key: SortKey): ImageVector = when (key) {
    SortKey.NAME -> Icons.Filled.SortByAlpha
    SortKey.TYPE -> Icons.Filled.Label
    SortKey.SIZE -> Icons.Filled.PieChart
    SortKey.MODIFIED -> Icons.Filled.AccessTime
}

/** Name and optional password for a new zip. [onConfirm] returns an error to show, or null when it worked. */
@Composable
fun ZipDialog(initial: String, onConfirm: (String, String) -> String?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compress") },
        text = {
            androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    singleLine = true,
                    isError = error != null,
                    label = { Text("Name") },
                    supportingText = error?.let { message -> { Text(message) } },
                )
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it },
                    singleLine = true,
                    label = { Text("Password (optional)") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { error = onConfirm(name, pw) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Asks for the password of a locked archive. */
@Composable
fun PasswordDialog(title: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var pw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = pw,
                onValueChange = { pw = it },
                singleLine = true,
                label = { Text("Password") },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            )
        },
        confirmButton = { TextButton(enabled = pw.isNotEmpty(), onClick = { onConfirm(pw) }) { Text("Extract") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
