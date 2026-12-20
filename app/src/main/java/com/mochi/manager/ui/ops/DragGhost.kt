package com.mochi.manager.ui.ops

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.components.FileIcon
import com.mochi.manager.ui.components.FolderIcon
import com.mochi.manager.ui.browser.FolderOverlays
import com.mochi.manager.ui.theme.LocalMochi
import kotlin.math.roundToInt

/** The enlarged copy of the dragged items that follows the finger. */
@Composable
fun DragGhost(drag: DragState) {
    val item = drag.ghost
    if (!drag.dragging || item == null) return
    val density = LocalDensity.current
    val halfWidth = with(density) { 40.dp.toPx() }
    val above = with(density) { 90.dp.toPx() }
    Box(
        modifier = Modifier
            .offset { IntOffset((drag.pointer.x - halfWidth).roundToInt(), (drag.pointer.y - above).roundToInt()) }
            .size(80.dp, 64.dp)
            .scale(1.3f),
        contentAlignment = Alignment.Center,
    ) {
        if (item.isDirectory) {
            FolderIcon(overlay = FolderOverlays.forName(item.name))
        } else {
            FileIcon(item.category)
        }
        if (drag.count > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp)
                    .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                    .clip(CircleShape)
                    .background(LocalMochi.current.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${drag.count}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}
