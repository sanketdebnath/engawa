package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.stayAtTop
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.nothing_found
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.desktop.resources.search_kinds
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.search.ui.multi.BestMatchCard
import io.github.sanketdebnath.engawa.search.ui.multi.FailedRow
import io.github.sanketdebnath.engawa.search.ui.multi.GroupPanel
import io.github.sanketdebnath.engawa.search.ui.multi.MergedManga
import io.github.sanketdebnath.engawa.search.ui.multi.SearchResultsState
import io.github.sanketdebnath.engawa.search.ui.multi.SearchViewModel
import io.github.sanketdebnath.engawa.search.ui.multi.SourceResult
import io.github.sanketdebnath.engawa.search.ui.multi.hasList
import io.github.sanketdebnath.engawa.search.ui.multi.sourceCount
import io.github.sanketdebnath.engawa.ui.resources.author
import io.github.sanketdebnath.engawa.ui.resources.deck_refresh
import io.github.sanketdebnath.engawa.ui.resources.genre
import io.github.sanketdebnath.engawa.ui.resources.hide_empty_sources
import io.github.sanketdebnath.engawa.ui.resources.ic_eye_off
import io.github.sanketdebnath.engawa.ui.resources.ic_pin
import io.github.sanketdebnath.engawa.ui.resources.ic_retry
import io.github.sanketdebnath.engawa.ui.resources.name
import io.github.sanketdebnath.engawa.ui.resources.pinned_sources_only
import io.github.sanketdebnath.engawa.ui.resources.search_also_found
import io.github.sanketdebnath.engawa.ui.resources.search_best_match
import io.github.sanketdebnath.engawa.ui.resources.search_disabled_sources
import io.github.sanketdebnath.engawa.ui.resources.search_found_at
import io.github.sanketdebnath.engawa.ui.resources.simple
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** More marks than this would leave no room for the title of the best match. */
private const val MAX_MARKS = 3

private val FullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

/** What every source found, as an overview or as one Deck. */
@Composable
fun SearchResults(page: Page.Search, model: SearchViewModel, library: Library, state: WindowState) {
	val found by model.content.collectAsState()
	val mergedById = remember(found.manga) { found.manga.associateBy { it.id } }
	val current = mergedById[page.chosen] ?: found.manga.firstOrNull()
	val choose = { manga: MergedManga ->
		page.chosen = manga.id
		state.isPaneOpen = true
	}
	val overview: @Composable () -> Unit = {
		Overview(found, current?.id, choose, model, library, state)
	}
	DeckScreen(
		items = remember(found.manga) { found.manga.map { it.lead } },
		chosen = page.chosen,
		cards = page.models.viewModel("cards") { library.cardViewModel() },
		library = library,
		state = state,
		onChoose = { page.chosen = it.id },
		onNearEnd = {},
		caption = { item ->
			mergedById[item.id]?.takeIf { it.versions.size > 1 }
				?.let { stringResource(SharedRes.string.search_found_at, sourceCount(it)) }
				?: item.source.displayTitle()
		},
		emptyContent = {
			when {
				found.failed.isNotEmpty() || found.groups.isNotEmpty() -> overview()
				found.isLoading -> LoadingMark(Modifier.fillMaxSize())
				else -> Notice(stringResource(Res.string.nothing_found, model.query), text = null) {
					if (found.canSearchDisabled) DisabledSourcesButton(model)
				}
			}
		},
		body = if (page.isDeck) null else ({ overview() }),
		pane = current?.takeIf { it.versions.size > 1 }?.let { manga ->
			{ content -> VersionsPane(manga, found.bestVersions, content, state) }
		},
	) { tools ->
		SearchHeader(page, state) {
			ResultsMenu(page, model)
			tools()
		}
	}
	Box(Modifier.fillMaxSize().padding(bottom = 24.dp), Alignment.BottomCenter) { Messages(null, model.onError) }
}

@Composable
private fun Overview(
	found: SearchResultsState,
	currentId: Long?,
	onChoose: (MergedManga) -> Unit,
	model: SearchViewModel,
	library: Library,
	state: WindowState,
) = LazyVerticalGrid(
	columns = GridCells.Adaptive(330.dp),
	state = rememberLazyGridState().apply { stayAtTop() },
	modifier = Modifier.fillMaxSize().padding(top = TitleBarHeight + 72.dp),
	contentPadding = PaddingValues(start = 28.dp, top = 12.dp, end = 28.dp, bottom = 28.dp),
	horizontalArrangement = Arrangement.spacedBy(12.dp),
	verticalArrangement = Arrangement.spacedBy(12.dp),
) {
	found.best?.let { best ->
		title("bestTitle") { stringResource(SharedRes.string.search_best_match) }
		item(key = "best", span = FullWidth) {
			BestMatchCard(best, isSelected = best.id == currentId, onClick = { onChoose(best) }, onLongClick = null) {
				SourceMarks(best)
			}
		}
	}
	// Places with something to show come before those that only repeat what is above
	val groups = found.groups.filter { it.manga.isNotEmpty() || it.result.hasList }.sortedBy { it.manga.isEmpty() }
	if (found.best != null && groups.isNotEmpty()) {
		title("groupTitle") { stringResource(SharedRes.string.search_also_found) }
	}
	items(groups, key = { "group/${it.result.key}" }) { group ->
		GroupPanel(
			group = group,
			selectedIds = setOfNotNull(currentId),
			onOpenList = { state.openPage(Page.Source(group.result.source, group.result.filterFor(model.query))) },
			onMangaClick = onChoose,
			onVersionClick = { state.openPage(Page.Details(it.manga)) },
			onLongClick = null,
		)
	}
	items(found.failed, key = { "failed/${it.key}" }) { failed -> Failure(failed, model, library) }
	when {
		found.isLoading -> item(key = "loading", span = FullWidth) { LoadingMark(Modifier.fillMaxWidth().height(96.dp)) }
		found.canSearchDisabled -> item(key = "disabled", span = FullWidth) {
			Box(contentAlignment = Alignment.Center) { DisabledSourcesButton(model) }
		}
	}
}

private fun LazyGridScope.title(key: String, text: @Composable () -> String) =
	item(key = key, span = FullWidth) { SectionTitle(text()) }

private fun SourceResult.filterFor(query: String): MangaListFilter = listFilter ?: MangaListFilter(query = query)

@Composable
private fun SourceMarks(manga: MergedManga) {
	val sources = manga.versions.map { it.source }.distinctBy { it.name }
	if (sources.size < 2) return
	Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
		for (source in sources.take(MAX_MARKS)) {
			// The card has the colour of the first source, whose mark would vanish on it
			SourceMark(source, 44.dp, background = Color.Black.copy(alpha = 0.28f), textColor = Color.White)
		}
	}
}

/** A check in a browser cannot be repeated from here, so the button leads to the website then. */
@Composable
private fun Failure(failed: SourceResult, model: SearchViewModel, library: Library) {
	val error = failed.error ?: return
	val website = remember(failed.source) { library.discovery.websiteOf(failed.source)?.let(::webAddress) }
		.takeIf { error.needsBrowser() }
	FailedRow(
		result = failed,
		corners = Corners(32.dp),
		reason = failureText(error),
		action = stringResource(if (website != null) Res.string.open_website else Res.string.try_again),
		onAction = { if (website != null) openWebsite(website) else model.retry(failed) },
	)
}

@Composable
private fun DisabledSourcesButton(model: SearchViewModel) =
	TonalButton(stringResource(SharedRes.string.search_disabled_sources), Icons.Search, model::continueSearch)

@Composable
private fun ResultsMenu(page: Page.Search, model: SearchViewModel) {
	val isPinnedOnly by model.isPinnedOnly.collectAsState()
	val isEmptyHidden by model.isEmptyHidden.collectAsState()
	var isOpen by remember { mutableStateOf(false) }
	val kinds = SearchKind.entries.map { kind ->
		val title = when (kind) {
			SearchKind.SIMPLE -> SharedRes.string.simple
			SearchKind.TITLE -> SharedRes.string.name
			SearchKind.AUTHOR -> SharedRes.string.author
			SearchKind.TAG -> SharedRes.string.genre
		}
		LibraryMenuItem(stringResource(title), isSelected = kind == model.kind) { page.ask(model.query, kind) }
	}
	Box {
		RoundButton(Icons.Tune, stringResource(Res.string.search_kinds), onClick = { isOpen = true })
		LibraryMenu(
			items = kinds + listOf(
				LibraryMenuItem(stringResource(SharedRes.string.pinned_sources_only), SharedRes.drawable.ic_pin, isPinnedOnly) {
					model.setPinnedOnly(!isPinnedOnly)
				},
				LibraryMenuItem(stringResource(SharedRes.string.hide_empty_sources), SharedRes.drawable.ic_eye_off, isEmptyHidden) {
					model.setHideEmpty(!isEmptyHidden)
				},
				LibraryMenuItem(stringResource(SharedRes.string.deck_refresh), SharedRes.drawable.ic_retry) { model.retry() },
			),
			isOpen = isOpen,
			onDismiss = { isOpen = false },
		)
	}
}
