package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.show_deck
import io.github.sanketdebnath.engawa.desktop.resources.show_details
import io.github.sanketdebnath.engawa.desktop.resources.show_grid
import io.github.sanketdebnath.engawa.library.ui.ChipRow
import io.github.sanketdebnath.engawa.library.ui.DeckBack
import io.github.sanketdebnath.engawa.library.ui.DeckCardViewModel
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaChapter

val PaneWidth = 480.dp
val PaneMargin = 16.dp

/** From this width on the details stand beside the Deck. In smaller windows they open over it. */
val RoomForPane = 1100.dp

private val ChipHeight = 40.dp
private val ChipRowHeight = 56.dp

/** How many pixels a list moves for one line of the wheel. */
private const val WHEEL_LINE = 64f

/**
 * The Deck, or all covers in a grid, with the chosen manga beside it.
 *
 * @param rows [items] and the headers between them, which only the grid shows
 * @param onNearEnd called when only a few manga are left to look at
 * @param caption see [Deck]
 * @param emptyContent stands in for the Deck while there are no manga
 * @param body takes the place of the Deck and the grid, except while something is searched
 * @param header gets the buttons that belong to its right end
 */
@Composable
fun DeckScreen(
	items: List<MangaListModel>,
	chosen: Long?,
	cards: DeckCardViewModel,
	library: Library,
	state: WindowState,
	onChoose: (MangaListModel) -> Unit,
	onNearEnd: () -> Unit,
	rows: List<ListModel> = items,
	filters: List<ChipsView.ChipModel> = emptyList(),
	onFilter: (ChipsView.ChipModel) -> Unit = {},
	caption: @Composable (MangaListModel) -> String? = { null },
	emptyContent: @Composable () -> Unit,
	body: (@Composable (current: MangaListModel) -> Unit)? = null,
	header: @Composable (tools: @Composable () -> Unit) -> Unit,
) {
	val current = items.find { it.id == chosen } ?: items.firstOrNull()
	LaunchedEffect(cards, current?.id) { cards.showCard(current?.manga, isTurned = true) }
	val progress by cards.progress.collectAsState()
	val latestBack by cards.back.collectAsState()
	val back = latestBack.takeUnless { it is DeckBack.Ready && it.mangaId != current?.id } ?: DeckBack.Loading
	val scope = rememberCoroutineScope()
	val read = { chapter: MangaChapter? ->
		if (back is DeckBack.Ready && back.chapters.isNotEmpty()) {
			state.read(readerOf(back, chapter))
		}
	}
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val hasPane = maxWidth >= RoomForPane
		val paneRoom = if (hasPane) PaneWidth + PaneMargin else 0.dp
		val filterRoom = if (filters.isEmpty()) 0.dp else ChipRowHeight
		current?.takeIf { body == null }?.let {
			Backdrop(
				it.toMangaWithOverride(),
				Modifier.padding(start = 60.dp, end = (paneRoom - 44.dp).coerceAtLeast(0.dp)),
			)
		}
		Box(Modifier.fillMaxSize().padding(start = RailWidth, end = if (current == null) 0.dp else paneRoom)) {
			when {
				current == null -> emptyContent()
				body != null && state.query.isBlank() -> body(current)
				state.isGrid || state.query.isNotBlank() -> CoverGrid(rows, current, filterRoom, cards, onNearEnd) {
					onChoose(it)
					state.isPaneOpen = true
				}

				else -> Box(Modifier.padding(top = filterRoom)) {
					Deck(
						items = items,
						current = current,
						caption = caption(current),
						progress = progress?.takeIf { it.mangaId == current.id },
						back = back,
						steps = state.steps,
						isCompact = !hasPane,
						onChoose = onChoose,
						onShowDetails = { state.isPaneOpen = true },
						onNearEnd = onNearEnd,
						onRead = { read(null) },
						onRetry = cards::retry,
					)
				}
			}
		}
		// Keeps its width without a pane, or the search box would jump while someone types
		Column(Modifier.padding(start = RailWidth, end = paneRoom), Arrangement.spacedBy(16.dp)) {
			header {
				DeckTools(
					state,
					hasLayoutButton = body == null,
					hasDetailsButton = !hasPane && current != null && !state.isPaneOpen,
				)
			}
			if (filters.isNotEmpty()) Filters(filters, onFilter)
		}
		if (current != null && (hasPane || state.isPaneOpen)) {
			val isFavourite by remember(library, current.id) { library.observeFavourite(current.id) }.collectAsState(false)
			DetailsPane(
				item = current,
				back = back,
				isFavourite = isFavourite,
				onRead = read,
				onRetry = cards::retry,
				onFavourite = { isFavourite ->
					val manga = (back as? DeckBack.Ready)?.details?.toManga() ?: current.manga
					scope.launch { library.setFavourite(manga, isFavourite) }
				},
				onClose = { state.isPaneOpen = false }.takeUnless { hasPane },
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(top = TitleBarHeight + 8.dp, end = PaneMargin, bottom = PaneMargin)
					.width(PaneWidth)
					.fillMaxHeight(),
			)
		}
	}
}

/** @param chapter the one to open, or null to go on where the reader stopped */
internal fun readerOf(card: DeckBack.Ready, chapter: MangaChapter?): ReaderState {
	val history = card.history?.takeUnless { card.isFinished }
	val isResumed = history != null && (chapter == null || chapter.id == history.chapterId)
	return ReaderState(
		manga = card.details.toManga(),
		chapters = card.chapters.map { it.chapter },
		startChapterId = chapter?.id ?: history?.chapterId ?: card.chapters.first().chapter.id,
		startPage = if (isResumed) history.page else 0,
	)
}

/** The wheel has only one direction, so it moves this row too. */
@Composable
private fun Filters(filters: List<ChipsView.ChipModel>, onClick: (ChipsView.ChipModel) -> Unit) {
	val list = rememberLazyListState()
	val scope = rememberCoroutineScope()
	ChipRow(
		chips = filters,
		onClick = onClick,
		modifier = Modifier.onPointerEvent(PointerEventType.Scroll) { event ->
			val change = event.changes.first()
			scope.launch { list.scrollBy(change.scrollDelta.y * WHEEL_LINE) }
			change.consume()
		},
		contentPadding = PaddingValues(horizontal = 28.dp),
		state = list,
		height = ChipHeight,
	)
}

/** @param searchHint null where nothing can be searched */
@Composable
fun DeckHeader(
	state: WindowState,
	searchHint: String?,
	tools: @Composable () -> Unit,
	title: @Composable RowScope.() -> Unit,
) {
	Row(
		Modifier
			.fillMaxWidth()
			.padding(start = 28.dp, top = TitleBarHeight + 16.dp, end = 28.dp)
			.height(48.dp),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		title()
		searchHint?.let {
			SearchField(
				query = state.query,
				placeholder = it,
				requests = state.searchRequests,
				onQueryChange = { query -> state.query = query },
				onFocusChange = { isFocused -> state.isSearchFocused = isFocused },
				modifier = Modifier.width(264.dp),
			)
		}
		tools()
	}
}

@Composable
private fun DeckTools(state: WindowState, hasLayoutButton: Boolean, hasDetailsButton: Boolean) {
	if (hasLayoutButton) {
		RoundButton(
			icon = if (state.isGrid) Icons.Carousel else Icons.Grid,
			label = stringResource(if (state.isGrid) Res.string.show_deck else Res.string.show_grid),
			onClick = { state.isGrid = !state.isGrid },
		)
	}
	if (hasDetailsButton) {
		RoundButton(Icons.List, stringResource(Res.string.show_details), onClick = { state.isPaneOpen = true })
	}
}
