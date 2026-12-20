package com.mochi.manager.ui.menu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.theme.LocalMochi
import kotlin.math.roundToInt

/**
 * Slide-in menu: opens from the hamburger or a swipe from the left edge,
 * closes by tapping the dimmed area or swiping it back. The rows are layout
 * only for now, and the switches don't change anything yet.
 */
@Composable
fun SideMenu(
    open: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    recycleBin: Boolean,
    onRecycleBinChange: (Boolean) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenLocal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(if (open) 1f else 0f, label = "menu")
    val density = LocalDensity.current
    val topBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp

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

        // Thin strip under the top bar: a swipe right from the screen edge opens the menu.
        if (!open) {
            Box(
                modifier = Modifier
                    .padding(top = topBar)
                    .width(12.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        var travelled = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { travelled = 0f },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                travelled += amount
                                if (travelled > 40.dp.toPx()) {
                                    travelled = Float.NEGATIVE_INFINITY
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
                    .offset { IntOffset((-(panelPx * (1f - progress))).roundToInt(), 0) }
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
                                if (travelled < -60.dp.toPx()) {
                                    travelled = 0f
                                    onClose()
                                }
                            },
                        )
                    }
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(vertical = 8.dp),
            ) {
                MenuContent(recycleBin, onRecycleBinChange, onOpenRecycleBin, onOpenLocal)
            }
        }
    }
}

@Composable
private fun MenuContent(
    recycleBin: Boolean,
    onRecycleBinChange: (Boolean) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenLocal: () -> Unit,
) {
    val tiles = LocalMochi.current.tiles
    var folderIcons by remember { mutableStateOf(true) }
    var rootExplorer by remember { mutableStateOf(false) }

    MenuRow(Icons.Filled.Settings, "Settings", tiles[1])
    MenuRow(Icons.Filled.Palette, "Theme", tiles[0])
    MenuRow(Icons.Filled.TouchApp, "Swipe", tiles[3])
    MenuRow(Icons.Filled.Star, "Favorite", tiles[4], expandable = true)
    MenuRow(Icons.Filled.PhoneAndroid, "Local", tiles[2], expandable = true, onClick = onOpenLocal)
    MenuRow(Icons.Filled.Layers, "Library", tiles[6], expandable = true)
    MenuRow(Icons.Filled.Router, "Network", tiles[5], expandable = true)
    MenuRow(Icons.Filled.Build, "Tools", tiles[1], expandable = true)
    MenuRow(Icons.Filled.Delete, "Recycle Bin", tiles[0], toggle = recycleBin, onClick = onOpenRecycleBin, onToggle = onRecycleBinChange)
    MenuRow(Icons.Filled.FolderSpecial, "Show icon on folder", tiles[3], toggle = folderIcons) { folderIcons = it }
    MenuRow(Icons.Filled.VpnKey, "Root Explorer", tiles[4], toggle = rootExplorer) { rootExplorer = it }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    tileColor: Color,
    expandable: Boolean = false,
    toggle: Boolean? = null,
    onClick: (() -> Unit)? = null,
    onToggle: (Boolean) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (onClick != null) onClick() else if (toggle != null) onToggle(!toggle) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tileColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Text(
            label,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(start = 18.dp),
        )
        if (expandable) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
        if (toggle != null) {
            Switch(checked = toggle, onCheckedChange = onToggle)
        }
    }
}
