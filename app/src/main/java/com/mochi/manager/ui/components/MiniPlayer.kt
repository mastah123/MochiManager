package com.mochi.manager.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.PlayerHub

/** Simple player strip: disc, title, artist, previous / play / next. */
@Composable
fun MiniPlayer() {
    if (!PlayerHub.loaded) return
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Box {
        Row(
            Modifier.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VinylDisc(44.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    PlayerHub.title,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    PlayerHub.artist,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { PlayerHub.previous() }, Alignment.Center) {
                    Icon(Icons.Filled.SkipPrevious, "Previous", Modifier.size(28.dp), MaterialTheme.colorScheme.onSurface)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { PlayerHub.toggle() }, Alignment.Center) {
                    Icon(
                        if (PlayerHub.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        if (PlayerHub.playing) "Pause" else "Play",
                        Modifier.size(34.dp),
                        MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { PlayerHub.next() }, Alignment.Center) {
                    Icon(Icons.Filled.SkipNext, "Next", Modifier.size(28.dp), MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Icon(
            Icons.Filled.Close, "Close player",
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .clickable { PlayerHub.stop() },
        )
        }
    }
}
