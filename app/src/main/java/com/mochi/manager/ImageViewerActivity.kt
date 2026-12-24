package com.mochi.manager

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AColor
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.mochi.manager.data.AppSettings
import com.mochi.manager.data.FileOpener
import com.mochi.manager.data.FileOps
import com.mochi.manager.data.ImgTools
import com.mochi.manager.data.StorageRoots
import com.mochi.manager.data.Trash
import com.mochi.manager.stitch.StitchHub
import com.mochi.manager.stitch.StitchMedia
import com.mochi.manager.ui.theme.MochiManagerTheme
import com.mochi.manager.ui.tools.ExifScreen
import com.mochi.manager.ui.tools.ImgConvertScreen
import com.mochi.manager.ui.tools.ImgEditScreen
import com.mochi.manager.ui.tools.PathPicker
import com.mochi.manager.ui.tools.PdfToolsScreen
import com.mochi.manager.ui.tools.Tinted
import com.mochi.manager.ui.tools.cleanCopy
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Plain image viewer: name on top, swipe through the folder, pinch and double-tap to zoom. */
class ImageViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        val path = intent.getStringExtra("path") ?: run { finish(); return }
        val files = File(path).parentFile?.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in ViewerKinds.imageExt }
            ?.map { it.path }
            ?.sortedBy { File(it).name.lowercase() }
            ?.takeIf { path in it } ?: listOf(path)
        val settings = AppSettings(this)
        setContent {
            MochiManagerTheme(darkTheme = settings.darkFor(isSystemInDarkTheme()), accent = settings.accent, theme = settings.currentTheme, custom = settings.currentDef) {
                ImageScreen(files, files.indexOf(path), settings) { finish() }
            }
        }
    }
}

private fun loadBitmap(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) sample *= 2
    val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    val degrees = try {
        when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } catch (_: Exception) {
        0f
    }
    if (degrees == 0f) return bmp
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees) }, true)
}

@Composable
private fun ImageScreen(initial: List<String>, start: Int, settings: AppSettings, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val files = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    val pager = rememberPagerState(initialPage = start.coerceAtLeast(0)) { files.size }
    var bar by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<Pair<String, String>?>(null) } // (tool, path)
    var dialog by remember { mutableStateOf<String?>(null) } // rename, delete, copy, move
    var newName by remember { mutableStateOf("") }
    val current = files.getOrNull(pager.currentPage)

    fun toast(t: String) = Toast.makeText(ctx, t, Toast.LENGTH_SHORT).show()
    BackHandler(enabled = panel != null) { panel = null }
    LaunchedEffect(files.size) { if (files.isEmpty()) onClose() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed) { page ->
            files.getOrNull(page)?.let { f ->
                ZoomableImage(path = f, active = pager.currentPage == page, onZoomed = { zoomed = it }, onTap = { bar = !bar })
            }
        }
        if (bar && current != null) {
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.45f)).statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
                Text(File(current).name, color = Color.White, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f))
                    .navigationBarsPadding().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ViewerAction(Icons.Filled.Share, "Share") {
                    try {
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(current))
                        val send = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uri).setType("image/*")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        ctx.startActivity(Intent.createChooser(send, null))
                    } catch (_: Exception) { toast("Couldn't share this picture") }
                }
                ViewerAction(Icons.Filled.Edit, "Edit") { panel = "edit" to current }
                ViewerAction(Icons.Filled.Delete, "Delete") { dialog = "delete" }
                ViewerAction(Icons.Filled.Info, "Details") { panel = "details" to current }
                Box {
                    ViewerAction(Icons.Filled.MoreVert, "More") { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        @Composable fun item(label: String, onClick: () -> Unit) =
                            DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; onClick() })
                        item("Rename") { newName = File(current).name; dialog = "rename" }
                        item("Convert / compress") { panel = "convert" to current }
                        item("Convert to PDF") { panel = "pdf" to current }
                        item("Copy to folder") { dialog = "copy" }
                        item("Move to folder") { dialog = "move" }
                        item("Remove location and camera info") {
                            scope.launch {
                                val r = withContext(Dispatchers.IO) {
                                    try { cleanCopy(ctx, Uri.fromFile(File(current)), ImgTools.outDir(sub = "MochiManager/Clean")) } catch (_: Throwable) { null }
                                }
                                toast(if (r != null) "Clean copy saved in Pictures/MochiManager/Clean" else "Couldn't make a clean copy")
                            }
                        }
                        item("Open with another app") { FileOpener.open(ctx, current, chooser = true) }
                        item("Add to Photo Stitch") {
                            scope.launch {
                                val si = withContext(Dispatchers.IO) { StitchMedia.forPath(ctx, current) }
                                if (StitchHub.selected.none { s -> s.id == si.id }) StitchHub.selected.add(si)
                                toast("Added to Photo Stitch (${StitchHub.selected.size} selected)")
                            }
                        }
                    }
                }
            }
        }
        panel?.let { (kind, path) -> ToolPanel(kind, path) { panel = null } }
    }

    val cur = current
    if (cur != null) when (dialog) {
        "delete" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Delete this picture?") },
            text = { Text(if (settings.recycleBin) "It goes to the Recycle Bin for 30 days." else "It is deleted for good.") },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    val toBin = settings.recycleBin
                    scope.launch {
                        val r = withContext(Dispatchers.IO) {
                            val roots = (listOf(Environment.getExternalStorageDirectory().path) + StorageRoots.detect(ctx).map { it.path }).distinct()
                            if (toBin) Trash.moveToTrash(listOf(cur), roots) else FileOps.delete(listOf(cur))
                        }
                        if (r.done > 0) { files.remove(cur); toast(if (toBin) "Moved to Recycle Bin" else "Deleted") } else toast("Couldn't delete")
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } },
        )
        "rename" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(newName, { newName = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val src = File(cur)
                    val n = newName.trim()
                    val dest = File(src.parentFile, n)
                    when {
                        n.isEmpty() || n.contains('/') -> toast("That name isn't allowed")
                        n == src.name -> dialog = null
                        dest.exists() -> toast("That name is already used")
                        src.renameTo(dest) -> {
                            files[files.indexOf(cur)] = dest.path
                            ImgTools.scan(ctx, dest, null)
                            ImgTools.scan(ctx, src, null)
                            dialog = null
                        }
                        else -> toast("Couldn't rename")
                    }
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } },
        )
        "copy", "move" -> {
            val move = dialog == "move"
            PathPicker(if (move) "Move to which folder?" else "Copy to which folder?", pickFolders = true, pickFiles = false, multi = false,
                onDismiss = { dialog = null }) { picked ->
                dialog = null
                scope.launch {
                    val r = withContext(Dispatchers.IO) { FileOps.paste(listOf(cur), picked.first(), move, FileOps.Conflict.KEEP_BOTH) }
                    if (r.done > 0) {
                        if (move) files.remove(cur)
                        toast(if (move) "Moved" else "Copied")
                    } else toast("Couldn't ${if (move) "move" else "copy"} it")
                }
            }
        }
    }
}

@Composable
private fun ViewerAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = Color.White)
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

/** An image tool shown over the viewer for the current picture. */
@Composable
private fun ToolPanel(kind: String, path: String, onBack: () -> Unit) {
    val uri = remember(path) { Uri.fromFile(File(path)) }
    val title = when (kind) { "edit" -> "Edit"; "details" -> "Details"; "convert" -> "Convert / compress"; else -> "Convert to PDF" }
    if (kind == "edit") {
        Surface(Modifier.fillMaxSize(), color = Color.Black) { ImgEditScreen(initial = uri, onClose = onBack) }
        return
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground) }
                Text(title, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
            }
            Box(Modifier.weight(1f)) {
                Tinted {
                    when (kind) {
                        "details" -> ExifScreen(initial = listOf(uri))
                        "convert" -> ImgConvertScreen(initial = listOf(uri))
                        else -> PdfToolsScreen(initial = listOf(uri))
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(path: String, active: Boolean, onZoomed: (Boolean) -> Unit, onTap: () -> Unit) {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(path) { mutableStateOf(false) }
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offX by remember(path) { mutableFloatStateOf(0f) }
    var offY by remember(path) { mutableFloatStateOf(0f) }
    LaunchedEffect(path) {
        val b = withContext(Dispatchers.IO) { try { loadBitmap(path) } catch (_: Throwable) { null } }
        bitmap = b
        failed = b == null
    }
    LaunchedEffect(active) { if (!active) { scale = 1f; offX = 0f; offY = 0f } }
    LaunchedEffect(scale, active) { if (active) onZoomed(scale > 1.01f) }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(path) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (scale > 1.01f) { scale = 1f; offX = 0f; offY = 0f } else scale = 2.5f
                    },
                )
            }
            .pointerInput(path) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (zoom != 1f || scale > 1.01f) {
                            scale = (scale * zoom).coerceIn(1f, 6f)
                            if (scale > 1.01f) {
                                val maxX = size.width * (scale - 1f) / 2f
                                val maxY = size.height * (scale - 1f) / 2f
                                offX = (offX + pan.x).coerceIn(-maxX, maxX)
                                offY = (offY + pan.y).coerceIn(-maxY, maxY)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else {
                                offX = 0f; offY = 0f
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(
                b.asImageBitmap(), null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale; scaleY = scale; translationX = offX; translationY = offY
                },
            )
        } else if (failed) {
            Text("Can't show this image", color = Color.White, fontSize = 15.sp)
        }
    }
}
