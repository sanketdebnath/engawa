package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.LibraryManga
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.chaptersOfOneBranch
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.nothing_found
import io.github.sanketdebnath.engawa.desktop.resources.search_manga
import io.github.sanketdebnath.engawa.desktop.resources.show_deck
import io.github.sanketdebnath.engawa.desktop.resources.show_details
import io.github.sanketdebnath.engawa.desktop.resources.show_grid
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import okio.IOException
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter

val PaneWidth = 480.dp
val PaneMargin = 16.dp

/** From this width on the details stand beside the Deck. In smaller windows they open over it. */
val RoomForPane = 1100.dp

/** Turning past a cover should not load what nobody stops to look at. */
const val TURNING_PAUSE_MS = 300L

/** What is known about the chosen manga beyond its cover. */
sealed interface MangaDetails {

	data object Loading : MangaDetails

	class Failed(val error: IOException) : MangaDetails

	/** @param chapters of one translation. [manga] has those of all, or none while only the stored ones are known. */
	class Ready(val manga: Manga, val chapters: List<MangaChapter>) : MangaDetails
}

/** A section of the library. */
@Composable
fun LibraryScreen(items: List<LibraryManga>, section: Section, library: Library, sources: Sources, state: WindowState) {
	if (items.isEmpty()) {
		EmptyDeck(section) { state.open(Section.EXPLORE) }
		return
	}
	val found by remember(items) { derivedStateOf { items.matching(state.query) } }
	DeckScreen(
		items = found,
		chosen = state.chosen[section],
		library = library,
		state = state,
		onChoose = { state.chosen[section] = it.id },
		load = { item -> storedThenFresh(item, library, sources) },
		emptyContent = { Notice(stringResource(Res.string.nothing_found, state.query.trim()), text = null) },
	) { tools ->
		DeckHeader(state, stringResource(Res.string.search_manga), tools) {
			Text(
				stringResource(section.title),
				Modifier.weight(1f),
				style = MaterialTheme.typography.headlineLarge,
				maxLines = 1,
			)
		}
	}
}

/** The website is only needed for new chapters, so its failure matters only where nothing is stored. */
private fun storedThenFresh(item: LibraryManga, library: Library, sources: Sources): Flow<MangaDetails> = flow {
	val stored = library.chapters(item)
	if (stored.isNotEmpty()) {
		emit(MangaDetails.Ready(item.manga, stored))
	}
	delay(TURNING_PAUSE_MS)
	try {
		val fresh = sources.details(item.manga)
		if (stored.isEmpty() || !fresh.chapters.isNullOrEmpty()) {
			library.store(fresh)
			emit(readyWith(fresh, item))
		}
	} catch (e: IOException) {
		if (stored.isEmpty()) {
			emit(MangaDetails.Failed(e))
		}
	}
}

fun readyWith(manga: Manga, item: LibraryManga) =
	MangaDetails.Ready(manga, chaptersOfOneBranch(manga.chapters.orEmpty(), item.history?.chapterId))

/**
 * The Deck, or all covers in a grid, with the chosen manga beside it.
 *
 * @param onNearEnd called when only a few manga are left to look at
 * @param emptyContent stands in for the Deck while there are no manga
 * @param header gets the buttons that belong to its right end
 */
@Composable
fun DeckScreen(
	items: List<LibraryManga>,
	chosen: Long?,
	library: Library,
	state: WindowState,
	onChoose: (LibraryManga) -> Unit,
	load: (LibraryManga) -> Flow<MangaDetails>,
	onNearEnd: () -> Unit = {},
	emptyContent: @Composable () -> Unit,
	header: @Composable (tools: @Composable () -> Unit) -> Unit,
) {
	val current = items.find { it.id == chosen } ?: items.firstOrNull()
	var attempt by remember { mutableIntStateOf(0) }
	// The key drops the chapters of the manga before, which the pane would scroll through in vain
	val details = key(current?.id, attempt) {
		produceState<MangaDetails>(MangaDetails.Loading) {
			current?.let(load)?.collect { value = it }
		}.value
	}
	val scope = rememberCoroutineScope()
	val read = { item: LibraryManga, chapter: MangaChapter? ->
		if (details is MangaDetails.Ready && details.chapters.isNotEmpty()) {
			state.read(readerOf(item, details, chapter))
		}
	}
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val hasPane = maxWidth >= RoomForPane
		val paneRoom = if (hasPane) PaneWidth + PaneMargin else 0.dp
		current?.let {
			Backdrop(it.manga, Modifier.padding(start = 60.dp, end = (paneRoom - 44.dp).coerceAtLeast(0.dp)))
		}
		Box(Modifier.fillMaxSize().padding(start = RailWidth, end = if (current == null) 0.dp else paneRoom)) {
			when {
				current == null -> emptyContent()
				state.isGrid || state.query.isNotBlank() -> CoverGrid(items, current, onNearEnd) {
					onChoose(it)
					state.isPaneOpen = true
				}

				else -> Deck(
					items = items,
					current = current,
					details = details,
					steps = state.steps,
					isCompact = !hasPane,
					onChoose = onChoose,
					onShowDetails = { state.isPaneOpen = true },
					onNearEnd = onNearEnd,
					onRead = { read(current, null) },
					onRetry = { attempt++ },
				)
			}
		}
		// Keeps its width without a pane, or the search box would jump while someone types
		Box(Modifier.padding(start = RailWidth, end = paneRoom)) {
			header {
				DeckTools(state, hasDetailsButton = !hasPane && current != null && !state.isPaneOpen)
			}
		}
		if (current != null && (hasPane || state.isPaneOpen)) {
			DetailsPane(
				item = current,
				details = details,
				onRead = { read(current, it) },
				onRetry = { attempt++ },
				onFavourite = { isFavourite ->
					val manga = (details as? MangaDetails.Ready)?.manga ?: current.manga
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
internal fun readerOf(item: LibraryManga, details: MangaDetails.Ready, chapter: MangaChapter?): ReaderState {
	val history = item.history?.takeUnless { item.isFinished }
	val isResumed = history != null && (chapter == null || chapter.id == history.chapterId)
	return ReaderState(
		manga = details.manga,
		chapters = details.chapters,
		startChapterId = chapter?.id ?: history?.chapterId ?: details.chapters.first().id,
		startPage = if (isResumed) history.page else 0,
	)
}

internal fun List<LibraryManga>.matching(query: String): List<LibraryManga> {
	val words = query.trim()
	if (words.isEmpty()) {
		return this
	}
	return filter { item ->
		val names = item.manga.altTitles + item.manga.authors + item.manga.title
		names.any { it.contains(words, ignoreCase = true) }
	}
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
private fun DeckTools(state: WindowState, hasDetailsButton: Boolean) {
	RoundButton(
		icon = if (state.isGrid) Icons.Carousel else Icons.Grid,
		label = stringResource(if (state.isGrid) Res.string.show_deck else Res.string.show_grid),
		onClick = { state.isGrid = !state.isGrid },
	)
	if (hasDetailsButton) {
		RoundButton(Icons.List, stringResource(Res.string.show_details), onClick = { state.isPaneOpen = true })
	}
}
