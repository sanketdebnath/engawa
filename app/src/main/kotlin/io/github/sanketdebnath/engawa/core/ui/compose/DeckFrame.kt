package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val CARD_RATIO = 274f / 392f
private const val CARD_WIDTH_FRACTION = 0.703f
private const val NEIGHBOUR_SCALE = 0.92f
private val CardGap = 12.dp
private val MaxCardHeight = 700.dp

/** Wider buttons would leave the reach of the thumb and look like banners on a tablet. */
val MaxActionsWidth = 480.dp
private val MinWidthForActionIcon = 160.dp
private val EndFade = 64.dp
private val ShortScreen = 440.dp
private val TitleHeight = 42.sp
private val MaxTitleHeight = 60.dp

val DeckCardShape = RoundedCornerShape(40.dp)
val DeckThumbnailWidth = 48.dp
val DeckThumbnailHeight = 60.dp

/** The size of a card in the room there is for the Deck, so that a loading Deck can have the same. */
fun deckCardSize(roomWidth: Dp, roomHeight: Dp): DpSize {
	val height = min(roomHeight, roomWidth * CARD_WIDTH_FRACTION / CARD_RATIO).coerceAtMost(MaxCardHeight)
	return DpSize(height * CARD_RATIO, height)
}

/** Where a card is in the Deck. [show] brings it to the middle. */
class DeckCardScope(
	val isCurrent: Boolean,
	val isSettled: Boolean,
	val show: () -> Unit,
)

/**
 * One large card at a time, its caption and actions, and small ones below to jump between them.
 * On short screens the caption and actions move beside the card.
 *
 * @param latestItems the list [pagerState] counts its pages from. The pager can ask for a page before [items] has
 * been passed down again, so its keys and pages have to come from the same place as its count.
 */
@Composable
fun <T> DeckFrame(
	items: List<T>,
	latestItems: () -> List<T>,
	key: (T) -> Any,
	pagerState: PagerState,
	caption: @Composable (T) -> Unit,
	actions: @Composable (T) -> Unit,
	thumbnail: @Composable (item: T, isCurrent: Boolean, onClick: () -> Unit) -> Unit,
	modifier: Modifier = Modifier,
	card: @Composable DeckCardScope.(T) -> Unit,
) {
	val current = items[pagerState.currentPage.coerceIn(items.indices)]
	BoxWithConstraints(modifier) {
		if (maxHeight < ShortScreen) {
			Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
				DeckCards(
					latestItems, key, pagerState, card,
					Modifier
						.weight(1f)
						.fillMaxHeight()
						.fadeOutAtEnd(),
				)
				Column(
					modifier = Modifier
						.weight(1f)
						.padding(horizontal = 24.dp),
					verticalArrangement = Arrangement.spacedBy(16.dp),
				) {
					caption(current)
					actions(current)
				}
			}
		} else {
			Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
				DeckCards(
					latestItems, key, pagerState, card,
					Modifier
						.weight(1f)
						.fillMaxWidth(),
				)
				Box(Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp)) { caption(current) }
				Box(
					Modifier
						.widthIn(max = MaxActionsWidth)
						.padding(start = 24.dp, end = 24.dp, top = 16.dp),
				) { actions(current) }
				DeckStrip(items, key, pagerState, thumbnail, Modifier.padding(top = 12.dp, bottom = 4.dp))
			}
		}
	}
}

/** Beside the caption the next card ends in the middle of the screen, where nothing covers its cut edge. */
private fun Modifier.fadeOutAtEnd(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
	.drawWithContent {
		drawContent()
		val isLtr = layoutDirection == LayoutDirection.Ltr
		val end = if (isLtr) size.width else 0f
		val start = if (isLtr) end - EndFade.toPx() else EndFade.toPx()
		drawRect(
			brush = Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = start, endX = end),
			blendMode = BlendMode.DstIn,
		)
	}

@Composable
private fun <T> DeckCards(
	latestItems: () -> List<T>,
	key: (T) -> Any,
	pagerState: PagerState,
	card: @Composable DeckCardScope.(T) -> Unit,
	modifier: Modifier,
) {
	val scope = rememberCoroutineScope()
	BoxWithConstraints(modifier) {
		val (cardWidth, cardHeight) = deckCardSize(maxWidth, maxHeight)
		HorizontalPager(
			state = pagerState,
			modifier = Modifier.fillMaxSize(),
			contentPadding = PaddingValues(horizontal = (maxWidth - cardWidth) / 2),
			pageSize = PageSize.Fixed(cardWidth),
			beyondViewportPageCount = 1,
			pageSpacing = CardGap,
			flingBehavior = rememberCardFling(pagerState),
			verticalAlignment = Alignment.CenterVertically,
			key = { index -> key(latestItems()[index]) },
		) { page ->
			val item = latestItems().getOrNull(page) ?: return@HorizontalPager
			Box(
				Modifier
					.size(cardWidth, cardHeight)
					.graphicsLayer {
						// PagerState has a function for this, but it throws for a card that was just removed
						val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
						val distance = (position - page).absoluteValue.coerceAtMost(1f)
						val scale = lerp(1f, NEIGHBOUR_SCALE, distance)
						scaleX = scale
						scaleY = scale
					},
			) {
				DeckCardScope(
					isCurrent = page == pagerState.currentPage,
					isSettled = page == pagerState.settledPage,
					show = { scope.launch { pagerState.animateScrollToPage(page) } },
				).card(item)
			}
		}
	}
}

@Composable
private fun <T> DeckStrip(
	items: List<T>,
	key: (T) -> Any,
	pagerState: PagerState,
	thumbnail: @Composable (item: T, isCurrent: Boolean, onClick: () -> Unit) -> Unit,
	modifier: Modifier,
) {
	val listState = rememberLazyListState(pagerState.currentPage)
	val scope = rememberCoroutineScope()
	LaunchedEffect(pagerState, listState) {
		snapshotFlow { pagerState.currentPage }.collectLatest { listState.animateScrollToItem(it) }
	}
	BoxWithConstraints(modifier.fillMaxWidth()) {
		LazyRow(
			state = listState,
			modifier = Modifier
				.fillMaxWidth()
				.height(DeckThumbnailHeight),
			contentPadding = PaddingValues(horizontal = (maxWidth - DeckThumbnailWidth) / 2),
		) {
			itemsIndexed(items, key = { _, item -> key(item) }) { index, item ->
				thumbnail(item, index == pagerState.currentPage) {
					scope.launch { pagerState.animateScrollToPage(index) }
				}
			}
		}
	}
}

/** Turns over in place. With animations removed in system settings, Compose skips to the other side. */
@Composable
fun FlipCard(
	isTurned: Boolean,
	modifier: Modifier = Modifier,
	front: @Composable () -> Unit,
	back: @Composable () -> Unit,
) {
	val angle by animateFloatAsState(
		targetValue = if (isTurned) 180f else 0f,
		animationSpec = spring(dampingRatio = 0.72f, stiffness = 160f),
		label = "turn",
	)
	val isBackVisible by remember { derivedStateOf { angle > 90f } }
	Box(
		modifier
			.fillMaxSize()
			.graphicsLayer {
				rotationY = angle
				cameraDistance = 16f * density
			},
	) {
		if (isBackVisible) {
			Surface(
				modifier = Modifier
					.fillMaxSize()
					.graphicsLayer { rotationY = 180f },
				shape = DeckCardShape,
				color = MaterialTheme.colorScheme.surfaceContainerLow,
				contentColor = MaterialTheme.colorScheme.onSurface,
				content = back,
			)
		} else {
			front()
		}
	}
}

@Composable
fun DeckCaption(title: String, support: String) {
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		// Always the same height, so that the Deck stays still while titles of one and two lines pass by
		val height = with(LocalDensity.current) { TitleHeight.toDp().coerceAtMost(MaxTitleHeight) }
		Box(Modifier.height(height), contentAlignment = Alignment.Center) {
			val style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 1.15.em)
			Text(
				text = title,
				autoSize = shrinkToFit(style, smallest = 16.dp),
				style = style,
				textAlign = TextAlign.Center,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
		Text(
			text = support,
			style = MaterialTheme.typography.bodyLarge,
			textAlign = TextAlign.Center,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

/** The next action, joined to the button that turns the card. Without [onTurn] it stands alone. */
@Composable
fun DeckActionRow(
	label: String,
	onClick: () -> Unit,
	@DrawableRes icon: Int = 0,
	@DrawableRes turnIcon: Int = 0,
	turnLabel: String = "",
	onTurn: (() -> Unit)? = null,
	isEnabled: Boolean = true,
) {
	val colors = MaterialTheme.colorScheme
	Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
		PressableSurface(
			onClick = onClick,
			corners = Corners.row(0, if (onTurn == null) 1 else 2, 32.dp, 12.dp),
			color = if (isEnabled) colors.primary else colors.surfaceContainerHigh,
			contentColor = if (isEnabled) colors.onPrimary else colors.onSurfaceVariant,
			isEnabled = isEnabled,
			modifier = Modifier
				.weight(1f)
				.height(64.dp),
		) {
			BoxWithConstraints(contentAlignment = Alignment.Center) {
				// With a pane beside the Deck, a phone on its side has no room for both, and the words say more
				val hasIcon = icon != 0 && maxWidth >= MinWidthForActionIcon
				Row(
					modifier = Modifier.padding(horizontal = 16.dp),
					horizontalArrangement = Arrangement.spacedBy(10.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					if (hasIcon) {
						Icon(painterResource(icon), contentDescription = null)
					}
					Text(
						text = label,
						autoSize = shrinkToFit(MaterialTheme.typography.titleMedium),
						style = MaterialTheme.typography.titleMedium,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
		}
		if (onTurn != null) {
			PressableSurface(
				onClick = onTurn,
				corners = Corners.row(1, 2, 32.dp, 12.dp),
				color = MaterialTheme.colorScheme.secondaryContainer,
				modifier = Modifier.size(72.dp, 64.dp),
			) {
				Box(contentAlignment = Alignment.Center) {
					Icon(painterResource(turnIcon), contentDescription = turnLabel)
				}
			}
		}
	}
}

/** One of the two sides on the back of a card. */
@Composable
fun CardTab(title: String, index: Int, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = if (isSelected) Corners(24.dp) else Corners.row(index, 2, 24.dp),
		color = if (isSelected) colors.onSurface else colors.surfaceContainerHigh,
		contentColor = if (isSelected) colors.surface else colors.onSurface,
		modifier = modifier
			.height(48.dp)
			.semantics { selected = isSelected },
	) {
		Box(contentAlignment = Alignment.Center) {
			val style = MaterialTheme.typography.labelLarge
			Text(title, Modifier.padding(horizontal = 6.dp), autoSize = shrinkToFit(style), style = style, maxLines = 1)
		}
	}
}
