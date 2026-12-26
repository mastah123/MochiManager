package com.mochi.manager.ui.menu

import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import com.mochi.manager.ui.lock.PinSetupDialog
import com.mochi.manager.data.LockBio
import com.mochi.manager.data.Lock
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
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.style.TextOverflow
import com.mochi.manager.data.AppSettings
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File
import kotlin.math.roundToInt

/**
 * Slide-in menu: opens from the hamburger or a swipe from the left edge,
 * closes by tapping the dimmed area or swiping it back.
 */
@Composable
fun SideMenu(
    open: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    settings: AppSettings,
    onOpenRecycleBin: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenCleaner: () -> Unit,
    onOpenPc: () -> Unit,
    onOpenLogger: () -> Unit,
    onOpenFtp: () -> Unit,
    onOpenNetInfo: () -> Unit,
    onOpenNet: (String, String) -> Unit,
    onOpenFolder: (String) -> Unit,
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
                MenuContent(
                    settings = settings,
                    onOpenRecycleBin = onOpenRecycleBin,
                    onOpenSettings = onOpenSettings,
                    onOpenTheme = onOpenTheme,
                    onOpenAnalyzer = onOpenAnalyzer,
                    onOpenNotes = onOpenNotes,
                    onOpenCleaner = onOpenCleaner,
                    onOpenPc = onOpenPc,
                    onOpenLogger = onOpenLogger,
                    onOpenFtp = onOpenFtp,
                    onOpenNetInfo = onOpenNetInfo,
                    onOpenNet = onOpenNet,
                    onOpenFolder = onOpenFolder,
                )
            }
        }
    }
}

@Composable
private fun MenuContent(
    settings: AppSettings,
    onOpenRecycleBin: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenCleaner: () -> Unit,
    onOpenPc: () -> Unit,
    onOpenLogger: () -> Unit,
    onOpenFtp: () -> Unit,
    onOpenNetInfo: () -> Unit,
    onOpenNet: (String, String) -> Unit,
    onOpenFolder: (String) -> Unit,
) {
    val tiles = LocalMochi.current.tiles
    var rootExplorer by remember { mutableStateOf(false) }
    var favoriteOpen by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    var networkOpen by remember { mutableStateOf(false) }
    var pinDialog by remember { mutableStateOf<String?>(null) }

    MenuRow(Icons.Filled.Settings, "Settings", tiles[1], onClick = onOpenSettings)
    MenuRow(Icons.Filled.Palette, "Theme", tiles[0], onClick = onOpenTheme)
    MenuRow(Icons.Filled.Star, "Favorite", tiles[4], expandable = true, expanded = favoriteOpen, onClick = { favoriteOpen = !favoriteOpen })
    if (favoriteOpen) {
        if (settings.favorites.isEmpty()) {
            SubNote("Nothing here yet. Select a folder, then More > Add to Favorite.")
        }
        settings.favorites.forEach { path ->
            SubRow(
                File(path).name.ifEmpty { path },
                onClick = { onOpenFolder(path) },
                onRemove = { settings.removeFavorite(path) },
            )
        }
    }
    MenuRow(Icons.Filled.Build, "Tools", tiles[1], expandable = true, expanded = toolsOpen, onClick = { toolsOpen = !toolsOpen })
    if (toolsOpen) {
        SubRow("File Analyzer", onClick = onOpenAnalyzer)
        SubRow("Cleaner", onClick = onOpenCleaner)
        SubRow("Logger", onClick = onOpenLogger)
        SubRow("View on PC", onClick = onOpenPc)
        SubRow("Note Editor", onClick = onOpenNotes)
        SubRow("Photo Stitch", onClick = { onOpenNet("special:stitch", "Photo Stitch") })
        SubRow("PDF Tools", onClick = { onOpenNet("special:pdftool", "PDF Tools") })
        SubRow("Batch Rename", onClick = { onOpenNet("special:batchrename", "Batch Rename") })
        SubRow("Checksum", onClick = { onOpenNet("special:checksum", "Checksum") })
        SubRow("Shredder", onClick = { onOpenNet("special:shredder", "Shredder") })
        SubRow("Folder Compare", onClick = { onOpenNet("special:foldersync", "Folder Compare") })
        SubRow("QR Maker and Reader", onClick = { onOpenNet("special:qr", "QR Maker and Reader") })
        SubRow("Encrypted Vault", onClick = { onOpenNet("special:vault", "Encrypted Vault") })
        SubRow("Text Tools", onClick = { onOpenNet("special:texttools", "Text Tools") })
        SubRow("Similar Photos", onClick = { onOpenNet("special:similar", "Similar Photos") })
        SubRow("App Manager", onClick = { onOpenNet("special:apps", "App Manager") })
        SubRow("Big and Old Files", onClick = { onOpenNet("special:bigfiles", "Big and Old Files") })
        SubRow("Duplicate Files", onClick = { onOpenNet("special:dupfiles", "Duplicate Files") })
        SubRow("Storage Map", onClick = { onOpenNet("special:treemap", "Storage Map") })
        SubRow("Private Folder", onClick = { onOpenNet("special:private", "Private Folder") })
        SubRow("Auto Organize", onClick = { onOpenNet("special:organize", "Auto Organize") })
        SubRow("Recycle Bin", onClick = onOpenRecycleBin)
    }
    MenuRow(Icons.Filled.Wifi, "Network", tiles[5], expandable = true, expanded = networkOpen, onClick = { networkOpen = !networkOpen })
    if (networkOpen) {
        SubRow("FTP Server", onClick = onOpenFtp)
        SubRow("WebDAV", onClick = { onOpenNet("special:webdav", "WebDAV") })
        SubRow("HTTP Server", onClick = { onOpenNet("special:http", "HTTP Server") })
        SubRow("FTP Client", onClick = { onOpenNet("special:ftpclient", "FTP Client") })
        SubRow("Network Info", onClick = onOpenNetInfo)
        SubRow("Network Tools", onClick = { onOpenNet("special:nettools", "Network Tools") })
        SubRow("Sender", onClick = { onOpenNet("special:sender", "Sender") })
    }
    MenuRow(Icons.Filled.Delete, "Recycle Bin", tiles[0], toggle = settings.recycleBin, onClick = onOpenRecycleBin, onToggle = settings::updateRecycleBin)
    MenuRow(Icons.Filled.FolderSpecial, "Show icon on folder", tiles[3], toggle = settings.folderIcons, onToggle = settings::updateFolderIcons)
    MenuRow(Icons.Filled.VpnKey, "Root Explorer", tiles[4], toggle = rootExplorer) { rootExplorer = it }
    MenuRow(Icons.Filled.VisibilityOff, "Show hidden files", tiles[2], toggle = settings.showHidden, onToggle = settings::updateShowHidden)
    MenuRow(
        Icons.Filled.Lock, "App lock (PIN)", tiles[2], toggle = Lock.enabled,
        onToggle = { on -> if (!on) Lock.enable(false) else if (Lock.pinSet) Lock.enable(true) else pinDialog = "enable" },
    )
    if (Lock.enabled) {
        SubRow("Change PIN", onClick = { pinDialog = "change" })
        if (LockBio.available(androidx.compose.ui.platform.LocalContext.current)) {
            MenuRow(Icons.Filled.Fingerprint, "Fingerprint unlock", tiles[2], toggle = Lock.fingerprint, onToggle = Lock::updateFingerprint)
        }
    }
    if (pinDialog != null) PinSetupDialog(
        verifyFirst = pinDialog == "change",
        onDone = { Lock.enable(true); pinDialog = null },
        onDismiss = { pinDialog = null },
    )
    MenuRow(Icons.Filled.Storage, "Show folder size", tiles[3], toggle = settings.folderSizes, onToggle = settings::updateFolderSizes)
    MenuRow(Icons.Filled.Image, "Thumbnails", tiles[6], toggle = settings.thumbnails, onToggle = settings::updateThumbnails)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SubRow(label: String, onClick: () -> Unit, onRemove: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 78.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onRemove != null) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "Remove",
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp).clickable(onClick = onRemove),
            )
        }
    }
}

@Composable
private fun SubNote(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(start = 78.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    tileColor: Color,
    expandable: Boolean = false,
    expanded: Boolean = false,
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
                modifier = Modifier.graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }
        if (toggle != null) {
            Switch(checked = toggle, onCheckedChange = onToggle)
        }
    }
}
