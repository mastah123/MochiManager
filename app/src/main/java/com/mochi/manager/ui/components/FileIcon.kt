package com.mochi.manager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mochi.manager.data.FileCategory
import com.mochi.manager.ui.theme.LocalMochi

/** Pastel tile for a file, colored by what kind of file it is. */
@Composable
fun FileIcon(category: FileCategory, modifier: Modifier = Modifier) {
    if (category == FileCategory.AUDIO) {
        Box(modifier = modifier.size(width = 64.dp, height = 54.dp), contentAlignment = Alignment.Center) {
            VinylDisc(46.dp)
        }
        return
    }
    val tiles = LocalMochi.current.tiles
    val icon = when (category) {
        FileCategory.IMAGE -> Icons.Filled.Image
        FileCategory.AUDIO -> Icons.Filled.MusicNote
        FileCategory.VIDEO -> Icons.Filled.Movie
        FileCategory.APP -> Icons.Filled.Android
        FileCategory.ARCHIVE -> Icons.Filled.Archive
        else -> Icons.Filled.Description
    }
    val color = when (category) {
        FileCategory.IMAGE -> tiles[3]
        FileCategory.AUDIO -> tiles[0]
        FileCategory.VIDEO -> tiles[1]
        FileCategory.APP -> tiles[2]
        FileCategory.ARCHIVE -> tiles[4]
        FileCategory.TEXT -> tiles[6]
        else -> tiles[5]
    }
    Box(modifier = modifier.size(width = 64.dp, height = 54.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}
