package com.mochi.manager.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileCategory
import com.mochi.manager.data.FileItem
import com.mochi.manager.data.FileSearch
import com.mochi.manager.ui.components.FileThumb
import com.mochi.manager.ui.components.FolderIcon
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File
import kotlinx.coroutines.delay

/** Replaces the tab bar while searching: back arrow, text box, clear. */
@Composable
fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val tint = LocalMochi.current.onHeader
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search", tint = tint)
        }
        TextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Search all files", color = tint.copy(alpha = 0.6f)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = tint,
                unfocusedTextColor = tint,
                cursorColor = tint,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus),
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = tint)
            }
        }
    }
}

/** Results of a name search over every storage. Tap opens a file, or the folder in a new tab. */
@Composable
fun SearchScreen(
    query: String,
    roots: List<String>,
    hasAccess: Boolean,
    onOpen: (FileItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = remember { mutableStateListOf<FileItem>() }
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(query, hasAccess) {
        results.clear()
        if (query.isBlank() || !hasAccess) {
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(200)
        FileSearch.search(roots, query).collect { results.addAll(it) }
        searching = false
    }
    val grouped = remember(results.size) { group(results.toList()) }
    Column(modifier.fillMaxSize()) {
        if (query.isNotBlank() && hasAccess) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${results.size} found",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f),
                )
                if (searching) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = LocalMochi.current.ring)
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                !hasAccess -> Hint("Allow file access to search")
                query.isBlank() -> Hint("Type to search names on all storage")
                results.isEmpty() && !searching -> Hint("Nothing found")
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    grouped.forEach { (title, group) ->
                        item(key = "h:$title") {
                            Text(
                                "$title · ${group.size}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, top = 14.dp, bottom = 4.dp),
                            )
                        }
                        items(group, key = { it.path }) { item ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpen(item) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(width = 64.dp, height = 54.dp), contentAlignment = Alignment.Center) {
                                    if (item.isDirectory) FolderIcon(Modifier.size(44.dp)) else FileThumb(item.path, item.category)
                                }
                                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    Text(
                                        item.name,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        File(item.path).parent ?: "",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val sections = listOf(
    "Folders" to setOf(FileCategory.FOLDER),
    "Images" to setOf(FileCategory.IMAGE),
    "Videos" to setOf(FileCategory.VIDEO),
    "Music" to setOf(FileCategory.AUDIO),
    "Apps" to setOf(FileCategory.APP),
    "Archives" to setOf(FileCategory.ARCHIVE),
    "Documents" to setOf(FileCategory.TEXT),
    "Other files" to setOf(FileCategory.OTHER),
)

/** Results split into Folders, Images, Videos... in that order; empty groups are left out. */
private fun group(items: List<FileItem>): List<Pair<String, List<FileItem>>> =
    sections.mapNotNull { (title, cats) ->
        items.filter { it.category in cats }.takeIf { it.isNotEmpty() }?.let { title to it }
    }

@Composable
private fun Hint(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.outline, fontSize = 16.sp)
    }
}
