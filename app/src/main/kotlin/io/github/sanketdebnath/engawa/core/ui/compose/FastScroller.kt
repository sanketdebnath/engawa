package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val HIDE_DELAY = 1500L
private val HandleSize = 48.dp

/** Tells what the list shows at its top, from the index and the key of that item. */
typealias ScrollLabel = (index: Int, key: Any) -> String?

private class ScrolledItems(
	val firstIndex: Int,
	val firstKey: Any?,
	val visibleCount: Int,
	val totalCount: Int,
)

/** A handle at the edge of a long list. It only shows while the list moves. */
@Composable
fun BoxScope.FastScroller(state: LazyListState, padding: PaddingValues = PaddingValues(), label: ScrollLabel? = null) {
	FastScroller(
		isScrolling = { state.isScrollInProgress },
		items = {
			val visible = state.layoutInfo.visibleItemsInfo
			ScrolledItems(
				firstIndex = state.firstVisibleItemIndex,
				firstKey = visible.firstOrNull()?.key,
				visibleCount = visible.size,
				totalCount = state.layoutInfo.totalItemsCount,
			)
		},
		scrollTo = { state.scrollToItem(it) },
		padding = padding,
		label = label,
	)
}

@Composable
fun BoxScope.FastScroller(state: LazyGridState, padding: PaddingValues = PaddingValues(), label: ScrollLabel? = null) {
	FastScroller(
		isScrolling = { state.isScrollInProgress },
		items = {
			val visible = state.layoutInfo.visibleItemsInfo
			ScrolledItems(
				firstIndex = state.firstVisibleItemIndex,
				firstKey = visible.firstOrNull()?.key,
				visibleCount = visible.size,
				totalCount = state.layoutInfo.totalItemsCount,
			)
		},
		scrollTo = { state.scrollToItem(it) },
		padding = padding,
		label = label,
	)
}

@Composable
private fun BoxScope.FastScroller(
	isScrolling: () -> Boolean,
	items: () -> ScrolledItems,
	scrollTo: suspend (Int) -> Unit,
	padding: PaddingValues,
	label: ScrollLabel?,
) {
	val currentItems by rememberUpdatedState(items)
	val currentIsScrolling by rememberUpdatedState(isScrolling)
	val isLong by remember { derivedStateOf { currentItems().let { it.totalCount > it.visibleCount } } }
	if (!isLong) {
		return
	}
	val isMoving by remember { derivedStateOf { currentIsScrolling() } }
	var isDragged by remember { mutableStateOf(false) }
	var dragPosition by remember { mutableFloatStateOf(0f) }
	var isShown by remember { mutableStateOf(false) }
	LaunchedEffect(isMoving, isDragged) {
		if (isMoving || isDragged) {
			isShown = true
		} else {
			delay(HIDE_DELAY)
			isShown = false
		}
	}
	val alpha by animateFloatAsState(if (isShown) 1f else 0f, label = "fastScroller")
	val scope = rememberCoroutineScope()
	BoxWithConstraints(
		Modifier
			.align(Alignment.CenterEnd)
			.fillMaxHeight()
			.padding(padding.verticalOnly())
			// A screen reader scrolls the list itself
			.clearAndSetSemantics { },
	) {
		val track = constraints.maxHeight - with(LocalDensity.current) { HandleSize.toPx() }
		// ponytail: moves by whole items, so it steps on short lists. Use item offsets if that shows.
		val position = {
			if (isDragged) dragPosition else currentItems().let { scrollFraction(it.firstIndex, it.visibleCount, it.totalCount) }
		}
		Box(
			modifier = Modifier
				.offset { IntOffset(0, (position() * track).roundToInt()) }
				.graphicsLayer { this.alpha = alpha },
			contentAlignment = Alignment.CenterEnd,
		) {
			if (isDragged && label != null) {
				ScrollBubble(currentItems, label)
			}
			if (isShown) {
				Box(
					modifier = Modifier
						.align(Alignment.CenterEnd)
						.size(HandleSize)
						.draggable(
							state = rememberDraggableState { delta ->
								dragPosition = (dragPosition + delta / track).coerceIn(0f, 1f)
								val shown = currentItems()
								scope.launch { scrollTo(scrollTarget(dragPosition, shown.visibleCount, shown.totalCount)) }
							},
							orientation = Orientation.Vertical,
							onDragStarted = {
								dragPosition = position()
								isDragged = true
							},
							onDragStopped = { isDragged = false },
						),
					contentAlignment = Alignment.CenterEnd,
				) {
					Box(
						Modifier
							.padding(end = 4.dp)
							.size(6.dp, HandleSize)
							.background(MaterialTheme.colorScheme.onSurface, CircleShape),
					)
				}
			}
		}
	}
}

@Composable
private fun ScrollBubble(items: () -> ScrolledItems, label: ScrollLabel) {
	val currentLabel by rememberUpdatedState(label)
	val text by remember {
		derivedStateOf {
			val shown = items()
			shown.firstKey?.let { currentLabel(shown.firstIndex, it) }
		}
	}
	Surface(
		modifier = Modifier.padding(end = HandleSize),
		shape = CircleShape,
		color = MaterialTheme.colorScheme.onSurface,
		contentColor = MaterialTheme.colorScheme.surface,
	) {
		Text(
			text = text ?: return@Surface,
			modifier = Modifier
				.widthIn(max = 220.dp)
				.padding(horizontal = 18.dp, vertical = 10.dp),
			style = MaterialTheme.typography.titleSmall,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

private fun PaddingValues.verticalOnly() = PaddingValues(
	top = calculateTopPadding(),
	bottom = calculateBottomPadding(),
)

internal fun scrollFraction(firstIndex: Int, visibleCount: Int, totalCount: Int): Float {
	val range = totalCount - visibleCount
	return if (range <= 0) 0f else (firstIndex / range.toFloat()).coerceIn(0f, 1f)
}

/** The very end is the last item, because the items there can be taller or shorter than those in view now. */
internal fun scrollTarget(fraction: Float, visibleCount: Int, totalCount: Int): Int = when {
	totalCount <= 0 -> 0
	fraction >= 1f -> totalCount - 1
	else -> (fraction * (totalCount - visibleCount).coerceAtLeast(0)).roundToInt()
}
