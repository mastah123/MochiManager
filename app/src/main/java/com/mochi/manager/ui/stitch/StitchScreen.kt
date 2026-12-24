package com.mochi.manager.ui.stitch

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mochi.manager.stitch.Exporter
import com.mochi.manager.stitch.StitchCrop
import com.mochi.manager.stitch.StitchHub
import com.mochi.manager.stitch.StitchItem
import com.mochi.manager.stitch.StitchMode
import com.mochi.manager.stitch.StitchSort
import com.mochi.manager.stitch.StitchTab

// Preview zoom: smaller values show more of the stitch at once.
private const val VERTICAL_ZOOM = 0.65f
private val HORIZONTAL_HEIGHT = 240.dp

/** Stitch: pick screenshots or photos, join them into one long image, crop, and save. */
@Composable
fun StitchScreen(active: Boolean, hasAccess: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    LaunchedEffect(hasAccess, StitchHub.tab, active) { if (hasAccess && active) StitchHub.load(ctx) }
    LaunchedEffect(StitchHub.message) {
        StitchHub.message?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); StitchHub.message = null }
    }
    BackHandler(enabled = active && StitchHub.mode != null && !StitchHub.showSave) { StitchHub.closeEditor() }
    Box(modifier.fillMaxSize()) {
        when {
            !hasAccess -> Text("Allow All files access first.", Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.onSurfaceVariant)
            StitchHub.mode == null -> PickerPage()
            else -> EditorPage()
        }
        if (StitchHub.showSave) SaveDialog()
    }
}

@Composable
private fun PickerPage() {
    val items = remember(StitchHub.images, StitchHub.sort) { StitchHub.sortedImages() }
    Column(Modifier.fillMaxSize()) {
        PickerHeader()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (items.isEmpty()) {
                Text(
                    if (StitchHub.loaded) "No images found" else "Loading ...",
                    Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(3),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 104.dp),
                verticalItemSpacing = 10.dp,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items, key = { it.id }, contentType = { "image" }) { item ->
                    Tile(item, StitchHub.selected.indexOfFirst { it.id == item.id }) { StitchHub.toggle(item) }
                }
            }
            PickerBottomBar(Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun PickerHeader() {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        HeaderTab("Screenshots", StitchHub.tab == StitchTab.SCREENSHOTS) { StitchHub.tab = StitchTab.SCREENSHOTS }
        HeaderTab("All photos", StitchHub.tab == StitchTab.ALL) { StitchHub.tab = StitchTab.ALL }
        Spacer(Modifier.weight(1f))
        if (StitchHub.selected.isNotEmpty()) {
            TextButton(onClick = { StitchHub.selected.clear(); StitchHub.crops.clear() }) { Text("Clear (${StitchHub.selected.size})") }
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                StitchSort.values().forEach { s ->
                    DropdownMenuItem(
                        text = { Text(s.label) },
                        onClick = { StitchHub.sort = s; menu = false },
                        trailingIcon = { if (StitchHub.sort == s) Icon(Icons.Filled.Check, contentDescription = "Selected") },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Tile(item: StitchItem, index: Int, onClick: () -> Unit) {
    val selected = index >= 0
    val shape = RoundedCornerShape(12.dp)
    val bmp = rememberStitchBitmap(item, 400)
    Box(
        Modifier.fillMaxWidth().aspectRatio(item.ratio)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                if (selected) 4.dp else 1.5.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape,
            )
            .clickable(onClick = onClick),
    ) {
        if (bmp != null) Image(bmp, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (selected) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)))
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) { Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
private fun PickerBottomBar(modifier: Modifier) {
    AnimatedVisibility(
        visible = StitchHub.selected.size >= 2,
        modifier = modifier,
        enter = slideInVertically { it }, exit = slideOutVertically { it },
    ) {
        Surface(
            Modifier.padding(16.dp), shape = RoundedCornerShape(28.dp), shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { StitchHub.openEditor(StitchMode.HORIZONTAL) }) {
                    Icon(Icons.Filled.ViewColumn, contentDescription = "Horizontal stitch")
                }
                Button(onClick = { StitchHub.openEditor(StitchMode.VERTICAL) }) {
                    Icon(Icons.Filled.ViewAgenda, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Vertical stitch")
                }
            }
        }
    }
}

@Composable
private fun EditorPage() {
    val ctx = LocalContext.current
    val horizontal = StitchHub.mode == StitchMode.HORIZONTAL
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { StitchHub.closeEditor() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(if (horizontal) "Horizontal stitch" else "Vertical stitch", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { StitchHub.openSave(ctx) }) { Icon(Icons.Filled.Save, "Save") }
        }
        val items = StitchHub.selected.toList()
        if (horizontal) {
            LazyRow(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(items, key = { it.id }) { item ->
                    Column {
                        StitchCropImage(item, StitchHub.crops[item.id] ?: StitchCrop(), true, HORIZONTAL_HEIGHT, StitchHub.croppingId == item.id) { StitchHub.setCrop(item.id, it) }
                        CutControls(item, Modifier.align(Alignment.CenterHorizontally), row = true)
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(items, key = { it.id }) { item ->
                    Row(Modifier.fillMaxWidth()) {
                        BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            StitchCropImage(item, StitchHub.crops[item.id] ?: StitchCrop(), false, maxWidth * VERTICAL_ZOOM, StitchHub.croppingId == item.id) { StitchHub.setCrop(item.id, it) }
                        }
                        CutControls(item, Modifier.width(56.dp), row = false)
                    }
                }
            }
        }
    }
}

/** Cut icon (right of the image in vertical mode, below it in horizontal mode) + check to finish. */
@Composable
private fun CutControls(item: StitchItem, modifier: Modifier, row: Boolean) {
    val active = StitchHub.croppingId == item.id
    val content: @Composable () -> Unit = {
        if (!active) {
            IconButton(onClick = { StitchHub.toggleCropping(item.id) }) { Icon(Icons.Filled.ContentCut, "Crop image ${item.name}") }
        } else {
            FilledIconButton(onClick = { StitchHub.toggleCropping(item.id) }) { Icon(Icons.Filled.ContentCut, "Cropping") }
            FilledIconButton(onClick = { StitchHub.toggleCropping(item.id) }) { Icon(Icons.Filled.Check, "Done cropping") }
        }
    }
    if (row) Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    else Column(modifier.padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() }
}

private fun fmtSize(b: Long) = if (b >= 1_000_000) "%.1f MB".format(b / 1_000_000.0) else "${maxOf(1L, b / 1000)} KB"

@Composable
private fun SaveDialog() {
    val ctx = LocalContext.current
    var format by remember { mutableStateOf(Exporter.Format.JPG) }
    var quality by remember { mutableFloatStateOf(90f) }
    val plan = StitchHub.plan
    AlertDialog(
        onDismissRequest = { StitchHub.closeSave() },
        title = { Text("Save options") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (plan == null) {
                    CircularProgressIndicator()
                } else {
                    Text("Image type: ${format.label}")
                    Text("Dimensions: ${plan.width} × ${plan.height} px")
                    Text("Size: ≈ ${fmtSize(Exporter.estimateBytes(plan.width, plan.height, format, quality.toInt()))} (estimate)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Exporter.Format.values().forEach { f ->
                        FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) }, enabled = !StitchHub.saving)
                    }
                }
                if (format == Exporter.Format.JPG) {
                    Text("Quality: ${quality.toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f, enabled = !StitchHub.saving)
                } else {
                    Text("Quality: lossless (slider applies to JPG only)", style = MaterialTheme.typography.bodySmall)
                }
                if (format == Exporter.Format.PDF) Text("PDF is saved to Documents/Stitch.", style = MaterialTheme.typography.bodySmall)
                if (StitchHub.saving) CircularProgressIndicator()
            }
        },
        confirmButton = {
            Button(onClick = { StitchHub.save(ctx, format, quality.toInt()) }, enabled = plan != null && !StitchHub.saving) { Text("Save to gallery") }
        },
        dismissButton = { TextButton(onClick = { StitchHub.closeSave() }, enabled = !StitchHub.saving) { Text("Cancel") } },
    )
}
