package com.mochi.manager.ui.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.exifinterface.media.ExifInterface
import com.mochi.manager.data.ImgFormat
import com.mochi.manager.data.ImgTools
import kotlinx.coroutines.launch
import java.io.File

private val shown = listOf(
    "Camera make" to ExifInterface.TAG_MAKE,
    "Camera model" to ExifInterface.TAG_MODEL,
    "Lens" to ExifInterface.TAG_LENS_MODEL,
    "Taken" to ExifInterface.TAG_DATETIME_ORIGINAL,
    "Exposure" to ExifInterface.TAG_EXPOSURE_TIME,
    "Aperture" to ExifInterface.TAG_F_NUMBER,
    "ISO" to ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
    "Focal length" to ExifInterface.TAG_FOCAL_LENGTH,
    "Flash" to ExifInterface.TAG_FLASH,
    "Software" to ExifInterface.TAG_SOFTWARE,
    "Artist" to ExifInterface.TAG_ARTIST,
    "Copyright" to ExifInterface.TAG_COPYRIGHT,
    "Width" to ExifInterface.TAG_IMAGE_WIDTH,
    "Height" to ExifInterface.TAG_IMAGE_LENGTH,
    "Orientation" to ExifInterface.TAG_ORIENTATION,
)

/** Everything that can identify you or the place. The picture's turn (Orientation) is kept. */
private val wipe = listOf(
    ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_SOFTWARE, ExifInterface.TAG_DATETIME,
    ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME_DIGITIZED, ExifInterface.TAG_ARTIST,
    ExifInterface.TAG_COPYRIGHT, ExifInterface.TAG_IMAGE_DESCRIPTION, ExifInterface.TAG_USER_COMMENT,
    ExifInterface.TAG_MAKER_NOTE, ExifInterface.TAG_LENS_MAKE, ExifInterface.TAG_LENS_MODEL,
    ExifInterface.TAG_LENS_SPECIFICATION, ExifInterface.TAG_LENS_SERIAL_NUMBER, ExifInterface.TAG_BODY_SERIAL_NUMBER,
    ExifInterface.TAG_CAMERA_OWNER_NAME, ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LATITUDE_REF,
    ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_GPS_LONGITUDE_REF, ExifInterface.TAG_GPS_ALTITUDE,
    ExifInterface.TAG_GPS_ALTITUDE_REF, ExifInterface.TAG_GPS_TIMESTAMP, ExifInterface.TAG_GPS_DATESTAMP,
    ExifInterface.TAG_GPS_PROCESSING_METHOD, ExifInterface.TAG_GPS_AREA_INFORMATION, ExifInterface.TAG_GPS_SPEED,
    ExifInterface.TAG_GPS_SPEED_REF, ExifInterface.TAG_GPS_TRACK, ExifInterface.TAG_GPS_TRACK_REF,
    ExifInterface.TAG_GPS_IMG_DIRECTION, ExifInterface.TAG_GPS_IMG_DIRECTION_REF, ExifInterface.TAG_GPS_DEST_LATITUDE,
    ExifInterface.TAG_GPS_DEST_LATITUDE_REF, ExifInterface.TAG_GPS_DEST_LONGITUDE, ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
    ExifInterface.TAG_GPS_MAP_DATUM, ExifInterface.TAG_GPS_STATUS, ExifInterface.TAG_GPS_VERSION_ID,
)

private class Info(val rows: List<Pair<String, String>>, val place: String?)

private fun readInfo(ctx: android.content.Context, uri: Uri): Info? = try {
    ctx.contentResolver.openInputStream(uri)?.use { s ->
        val e = ExifInterface(s)
        val rows = shown.mapNotNull { (label, tag) -> e.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { label to it } }
        val ll = e.latLong
        Info(rows, if (ll != null) "%.5f, %.5f".format(ll[0], ll[1]) else null)
    }
} catch (_: Throwable) {
    null
}

/** Saves a copy of the picture without camera, owner, date and location details. JPG is cleaned losslessly. */
fun cleanCopy(ctx: android.content.Context, u: Uri, dir: File): File {
    val name = ImgTools.nameOf(ctx, u)
    val mime = ctx.contentResolver.getType(u) ?: ""
    val isJpeg = mime == "image/jpeg" || name.lowercase().let { it.endsWith(".jpg") || it.endsWith(".jpeg") }
    if (isJpeg) {
        // Lossless: copy the file, then blank the identifying tags.
        val f = ImgTools.uniqueFile(dir, ImgTools.baseName(name), "jpg")
        ctx.contentResolver.openInputStream(u)!!.use { inp -> f.outputStream().use { inp.copyTo(it) } }
        val e = ExifInterface(f.absolutePath)
        wipe.forEach { e.setAttribute(it, null) }
        e.saveAttributes()
        ImgTools.scan(ctx, f, "image/jpeg")
        return f
    }
    // Other formats: re-save the pixels, which leaves the details behind.
    val bmp = ImgTools.decode(ctx, u)
    try {
        val ext = name.substringAfterLast('.', "").lowercase()
        val fmt = if (mime == "image/png" || ext == "png") ImgFormat.PNG else if (mime == "image/webp" || ext == "webp") ImgFormat.WEBP else ImgFormat.JPG
        return ImgTools.save(ctx, bmp, fmt, 95, dir, ImgTools.baseName(name))
    } finally {
        bmp.recycle()
    }
}

/** See what a picture says about its camera and location, and save a clean copy. */
@Composable
fun ExifScreen(modifier: Modifier = Modifier, initial: List<Uri> = emptyList()) {
    val ctx = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>().apply { addAll(initial) } }
    var current by remember { mutableStateOf<Uri?>(initial.firstOrNull()) }
    var info by remember { mutableStateOf<Info?>(initial.firstOrNull()?.let { readInfo(ctx, it) }) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    if (picking) PathPicker("Choose pictures", pickFolders = false, pickFiles = true, multi = true, extensions = IMAGE_EXT, onDismiss = { picking = false }) { list ->
        list.forEach { val u = Uri.fromFile(File(it)); if (u !in uris) uris.add(u) }
        picking = false
        if (current == null && uris.isNotEmpty()) { current = uris.first(); info = readInfo(ctx, uris.first()) }
    }
    ToolPage(modifier) {
        PickRow("Pictures", if (uris.isEmpty()) null else "${uris.size} chosen", Icons.Filled.Image, enabled = !busy) { picking = true }
        if (uris.isEmpty()) Hint("Pick pictures to see their hidden camera and location details. Tap one to inspect it.")
        if (uris.size > 1) ToolCard("Pictures (tap one to inspect)") {
        uris.toList().forEach { u ->
            Row(
                Modifier.fillMaxWidth().clickable { current = u; info = readInfo(ctx, u) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UriThumb(u)
                Spacer(Modifier.width(10.dp))
                Text(ImgTools.nameOf(ctx, u), Modifier.weight(1f), maxLines = 1, color = if (u == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        }
        TextButton(onClick = { uris.clear(); current = null; info = null; result = "" }, enabled = !busy) { Text("Clear all") }
        }
        val i = info
        if (current != null) ToolCard("Details") {
            if (i == null) Text("No readable details in this picture.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            else {
                if (i.place != null) Text("Contains a location: ${i.place}", color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                else Text("No location stored.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (i.rows.isEmpty()) Text("No other details.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                i.rows.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(v, fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        if (uris.isNotEmpty()) {
            Button(modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = {
                val list = uris.toList()
                busy = true
                result = "Working ..."
                ImgTools.scope.launch {
                    var ok = 0
                    var failed = 0
                    val dir = ImgTools.outDir(sub = "MochiManager/Clean")
                    for (u in list) {
                        try {
                            cleanCopy(ctx, u, dir)
                            ok++
                        } catch (_: Throwable) {
                            failed++
                        }
                    }
                    result = "Saved $ok clean cop${if (ok == 1) "y" else "ies"}" + (if (failed > 0) ", $failed failed" else "") + " in Pictures/MochiManager/Clean"
                    busy = false
                    ImgTools.toast(ctx, "Clean copies saved")
                }
            }) { Text("Remove details from ${uris.size} picture${if (uris.size == 1) "" else "s"} (save copies)") }
            Hint("Your originals are not changed.")
        }
        if (result.isNotEmpty()) ToolCard { Text(result, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
    }
}
