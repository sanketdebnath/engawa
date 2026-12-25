package io.github.sanketdebnath.engawa.settings.sources.manage

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.channels.Channel

/**
 * Drags an item of a grid to another place. All positions are in the coordinates of the grid's items, so the grid
 * must not have side padding in its content padding.
 */
@Stable
class GridReorderState(
	private val gridState: LazyGridState,
	private val onMove: (fromKey: Any, toKey: Any) -> Boolean,
) {

	var draggedKey by mutableStateOf<Any?>(null)
		private set

	/** Where the finger holds the item, whatever place the grid gives it meanwhile. */
	private var position by mutableStateOf(Offset.Zero)

	internal val scrollRequests = Channel<Float>(Channel.CONFLATED)

	/** How far to draw the dragged item from its place in the grid. */
	fun draggedOffset(): Offset {
		val item = findItem(draggedKey) ?: return Offset.Zero
		return position - item.offset.toOffset()
	}

	/** @return false when nothing that can be dragged is under [pointer] */
	internal fun onStart(pointer: Offset, canDrag: (Any) -> Boolean): Boolean {
		val layoutInfo = gridState.layoutInfo
		val point = pointer + Offset(0f, layoutInfo.viewportStartOffset.toFloat())
		val item = layoutInfo.visibleItemsInfo.find { it.bounds().contains(point) && canDrag(it.key) } ?: return false
		position = item.offset.toOffset()
		draggedKey = item.key
		return true
	}

	internal fun onDrag(delta: Offset) {
		val key = draggedKey ?: return
		position += delta
		val item = findItem(key) ?: return
		val dragged = Rect(position, item.size.toSize())
		val target = gridState.layoutInfo.visibleItemsInfo.find {
			it.key != key && it.bounds().contains(dragged.center)
		}
		if (target != null) {
			val firstIndex = gridState.firstVisibleItemIndex
			if (onMove(key, target.key) && (item.index == firstIndex || target.index == firstIndex)) {
				// The grid would otherwise follow the first item to its new place
				gridState.requestScrollToItem(firstIndex, gridState.firstVisibleItemScrollOffset)
			}
		}
		requestScroll(dragged)
	}

	internal fun onEnd() {
		draggedKey = null
	}

	private fun requestScroll(dragged: Rect) {
		val layoutInfo = gridState.layoutInfo
		val overshoot = when {
			dragged.bottom > layoutInfo.viewportEndOffset -> dragged.bottom - layoutInfo.viewportEndOffset
			dragged.top < layoutInfo.viewportStartOffset -> dragged.top - layoutInfo.viewportStartOffset
			else -> return
		}
		scrollRequests.trySend(overshoot)
	}

	private fun findItem(key: Any?): LazyGridItemInfo? =
		if (key == null) null else gridState.layoutInfo.visibleItemsInfo.find { it.key == key }

	private fun LazyGridItemInfo.bounds() = Rect(offset.toOffset(), size.toSize())
}

/** @param onMove called while dragging, returns false when the item cannot go there */
@Composable
fun rememberGridReorderState(
	gridState: LazyGridState,
	onMove: (fromKey: Any, toKey: Any) -> Boolean,
): GridReorderState {
	val latestOnMove by rememberUpdatedState(onMove)
	val state = remember(gridState) { GridReorderState(gridState) { from, to -> latestOnMove(from, to) } }
	LaunchedEffect(state) {
		for (distance in state.scrollRequests) {
			gridState.scrollBy(distance)
		}
	}
	return state
}

/** Goes on the grid itself, because an item that leaves the screen would lose the gesture. */
@Composable
fun Modifier.reorderable(state: GridReorderState, canDrag: (Any) -> Boolean, onDrop: () -> Unit): Modifier {
	val haptics = LocalHapticFeedback.current
	val latestCanDrag by rememberUpdatedState(canDrag)
	val latestOnDrop by rememberUpdatedState(onDrop)
	return pointerInput(state) {
		val finish = {
			if (state.draggedKey != null) {
				state.onEnd()
				latestOnDrop()
			}
		}
		detectDragGesturesAfterLongPress(
			onDragStart = { pointer ->
				if (state.onStart(pointer) { latestCanDrag(it) }) {
					haptics.performHapticFeedback(HapticFeedbackType.LongPress)
				}
			},
			onDragEnd = finish,
			onDragCancel = finish,
			onDrag = { change, delta ->
				if (state.draggedKey != null) {
					change.consume()
					state.onDrag(delta)
				}
			},
		)
	}
}
