package io.github.sanketdebnath.engawa.desktop.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.search_everything
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.search.ui.FoundCover
import io.github.sanketdebnath.engawa.search.ui.suggestion.GenreTileSize
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchElsewhere
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchNavigator
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchStart
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchSuggestionViewModel
import io.github.sanketdebnath.engawa.search.ui.suggestion.model.SearchContent
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.ui.resources.clear_search_history
import io.github.sanketdebnath.engawa.ui.resources.search_clear_recent
import io.github.sanketdebnath.engawa.ui.resources.search_your_manga
import io.github.sanketdebnath.engawa.ui.resources.text_clear_search_history_prompt
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

private val RowsWidth = 408.dp
private val RoomForColumns = 760.dp

/** Tiles as large as on the board, which has room for a taller cover than a phone. */
private val TileSize = GenreTileSize(width = 220.dp, height = 176.dp, cover = 104.dp)

/** Looks for manga in the library and in every source. */
@Composable
fun SearchScreen(page: Page.Search, library: Library, state: WindowState) {
	val suggestions = page.models.viewModel("suggestions") { library.discovery.suggestionViewModel() }
	val question = page.question
	LaunchedEffect(question) {
		if (question != null && question.second != SearchKind.TAG) suggestions.saveQuery(question.first)
	}
	if (question != null) {
		val (query, kind) = question
		val results = page.models.viewModel("results $kind $query") { library.discovery.searchViewModel(query, kind) }
		SearchResults(page, results, library, state)
		return
	}
	Column(Modifier.fillMaxSize().padding(start = RailWidth)) {
		SearchHeader(page, state)
		Suggestions(page, suggestions, state)
	}
	// After the field, which has to listen by then
	LaunchedEffect(page) { state.searchRequests.tryEmit(Unit) }
}

/** @param tools stand to the right of the search box */
@Composable
fun SearchHeader(page: Page.Search, state: WindowState, tools: @Composable () -> Unit = {}) {
	val focus = LocalFocusManager.current
	Row(
		Modifier.fillMaxWidth().padding(start = 28.dp, top = TitleBarHeight + 16.dp, end = 28.dp).height(48.dp),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		SearchField(
			query = page.query,
			placeholder = stringResource(Res.string.search_everything),
			requests = state.searchRequests,
			onQueryChange = { page.query = it },
			onFocusChange = { state.isSearchFocused = it },
			modifier = Modifier.weight(1f),
			onSubmit = {
				page.ask(page.query.trim(), page.question?.second ?: SearchKind.SIMPLE)
				focus.clearFocus()
			},
			onClose = { state.closePage() },
		)
		tools()
	}
}

@Composable
private fun Suggestions(page: Page.Search, model: SearchSuggestionViewModel, state: WindowState) {
	LaunchedEffect(page.query) { model.onQueryChanged(page.query.trim()) }
	val content = model.content.collectAsState().value ?: return
	val navigator = remember(page, state) { WindowSearch(page, state) }
	var isClearing by remember { mutableStateOf(false) }
	if (isClearing) {
		CloseOnEscape { isClearing = false }
		ConfirmDialog(
			title = stringResource(SharedRes.string.clear_search_history),
			text = stringResource(SharedRes.string.text_clear_search_history_prompt),
			action = stringResource(SharedRes.string.search_clear_recent),
			onConfirm = {
				isClearing = false
				model.clearSearchHistory()
			},
			onDismiss = { isClearing = false },
		)
	}
	BoxWithConstraints(Modifier.fillMaxSize().padding(start = 12.dp, top = 20.dp, end = 12.dp)) {
		val hasColumns = maxWidth >= RoomForColumns
		if (page.query.isBlank()) {
			SearchStart(
				content = content,
				hasTwoColumns = hasColumns,
				bottomPadding = 12.dp,
				onQueryFill = { page.query = it },
				onQueryRemove = model::deleteQuery,
				onClearRecent = { isClearing = true },
				navigator = navigator,
				tileSize = TileSize,
			)
			return@BoxWithConstraints
		}
		val elsewhere: @Composable (Modifier) -> Unit = { modifier ->
			SearchElsewhere(
				content = content,
				bottomPadding = 12.dp,
				onSearchAll = { navigator.submit(page.query) },
				onQueryFill = { page.query = it },
				onQueryRemove = model::deleteQuery,
				onClearRecent = { isClearing = true },
				onSourceToggle = model::onSourceToggle,
				navigator = navigator,
				modifier = modifier,
			)
		}
		when {
			content.manga.isEmpty() -> elsewhere(Modifier.width(RowsWidth).align(Alignment.TopCenter))
			hasColumns -> Row {
				elsewhere(Modifier.width(RowsWidth))
				OwnManga(content, navigator::openManga)
			}

			else -> Column {
				LazyRow(
					contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
					horizontalArrangement = Arrangement.spacedBy(12.dp),
				) {
					items(content.manga, key = { it.id }) { manga -> FoundCover(manga, { navigator.openManga(manga) }) }
				}
				elsewhere(Modifier)
			}
		}
	}
}

@Composable
private fun OwnManga(content: SearchContent, onClick: (MangaListModel) -> Unit) = Column(
	Modifier.fillMaxHeight().padding(horizontal = 16.dp),
	verticalArrangement = Arrangement.spacedBy(12.dp),
) {
	Box(Modifier.padding(top = 8.dp)) { SectionTitle(stringResource(SharedRes.string.search_your_manga)) }
	LazyVerticalGrid(
		columns = GridCells.Adaptive(116.dp),
		contentPadding = PaddingValues(bottom = 28.dp),
		horizontalArrangement = Arrangement.spacedBy(16.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		items(content.manga, key = { it.id }) { manga -> FoundCover(manga, { onClick(manga) }) }
	}
}

/** ponytail: a pasted link is searched as text, until links are read outside Android too. */
private class WindowSearch(private val page: Page.Search, private val state: WindowState) : SearchNavigator {

	override fun submit(query: String, kind: SearchKind) = page.ask(query.trim(), kind)

	override fun openManga(manga: MangaListModel) = state.openPage(Page.Details(manga.toMangaWithOverride()))

	override fun openGenre(tag: MangaTag) = page.ask(tag.title, SearchKind.TAG)

	override fun openSource(source: MangaSource) = state.openPage(Page.Source(source))
}
