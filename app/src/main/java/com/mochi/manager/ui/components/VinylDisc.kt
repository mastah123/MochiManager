package com.mochi.manager.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** Little record: dark disc, coral label, white dot. Stands in for album art. */
@Composable
fun VinylDisc(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        drawCircle(Color(0xFF3B3B3F), r, c)
        drawCircle(Color(0xFF4A4A4F), r * 0.78f, c)
        drawCircle(Color(0xFF3B3B3F), r * 0.7f, c)
        drawCircle(Color(0xFFE8625E), r * 0.36f, c)
        drawCircle(Color(0xFFF3D5D3), r * 0.11f, c)
    }
}
