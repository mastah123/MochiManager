package com.mochi.manager.ui.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ImgFormat
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.launch

private val resizeOptions = listOf(1f to "Original size", 0.75f to "75%", 0.5f to "50%", 0.25f to "25%")

/** Image converter and compressor: change the format, shrink the size, many files at once. */
@Composable
fun ImgConvertScreen(modifier: Modifier = Modifier, initial: List<Uri> = emptyList()) {
    val ctx = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>().apply { addAll(initial) } }
    var format by remember { mutableStateOf(ImgFormat.JPG) }
    var quality by remember { mutableFloatStateOf(80f) }
    var resize by remember { mutableFloatStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
        list.forEach { if (it !in uris) uris.add(it) }
    }

    Column(
        modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch(arrayOf("image/*")) }, enabled = !busy) { Text("Add images") }
            OutlinedButton(onClick = { uris.clear(); result = "" }, enabled = uris.isNotEmpty() && !busy) { Text("Clear") }
        }
        if (uris.isEmpty()) Text("Pick the images to convert or shrink.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        uris.toList().forEach { u ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                UriThumb(u)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(ImgTools.nameOf(ctx, u), maxLines = 1)
                    Text(ImgTools.fmt(ImgTools.sizeOf(ctx, u)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { uris.remove(u) }, enabled = !busy) { Text("Remove") }
            }
        }
        Text("Format", style = MaterialTheme.typography.titleSmall)
        ChipRow(ImgFormat.values().toList(), format, { it.label }, !busy) { format = it }
        if (format != ImgFormat.PNG) {
            Text("Quality: ${quality.toInt()}%  (lower = smaller file)", style = MaterialTheme.typography.titleSmall)
            Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f, enabled = !busy)
        } else {
            Text("PNG keeps full quality, so the file may stay big.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Size", style = MaterialTheme.typography.titleSmall)
        ChipRow(resizeOptions.map { it.first }, resize, { v -> resizeOptions.first { it.first == v }.second }, !busy) { resize = it }
        Button(
            enabled = uris.isNotEmpty() && !busy,
            onClick = {
                val list = uris.toList()
                val fmt = format
                val q = quality.toInt()
                val sc = resize
                busy = true
                result = ""
                ImgTools.scope.launch {
                    var before = 0L
                    var after = 0L
                    var ok = 0
                    var failed = 0
                    val dir = ImgTools.outDir(sub = "MochiManager/Converted")
                    list.forEachIndexed { i, u ->
                        progress = "Working on ${i + 1} of ${list.size} ..."
                        try {
                            val name = ImgTools.nameOf(ctx, u)
                            val bmp = ImgTools.decode(ctx, u, sc)
                            try {
                                val f = ImgTools.save(ctx, bmp, fmt, q, dir, ImgTools.baseName(name))
                                before += maxOf(0L, ImgTools.sizeOf(ctx, u))
                                after += f.length()
                                ok++
                            } finally {
                                bmp.recycle()
                            }
                        } catch (_: Throwable) {
                            failed++
                        }
                    }
                    result = "Done: $ok converted" + (if (failed > 0) ", $failed failed" else "") +
                        "\n${ImgTools.fmt(before)} became ${ImgTools.fmt(after)}\nSaved in Pictures/MochiManager/Converted"
                    progress = ""
                    busy = false
                    ImgTools.toast(ctx, "Converted $ok image${if (ok == 1) "" else "s"}")
                }
            },
        ) { Text(if (busy) "Working ..." else "Convert") }
        if (progress.isNotEmpty()) Text(progress, fontSize = 13.sp)
        if (result.isNotEmpty()) Text(result, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
    }
}
