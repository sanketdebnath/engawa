package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.util.lerp
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.next_manga
import io.github.sanketdebnath.engawa.desktop.resources.previous_manga
import io.github.sanketdebnath.engawa.desktop.resources.show_title
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

private const val NEIGHBOUR_SCALE = 0.92f

/** One turn of the wheel sends several events, and each would move the Deck by one. */
private const val WHEEL_PAUSE_MS = 180L

private val CardGap = 14.dp
private val CardShape = RoundedCornerShape(40.dp)
private val DeckTop = 132.dp
private val CaptionHeight = 295.dp

/**
 * Large cards of which one is in the middle, with what can be done with it below and all of them in a strip.
 *
 * @param isCompact puts the caption beside the card, for windows without a pane
 * @param onOpen called for a click on the card in the middle
 * @param stripEnd stands after the last item of the strip
 */
@Composable
fun <T> CardDeck(
	items: List<T>,
	current: T,
	keyOf: (T) -> Any,
	titleOf: (T) -> String,
	steps: Flow<Int>,
	isCompact: Boolean,
	onChoose: (T) -> Unit,
	onOpen: () -> Unit,
	card: @Composable (T, Modifier) -> Unit,
	thumbnail: @Composable (T, isCurrent: Boolean) -> Unit,
	onNearEnd: () -> Unit = {},
	stripEnd: (@Composable () -> Unit)? = null,
	caption: @Composable () -> Unit,
) {
	val latestItems by rememberUpdatedState(items)
	val pager = rememberPagerState(items.indexOf(current).coerceAtLeast(0)) { latestItems.size }
	LaunchedEffect(pager) {
		// The key also changes when the item in the middle is removed and the next one takes its place
		snapshotFlow { pager.layoutInfo.visiblePagesInfo.firstOrNull { it.index == pager.currentPage }?.key }
			.collect { key -> latestItems.firstOrNull { keyOf(it) == key }?.let(onChoose) }
	}
	LaunchedEffect(pager, items.size) {
		snapshotFlow { pager.currentPage }.filter { it >= items.size - LOAD_AHEAD }.collect { onNearEnd() }
	}
	val scope = rememberCoroutineScope()
	val show: (Int) -> Unit = { page ->
		scope.launch { pager.animateScrollToPage(page.coerceIn(latestItems.indices)) }
	}
	LaunchedEffect(steps, pager) { steps.collect { show(pager.targetPage + it) } }
	val cards = @Composable { cardHeight: Dp, startPadding: Dp, modifier: Modifier ->
		Cards(items, pager, cardHeight, startPadding, keyOf, titleOf, show, onOpen, card, modifier)
	}
	BoxWithConstraints(Modifier.fillMaxSize()) {
		if (isCompact) {
			val cardHeight = min(maxHeight - DeckTop - 40.dp, maxWidth * 0.42f / COVER_RATIO)
			val cardsWidth = maxWidth * 0.55f
			Row(Modifier.fillMaxSize().padding(top = DeckTop, bottom = 40.dp)) {
				cards(cardHeight, 28.dp, Modifier.width(cardsWidth))
				Column(
					Modifier.weight(1f).height(cardHeight).padding(start = 20.dp, end = 32.dp),
					verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
				) {
					Text(
						titleOf(current),
						style = MaterialTheme.typography.headlineSmall,
						maxLines = 3,
						overflow = TextOverflow.Ellipsis,
					)
					caption()
				}
			}
		} else {
			val cardHeight = min(maxHeight - DeckTop - CaptionHeight, maxWidth * 0.6f / COVER_RATIO)
			val cardWidth = cardHeight * COVER_RATIO
			Column(Modifier.fillMaxSize().padding(top = DeckTop), horizontalAlignment = Alignment.CenterHorizontally) {
				Box(Modifier.fillMaxWidth().height(cardHeight)) {
					cards(cardHeight, (this@BoxWithConstraints.maxWidth - cardWidth) / 2, Modifier.fillMaxSize())
					StepButtons(pager, items.lastIndex, show)
				}
				Column(
					Modifier.width(cardWidth.coerceAtLeast(280.dp)).padding(top = 19.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(12.dp),
				) { caption() }
				Spacer(Modifier.weight(1f))
				Strip(items, pager, keyOf, titleOf, show, thumbnail, stripEnd)
				Spacer(Modifier.height(40.dp))
			}
		}
	}
}

@Composable
private fun <T> Cards(
	items: List<T>,
	pager: PagerState,
	cardHeight: Dp,
	startPadding: Dp,
	keyOf: (T) -> Any,
	titleOf: (T) -> String,
	show: (Int) -> Unit,
	onOpen: () -> Unit,
	card: @Composable (T, Modifier) -> Unit,
	modifier: Modifier,
) {
	val cardWidth = cardHeight * COVER_RATIO
	var lastTurn by remember { mutableLongStateOf(0L) }
	HorizontalPager(
		state = pager,
		modifier = modifier
			.height(cardHeight)
			.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
			.fadeSides(start = if (startPadding < cardWidth / 4) 0.02f else 0.13f, end = 0.87f)
			.onPointerEvent(PointerEventType.Scroll) { event ->
				val change = event.changes.first()
				val delta = change.scrollDelta.x + change.scrollDelta.y
				if (delta != 0f && change.uptimeMillis - lastTurn > WHEEL_PAUSE_MS) {
					lastTurn = change.uptimeMillis
					show(pager.targetPage + if (delta > 0) 1 else -1)
				}
				change.consume()
			},
		contentPadding = PaddingValues(start = startPadding, end = startPadding),
		pageSize = PageSize.Fixed(cardWidth),
		beyondViewportPageCount = 1,
		// A neighbour shrinks around its middle, which widens the gap
		pageSpacing = CardGap - cardWidth * ((1f - NEIGHBOUR_SCALE) / 2),
		key = { page -> items.getOrNull(page)?.let(keyOf) ?: page },
	) { page ->
		val item = items.getOrNull(page) ?: return@HorizontalPager
		val isCurrent = page == pager.currentPage
		val label = if (isCurrent) titleOf(item) else stringResource(Res.string.show_title, titleOf(item))
		card(
			item,
			Modifier
				.size(cardWidth, cardHeight)
				.graphicsLayer {
					val position = pager.currentPage + pager.currentPageOffsetFraction
					val scale = lerp(1f, NEIGHBOUR_SCALE, (position - page).absoluteValue.coerceAtMost(1f))
					scaleX = scale
					scaleY = scale
				}
				.clip(CardShape)
				.clickable(role = Role.Button) { if (isCurrent) onOpen() else show(page) }
				.semantics { contentDescription = label },
		)
	}
}

@Composable
private fun StepButtons(pager: PagerState, lastPage: Int, show: (Int) -> Unit) {
	val ground = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
	Box(Modifier.fillMaxSize().padding(horizontal = 56.dp)) {
		if (pager.currentPage > 0) {
			RoundButton(
				Icons.ChevronLeft, stringResource(Res.string.previous_manga), { show(pager.targetPage - 1) },
				Modifier.align(Alignment.CenterStart).then(ground),
			)
		}
		if (pager.currentPage < lastPage) {
			RoundButton(
				Icons.ChevronRight, stringResource(Res.string.next_manga), { show(pager.targetPage + 1) },
				Modifier.align(Alignment.CenterEnd).then(ground),
			)
		}
	}
}

@Composable
private fun <T> Strip(
	items: List<T>,
	pager: PagerState,
	keyOf: (T) -> Any,
	titleOf: (T) -> String,
	show: (Int) -> Unit,
	thumbnail: @Composable (T, isCurrent: Boolean) -> Unit,
	stripEnd: (@Composable () -> Unit)?,
) = BoxWithConstraints {
	val list = rememberLazyListState(pager.currentPage)
	val itemWidth = 52.dp
	val contentWidth = itemWidth * (items.size + if (stripEnd != null) 1 else 0)
	LaunchedEffect(pager, list) {
		snapshotFlow { pager.currentPage }.collect { page ->
			val shown = list.layoutInfo.visibleItemsInfo
			// Moving a strip that shows everything would only shake it
			if (shown.none { it.index == page }) {
				list.animateScrollToItem(page)
			}
		}
	}
	LazyRow(
		Modifier.fillMaxWidth().height(64.dp),
		state = list,
		contentPadding = PaddingValues(horizontal = ((maxWidth - contentWidth) / 2).coerceAtLeast(RailWidth / 2)),
	) {
		itemsIndexed(items, key = { _, item -> keyOf(item) }) { index, item ->
			val label = stringResource(Res.string.show_title, titleOf(item))
			val isCurrent = index == pager.currentPage
			Box(
				Modifier
					.size(itemWidth, 64.dp)
					.clickable(role = Role.Button) { show(index) }
					.semantics {
						contentDescription = label
						selected = isCurrent
					},
				contentAlignment = Alignment.Center,
			) { thumbnail(item, isCurrent) }
		}
		stripEnd?.let {
			item { Box(Modifier.size(itemWidth, 64.dp), contentAlignment = Alignment.Center) { it() } }
		}
	}
}
