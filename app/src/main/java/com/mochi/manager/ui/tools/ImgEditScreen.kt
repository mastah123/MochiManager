package com.mochi.manager.ui.tools

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ImgFormat
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val aspects = listOf("Free" to 0f, "1:1" to 1f, "4:3" to 4f / 3f, "3:4" to 3f / 4f, "16:9" to 16f / 9f, "9:16" to 9f / 16f)
private const val MIN = 0.08f

/** Crop, turn and mirror one picture, then save a copy. */
@Composable
fun ImgEditScreen(modifier: Modifier = Modifier, initial: Uri? = null) {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(initial) }
    var turns by remember { mutableIntStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var aspect by remember { mutableFloatStateOf(0f) }
    var cl by remember { mutableFloatStateOf(0f) }
    var ct by remember { mutableFloatStateOf(0f) }
    var cr by remember { mutableFloatStateOf(1f) }
    var cb by remember { mutableFloatStateOf(1f) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var view by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var png by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { uri = u; turns = 0; flipH = false; flipV = false; aspect = 0f; cl = 0f; ct = 0f; cr = 1f; cb = 1f; result = "" }
    }
    LaunchedEffect(uri) {
        val u = uri
        base = if (u == null) null else withContext(Dispatchers.IO) { try { ImgTools.decode(ctx, u, 1f, 1600) } catch (_: Throwable) { null } }
    }
    LaunchedEffect(base, turns, flipH, flipV) {
        val b = base
        view = if (b == null) null else withContext(Dispatchers.Default) { ImgTools.transform(b, turns, flipH, flipV) }
        cl = 0f; ct = 0f; cr = 1f; cb = 1f; aspect = 0f
    }

    val vw = view?.width ?: 1
    val vh = view?.height ?: 1
    val imgRatio = vw.toFloat() / vh

    fun applyAspect(a: Float) {
        aspect = a
        if (a <= 0f) { cl = 0f; ct = 0f; cr = 1f; cb = 1f; return }
        val k = a / imgRatio // wanted (width fraction) / (height fraction)
        var w = 1f
        var h = w / k
        if (h > 1f) { h = 1f; w = h * k }
        cl = (1f - w) / 2f; cr = cl + w; ct = (1f - h) / 2f; cb = ct + h
    }

    Column(
        modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(onClick = { picker.launch(arrayOf("image/*")) }, enabled = !busy) { Text(if (uri == null) "Choose a picture" else "Choose another") }
        val v = view
        if (v == null) {
            Text(if (uri == null) "Crop, rotate and flip one picture. Your original stays as it is; a copy is saved." else "Loading ...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val bmp = remember(v) { v.asImageBitmap() }
            val lock by rememberUpdatedState(aspect)
            val ratio = imgRatio
            Box(Modifier.fillMaxWidth().aspectRatio(ratio)) {
                Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                Canvas(
                    Modifier.fillMaxSize().pointerInput(v) {
                        var mode = 0 // 1 TL, 2 TR, 3 BL, 4 BR, 5 move
                        detectDragGestures(
                            onDragStart = { p ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val thr = 56.dp.toPx()
                                val corners = listOf(Offset(cl * w, ct * h), Offset(cr * w, ct * h), Offset(cl * w, cb * h), Offset(cr * w, cb * h))
                                val best = corners.withIndex().minByOrNull { (it.value - p).getDistance() }!!
                                mode = when {
                                    (best.value - p).getDistance() < thr -> best.index + 1
                                    p.x in cl * w..cr * w && p.y in ct * h..cb * h -> 5
                                    else -> 0
                                }
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val dx = drag.x / w
                                val dy = drag.y / h
                                if (mode == 5) {
                                    val ww = cr - cl
                                    val hh = cb - ct
                                    cl = (cl + dx).coerceIn(0f, 1f - ww); cr = cl + ww
                                    ct = (ct + dy).coerceIn(0f, 1f - hh); cb = ct + hh
                                } else if (mode in 1..4) {
                                    val left = mode == 1 || mode == 3
                                    val top = mode == 1 || mode == 2
                                    if (lock <= 0f) {
                                        if (left) cl = (cl + dx).coerceIn(0f, cr - MIN) else cr = (cr + dx).coerceIn(cl + MIN, 1f)
                                        if (top) ct = (ct + dy).coerceIn(0f, cb - MIN) else cb = (cb + dy).coerceIn(ct + MIN, 1f)
                                    } else {
                                        val k = lock / ratio
                                        val anchorX = if (left) cr else cl
                                        val anchorY = if (top) cb else ct
                                        val room = (if (left) anchorX else 1f - anchorX)
                                        val roomY = (if (top) anchorY else 1f - anchorY)
                                        var nw = ((cr - cl) + (if (left) -dx else dx)).coerceIn(MIN, room)
                                        var nh = nw / k
                                        if (nh > roomY) { nh = roomY; nw = nh * k }
                                        if (nw < MIN) { nw = MIN; nh = nw / k }
                                        if (left) { cl = anchorX - nw; cr = anchorX } else { cl = anchorX; cr = anchorX + nw }
                                        if (top) { ct = anchorY - nh; cb = anchorY } else { ct = anchorY; cb = anchorY + nh }
                                    }
                                }
                            },
                        )
                    },
                ) {
                    val dim = Color.Black.copy(alpha = 0.55f)
                    val l = cl * size.width
                    val t = ct * size.height
                    val r = cr * size.width
                    val b = cb * size.height
                    drawRect(dim, Offset.Zero, Size(size.width, t))
                    drawRect(dim, Offset(0f, b), Size(size.width, size.height - b))
                    drawRect(dim, Offset(0f, t), Size(l, b - t))
                    drawRect(dim, Offset(r, t), Size(size.width - r, b - t))
                    drawRect(Color.White, Offset(l, t), Size(r - l, b - t), style = Stroke(2.dp.toPx()))
                    val hr = 9.dp.toPx()
                    listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { drawCircle(Color.White, hr, it) }
                }
            }
            Text("Drag the corners to crop, or drag inside to move.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Shape", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                aspects.forEach { (label, a) ->
                    if (a == aspect) Button(onClick = { applyAspect(a) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) { Text(label, fontSize = 12.sp) }
                    else OutlinedButton(onClick = { applyAspect(a) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) { Text(label, fontSize = 12.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { turns = (turns + 3) % 4 }) { Text("Turn left") }
                OutlinedButton(onClick = { turns = (turns + 1) % 4 }) { Text("Turn right") }
                OutlinedButton(onClick = { flipH = !flipH }) { Text("Flip") }
                OutlinedButton(onClick = { flipV = !flipV }) { Text("Flip up") }
            }
            Text("Save as", style = MaterialTheme.typography.titleSmall)
            ChipRow(listOf(false, true), png, { if (it) "PNG" else "JPG" }, !busy) { png = it }
            Button(enabled = !busy, onClick = {
                val u = uri ?: return@Button
                val l = cl; val t = ct; val r = cr; val b = cb
                val tn = turns; val fh = flipH; val fv = flipV
                val fmt = if (png) ImgFormat.PNG else ImgFormat.JPG
                busy = true
                result = "Saving ..."
                ImgTools.scope.launch {
                    try {
                        val full = ImgTools.decode(ctx, u, 1f, 6000)
                        val tr = ImgTools.transform(full, tn, fh, fv)
                        val x = (l * tr.width).toInt().coerceIn(0, tr.width - 1)
                        val y = (t * tr.height).toInt().coerceIn(0, tr.height - 1)
                        val w = ((r - l) * tr.width).toInt().coerceIn(1, tr.width - x)
                        val h = ((b - t) * tr.height).toInt().coerceIn(1, tr.height - y)
                        val out = Bitmap.createBitmap(tr, x, y, w, h)
                        val f = ImgTools.save(ctx, out, fmt, 95, ImgTools.outDir(sub = "MochiManager/Edited"), ImgTools.baseName(ImgTools.nameOf(ctx, u)))
                        result = "Saved ${f.name} (${out.width} × ${out.height}) in Pictures/MochiManager/Edited"
                    } catch (e: Throwable) {
                        result = "Failed: ${e.message ?: e.javaClass.simpleName}"
                    } finally {
                        busy = false
                    }
                }
            }) { Text("Save a copy") }
        }
        if (result.isNotEmpty()) Text(result, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
    }
}
