package com.mochi.manager.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File

/** The text being edited, with its own undo and redo. Lives as long as the app, so closing the tab keeps the text. */
class NoteState {
    var value by mutableStateOf(TextFieldValue(""))
        private set
    val undoStack = mutableStateListOf<TextFieldValue>()
    val redoStack = mutableStateListOf<TextFieldValue>()
    var editing by mutableStateOf(false)
    var dirty by mutableStateOf(false)
    var name by mutableStateOf("Untitled 1")
    var path by mutableStateOf<String?>(null)
        private set
    /** Symbols show one row above the keyboard; the arrow opens all four. */
    var symbolsOpen by mutableStateOf(false)
    private var lastPush = 0L

    /** What the Save box starts with. */
    val suggestedName: String get() = path?.let { File(it).name } ?: "$name.txt"

    fun change(new: TextFieldValue) {
        if (new.text != value.text) {
            val now = System.currentTimeMillis()
            // Typing in one burst is one undo step.
            if (undoStack.isEmpty() || now - lastPush > 700) {
                undoStack.add(value)
                if (undoStack.size > 200) undoStack.removeAt(0)
                lastPush = now
            }
            redoStack.clear()
            dirty = true
        }
        value = new
    }

    fun insert(text: String) {
        val sel = value.selection
        val updated = value.text.replaceRange(sel.min, sel.max, text)
        lastPush = 0L
        change(TextFieldValue(updated, TextRange(sel.min + text.length)))
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(value)
        value = undoStack.removeAt(undoStack.lastIndex)
        lastPush = 0L
        dirty = true
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(value)
        value = redoStack.removeAt(redoStack.lastIndex)
        lastPush = 0L
        dirty = true
    }

    fun selectAll() {
        value = value.copy(selection = TextRange(0, value.text.length))
    }

    fun clearAll() {
        lastPush = 0L
        change(TextFieldValue(""))
    }

    /** Puts the contents of [file] into the editor (read-only until Edit is tapped). Returns an error, or null. */
    fun load(file: File): String? {
        return try {
            val text = file.readText(Charsets.UTF_8)
            value = TextFieldValue(text)
            undoStack.clear()
            redoStack.clear()
            path = file.path
            name = file.nameWithoutExtension
            dirty = false
            editing = false
            lastPush = 0L
            null
        } catch (e: Exception) {
            "Couldn't open this file"
        }
    }

    /** Keeps unsaved text on disk so it survives closing the app. Call from a background thread. */
    fun writeDraft(dir: File, text: String, name: String, path: String?, dirty: Boolean) {
        val body = File(dir, "note_draft.txt")
        val meta = File(dir, "note_draft.meta")
        try {
            if (dirty) {
                body.writeText(text, Charsets.UTF_8)
                meta.writeText(name + "\n" + (path ?: ""), Charsets.UTF_8)
            } else {
                body.delete()
                meta.delete()
            }
        } catch (_: Exception) {
        }
    }

    /** Brings back text that was not saved when the app closed. */
    fun restoreDraft(dir: File) {
        val body = File(dir, "note_draft.txt")
        val meta = File(dir, "note_draft.meta")
        if (!body.isFile) return
        try {
            val lines = if (meta.isFile) meta.readText(Charsets.UTF_8).split("\n") else emptyList()
            value = TextFieldValue(body.readText(Charsets.UTF_8))
            name = lines.getOrNull(0)?.ifEmpty { null } ?: "Untitled 1"
            path = lines.getOrNull(1)?.ifEmpty { null }
            dirty = true
            editing = false
        } catch (_: Exception) {
        }
    }

    /** Writes the note into [dir] as [rawName]. Returns an error message, or null when saved. */
    fun save(dir: File, rawName: String): String? {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return "Enter a name"
        if (trimmed.contains('/')) return "A name can't contain /"
        val fileName = if (trimmed.contains('.')) trimmed else "$trimmed.txt"
        val target = File(dir, fileName)
        if (target.exists() && target.path != path) return "That name is already used here"
        return try {
            dir.mkdirs()
            target.writeText(value.text, Charsets.UTF_8)
            path = target.path
            name = target.nameWithoutExtension
            dirty = false
            null
        } catch (e: Exception) {
            "Couldn't save here"
        }
    }
}

private val symbolRows = listOf(
    listOf("{", "}", "<", ">", ",", ";", "'", "\""),
    listOf("(", ")", "/", "\\", "%", "[", "]", "|"),
    listOf("#", "=", "$", ":", "&", "?", "!", "@"),
    listOf("^", "+", "*", "-", "_", "`", "\\t", "\\n"),
)

private val editorStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 16.sp)

@Composable
fun NoteEditorScreen(
    state: NoteState,
    active: Boolean,
    onSave: () -> Unit,
    wrap: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    // The keyboard only comes up while Edit is on.
    LaunchedEffect(state.editing, active) {
        if (state.editing && active) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }
    BackHandler(enabled = active && state.editing) { state.editing = false }

    Column(modifier.fillMaxSize().imePadding()) {
        Toolbar(state, onSave)
        Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            Editor(state, focus, wrap)
        }
        if (state.editing) SymbolPanel(state)
        else Box(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun Toolbar(state: NoteState, onSave: () -> Unit) {
    val mochi = LocalMochi.current
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().background(mochi.headerEnd)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolButton(Icons.Filled.Edit, "Edit", true, state.editing) { state.editing = !state.editing }
            ToolButton(Icons.AutoMirrored.Filled.Undo, "Undo", state.undoStack.isNotEmpty(), false) { state.undo() }
            ToolButton(Icons.AutoMirrored.Filled.Redo, "Redo", state.redoStack.isNotEmpty(), false) { state.redo() }
            ToolButton(Icons.Filled.Save, "Save", true, false, onSave)
            Box {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { menu = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = mochi.onHeader) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Select all") }, onClick = { menu = false; state.selectAll() })
                    DropdownMenuItem(text = { Text("Clear") }, onClick = { menu = false; state.clearAll() })
                }
            }
        }
        Text(
            (if (state.dirty) "*" else "") + state.name + "  |  UTF-8  Text",
            color = mochi.onHeader.copy(alpha = 0.7f),
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, enabled: Boolean, on: Boolean, onClick: () -> Unit) {
    val tint = LocalMochi.current.onHeader.copy(alpha = if (enabled) 1f else 0.4f)
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) Color(0xFF4CD964) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = if (on) Color.White else tint, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 11.sp, color = if (on) Color.White else tint)
    }
}

@Composable
private fun Editor(state: NoteState, focus: FocusRequester, wrap: Boolean) {
    val gutterColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val digits = (state.value.text.count { it == '\n' } + 1).toString().length
    val gutterWidth = if (wrap) 0.dp else (digits * 8 + 14).dp
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minHeight = maxHeight
        val minTextWidth = maxWidth - gutterWidth
        val lines = state.value.text.count { it == '\n' } + 1
        // Only Edit mode takes taps, so tapping a note you are just reading can't scroll it sideways.
        val field: @Composable (Modifier) -> Unit = { extra ->
            BasicTextField(
                value = state.value,
                onValueChange = state::change,
                enabled = state.editing,
                readOnly = !state.editing,
                textStyle = editorStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                modifier = extra
                    .padding(start = 8.dp, top = 4.dp, end = 16.dp)
                    .focusRequester(focus),
            )
        }
        Row(
            Modifier
                .fillMaxSize()
                .verticalScroll(vScroll)
                .heightIn(min = minHeight)
                .drawBehind { if (!wrap) drawRect(gutterColor, size = Size(gutterWidth.toPx(), size.height)) },
        ) {
            if (wrap) {
                field(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minHeight),
                )
            } else {
                Text(
                    (1..lines).joinToString("\n"),
                    style = editorStyle,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.width(gutterWidth).padding(start = 8.dp, top = 4.dp),
                )
                Box(Modifier.horizontalScroll(hScroll)) {
                    field(Modifier.defaultMinSize(minWidth = minTextWidth, minHeight = minHeight))
                }
            }
        }
    }
}

@Composable
private fun SymbolPanel(state: NoteState) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(26.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (state.symbolsOpen) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Symbols",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(end = 16.dp).clickable { state.symbolsOpen = !state.symbolsOpen },
                )
            }
            (if (state.symbolsOpen) symbolRows else symbolRows.take(1)).let { shown ->
                shown.forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { symbol ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clickable {
                                        state.insert(
                                            when (symbol) {
                                                "\\t" -> "\t"
                                                "\\n" -> "\n"
                                                else -> symbol
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) { Text(symbol, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)) }
                        }
                    }
                }
            }
        }
    }
}
