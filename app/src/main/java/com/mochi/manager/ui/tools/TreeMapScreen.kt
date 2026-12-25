package com.mochi.manager.ui.tools

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.mochi.manager.data.FolderSizes
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

private class Block(val name: String, val size: Long, val path: String?, val dir: Boolean)
private class Rect(val x: Float, val y: Float, val w: Float, val h: Float)

private val PALETTE = listOf(
    Color(0xFFF8C8DC), Color(0xFFCDE7F0), Color(0xFFD8F0C8), Color(0xFFFFE5B4),
    Color(0xFFE0D0F5), Color(0xFFFFD6CC), Color(0xFFC8F0E4), Color(0xFFF5F0B8),
)
private val INK = Color(0xFF3B3340)

/** Squarified tree map: sizes (biggest first) laid out in a w x h box. Result is in the same order. */
private fun squarify(sizes: List<Double>, w: Float, h: Float): List<Rect> {
    val out = ArrayList<Rect>()
    val total = sizes.sum()
    if (sizes.isEmpty() || total <= 0.0) return out
    val scale = (w * h) / total
    val areas = sizes.map { it * scale }
    var cx = 0f; var cy = 0f; var cw = w; var ch = h
    var i = 0
    while (i < areas.size) {
        val side = min(cw, ch).toDouble()
        var end = i
        var sum = 0.0
        var best = Double.MAX_VALUE
        while (end < areas.size) {
            val ns = sum + areas[end]
            val worst = max(side * side * areas[i] / (ns * ns), ns * ns / (side * side * areas[end]))
            if (end > i && worst > best) break
            best = worst; sum = ns; end++
        }
        if (cw >= ch) {
            val rw = (sum / ch).toFloat()
            var yy = cy
            for (k in i until end) { val rh = (areas[k] / rw).toFloat(); out.add(Rect(cx, yy, rw, rh)); yy += rh }
            cx += rw; cw -= rw
        } else {
            val rh = (sum / cw).toFloat()
            var xx = cx
            for (k in i until end) { val rw = (areas[k] / rh).toFloat(); out.add(Rect(xx, cy, rw, rh)); xx += rw }
            cy += rh; ch -= rh
        }
        i = end
    }
    return out
}

/** Colour blocks sized by how much space each folder or file takes. Tap a folder block to go inside. */
@Composable
fun TreeMapScreen(modifier: Modifier = Modifier) {
    val top = remember { Environment.getExternalStorageDirectory() }
    var dir by remember { mutableStateOf(top) }
    var picking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var blocks by remember { mutableStateOf<List<Block>>(emptyList()) }
    var total by remember { mutableStateOf(0L) }

    LaunchedEffect(dir) {
        busy = true
        blocks = emptyList()
        val list = withContext(Dispatchers.IO) {
            (dir.listFiles()?.toList().orEmpty()).map { k ->
                async { Block(k.name, if (k.isDirectory) FolderSizes.get(k.path, k.lastModified()) else k.length(), k.path, k.isDirectory) }
            }.awaitAll()
        }
        val sorted = list.filter { it.size > 0 }.sortedByDescending { it.size }
        total = sorted.sumOf { it.size }
        val shown = if (sorted.size > 24) sorted.take(23) + Block("${sorted.size - 23} smaller items", sorted.drop(23).sumOf { it.size }, null, false) else sorted
        blocks = shown.sortedByDescending { it.size }
        busy = false
    }

    if (picking) PathPicker("Folder to map", pickFolders = true, pickFiles = false, multi = false, onDismiss = { picking = false }) {
        dir = File(it.first()); picking = false
    }

    ToolPage(modifier) {
        PickRow("Folder", dir.path, Icons.Filled.Folder, enabled = !busy) { picking = true }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(enabled = !busy && dir.path != top.path && dir.parentFile != null, onClick = { dir.parentFile?.let { dir = it } }) { Text("Up") }
            Text(if (busy) "Measuring ..." else "Total ${ImgTools.fmt(total)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
        }
        ToolCard {
            if (busy) Hint("Measuring folders. Big ones take a moment.")
            else if (blocks.isEmpty()) Hint("This folder is empty.")
            else BoxWithConstraints(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(12.dp))) {
                val w = maxWidth.value
                val h = maxHeight.value
                val rects = remember(blocks, w) { squarify(blocks.map { it.size.toDouble() }, w, h) }
                blocks.forEachIndexed { i, b ->
                    val r = rects.getOrNull(i) ?: return@forEachIndexed
                    Box(
                        Modifier.offset(r.x.dp, r.y.dp).size(r.w.dp, r.h.dp).padding(1.dp).clip(RoundedCornerShape(6.dp))
                            .background(PALETTE[i % PALETTE.size])
                            .clickable(enabled = b.dir) { dir = File(b.path!!) }.padding(4.dp),
                    ) {
                        if (r.w > 64 && r.h > 34) Column {
                            Text(b.name, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = INK)
                            Text(ImgTools.fmt(b.size), fontSize = 10.sp, color = INK)
                        }
                    }
                }
            }
        }
        if (!busy && blocks.isNotEmpty()) ToolCard("Biggest here") {
            blocks.take(15).forEachIndexed { i, b ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = b.dir) { dir = File(b.path!!) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(PALETTE[i % PALETTE.size]))
                    Text(b.name + if (b.dir) "/" else "", Modifier.weight(1f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                    Text(ImgTools.fmt(b.size) + "  " + (if (total > 0) (b.size * 100 / total).toString() else "0") + "%", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
        Hint("Bigger block = more space. Tap a folder block to look inside, or Up to go back.")
    }
}
