package io.github.sanketdebnath.engawa.library.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.ui.compose.hidesMainBar
import io.github.sanketdebnath.engawa.core.ui.compose.reachIntoMargins
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.main.ui.ContinueButton

private const val LOAD_MORE_DISTANCE = 6

private val SideMargin = 16.dp

/** The bottom inset includes the main bar, and the selection bar takes that bar's place. */
private val SelectionBarHeight = 64.dp

/** Lets the last row scroll clear of the continue button. */
private val ContinueButtonSpace = 56.dp

/**
 * @param scrollToStart emits when the open section is tapped again
 * @param firstCoverAction what an empty library offers, or null to show the list's own message
 * @param place set when the list was opened from another screen, so there is no main bar below it
 * @param captionOf the line under the title of a card, or null for how far the reader is
 * @param header replaces the usual header, for example with a search field
 * @param failure replaces the usual message when the list did not load
 * @param onRefresh loads the list again when the grid is pulled down, or null if there is nothing to load
 * @param onContinue opens the last manga from a button over the grid, or null for no button
 * @param pane set where the details can stand beside the list
 */
@Composable
fun LibraryScreen(
	title: String,
	menu: List<LibraryMenuItem>,
	state: LibraryState,
	isGrid: Boolean,
	gridScale: Float,
	actions: List<LibraryAction>,
	progress: DeckProgress?,
	back: DeckBack,
	scrollToStart: Flow<Unit>,
	firstCoverAction: (() -> Unit)?,
	onCardChange: (MangaListModel?, Boolean) -> Unit,
	onRetryBack: () -> Unit,
	listener: LibraryListener,
	place: PlaceHeader? = null,
	captionOf: (@Composable (MangaListModel) -> String?)? = null,
	header: (@Composable () -> Unit)? = null,
	failure: (@Composable (ErrorState) -> Unit)? = null,
	isRefreshing: Boolean = false,
	onRefresh: (() -> Unit)? = null,
	onContinue: (() -> Unit)? = null,
	pane: PaneSelection? = null,
	marksFavourites: Boolean = false,
) {
	val covers = state.content as? LibraryContent.Covers
	val manga = covers?.manga.orEmpty()
	val currentManga by rememberUpdatedState(manga)
	val pagerState = rememberPagerState { currentManga.size }
	val gridState = rememberLazyGridState()
	var isTurned by rememberSaveable { mutableStateOf(false) }
	var selection by rememberSaveable { mutableStateOf(emptyList<Long>()) }
	val selected = remember(manga, selection) { manga.filter { it.id in selection } }
	val isSelecting = selected.isNotEmpty()
	val showsGrid = isGrid || isSelecting

	LaunchedEffect(isSelecting) { listener.onSelectionModeChanged(isSelecting) }
	// Scrolling something that is not laid out suspends for good, and no later request would be heard
	val hasCovers = covers != null
	LaunchedEffect(scrollToStart, showsGrid, hasCovers) {
		if (hasCovers) {
			scrollToStart.collect {
				if (showsGrid) gridState.animateScrollToItem(0) else pagerState.animateScrollToPage(0)
			}
		}
	}
	// The button belongs to the grid, because every card of the Deck has its own
	val continueAction = onContinue.takeIf { isGrid && !isSelecting && covers != null }
	LoadMoreEffect(pagerState, gridState, manga.size, listener)
	val current = manga.getOrNull(pagerState.settledPage)
	val hasPane = pane?.isShown == true
	val shownItem = if (hasPane) {
		val ids = remember(manga) { manga.map { it.id } }
		manga.getOrNull(paneIndex(ids, showsGrid, pane?.tappedId ?: NO_SELECTION, pagerState.settledPage))
	} else {
		current.takeUnless { showsGrid }
	}
	LaunchedEffect(shownItem?.id, isTurned, showsGrid, hasPane) {
		// The pane shows what a turned card does, so it loads the same
		onCardChange(shownItem, if (hasPane) shownItem != null else isTurned)
	}
	// So that the pane keeps the card in front when the Deck turns into the grid
	LaunchedEffect(current?.id, showsGrid) {
		if (!showsGrid && current != null) pane?.onSelect?.invoke(current.id)
	}
	BackHandler(enabled = isTurned && !showsGrid && !hasPane) { isTurned = false }
	BackHandler(enabled = isSelecting) { selection = emptyList() }

	val insets = WindowInsets.systemBars.asPaddingValues()
	val direction = LocalLayoutDirection.current
	val sidePadding = PaddingValues(
		start = insets.calculateStartPadding(direction),
		// The pane stands at the end of the window and keeps itself clear of it
		end = if (hasPane) 0.dp else insets.calculateEndPadding(direction),
	)
	val toggle = { item: MangaListModel ->
		selection = if (item.id in selection) selection - item.id else selection + item.id
	}
	Surface(
		Modifier
			.fillMaxSize()
			.glassSource(),
		color = MaterialTheme.colorScheme.surface,
	) {
		if (!showsGrid) {
			CoverBackdrop(
				item = manga.getOrNull(pagerState.currentPage),
				modifier = Modifier
					.fillMaxWidth()
					.fillMaxHeight(0.8f),
			)
		}
		Column(
			Modifier
				.padding(sidePadding)
				.padding(top = insets.calculateTopPadding()),
		) {
			if (isSelecting) {
				SelectionHeader(
					count = selected.size,
					overflow = actions.availableFor(selected).filterNot { it.isInBar }.map { action ->
						LibraryMenuItem(stringResource(action.title), action.icon) {
							listener.onSelectionAction(action, selected)
							selection = emptyList()
						}
					},
					onClose = { selection = emptyList() },
					onSelectAll = { selection = manga.map { it.id } },
				)
			} else if (header != null) {
				header()
			} else {
				LibraryHeader(title, menu, isGrid, listener, place = place)
			}
			if (covers != null && showsGrid) {
				val context = LocalContext.current
				val gridPadding = PaddingValues(
					start = SideMargin,
					end = SideMargin,
					top = 4.dp,
					bottom = insets.calculateBottomPadding() + 16.dp +
						(if (isSelecting && place != null) SelectionBarHeight else 0.dp) +
						if (continueAction != null) ContinueButtonSpace else 0.dp,
				)
				RefreshBox(isRefreshing, onRefresh) {
					CoverGrid(
						rows = covers.rows,
						gridState = gridState,
						gridScale = gridScale,
						selectedIds = selection.toSet(),
						contentPadding = gridPadding,
						onClick = { item ->
							when {
								isSelecting -> toggle(item)
								hasPane -> {
									pane?.onSelect?.invoke(item.id)
									// So that switching to the Deck opens on the same manga
									pagerState.requestScrollToPage(manga.indexOfFirst { it.id == item.id })
								}

								else -> listener.onOpenDetails(item)
							}
						},
						onLongClick = toggle,
						header = { ListExtras(state, showFilters = true, listener) },
						modifier = Modifier.hidesMainBar(gridState),
						footer = state.footer,
						onFooterClick = listener::onFooterClick,
						marksFavourites = marksFavourites,
					)
					FastScroller(gridState, gridPadding) { index, _ ->
						// The first item of the grid is its header, so rows are one behind
						val header = covers.rows.take(index).lastOrNull { it is ListHeader } as? ListHeader
						header?.getText(context)?.toString()
					}
				}
			} else {
				Column(Modifier.padding(bottom = insets.calculateBottomPadding())) {
					Box(Modifier.padding(horizontal = SideMargin)) {
						ListExtras(state, showFilters = state.hasActiveFilter, listener)
					}
					when (val content = state.content) {
						is LibraryContent.Covers -> Deck(
							items = manga,
							latestItems = { currentManga },
							pagerState = pagerState,
							isTurned = isTurned && !hasPane,
							hasPane = hasPane,
							progress = progress,
							back = back,
							onTurnedChange = { isTurned = it },
							onLongClick = { item ->
								// Selecting switches to the grid, which has to open where the card was
								val row = content.rows.indexOfFirst { it is MangaListModel && it.id == item.id }
								// The first item of the grid is its header
								gridState.requestScrollToItem(row + 1)
								toggle(item)
							},
							onRetryBack = onRetryBack,
							listener = listener,
							captionOf = captionOf,
						)

						is LibraryContent.Empty -> EmptyDeck(
							state = content.state,
							firstCoverAction = firstCoverAction.takeUnless { state.hasActiveFilter },
							onAction = { listener.onEmptyActionClick(content.state) },
						)

						is LibraryContent.Failed -> if (failure != null) {
							failure(content.state)
						} else {
							FailedDeck(
								state = content.state,
								onRetry = { listener.onRetryClick(content.state.exception) },
								onSecondary = { listener.onErrorSecondaryClick(content.state.exception) },
							)
						}

						LibraryContent.Loading -> if (isGrid) LoadingMark(Modifier.fillMaxSize()) else LoadingDeck()
					}
				}
			}
		}
	}
	if (continueAction != null) {
		Box(
			modifier = Modifier
				.fillMaxSize()
				.padding(sidePadding)
				.padding(end = 16.dp, bottom = insets.calculateBottomPadding() + 12.dp),
			contentAlignment = Alignment.BottomEnd,
		) {
			ContinueButton(continueAction)
		}
	}
	if (isSelecting) {
		val bottomInset = insets.calculateBottomPadding()
		val barPadding = if (place == null) {
			(bottomInset - SelectionBarHeight).coerceAtLeast(12.dp)
		} else {
			bottomInset + 12.dp
		}
		Box(
			modifier = Modifier
				.fillMaxSize()
				.padding(sidePadding)
				.padding(horizontal = 24.dp)
				.padding(bottom = barPadding),
			contentAlignment = Alignment.BottomCenter,
		) {
			SelectionBar(
				actions = actions.availableFor(selected).filter { it.isInBar },
				onAction = { action ->
					listener.onSelectionAction(action, selected)
					selection = emptyList()
				},
			)
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshBox(isRefreshing: Boolean, onRefresh: (() -> Unit)?, content: @Composable BoxScope.() -> Unit) {
	if (onRefresh == null) {
		Box(content = content)
	} else {
		PullToRefreshBox(isRefreshing, onRefresh, content = content)
	}
}

@Composable
private fun ListExtras(state: LibraryState, showFilters: Boolean, listener: LibraryListener) {
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		for (notice in state.notices) {
			Notice(notice, listener)
		}
		if (showFilters && state.filters.isNotEmpty()) {
			ChipRow(
				chips = state.filters,
				onClick = listener::onChipClick,
				modifier = Modifier
					.reachIntoMargins(SideMargin)
					.padding(bottom = 4.dp),
				contentPadding = PaddingValues(horizontal = SideMargin),
			)
		}
	}
}

@Composable
private fun LoadMoreEffect(
	pagerState: PagerState,
	gridState: LazyGridState,
	count: Int,
	listener: LibraryListener,
) {
	LaunchedEffect(pagerState, gridState, count) {
		snapshotFlow {
			val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
			count > 0 && maxOf(pagerState.currentPage, lastVisible) >= count - LOAD_MORE_DISTANCE
		}.distinctUntilChanged().collect { isNearEnd ->
			if (isNearEnd) {
				listener.onLoadMore()
			}
		}
	}
}

private fun List<LibraryAction>.availableFor(selected: List<MangaListModel>): List<LibraryAction> {
	val hasLocal = selected.any { it.manga.isLocal }
	return filter { action ->
		when (action) {
			LibraryAction.DOWNLOAD, LibraryAction.FIX -> !hasLocal
			LibraryAction.EDIT -> selected.size == 1
			LibraryAction.FAVOURITE,
			LibraryAction.MARK_READ,
			LibraryAction.SHARE,
			LibraryAction.REMOVE -> true
		}
	}
}
