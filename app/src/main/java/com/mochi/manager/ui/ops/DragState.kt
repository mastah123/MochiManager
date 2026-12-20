package com.mochi.manager.ui.ops

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mochi.manager.data.FileItem
import java.io.File
import kotlinx.coroutines.delay

/** Places an item can be dropped on. Ids keep targets of different tabs apart. */
sealed interface DropTarget {
    data class Folder(val tabId: Long, val path: String) : DropTarget
    data class Crumb(val tabId: Long, val path: String) : DropTarget
    data class Pill(val id: Long) : DropTarget
}

/**
 * One drag at a time. Targets register their on-screen rectangles, the cell
 * being dragged reports the finger position, and on release the state works
 * out where the items landed.
 */
class DragState {
    var dragging by mutableStateOf(false)
        private set
    var ghost by mutableStateOf<FileItem?>(null)
        private set
    var count by mutableIntStateOf(0)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set
    var hover by mutableStateOf<DropTarget?>(null)
        private set

    private var paths: List<String> = emptyList()
    private val rects = HashMap<DropTarget, Rect>()

    /** Turns a target into the folder it stands for, or null if it can't receive items. */
    var resolve: (DropTarget) -> String? = { null }

    /** Called with the dragged paths and the folder they were dropped on. */
    var onDrop: (List<String>, String) -> Unit = { _, _ -> }

    /** Called with the dragged paths when they are released over empty space. */
    var onEmptyDrop: (List<String>) -> Unit = { }

    fun register(target: DropTarget, bounds: Rect) {
        rects[target] = bounds
    }

    fun unregister(target: DropTarget) {
        rects.remove(target)
    }

    fun start(items: List<String>, ghost: FileItem, at: Offset) {
        paths = items
        this.ghost = ghost
        count = items.size
        pointer = at
        dragging = true
        refreshHover()
    }

    fun move(at: Offset) {
        pointer = at
        refreshHover()
    }

    fun refreshHover() {
        if (!dragging) return
        hover = rects.entries
            .filter { (target, rect) -> rect.contains(pointer) && canHover(target) }
            .minByOrNull { (_, rect) -> rect.width * rect.height }
            ?.key
    }

    fun finish() {
        val target = hover
        val dest = target?.let { resolve(it) }?.takeIf { isValidDestination(it) }
        val moved = paths
        reset()
        if (dest != null) onDrop(moved, dest) else if (target == null) onEmptyDrop(moved)
    }

    fun cancel() = reset()

    private fun reset() {
        dragging = false
        hover = null
        ghost = null
        paths = emptyList()
        count = 0
    }

    // Pills always count as hover (hovering one switches tab); folders and
    // breadcrumbs only when the items could really go there.
    private fun canHover(target: DropTarget): Boolean = when (target) {
        is DropTarget.Pill -> true
        else -> resolve(target)?.let { isValidDestination(it) } == true
    }

    /** Not the folder the items are already in, not an item itself, not inside a dragged folder. */
    private fun isValidDestination(dest: String): Boolean {
        val first = paths.firstOrNull() ?: return false
        if (dest == File(first).parent) return false
        return paths.none { dest == it || dest.startsWith(it + File.separator) }
    }
}

/** Registers this view's bounds as a drop target while it is on screen. */
@Composable
fun Modifier.dropTarget(drag: DragState, target: DropTarget): Modifier {
    DisposableEffect(drag, target) { onDispose { drag.unregister(target) } }
    return onGloballyPositioned { drag.register(target, it.boundsInRoot()) }
}

/** Scrolls the grid while a finger holds near its top or bottom edge. */
@Composable
fun DragAutoScroll(drag: DragState, gridState: LazyGridState, bounds: () -> Rect?) {
    val density = LocalDensity.current
    val edge = with(density) { 90.dp.toPx() }
    val step = with(density) { 10.dp.toPx() }
    LaunchedEffect(drag.dragging) {
        while (drag.dragging) {
            val area = bounds()
            val p = drag.pointer
            if (area != null && p.x >= area.left && p.x <= area.right) {
                val dy = when {
                    p.y >= area.top && p.y < area.top + edge -> -step
                    p.y <= area.bottom && p.y > area.bottom - edge -> step
                    else -> 0f
                }
                if (dy != 0f) {
                    gridState.scrollBy(dy)
                    drag.refreshHover()
                }
            }
            delay(16)
        }
    }
}
