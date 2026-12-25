package io.github.sanketdebnath.engawa.reader.ui.engine

import android.view.KeyEvent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.reader.ui.ReaderState
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import kotlin.math.roundToInt

private const val PAGE_STEP = 0.9f
private const val STEP_DURATION = 300
private const val STRIP_ZOOM_STEP = 1.1f

/** Pages below each other in one long strip. */
@Composable
internal fun StripReader(
	pages: List<ReaderPage>,
	initialPosition: Int,
	initialScroll: Int,
	options: StripOptions,
	settings: ReaderSettings,
	environment: PageEnvironment,
	host: EngineHost,
	pull: StripPullState?,
) {
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()
	val currentPages by rememberUpdatedState(pages)
	val list = remember { LazyListState(initialPosition) }
	val zoom = remember(list, density) { StripZoomState(list, density) }
	val strip = remember(list, zoom) {
		StripState(list, zoom) { currentPages }.also { it.restore(initialPosition, initialScroll) }
	}
	val controller = remember(strip) { StripController(strip, host, scope) }
	DisposableEffect(controller) {
		host.attach(controller)
		onDispose { host.detach(controller) }
	}
	LaunchedEffect(options.isZoomEnabled) {
		zoom.reset(if (options.isZoomEnabled) options.initialScale else 1f)
	}
	LaunchedEffect(strip) {
		snapshotFlow { currentPages to strip.visibleRange() }.collect { (_, range) ->
			if (range != null) host.onPagesVisible(range.first, range.last)
		}
	}
	val gap = dimensionResource(R.dimen.webtoon_pages_gap)
	val overscroll: OverscrollEffect? = if (pull == null) rememberOverscrollEffect() else null
	Box(
		Modifier
			.fillMaxSize()
			.clipToBounds()
			.onSizeChanged(zoom::onViewportChanged)
			.then(if (options.isZoomEnabled) Modifier.zoomGestures(zoom, PointerEventPass.Initial) else Modifier)
			.then(if (pull != null) Modifier.nestedScroll(pull) else Modifier),
	) {
		if (zoom.viewport == IntSize.Zero) {
			return@Box
		}
		// A screen more on both sides, so that the size of a page is known before it scrolls into view
		val margin = zoom.viewport.height
		LazyColumn(
			modifier = Modifier
				.stripLayout(zoom, margin)
				.onPlaced { strip.window = it },
			state = list,
			contentPadding = PaddingValues(vertical = with(density) { margin.toDp() }),
			verticalArrangement = Arrangement.spacedBy(if (options.hasGaps) gap else 0.dp),
			overscrollEffect = overscroll,
		) {
			itemsIndexed(pages, key = { _, page -> page.key }) { index, page ->
				StripPage(page, index, strip, margin, settings, environment)
			}
		}
	}
}

/** What can be set for the strip. */
internal data class StripOptions(val isZoomEnabled: Boolean, val initialScale: Float, val hasGaps: Boolean)

private fun Modifier.stripLayout(zoom: StripZoomState, margin: Int) = layout { measurable, constraints ->
	val scale = zoom.scale
	val height = (constraints.maxHeight / scale).roundToInt() + 2 * margin
	val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
	layout(constraints.maxWidth, constraints.maxHeight) {
		placeable.placeWithLayer(0, 0) {
			transformOrigin = TransformOrigin(0f, 0f)
			scaleX = scale
			scaleY = scale
			translationX = zoom.offsetX
			translationY = -margin * scale
		}
	}
}

@Composable
private fun StripPage(
	page: ReaderPage,
	index: Int,
	strip: StripState,
	margin: Int,
	settings: ReaderSettings,
	environment: PageEnvironment,
) {
	val handle = rememberPageHandle(page, environment, isStrip = true)
	val state by handle.model.state.collectAsStateWithLifecycle()
	val description = stringResource(R.string.reader_page_number, page.index + 1)
	val size = strip.sizes[page.key]
	var isInWindow by remember { mutableStateOf(false) }
	Box(Modifier.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
		PageImage(
			handle = handle,
			settings = settings,
			isForeground = isInWindow,
			// The view is never higher than the screen. It moves along inside of a long page and shows the part that is
			// visible, so that only this part is decoded.
			modifier = Modifier.layout { measurable, constraints ->
				val width = constraints.maxWidth
				val height = strip.pageHeight(size, width)
				val viewHeight = minOf(height, strip.maxVisibleHeight())
				val placeable = measurable.measure(Constraints.fixed(width, viewHeight))
				layout(width, height) {
					val top = coordinates?.let { own -> strip.window?.takeIf { it.isAttached }?.localPositionOf(own)?.y }
					val hidden = (margin - (top ?: margin.toFloat())).roundToInt().coerceIn(0, height - viewHeight)
					handle.view?.showStrip(hidden, width, viewHeight)
					placeable.place(0, hidden)
				}
			},
			onReady = { view -> strip.onPageSized(index, page.key, IntSize(view.sWidth, view.sHeight)) },
		)
		PageStatus(handle, environment, state)
	}
	LaunchedEffect(strip, index) {
		snapshotFlow { strip.visibleRange()?.contains(index) == true }.collect { isInWindow = it }
	}
}

private class StripController(
	private val strip: StripState,
	private val host: EngineHost,
	private val scope: CoroutineScope,
) : EngineController {

	override fun switchPageBy(delta: Int) {
		scroll(strip.zoom.visibleHeight * PAGE_STEP * delta, isSmooth = true)
	}

	override fun switchPageTo(position: Int, smooth: Boolean) = strip.restore(position, 0)

	override fun scrollBy(delta: Int, smooth: Boolean): Boolean {
		scroll(delta.toFloat(), smooth)
		return true
	}

	override fun jumpTo(position: Int, scroll: Int) = strip.restore(position, scroll)

	override fun getCurrentState(): ReaderState? = strip.currentState()

	override fun zoomIn() = zoomTo(strip.zoom.scale * STRIP_ZOOM_STEP)

	override fun zoomOut() = zoomTo(strip.zoom.scale / STRIP_ZOOM_STEP)

	override fun onKeyDown(event: KeyEvent): Boolean {
		when (event.zoomKey()) {
			ZoomKey.IN -> zoomIn()
			ZoomKey.OUT -> zoomOut()
			ZoomKey.RESET -> zoomTo(1f)
			null -> return false
		}
		return true
	}

	private fun zoomTo(scale: Float) {
		scope.launch { strip.zoom.animateZoomTo(scale) }
	}

	private fun scroll(distance: Float, isSmooth: Boolean) {
		if (isSmooth && host.isAnimationAllowed) {
			scope.launch { strip.list.animateScrollBy(distance, tween(STEP_DURATION)) }
		} else {
			strip.list.dispatchRawDelta(distance)
		}
	}
}
