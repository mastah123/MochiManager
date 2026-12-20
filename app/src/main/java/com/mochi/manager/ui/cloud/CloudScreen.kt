package com.mochi.manager.ui.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.theme.LocalMochi

/** The Cloud Drive page. Layout only for now: the buttons do nothing yet. */
@Composable
fun CloudScreen(modifier: Modifier = Modifier) {
    val mochi = LocalMochi.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Cloud Drive",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 14.dp),
        )
        Spacer(Modifier.weight(1f))
        Illustration()
        Spacer(Modifier.height(28.dp))
        Text(
            "Access all your files anytime, anywhere",
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Log in to Google Drive for 15 GB of free storage",
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.weight(1.2f))
        Box(
            modifier = Modifier
                .padding(horizontal = 36.dp)
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(mochi.headerEnd, mochi.headerStart)))
                .clickable { },
            contentAlignment = Alignment.Center,
        ) {
            Text("Log in to Google Drive", color = mochi.onHeader, fontSize = 20.sp)
        }
        Text(
            "Log in with other cloud drive",
            color = mochi.accent,
            fontSize = 17.sp,
            modifier = Modifier
                .clickable { }
                .padding(horizontal = 16.dp, vertical = 16.dp),
        )
        Spacer(Modifier.weight(1.5f))
    }
}

/** A big pastel cloud with little file tiles floating around it. */
@Composable
private fun Illustration() {
    val mochi = LocalMochi.current
    val tiles = mochi.tiles
    Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(mochi.accent.copy(alpha = 0.28f), Color.Transparent)),
                ),
        )
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(mochi.headerStart, mochi.headerEnd))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Cloud, contentDescription = null, tint = Color.White, modifier = Modifier.size(88.dp))
        }
        FloatingTile(Icons.Filled.Image, tiles[0], -6f, Modifier.align(Alignment.TopStart).offset(x = 18.dp, y = 22.dp))
        FloatingTile(Icons.Filled.MusicNote, tiles[3], 8f, Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 16.dp))
        FloatingTile(Icons.Filled.Description, tiles[2], 6f, Modifier.align(Alignment.BottomStart).offset(x = 6.dp, y = (-30).dp))
        FloatingTile(Icons.Filled.Movie, tiles[4], -8f, Modifier.align(Alignment.BottomEnd).offset(x = (-8).dp, y = (-26).dp))
        FloatingTile(Icons.Filled.Archive, tiles[6], 4f, Modifier.align(Alignment.BottomCenter).offset(y = 4.dp))
    }
}

@Composable
private fun FloatingTile(icon: ImageVector, color: Color, angle: Float, modifier: Modifier) {
    Box(
        modifier = modifier
            .rotate(angle)
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
