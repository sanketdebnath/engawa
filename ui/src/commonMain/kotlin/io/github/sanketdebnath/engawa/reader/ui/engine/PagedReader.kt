package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import io.github.sanketdebnath.engawa.core.prefs.ReaderAnimation
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.reader.ui.ReaderState
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.reader_page_number
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

private const val PAGES_AROUND = 2
private const val SMOOTH_SCROLL_LIMIT = 3
private const val PAGE_ZOOM_STEP = 1.2f

/** How pages are arranged and turned. */
data class PagedLayout(
	val mode: ReaderMode,
	val isDouble: Boolean,
	val animation: ReaderAnimation,
	/** How many screens one swipe can turn. */
	val swipeLimit: Int,
)

/** Pages that are turned one screen at a time. */
@Composable
fun PagedReader(
	pages: List<ReaderPage>,
	initialPosition: Int,
	layout: PagedLayout,
	settings: ReaderSettings,
	background: Color,
	environment: PageEnvironment,
	host: EngineHost,
) {
	val spreads = remember(pages, layout.isDouble) { pages.toSpreads(layout.isDouble) }
	val currentSpreads by rememberUpdatedState(spreads)
	val pager = remember { PagerState(spreads.indexOfPage(initialPosition).coerceAtLeast(0)) { currentSpreads.size } }
	val scope = rememberCoroutineScope()
	val zoomStates = remember { HashMap<String, PageZoomState>() }
	val isAnimated by rememberUpdatedState(layout.animation != ReaderAnimation.NONE)
	val controller = remember(pager) {
		PagedController(pager, { currentSpreads }, { isAnimated && host.isAnimationAllowed }, zoomStates, scope)
	}
	DisposableEffect(controller) {
		host.attach(controller)
		onDispose { host.detach(controller) }
	}
	LaunchedEffect(pager) {
		snapshotFlow { currentSpreads to pager.currentPage }.collect { (spreads, index) ->
			spreads.getOrNull(index)?.let { host.onPagesVisible(it.start, it.end) }
		}
	}
	val isReversed = layout.mode == ReaderMode.REVERSED
	val fling = PagerDefaults.flingBehavior(pager, PagerSnapDistance.atMost(layout.swipeLimit))
	val spreadContent: @Composable (Int) -> Unit = { index ->
		val spread = spreads.getOrNull(index)
		if (spread?.isChapterEnd == true) {
			val chapterId = spread.pages.first().chapterId
			host.chapterEnd(chapterId)?.let { info ->
				ChapterEndCard(
					info = info,
					environment = environment,
					onNext = { if (index < spreads.lastIndex) controller.switchPageBy(1) else host.openNextChapter() },
					onLeave = host::leave,
					modifier = Modifier
						.pageTurn(pager, index, layout.mode, layout.animation)
						.fillMaxSize(),
				)
			}
		} else if (spread != null) {
			SpreadContent(
				spread = spread,
				isCurrent = pager.currentPage == index,
				layout = layout,
				settings = settings,
				environment = environment,
				zoomStates = zoomStates,
				modifier = Modifier
					.pageTurn(pager, index, layout.mode, layout.animation)
					.fillMaxSize()
					.background(background),
			)
		}
	}
	if (layout.mode == ReaderMode.VERTICAL) {
		VerticalPager(
			state = pager,
			modifier = Modifier.fillMaxSize(),
			beyondViewportPageCount = PAGES_AROUND,
			flingBehavior = fling,
			key = { spreads.getOrNull(it)?.key ?: it },
		) { spreadContent(it) }
	} else {
		HorizontalPager(
			state = pager,
			modifier = Modifier.fillMaxSize(),
			beyondViewportPageCount = if (layout.isDouble) 1 else PAGES_AROUND,
			flingBehavior = fling,
			reverseLayout = isReversed,
			key = { spreads.getOrNull(it)?.key ?: it },
		) { spreadContent(it) }
	}
}

@Composable
private fun SpreadContent(
	spread: Spread,
	isCurrent: Boolean,
	layout: PagedLayout,
	settings: ReaderSettings,
	environment: PageEnvironment,
	zoomStates: MutableMap<String, PageZoomState>,
	modifier: Modifier,
) {
	val isReversed = layout.mode == ReaderMode.REVERSED
	Row(modifier) {
		val slots = if (layout.isDouble) listOf(spread.pages.first(), spread.pages.getOrNull(1)) else spread.pages
		(if (isReversed) slots.reversed() else slots).forEachIndexed { slot, page ->
			if (page == null) {
				Spacer(Modifier.weight(1f))
			} else {
				PagedPage(
					page = page,
					isCurrent = isCurrent,
					layout = layout,
					settings = settings,
					environment = environment,
					zoomStates = zoomStates,
					// The number goes to the outer corner of the page
					isNumberAtStart = if (layout.isDouble) slot == 0 else isReversed,
					modifier = Modifier
						.weight(1f)
						.fillMaxHeight(),
				)
			}
		}
	}
}

@Composable
private fun PagedPage(
	page: ReaderPage,
	isCurrent: Boolean,
	layout: PagedLayout,
	settings: ReaderSettings,
	environment: PageEnvironment,
	zoomStates: MutableMap<String, PageZoomState>,
	isNumberAtStart: Boolean,
	modifier: Modifier,
) {
	val density = LocalDensity.current
	val handle = rememberPageHandle(page, environment, isStrip = false)
	val zoom = remember(page) { PageZoomState() }
	DisposableEffect(zoom) {
		zoomStates[page.key] = zoom
		onDispose { zoomStates.remove(page.key, zoom) }
	}
	val place = { surface: PageSurface ->
		zoom.surface = surface
		if (surface.imageWidth > 0 && surface.imageHeight > 0 && surface.viewWidth > 0) {
			zoom.place(
				placePage(
					viewWidth = surface.viewWidth,
					viewHeight = surface.viewHeight,
					imageWidth = surface.imageWidth,
					imageHeight = surface.imageHeight,
					zoomMode = settings.zoomMode,
					startsRight = layout.mode == ReaderMode.REVERSED,
					isHalf = layout.isDouble,
				),
			)
		}
	}
	LaunchedEffect(settings.zoomMode) {
		handle.surface?.let(place)
	}
	val description = stringResource(Res.string.reader_page_number, page.index + 1)
	Box(
		modifier
			.zoomGestures(remember(zoom, density) { zoom.asTarget(density) }, PointerEventPass.Main)
			.semantics { contentDescription = description },
	) {
		val towardsMiddle = when {
			!layout.isDouble -> 0
			isNumberAtStart == (LocalLayoutDirection.current == LayoutDirection.Ltr) -> 1
			else -> -1
		}
		handle.Image(
			settings = settings,
			isForeground = isCurrent,
			modifier = Modifier
				.fillMaxSize()
				.graphicsLayer { translationX = towardsMiddle * zoom.sideGap },
			onReady = place,
		)
		if (settings.isPagesNumbersEnabled) {
			PageNumber(page.index + 1, isNumberAtStart, environment)
		}
		PageStatus(handle, environment,Modifier.align(Alignment.Center))
	}
}

private fun PageZoomState.asTarget(density: Density) = object : ZoomTarget {

	override fun canPan(delta: Offset) = this@asTarget.canPan(delta)

	override fun pan(delta: Offset) = this@asTarget.pan(delta)

	override fun transform(factor: Float, focus: Offset, pan: Offset) = this@asTarget.transform(factor, focus, pan)

	override suspend fun toggleZoom(focus: Offset) = this@asTarget.toggleZoom(focus)

	override suspend fun fling(velocity: Velocity) = this@asTarget.fling(velocity, density)
}

private class PagedController(
	private val pager: PagerState,
	private val spreads: () -> List<Spread>,
	private val isAnimated: () -> Boolean,
	private val zoomStates: Map<String, PageZoomState>,
	private val scope: CoroutineScope,
) : EngineController {

	override fun switchPageBy(delta: Int) {
		// Counted from where the pages are heading, so that quick taps add up
		turnTo((if (pager.isScrollInProgress) pager.targetPage else pager.currentPage) + delta, isAnimated())
	}

	override fun switchPageTo(position: Int, smooth: Boolean) {
		val index = spreads().indexOfPage(position)
		if (index >= 0) {
			turnTo(index, smooth && isAnimated() && (pager.currentPage - index).absoluteValue < SMOOTH_SCROLL_LIMIT)
		}
	}

	override fun scrollBy(delta: Int, smooth: Boolean): Boolean = false

	override fun getCurrentState(): ReaderState? {
		val page = spreads().getOrNull(pager.currentPage)?.pages?.first() ?: return null
		return ReaderState(chapterId = page.chapterId, page = page.index, scroll = 0)
	}

	override fun jumpTo(position: Int, scroll: Int) = switchPageTo(position, smooth = false)

	override fun zoomIn() = zoomBy(PAGE_ZOOM_STEP)

	override fun zoomOut() = zoomBy(1f / PAGE_ZOOM_STEP)

	override fun onKeyDown(key: Key): Boolean = when (key.zoomKey()) {
		ZoomKey.IN -> zoomIn()
		ZoomKey.OUT -> zoomOut()
		ZoomKey.RESET -> forCurrentPages { it.resetZoom() }
		null -> null
	} != null

	private fun zoomBy(factor: Float) = forCurrentPages { it.animateZoomBy(factor) }

	private fun forCurrentPages(action: suspend (PageZoomState) -> Unit) {
		spreads().getOrNull(pager.currentPage)?.pages?.forEach { page ->
			zoomStates[page.key]?.let { scope.launch { action(it) } }
		}
	}

	private fun turnTo(index: Int, isSmooth: Boolean) {
		val target = index.coerceIn(0, (spreads().size - 1).coerceAtLeast(0))
		scope.launch {
			if (isSmooth) pager.animateScrollToPage(target) else pager.scrollToPage(target)
		}
	}
}
