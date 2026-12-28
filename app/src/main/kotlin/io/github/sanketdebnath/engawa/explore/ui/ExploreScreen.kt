package io.github.sanketdebnath.engawa.explore.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DeckActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCaption
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.ui.compose.DeckFrame
import io.github.sanketdebnath.engawa.core.ui.compose.FlipCard
import io.github.sanketdebnath.engawa.core.ui.compose.fadeBehindButtons
import io.github.sanketdebnath.engawa.core.ui.compose.fadeIntoNeighbours
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.ui.compose.hidesMainBar
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import io.github.sanketdebnath.engawa.library.ui.HeaderListener
import io.github.sanketdebnath.engawa.library.ui.LibraryHeader
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.PaneMargin
import io.github.sanketdebnath.engawa.library.ui.SelectionHeader
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.library.ui.paneWidthDp
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_dice

private const val ACCOUNT_DELAY_MS = 1000L

interface ExploreListener : HeaderListener, SourceCardListener, ExplorePromoListener {

	fun onOpenSource(card: SourceCard)

	fun onCheckClick(card: SourceCard)

	/** Offered for a source that stopped working, to take its manga to other sources. */
	fun onMoveClick(card: SourceCard)

	fun onOpenCatalogue()

	fun onSelectionModeChanged(isSelecting: Boolean)

	fun onSelectionAction(action: SourceAction, cards: List<SourceCard>)
}

@Composable
fun ExploreScreen(
	items: List<SourceDeckItem>?,
	promo: ExplorePromo?,
	menu: List<LibraryMenuItem>,
	isGrid: Boolean,
	accountOf: @Composable (card: SourceCard, isAsked: Boolean) -> SourceAccount?,
	scrollToStart: Flow<Unit>,
	listener: ExploreListener,
	isBusy: Boolean = false,
) {
	val sources = items.orEmpty()
	val latestSources by rememberUpdatedState(sources)
	val pagerState = rememberPagerState { latestSources.size }
	val gridState = rememberLazyGridState()
	var isTurned by rememberSaveable { mutableStateOf(false) }
	var selection by rememberSaveable { mutableStateOf(emptyList<String>()) }
	val selected = remember(sources, selection) {
		sources.filterIsInstance<SourceDeckItem.Source>().filter { it.key in selection }.map { it.card }
	}
	val isSelecting = selected.isNotEmpty()
	val showsGrid = isGrid || isSelecting
	LaunchedEffect(isSelecting) { listener.onSelectionModeChanged(isSelecting) }
	// Scrolling something that is not laid out suspends for good, and no later request would be heard
	val isLoaded = items != null
	LaunchedEffect(scrollToStart, showsGrid, isLoaded) {
		if (isLoaded) {
			scrollToStart.collect {
				if (showsGrid) gridState.animateScrollToItem(0) else pagerState.animateScrollToPage(0)
			}
		}
	}
	val window = LocalConfiguration.current
	val hasPane = !showsGrid && sources.isNotEmpty() && hasRoomForPane(window.screenWidthDp, window.screenHeightDp)
	val paneWidth = paneWidthDp(window.screenWidthDp)
	BackHandler(enabled = isTurned && !showsGrid && !hasPane) { isTurned = false }
	BackHandler(enabled = isSelecting) { selection = emptyList() }
	val toggle = { key: String ->
		selection = if (key in selection) selection - key else selection + key
	}

	val insets = WindowInsets.systemBars.asPaddingValues()
	val direction = LocalLayoutDirection.current
	val sidePadding = PaddingValues(
		start = insets.calculateStartPadding(direction),
		end = insets.calculateEndPadding(direction) + if (hasPane) paneWidth.dp + PaneMargin else 0.dp,
	)
	Surface(
		Modifier
			.fillMaxSize()
			.glassSource(),
		color = MaterialTheme.colorScheme.surface,
	) {
		if (!showsGrid) {
			SourceBackdrop(sources.getOrNull(pagerState.currentPage)?.color() ?: Color.Transparent)
		}
		Column(
			Modifier
				.padding(sidePadding)
				.padding(top = insets.calculateTopPadding()),
		) {
			if (isSelecting) {
				SelectionHeader(
					count = selected.size,
					// Picking at random is not a selection action, but one source has to keep it in the grid
					overflow = selected.singleOrNull()?.let { card ->
						listOf(
							LibraryMenuItem(stringResource(R.string.source_random), Res.drawable.ic_dice) {
								listener.onRandomClick(card)
								selection = emptyList()
							},
						)
					}.orEmpty(),
					onClose = { selection = emptyList() },
					onSelectAll = { selection = sources.filterIsInstance<SourceDeckItem.Source>().map { it.key } },
				)
			} else {
				LibraryHeader(stringResource(R.string.explore), menu, isGrid, listener)
			}
			when {
				items == null -> LoadingMark(Modifier.fillMaxSize())
				showsGrid -> LazyVerticalGrid(
					columns = GridCells.Adaptive(160.dp),
					modifier = Modifier
						.hidesMainBar(gridState)
						.fadeBehindButtons(),
					state = gridState,
					contentPadding = PaddingValues(
						start = 16.dp,
						end = 16.dp,
						top = 4.dp,
						bottom = insets.calculateBottomPadding() + 16.dp,
					),
					horizontalArrangement = Arrangement.spacedBy(10.dp),
					verticalArrangement = Arrangement.spacedBy(10.dp),
				) {
					// Always there: an item inserted later above the first one would stay scrolled out of sight
					item(key = "promo", span = { GridItemSpan(maxLineSpan) }) {
						if (promo != null && !isSelecting) {
							ExplorePromoRow(promo, listener)
						}
					}
					items(sources, key = { it.key }) { item ->
						SourceTile(
							item = item,
							isSelected = item.key in selection,
							onClick = {
								when (item) {
									is SourceDeckItem.Source -> if (isSelecting) {
										toggle(item.key)
									} else {
										listener.onOpenSource(item.card)
									}

									is SourceDeckItem.Add -> listener.onOpenCatalogue()
								}
							},
							onLongClick = if (item is SourceDeckItem.Source) {
								{ toggle(item.key) }
							} else {
								null
							},
						)
					}
				}

				else -> Column(Modifier.padding(bottom = insets.calculateBottomPadding())) {
					if (promo != null) {
						ExplorePromoRow(promo, listener, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
					}
					DeckFrame(
						items = sources,
						latestItems = { latestSources },
						key = { it.key },
						pagerState = pagerState,
						caption = { DeckCaption(it.title(), it.caption()) },
						actions = {
							SourceActions(it, isTurned, { isTurned = !isTurned }.takeUnless { hasPane }, listener)
						},
						thumbnail = { item, isCurrent, onClick -> SourceThumbnail(item, isCurrent, onClick) },
					) { item ->
						when (item) {
							is SourceDeckItem.Add -> ClickableFront(
								item = item,
								label = item.title(),
								onClick = { if (isCurrent) listener.onOpenCatalogue() else show() },
							)

							is SourceDeckItem.Source -> {
								val isBackShown = isTurned && isSettled && !hasPane
								// Reading the account state asks the site, so only the turned card does it
								val account = if (isBackShown) accountOf(item.card, true) else null
								FlipCard(
									isTurned = isBackShown,
									front = {
										ClickableFront(
											item = item,
											label = when {
												!isCurrent -> stringResource(R.string.deck_show_title, item.title())
												hasPane -> item.mainActionLabel()
												else -> stringResource(R.string.deck_turn_over, item.title())
											},
											onClick = {
												when {
													!isCurrent -> show()
													hasPane -> listener.onMainAction(item.card)
													else -> isTurned = true
												}
											},
											onLongClick = {
												// Selecting switches to the grid, which has to open where the card was
												val index = sources.indexOfFirst { it.key == item.key }
												// The first item of the grid is the promo
												gridState.requestScrollToItem(index + 1)
												toggle(item.key)
											},
										)
									},
									back = { SourceCardBack(item.card, account, listener) },
								)
							}
						}
					}
				}
			}
		}
		sources.getOrNull(pagerState.settledPage)?.takeIf { hasPane }?.let { item ->
			val account = key(item.key) {
				// Reading the account state asks the site, which a card that is only passed must not do
				val isStaying by produceState(false) {
					delay(ACCOUNT_DELAY_MS)
					value = true
				}
				if (isStaying && item is SourceDeckItem.Source) accountOf(item.card, false) else null
			}
			Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
				SourcePane(item, paneWidth, account, listener)
			}
		}
		if (isBusy) {
			LoadingMark(Modifier.fillMaxSize())
		}
	}
	if (isSelecting) {
		val actions = sourceActions(selected.map { it.toSelected() })
		Box(Modifier.padding(sidePadding)) {
			SourceSelectionBar(
				actions = actions,
				bottomPadding = (insets.calculateBottomPadding() - SourceSelectionBarHeight).coerceAtLeast(12.dp),
			) { action ->
				listener.onSelectionAction(action, selected)
				selection = emptyList()
			}
		}
	}
}

@Composable
private fun SourceBackdrop(color: Color) {
	val tint by animateColorAsState(color, label = "sourceBackdrop")
	Box(
		Modifier
			.fillMaxWidth()
			.fillMaxHeight(0.8f)
			.fadeIntoNeighbours()
			.background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.5f), Color.Transparent))),
	)
}

@Composable
private fun ClickableFront(
	item: SourceDeckItem,
	label: String,
	onClick: () -> Unit,
	onLongClick: (() -> Unit)? = null,
) = SourceFront(
	item = item,
	coverWidth = 142.dp,
	modifier = Modifier
		.fillMaxSize()
		.clip(DeckCardShape)
		.combinedClickable(
			onClickLabel = label,
			role = Role.Button,
			onLongClickLabel = if (onLongClick != null) stringResource(R.string.deck_select) else null,
			onLongClick = onLongClick,
			onClick = onClick,
		),
)

private fun ExploreListener.onMainAction(card: SourceCard) = when {
	card.isBroken -> onMoveClick(card)
	card.needsCheck -> onCheckClick(card)
	else -> onOpenSource(card)
}

@Composable
private fun SourceActions(
	item: SourceDeckItem,
	isTurned: Boolean,
	onTurn: (() -> Unit)?,
	listener: ExploreListener,
) {
	when (item) {
		is SourceDeckItem.Add -> DeckActionRow(
			label = stringResource(R.string.source_open_catalogue),
			onClick = listener::onOpenCatalogue,
		)

		is SourceDeckItem.Source -> DeckActionRow(
			label = item.mainActionLabel(),
			onClick = { listener.onMainAction(item.card) },
			turnIcon = if (isTurned) R.drawable.ic_images else R.drawable.ic_info_outline,
			turnLabel = stringResource(if (isTurned) R.string.source_show_front else R.string.source_about),
			onTurn = onTurn,
		)
	}
}
