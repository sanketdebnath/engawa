package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntSize
import io.github.sanketdebnath.engawa.reader.ui.ReaderState
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import kotlin.math.roundToInt

/** Position in the strip, and the sizes of the pages it has seen. */
@Stable
internal class StripState(
	val list: LazyListState,
	val zoom: StripZoomState,
	private val pages: () -> List<ReaderPage>,
) {

	/** Image sizes. A page that is opened again then has its height at once and nothing jumps. */
	val sizes = mutableStateMapOf<String, IntSize>()

	/** The list on screen, including the invisible margins above and below. */
	var window: LayoutCoordinates? = null

	private var pendingKey: String? = null
	private var pendingScroll = 0

	fun pageHeight(size: IntSize?, width: Int): Int = if (size == null || size.width <= 0) {
		zoom.viewport.height
	} else {
		(size.height * width / size.width.toFloat()).roundToInt().coerceAtLeast(1)
	}

	fun maxVisibleHeight(): Int = (zoom.viewport.height / minOf(1f, zoom.scale)).roundToInt().coerceAtLeast(1)

	/** Opens the page at [position]. How far down is only applied once its height is known. */
	fun restore(position: Int, scroll: Int) {
		val page = pages().getOrNull(position) ?: return
		val size = sizes[page.key]
		if (size == null && scroll > 0) {
			pendingKey = page.key
			pendingScroll = scroll
			list.requestScrollToItem(position)
		} else {
			pendingKey = null
			list.requestScrollToItem(position, limitScroll(scroll, pageHeight(size, zoom.viewport.width)))
		}
	}

	fun onPageSized(index: Int, key: String, size: IntSize) {
		if (size.width <= 0 || size.height <= 0 || sizes[key] == size) {
			return
		}
		val width = zoom.viewport.width
		val oldHeight = pageHeight(sizes[key], width)
		val newHeight = pageHeight(size, width)
		sizes[key] = size
		if (key == pendingKey) {
			pendingKey = null
			list.requestScrollToItem(index, limitScroll(pendingScroll, newHeight))
		} else if (index == list.firstVisibleItemIndex && list.firstVisibleItemScrollOffset > 0) {
			// Its end is on screen, so that has to stay where it is
			list.requestScrollToItem(index, (list.firstVisibleItemScrollOffset + newHeight - oldHeight).coerceAtLeast(0))
		}
	}

	/** Positions of the pages that are really on screen, without those in the margins. */
	fun visibleRange(): IntRange? {
		val bottom = zoom.visibleHeight
		val visible = list.layoutInfo.visibleItemsInfo.filter { it.offset < bottom && it.offset + it.size > 0 }
		return if (visible.isEmpty()) null else visible.first().index..visible.last().index
	}

	/** The page at the bottom of the screen counts as the current one. */
	fun currentState(): ReaderState? {
		val range = visibleRange() ?: return null
		val item = list.layoutInfo.visibleItemsInfo.find { it.index == range.last } ?: return null
		val page = pages().getOrNull(item.index)?.takeIf { it.key == item.key } ?: return null
		val scroll = if (page.key == pendingKey) pendingScroll else limitScroll(-item.offset, item.size)
		return ReaderState(chapterId = page.chapterId, page = page.index, scroll = scroll)
	}

	private fun limitScroll(scroll: Int, height: Int): Int =
		scroll.coerceIn(0, (height - zoom.viewport.height).coerceAtLeast(0))
}
