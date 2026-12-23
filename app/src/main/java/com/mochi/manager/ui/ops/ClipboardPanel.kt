package com.mochi.manager.ui.ops

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.FileCategory
import com.mochi.manager.data.FileLister
import com.mochi.manager.ui.components.FileIcon
import com.mochi.manager.ui.components.FolderIcon
import java.io.File
import kotlin.math.roundToInt

/**
 * Everything that was copied or cut, one block per Copy or Cut. Opens with a swipe left from the
 * right edge (or by tapping the count in the Paste bar) and closes by tapping outside it.
 */
@Composable
fun ClipboardPanel(
    open: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    clips: List<Clipboard>,
    onClearOne: (Int) -> Unit,
    onPasteOne: (Int) -> Unit,
    onClearAll: () -> Unit,
    onPasteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(if (open) 1f else 0f, label = "clipboard")
    val density = LocalDensity.current
    val topBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 56.dp

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val panelWidth = minOf(maxWidth * 0.8f, 320.dp)
        val panelPx = with(density) { panelWidth.toPx() }

        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f * progress))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    ),
            )
        }

        // Thin strip on the right edge, under the top bar and above the bottom bar.
        if (!open && clips.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = topBar, bottom = bottomBar)
                    .width(12.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        var travelled = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { travelled = 0f },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                travelled += amount
                                if (travelled < -40.dp.toPx()) {
                                    travelled = Float.POSITIVE_INFINITY
                                    onOpen()
                                }
                            },
                        )
                    },
            )
        }

        if (progress > 0f) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset { IntOffset((panelPx * (1f - progress)).roundToInt(), 0) }
                    .statusBarsPadding()
                    .width(panelWidth)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface)
                    .pointerInput(Unit) {
                        var travelled = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { travelled = 0f },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                travelled += amount
                                if (travelled > 40.dp.toPx()) {
                                    travelled = Float.NEGATIVE_INFINITY
                                    onClose()
                                }
                            },
                        )
                    },
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                ) {
                    if (clips.isEmpty()) {
                        Text(
                            "Nothing copied yet.\nSelect files, then Copy or Cut.",
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                        )
                    }
                    clips.forEachIndexed { index, clip ->
                        ClipBlock(clip, onClear = { onClearOne(index) }, onPaste = { onPasteOne(index) })
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    TextButton(onClick = onClearAll, modifier = Modifier.weight(1f).height(56.dp), enabled = clips.isNotEmpty()) {
                        Text("Clear All", fontSize = 16.sp)
                    }
                    TextButton(onClick = onPasteAll, modifier = Modifier.weight(1f).height(56.dp), enabled = clips.isNotEmpty()) {
                        Text("Paste All", fontSize = 16.sp)
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                )
            }
        }
    }
}

@Composable
private fun ClipBlock(clip: Clipboard, onClear: () -> Unit, onPaste: () -> Unit) {
    val shown = clip.paths.take(6)
    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (clip.cut) "Cut" else "Copied",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.align(Alignment.Start),
        )
        shown.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                pair.forEach { path -> ClipItem(path, Modifier.weight(1f)) }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
        if (clip.paths.size > shown.size) {
            Text(
                "+ ${clip.paths.size - shown.size} more",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onClear, shape = RoundedCornerShape(50)) { Text("Clear") }
            Button(onClick = onPaste, shape = RoundedCornerShape(50)) { Text("Paste") }
        }
    }
}

@Composable
private fun ClipItem(path: String, modifier: Modifier) {
    val file = File(path)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (file.isDirectory) FolderIcon() else FileIcon(FileLister.categoryOfName(file.name))
        Text(
            file.name,
            fontSize = 13.sp,
            maxLines = 2,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}
