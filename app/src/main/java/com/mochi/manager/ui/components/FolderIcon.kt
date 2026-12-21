package com.mochi.manager.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mochi.manager.ui.theme.LocalMochi

/** Soft pastel folder with an optional icon on the front. */
@Composable
fun FolderIcon(modifier: Modifier = Modifier, overlay: ImageVector? = null) {
    val mochi = LocalMochi.current
    val overlay = if (LocalFolderIcons.current) overlay else null
    Box(modifier = modifier.size(width = 64.dp, height = 54.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tabHeight = size.height * 0.2f
            drawRoundRect(
                color = mochi.folderTab,
                topLeft = Offset(0f, 0f),
                size = Size(size.width * 0.45f, tabHeight * 2f),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
            drawRoundRect(
                color = mochi.folder,
                topLeft = Offset(0f, tabHeight),
                size = Size(size.width, size.height - tabHeight),
                cornerRadius = CornerRadius(8.dp.toPx()),
            )
        }
        if (overlay != null) {
            Icon(
                imageVector = overlay,
                contentDescription = null,
                tint = mochi.folderIcon,
                modifier = Modifier
                    .size(26.dp)
                    .offset(y = 4.dp),
            )
        }
    }
}
