package com.mochi.manager.ui.tools

import java.io.File
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Two tools in one page: pictures into a PDF, and a PDF into pictures. */
@Composable
fun PdfToolsScreen(modifier: Modifier = Modifier, initial: List<Uri> = emptyList()) {
    var tab by remember { mutableStateOf(0) }
    ToolPage(modifier) {
        if (initial.isEmpty()) ChipRow(listOf(0, 1), tab, { if (it == 0) "Images to PDF" else "PDF to images" }) { tab = it }
        if (tab == 0) ImagesToPdf(initial) else PdfToImages()
    }
}

@Composable
private fun ImagesToPdf(initial: List<Uri>) {
    val ctx = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>().apply { addAll(initial) } }
    var a4 by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    if (picking) PathPicker("Choose pictures", pickFolders = false, pickFiles = true, multi = true, extensions = IMAGE_EXT, onDismiss = { picking = false }) { list ->
        list.forEach { val u = Uri.fromFile(File(it)); if (u !in uris) uris.add(u) }
        picking = false
    }
    PickRow("Pictures", if (uris.isEmpty()) null else "${uris.size} chosen", Icons.Filled.Image, enabled = !busy) { picking = true }
    if (uris.isEmpty()) Hint("Pick pictures. They become pages in the order shown.")
    if (uris.isNotEmpty()) ToolCard("Pages") {
    uris.toList().forEachIndexed { i, u ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${i + 1}", Modifier.width(24.dp))
            UriThumb(u)
            Spacer(Modifier.width(8.dp))
            Text(ImgTools.nameOf(ctx, u), Modifier.weight(1f), maxLines = 1)
            TextButton(onClick = { if (i > 0) { uris.removeAt(i); uris.add(i - 1, u) } }, enabled = i > 0 && !busy) { Text("Up") }
            TextButton(onClick = { if (i < uris.size - 1) { uris.removeAt(i); uris.add(i + 1, u) } }, enabled = i < uris.size - 1 && !busy) { Text("Down") }
            TextButton(onClick = { uris.remove(u) }, enabled = !busy) { Text("X") }
        }
    }
    TextButton(onClick = { uris.clear(); result = "" }, enabled = !busy) { Text("Clear all") }
    }
    ToolCard("Page size") {
    ChipRow(listOf(false, true), a4, { if (it) "A4 with margins" else "Same as the picture" }, !busy) { a4 = it }
    }
    Button(modifier = Modifier.fillMaxWidth(), enabled = uris.isNotEmpty() && !busy, onClick = {
        val list = uris.toList()
        val useA4 = a4
        busy = true
        result = "Working ..."
        ImgTools.scope.launch {
            val doc = PdfDocument()
            var pages = 0
            try {
                list.forEachIndexed { i, u ->
                    val bmp = ImgTools.decode(ctx, u, 1f, 2200)
                    try {
                        val pw = if (useA4) 595 else bmp.width
                        val ph = if (useA4) 842 else bmp.height
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, i + 1).create())
                        val c = page.canvas
                        c.drawColor(Color.WHITE)
                        if (useA4) {
                            val m = 24f
                            val k = minOf((pw - 2 * m) / bmp.width, (ph - 2 * m) / bmp.height)
                            val w = bmp.width * k
                            val h = bmp.height * k
                            c.save()
                            c.translate((pw - w) / 2f, (ph - h) / 2f)
                            c.scale(k, k)
                            c.drawBitmap(bmp, 0f, 0f, null)
                            c.restore()
                        } else {
                            c.drawBitmap(bmp, 0f, 0f, null)
                        }
                        doc.finishPage(page)
                        pages++
                    } finally {
                        bmp.recycle()
                    }
                }
                val dir = ImgTools.outDir(android.os.Environment.DIRECTORY_DOCUMENTS)
                val f = ImgTools.uniqueFile(dir, "Images_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()), "pdf")
                FileOutputStream(f).use { doc.writeTo(it) }
                ImgTools.scan(ctx, f, "application/pdf")
                result = "Saved ${f.name} ($pages pages, ${ImgTools.fmt(f.length())}) in Documents/MochiManager"
            } catch (e: Throwable) {
                result = "Failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                doc.close()
                busy = false
            }
        }
    }) { Text("Create PDF") }
    if (result.isNotEmpty()) ToolCard { Text(result, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
}

@Composable
private fun PdfToImages() {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }
    var pages by remember { mutableStateOf(0) }
    var width by remember { mutableStateOf(1080) }
    var format by remember { mutableStateOf(ImgFormat.PNG) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    if (picking) PathPicker("Choose a PDF", pickFolders = false, pickFiles = true, multi = false, extensions = setOf("pdf"), onDismiss = { picking = false }) { list ->
        picking = false
        val u: Uri? = Uri.fromFile(File(list.first()))
        if (u != null) {
            uri = u
            result = ""
            pages = try {
                ctx.contentResolver.openFileDescriptor(u, "r")?.use { fd -> PdfRenderer(fd).use { it.pageCount } } ?: 0
            } catch (_: Throwable) {
                result = "Can't open this PDF (it may be protected)."
                0
            }
        }
    }
    val u = uri
    PickRow("PDF file", u?.let { "${ImgTools.nameOf(ctx, it)}   $pages page${if (pages == 1) "" else "s"}" }, Icons.Filled.PictureAsPdf, enabled = !busy) { picking = true }
    if (u == null) Hint("Pick a PDF to turn every page into a picture.")
    ToolCard("Sharpness") {
    ChipRow(listOf(1080, 1600, 2400), width, { "$it px wide" }, !busy) { width = it }
    }
    ToolCard("Format") {
    ChipRow(listOf(ImgFormat.PNG, ImgFormat.JPG), format, { it.label }, !busy) { format = it }
    }
    Button(modifier = Modifier.fillMaxWidth(), enabled = u != null && pages > 0 && !busy, onClick = {
        val src = u ?: return@Button
        val w = width
        val fmt = format
        busy = true
        result = "Working ..."
        ImgTools.scope.launch {
            try {
                val base = ImgTools.baseName(ImgTools.nameOf(ctx, src))
                val dir = java.io.File(ImgTools.outDir(sub = "MochiManager/PDF"), base).also { it.mkdirs() }
                var n = 0
                ctx.contentResolver.openFileDescriptor(src, "r")?.use { fd ->
                    PdfRenderer(fd).use { r ->
                        for (i in 0 until r.pageCount) {
                            result = "Page ${i + 1} of ${r.pageCount} ..."
                            r.openPage(i).use { p ->
                                val h = maxOf(1, (w.toFloat() * p.height / p.width).toInt())
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                try {
                                    Canvas(bmp).drawColor(Color.WHITE)
                                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    ImgTools.save(ctx, bmp, fmt, 92, dir, "page-%03d".format(i + 1))
                                    n++
                                } finally {
                                    bmp.recycle()
                                }
                            }
                        }
                    }
                }
                result = "Saved $n pictures in Pictures/MochiManager/PDF/${dir.name}"
            } catch (e: Throwable) {
                result = "Failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }) { Text("Convert pages") }
    if (result.isNotEmpty()) ToolCard { Text(result, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
}
