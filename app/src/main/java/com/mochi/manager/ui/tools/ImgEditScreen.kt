package com.mochi.manager.ui.tools

import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ImgFormat
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val aspects = listOf("Custom" to 0f, "Original" to -1f, "1:1" to 1f, "4:3" to 4f / 3f, "3:4" to 3f / 4f, "16:9" to 16f / 9f, "9:16" to 9f / 16f)
private const val MIN = 0.08f
private val Blue = Color(0xFF6AA6FF)

/** Scale that keeps a picture turned by [deg] degrees covering its whole original frame. */
private fun cover(deg: Float, w: Int, h: Int): Float {
    val r = Math.toRadians(abs(deg).toDouble())
    return (cos(r) + sin(r) * maxOf(w.toFloat() / h, h.toFloat() / w)).toFloat()
}

private fun straighten(b: Bitmap, deg: Float): Bitmap {
    if (abs(deg) < 0.05f) return b
    val w = b.width
    val h = b.height
    val s = cover(deg, w, h)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = ACanvas(out)
    c.translate(w / 2f, h / 2f)
    c.rotate(deg)
    c.scale(s, s)
    c.translate(-w / 2f, -h / 2f)
    c.drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    return out
}

/** Full-screen photo editor: crop frame with shapes, rotate, mirror, straighten. Done saves a copy. */
@Composable
fun ImgEditScreen(initial: Uri, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var turns by remember { mutableIntStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var angle by remember { mutableFloatStateOf(0f) }
    var aspect by remember { mutableFloatStateOf(0f) } // 0 custom, -1 original, else width / height
    var cl by remember { mutableFloatStateOf(0f) }
    var ct by remember { mutableFloatStateOf(0f) }
    var cr by remember { mutableFloatStateOf(1f) }
    var cb by remember { mutableFloatStateOf(1f) }
    var showAspects by remember { mutableStateOf(false) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var view by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(initial) {
        base = withContext(Dispatchers.IO) { try { ImgTools.decode(ctx, initial, 1f, 1600) } catch (_: Throwable) { null } }
    }
    LaunchedEffect(base, turns, flipH) {
        val b = base
        view = if (b == null) null else withContext(Dispatchers.Default) { ImgTools.transform(b, turns, flipH, false) }
        cl = 0f; ct = 0f; cr = 1f; cb = 1f; aspect = 0f
    }
    val vw = view?.width ?: 1
    val vh = view?.height ?: 1
    val imgRatio = vw.toFloat() / vh
    val lockRatio = when { aspect == 0f -> 0f; aspect < 0f -> imgRatio; else -> aspect }

    fun applyAspect(a: Float) {
        aspect = a
        val lock = if (a == 0f) 0f else if (a < 0f) imgRatio else a
        if (lock <= 0f) { cl = 0f; ct = 0f; cr = 1f; cb = 1f; return }
        val k = lock / imgRatio // wanted (width fraction) / (height fraction)
        var w = 1f
        var h = w / k
        if (h > 1f) { h = 1f; w = h * k }
        cl = (1f - w) / 2f; cr = cl + w; ct = (1f - h) / 2f; cb = ct + h
    }

    fun reset() { turns = 0; flipH = false; angle = 0f; applyAspect(0f) }

    Column(modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val v = view
            if (v == null) {
                Text("Loading ...", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            } else {
                val pad = 14.dp
                val availW = maxWidth - pad * 2
                val availH = maxHeight - pad * 2
                val w = minOf(availW, availH * imgRatio)
                val h = w / imgRatio
                val bmp = remember(v) { v.asImageBitmap() }
                val lock by rememberUpdatedState(lockRatio)
                val s = cover(angle, v.width, v.height)
                Box(Modifier.size(w + pad * 2, h + pad * 2)) {
                    Box(Modifier.padding(pad).size(w, h).clipToBounds()) {
                        Image(
                            bmp, null, Modifier.fillMaxSize().graphicsLayer { rotationZ = angle; scaleX = s; scaleY = s },
                            contentScale = ContentScale.FillBounds,
                        )
                    }
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(v) {
                            val padPx = pad.toPx()
                            var mode = 0 // 1 TL, 2 TR, 3 BL, 4 BR, 5 move, 6 left, 7 right, 8 top, 9 bottom
                            detectDragGestures(
                                onDragStart = { start ->
                                    val p = start - Offset(padPx, padPx)
                                    val fw = size.width - 2 * padPx
                                    val fh = size.height - 2 * padPx
                                    val l = cl * fw; val t = ct * fh; val r = cr * fw; val b = cb * fh
                                    val corners = listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))
                                    val best = corners.withIndex().minByOrNull { (it.value - p).getDistance() }!!
                                    val cornerThr = 52.dp.toPx()
                                    val edgeThr = 30.dp.toPx()
                                    mode = when {
                                        (best.value - p).getDistance() < cornerThr -> best.index + 1
                                        lock <= 0f && abs(p.x - l) < edgeThr && p.y in t..b -> 6
                                        lock <= 0f && abs(p.x - r) < edgeThr && p.y in t..b -> 7
                                        lock <= 0f && abs(p.y - t) < edgeThr && p.x in l..r -> 8
                                        lock <= 0f && abs(p.y - b) < edgeThr && p.x in l..r -> 9
                                        p.x in l..r && p.y in t..b -> 5
                                        else -> 0
                                    }
                                },
                                onDrag = { change, drag ->
                                    change.consume()
                                    val fw = size.width - 2 * padPx
                                    val fh = size.height - 2 * padPx
                                    val dx = drag.x / fw
                                    val dy = drag.y / fh
                                    when (mode) {
                                        5 -> {
                                            val ww = cr - cl; val hh = cb - ct
                                            cl = (cl + dx).coerceIn(0f, 1f - ww); cr = cl + ww
                                            ct = (ct + dy).coerceIn(0f, 1f - hh); cb = ct + hh
                                        }
                                        6 -> cl = (cl + dx).coerceIn(0f, cr - MIN)
                                        7 -> cr = (cr + dx).coerceIn(cl + MIN, 1f)
                                        8 -> ct = (ct + dy).coerceIn(0f, cb - MIN)
                                        9 -> cb = (cb + dy).coerceIn(ct + MIN, 1f)
                                        in 1..4 -> {
                                            val left = mode == 1 || mode == 3
                                            val top = mode == 1 || mode == 2
                                            if (lock <= 0f) {
                                                if (left) cl = (cl + dx).coerceIn(0f, cr - MIN) else cr = (cr + dx).coerceIn(cl + MIN, 1f)
                                                if (top) ct = (ct + dy).coerceIn(0f, cb - MIN) else cb = (cb + dy).coerceIn(ct + MIN, 1f)
                                            } else {
                                                val k = lock / imgRatio
                                                val ax = if (left) cr else cl
                                                val ay = if (top) cb else ct
                                                val room = if (left) ax else 1f - ax
                                                val roomY = if (top) ay else 1f - ay
                                                var nw = ((cr - cl) + (if (left) -dx else dx)).coerceIn(MIN, room)
                                                var nh = nw / k
                                                if (nh > roomY) { nh = roomY; nw = nh * k }
                                                if (nw < MIN) { nw = MIN; nh = nw / k }
                                                if (left) { cl = ax - nw; cr = ax } else { cl = ax; cr = ax + nw }
                                                if (top) { ct = ay - nh; cb = ay } else { ct = ay; cb = ay + nh }
                                            }
                                        }
                                    }
                                },
                            )
                        },
                    ) {
                        val o = pad.toPx()
                        val fw = size.width - 2 * o
                        val fh = size.height - 2 * o
                        val l = o + cl * fw; val t = o + ct * fh; val r = o + cr * fw; val b = o + cb * fh
                        val dim = Color.Black.copy(alpha = 0.55f)
                        drawRect(dim, Offset(o, o), Size(fw, t - o))
                        drawRect(dim, Offset(o, b), Size(fw, o + fh - b))
                        drawRect(dim, Offset(o, t), Size(l - o, b - t))
                        drawRect(dim, Offset(r, t), Size(o + fw - r, b - t))
                        val grid = Color.White.copy(alpha = 0.35f)
                        val gw = 1.dp.toPx()
                        for (i in 1..2) {
                            val x = l + (r - l) * i / 3f
                            val y = t + (b - t) * i / 3f
                            drawLine(grid, Offset(x, t), Offset(x, b), gw)
                            drawLine(grid, Offset(l, y), Offset(r, y), gw)
                        }
                        val thick = 4.dp.toPx()
                        val len = 24.dp.toPx()
                        val white = Color.White
                        fun corner(x: Float, y: Float, sx: Float, sy: Float) {
                            drawLine(white, Offset(x - sx * thick / 2, y), Offset(x + sx * len, y), thick, StrokeCap.Square)
                            drawLine(white, Offset(x, y - sy * thick / 2), Offset(x, y + sy * len), thick, StrokeCap.Square)
                        }
                        corner(l, t, 1f, 1f); corner(r, t, -1f, 1f); corner(l, b, 1f, -1f); corner(r, b, -1f, -1f)
                        val mx = (l + r) / 2f
                        val my = (t + b) / 2f
                        drawLine(white, Offset(mx - len / 2, t), Offset(mx + len / 2, t), thick, StrokeCap.Round)
                        drawLine(white, Offset(mx - len / 2, b), Offset(mx + len / 2, b), thick, StrokeCap.Round)
                        drawLine(white, Offset(l, my - len / 2), Offset(l, my + len / 2), thick, StrokeCap.Round)
                        drawLine(white, Offset(r, my - len / 2), Offset(r, my + len / 2), thick, StrokeCap.Round)
                    }
                }
            }
        }

        if (showAspects) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF2A2A2A)).horizontalScroll(rememberScrollState()).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                aspects.forEach { (label, a) ->
                    val on = a == aspect
                    Text(
                        label,
                        Modifier.clip(RoundedCornerShape(22.dp)).background(if (on) Color.White else Color.Transparent)
                            .clickable { applyAspect(a) }.padding(horizontal = 18.dp, vertical = 12.dp),
                        color = if (on) Color.Black else Color.White.copy(alpha = 0.85f), fontSize = 16.sp,
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ToolButton(Icons.Filled.RotateLeft, "Rotate", false) { turns = (turns + 3) % 4 }
            ToolButton(Icons.Filled.Flip, "Mirror", flipH) { flipH = !flipH }
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(Color(0xFF2A2A2A)).clickable { angle = 0f },
                contentAlignment = Alignment.Center,
            ) { Text("${angle.roundToInt()}°", color = Color.White, fontSize = 18.sp) }
            ToolButton(Icons.Filled.Crop, "Crop", showAspects) { showAspects = !showAspects }
        }
        Canvas(
            Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 8.dp).pointerInput(Unit) {
                val step = 7.dp.toPx()
                detectHorizontalDragGestures { change, dx ->
                    change.consume()
                    angle = (angle - dx / step).coerceIn(-45f, 45f)
                }
            },
        ) {
            val step = 7.dp.toPx()
            val cx = size.width / 2f
            for (a in -45..45) {
                val x = cx + (a - angle) * step
                if (x < 0f || x > size.width) continue
                val tall = a % 5 == 0
                val fade = (1f - abs(x - cx) / cx).coerceIn(0.25f, 1f)
                val hh = if (tall) 22.dp.toPx() else 14.dp.toPx()
                drawLine(Color.White.copy(alpha = (if (tall) 0.7f else 0.4f) * fade), Offset(x, size.height / 2 - hh / 2), Offset(x, size.height / 2 + hh / 2), 1.5.dp.toPx())
            }
            drawLine(Color.White, Offset(cx, size.height / 2 - 18.dp.toPx()), Offset(cx, size.height / 2 + 18.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Cancel", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable(enabled = !busy) { onClose() }.padding(8.dp))
            Icon(Icons.Filled.Refresh, "Reset", tint = Color.White, modifier = Modifier.size(40.dp).clip(CircleShape).clickable { reset() }.padding(6.dp))
            Text(
                if (busy) "Saving ..." else "Done", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(enabled = !busy && view != null) {
                    val l = cl; val t = ct; val r = cr; val b = cb
                    val tn = turns; val fh = flipH; val ang = angle
                    busy = true
                    ImgTools.scope.launch {
                        try {
                            val full = ImgTools.decode(ctx, initial, 1f, 6000)
                            val tr = ImgTools.transform(full, tn, fh, false)
                            val st = straighten(tr, ang)
                            val x = (l * st.width).toInt().coerceIn(0, st.width - 1)
                            val y = (t * st.height).toInt().coerceIn(0, st.height - 1)
                            val cw = ((r - l) * st.width).toInt().coerceIn(1, st.width - x)
                            val ch = ((b - t) * st.height).toInt().coerceIn(1, st.height - y)
                            val out = Bitmap.createBitmap(st, x, y, cw, ch)
                            val name = ImgTools.nameOf(ctx, initial)
                            val fmt = if (name.lowercase().endsWith(".png")) ImgFormat.PNG else ImgFormat.JPG
                            val f = ImgTools.save(ctx, out, fmt, 95, ImgTools.outDir(sub = "MochiManager/Edited"), ImgTools.baseName(name))
                            ImgTools.toast(ctx, "Saved ${f.name} in Pictures/MochiManager/Edited")
                            withContext(Dispatchers.Main) { onClose() }
                        } catch (e: Throwable) {
                            ImgTools.toast(ctx, "Couldn't save: ${e.message ?: e.javaClass.simpleName}")
                        } finally {
                            busy = false
                        }
                    }
                }.padding(8.dp),
            )
        }
    }
}

@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = if (on) Blue else Color.White, modifier = Modifier.size(30.dp))
        Text(label, color = if (on) Blue else Color.White, fontSize = 15.sp)
    }
}
