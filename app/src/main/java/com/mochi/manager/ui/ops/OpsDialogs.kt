package com.mochi.manager.ui.ops

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mochi.manager.data.FileOps
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Items copied or cut, waiting to be pasted. */
data class Clipboard(val paths: List<String>, val cut: Boolean)

/** The pop-up currently open, if any. */
sealed interface OpDialog {
    data class Delete(val paths: List<String>) : OpDialog
    data class Rename(val path: String) : OpDialog
    data class Conflict(
        val names: List<String>,
        val paths: List<String>,
        val dest: String,
        val cut: Boolean,
    ) : OpDialog
    data class Properties(val paths: List<String>) : OpDialog
    /** Asked after items are dropped on a folder. */
    data class Move(val paths: List<String>, val dest: String) : OpDialog
    /** Recycle Bin items (by id) to remove for good. */
    data class DeleteForever(val ids: List<String>) : OpDialog
    data object ClearBin : OpDialog
    data object New : OpDialog
    /** Name prompt for a new folder or text file in [parent]. */
    data class Create(val folder: Boolean, val parent: String) : OpDialog
    data object View : OpDialog
    data object SaveNote : OpDialog
    /** The Note Editor has unsaved changes; ask before loading [path]. */
    data class OpenNote(val path: String) : OpDialog
    /** Name prompt for a new zip made from [paths]. */
    data class Zip(val paths: List<String>) : OpDialog
    /** Password prompt for the archive at [path]. */
    data class ExtractPassword(val path: String) : OpDialog
    /** Address prompt for the Downloader; [url] may come from the clipboard. */
    data class Download(val url: String) : OpDialog
}

private fun itemsText(count: Int) = if (count == 1) "1 item" else "$count items"

@Composable
fun DeleteDialog(count: Int, toBin: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete ${itemsText(count)}?") },
        text = { Text(if (toBin) "They go to the Recycle Bin." else "This can't be undone.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

internal fun itemsLabel(count: Int) = itemsText(count)

@Composable
fun DownloadDialog(initialUrl: String, onStart: (url: String, name: String) -> String?, onDismiss: () -> Unit) {
    var url by remember { mutableStateOf(initialUrl) }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Download") },
        text = {
            androidx.compose.foundation.layout.Column {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; error = null },
                    label = { Text("Web address") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Save as (optional)") },
                    singleLine = true,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text("Saved in the Download folder.", fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = { TextButton(onClick = { error = onStart(url.trim(), name.trim()) }) { Text("Download") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun OpenNoteDialog(onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text("Replace the text in the Note Editor?") },
        text = { Text("The changes you haven't saved will be lost.") },
        confirmButton = { TextButton(onClick = onYes) { Text("Replace") } },
        dismissButton = { TextButton(onClick = onNo) { Text("Cancel") } },
    )
}

@Composable
fun MoveDialog(count: Int, destName: String, onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text("Move ${itemsText(count)} to \"$destName\"?") },
        confirmButton = { TextButton(onClick = onYes) { Text("Yes") } },
        dismissButton = { TextButton(onClick = onNo) { Text("No") } },
    )
}

@Composable
fun RenameDialog(path: String, onConfirm: (String) -> String?, onDismiss: () -> Unit) {
    val original = remember(path) { File(path).name }
    var name by remember(path) { mutableStateOf(original) }
    var error by remember(path) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { message -> { Text(message) } },
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmed = name.trim()
                if (trimmed == original) {
                    onDismiss()
                } else {
                    error = onConfirm(trimmed)
                }
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ConflictDialog(
    names: List<String>,
    onChoose: (FileOps.Conflict) -> Unit,
    onDismiss: () -> Unit,
) {
    val shown = names.take(3).joinToString(", ") + if (names.size > 3) " and ${names.size - 3} more" else ""
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (names.size == 1) "Name already exists" else "${names.size} names already exist") },
        text = {
            Column {
                Text(shown)
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { onChoose(FileOps.Conflict.REPLACE) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Replace") }
                OutlinedButton(
                    onClick = { onChoose(FileOps.Conflict.SKIP) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Skip") }
                OutlinedButton(
                    onClick = { onChoose(FileOps.Conflict.KEEP_BOTH) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Keep both") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun PropertiesDialog(paths: List<String>, onDismiss: () -> Unit) {
    val size by produceState<Pair<Long, Int>?>(null, paths) {
        value = withContext(Dispatchers.IO) { FileOps.measure(paths) }
    }
    val single = paths.singleOrNull()?.let { File(it) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Properties") },
        text = {
            Column {
                Text(if (single != null) "Name: ${single.name}" else "Selected: ${itemsText(paths.size)}")
                single?.parent?.let { Text("Location: $it") }
                val measured = size
                Text(
                    if (measured == null) {
                        "Size: calculating..."
                    } else {
                        "Size: ${FileOps.formatSize(measured.first)} (${measured.second} files)"
                    },
                )
                single?.let {
                    Text("Modified: " + DateFormat.getDateTimeInstance().format(Date(it.lastModified())))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
