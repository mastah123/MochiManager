package com.mochi.manager.ui.tools

import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.net.URLDecoder
import java.net.URLEncoder

private class TextAction(val label: String, val run: (String) -> String?)

private val actions = listOf(
    TextAction("UPPERCASE") { it.uppercase() },
    TextAction("lowercase") { it.lowercase() },
    TextAction("Title Case") { t -> t.lowercase().split(" ").joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } } },
    TextAction("Sentence case") { t -> t.lowercase().replace(Regex("(^|[.!?]\\s+)(\\p{L})")) { m -> m.groupValues[1] + m.groupValues[2].uppercase() } },
    TextAction("Trim spaces") { t -> t.lines().joinToString("\n") { it.trim().replace(Regex("[ \\t]+"), " ") } },
    TextAction("Remove empty lines") { t -> t.lines().filter { it.isNotBlank() }.joinToString("\n") },
    TextAction("Remove duplicate lines") { t -> t.lines().distinct().joinToString("\n") },
    TextAction("Sort A to Z") { t -> t.lines().sortedBy { it.lowercase() }.joinToString("\n") },
    TextAction("Sort Z to A") { t -> t.lines().sortedByDescending { it.lowercase() }.joinToString("\n") },
    TextAction("Reverse lines") { t -> t.lines().reversed().joinToString("\n") },
    TextAction("Number lines") { t -> t.lines().mapIndexed { i, l -> "${i + 1}. $l" }.joinToString("\n") },
    TextAction("Base64 encode") { t -> Base64.encodeToString(t.toByteArray(), Base64.NO_WRAP) },
    TextAction("Base64 decode") { t -> try { String(Base64.decode(t.trim(), Base64.DEFAULT)) } catch (_: Exception) { null } },
    TextAction("URL encode") { t -> URLEncoder.encode(t, "UTF-8") },
    TextAction("URL decode") { t -> try { URLDecoder.decode(t, "UTF-8") } catch (_: Exception) { null } },
)

/** A text box with quick clean-up tools. */
@Composable
fun TextToolsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var find by remember { mutableStateOf("") }
    var repl by remember { mutableStateOf("") }
    var undo by remember { mutableStateOf<String?>(null) }

    fun apply(a: TextAction) {
        val r = a.run(text)
        if (r == null) Toast.makeText(ctx, "That text can't be converted", Toast.LENGTH_SHORT).show()
        else { undo = text; text = r }
    }
    val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    val lines = if (text.isEmpty()) 0 else text.lines().size

    ToolPage(modifier) {
        ToolCard("Your text") {
            OutlinedTextField(text, { text = it }, label = { Text("Type or paste here") }, minLines = 6, modifier = Modifier.fillMaxWidth())
            Hint("$words words, ${text.length} characters, $lines lines")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(modifier = Modifier.weight(1f), onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                    if (!t.isNullOrEmpty()) { undo = text; text = t }
                }) { Text("Paste") }
                OutlinedButton(modifier = Modifier.weight(1f), enabled = text.isNotEmpty(), onClick = { copyPlain(ctx, text) }) { Text("Copy") }
                OutlinedButton(modifier = Modifier.weight(1f), enabled = undo != null, onClick = { undo?.let { text = it }; undo = null }) { Text("Undo") }
                OutlinedButton(modifier = Modifier.weight(1f), enabled = text.isNotEmpty(), onClick = { undo = text; text = "" }) { Text("Clear") }
            }
        }
        ToolCard("Change it") {
            actions.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { a ->
                        Button(modifier = Modifier.weight(1f), enabled = text.isNotEmpty(), onClick = { apply(a) }) { Text(a.label, maxLines = 1) }
                    }
                    if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        }
        ToolCard("Find and replace") {
            OutlinedTextField(find, { find = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(repl, { repl = it }, label = { Text("Replace with") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val n = if (find.isEmpty()) 0 else text.split(find).size - 1
            Hint(if (find.isEmpty()) "Type what to look for." else "$n match${if (n == 1) "" else "es"}")
            Button(modifier = Modifier.fillMaxWidth(), enabled = n > 0, onClick = { undo = text; text = text.replace(find, repl) }) { Text("Replace all") }
        }
    }
}
