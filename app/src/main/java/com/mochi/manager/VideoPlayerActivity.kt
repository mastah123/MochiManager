package com.mochi.manager

import android.graphics.Color as AColor
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

/** Plain video player: file name on top, tap for controls. No web, cast or menu. */
class VideoPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val path = intent.getStringExtra("path") ?: run { finish(); return }
        setContent { VideoScreen(path) { finish() } }
    }
}

private fun clock(ms: Int): String {
    val s = ms / 1000
    return if (s >= 3600) String.format(Locale.US, "%d:%02d:%02d", s / 3600, s % 3600 / 60, s % 60)
    else String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
}

@Composable
private fun VideoScreen(path: String, onClose: () -> Unit) {
    var view by remember { mutableStateOf<VideoView?>(null) }
    var playing by remember { mutableStateOf(true) }
    var controls by remember { mutableStateOf(true) }
    var position by remember { mutableIntStateOf(0) }
    var duration by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var touch by remember { mutableIntStateOf(0) }

    LaunchedEffect(view) {
        while (true) {
            val v = view
            if (v != null && !dragging) {
                position = v.currentPosition
                if (duration > 0) playing = v.isPlaying || playing && position < duration
            }
            delay(300)
        }
    }
    LaunchedEffect(playing, controls, touch) {
        if (playing && controls) {
            delay(3000)
            controls = false
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).also { v ->
                    v.setVideoPath(path)
                    v.setOnPreparedListener { duration = it.duration; v.start() }
                    v.setOnCompletionListener { playing = false; controls = true }
                    v.setOnErrorListener { _, _, _ ->
                        Toast.makeText(ctx, "Can't play this video", Toast.LENGTH_SHORT).show()
                        onClose()
                        true
                    }
                    view = v
                }
            },
        )
        Box(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {
                controls = !controls
            },
        )
        if (controls) {
            Text(
                File(path).name,
                color = Color.White,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable {
                        val v = view ?: return@clickable
                        if (v.isPlaying) { v.pause(); playing = false } else {
                            if (duration > 0 && v.currentPosition >= duration - 500) v.seekTo(0)
                            v.start(); playing = true
                        }
                        touch++
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    null, tint = Color.White, modifier = Modifier.size(44.dp),
                )
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.FastRewind, "Back 10 seconds", tint = Color.White,
                    modifier = Modifier.size(34.dp).clip(CircleShape).clickable {
                        view?.let { it.seekTo((it.currentPosition - 10_000).coerceAtLeast(0)) }; touch++
                    },
                )
                Text(clock(if (dragging) dragValue.toInt() else position), color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp).width(44.dp))
                Slider(
                    value = if (dragging) dragValue else position.toFloat(),
                    onValueChange = { dragging = true; dragValue = it; touch++ },
                    onValueChangeFinished = { view?.seekTo(dragValue.toInt()); position = dragValue.toInt(); dragging = false },
                    valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
                    modifier = Modifier.weight(1f),
                )
                Text(clock(duration), color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
                Icon(
                    Icons.Filled.FastForward, "Forward 10 seconds", tint = Color.White,
                    modifier = Modifier.size(34.dp).clip(CircleShape).clickable {
                        view?.let { it.seekTo((it.currentPosition + 10_000).coerceAtMost(duration)) }; touch++
                    },
                )
            }
        }
    }
}
