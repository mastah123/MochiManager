package com.mochi.manager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.ui.theme.LocalMochi

/**
 * Header row shared by Home and Browser: menu, location pill, cloud,
 * search and more. Wireframe only, so the buttons do nothing yet.
 */
@Composable
fun MochiTopBar(
    pillIcon: ImageVector,
    pillLabel: String,
    modifier: Modifier = Modifier,
    onHomeClick: (() -> Unit)? = null,
    onPillClose: (() -> Unit)? = null,
) {
    val tint = LocalMochi.current.onHeader
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = {}, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = tint)
        }
        if (onHomeClick != null) {
            IconButton(onClick = onHomeClick, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Home, contentDescription = "Home", tint = tint.copy(alpha = 0.85f))
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(tint.copy(alpha = 0.22f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(pillIcon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(pillLabel, color = tint, fontSize = 16.sp)
            if (onPillClose != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = tint.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onPillClose),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.Filled.Cloud,
            contentDescription = "Cloud",
            tint = tint.copy(alpha = 0.7f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = {}, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Search, contentDescription = "Search", tint = tint)
        }
        IconButton(onClick = {}, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = tint)
        }
    }
}
