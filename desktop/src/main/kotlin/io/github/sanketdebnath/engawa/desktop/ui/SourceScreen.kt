package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.OnEvent
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.add
import io.github.sanketdebnath.engawa.desktop.resources.loading
import io.github.sanketdebnath.engawa.desktop.resources.more_failed
import io.github.sanketdebnath.engawa.desktop.resources.nothing_found
import io.github.sanketdebnath.engawa.desktop.resources.nothing_here
import io.github.sanketdebnath.engawa.desktop.resources.search_source
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.library.ui.LibraryContent
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.toLibraryState
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.ErrorFooter
import io.github.sanketdebnath.engawa.list.ui.model.TipModel
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListViewModel
import io.github.sanketdebnath.engawa.ui.resources.browse_search_everywhere
import io.github.sanketdebnath.engawa.ui.resources.deck_refresh
import io.github.sanketdebnath.engawa.ui.resources.filter
import io.github.sanketdebnath.engawa.ui.resources.ic_dice
import io.github.sanketdebnath.engawa.ui.resources.ic_grid
import io.github.sanketdebnath.engawa.ui.resources.ic_open_external
import io.github.sanketdebnath.engawa.ui.resources.ic_refresh
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.list_options
import io.github.sanketdebnath.engawa.ui.resources.reset_filter
import io.github.sanketdebnath.engawa.ui.resources.source_random
import io.github.sanketdebnath.engawa.ui.resources.source_website
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** Every letter would otherwise be a request to the website. */
private const val TYPING_PAUSE_MS = 500L

/** What one source offers. */
@Composable
fun SourceScreen(page: Page.Source, library: Library, state: WindowState) {
	val list = page.models.viewModel("list") { library.discovery.sourceViewModel(page.source, page.filter) }
	SearchWhileTyping(page, list)
	OnEvent(list.onOpenManga) { state.openPage(Page.Details(it)) }
	val content by list.content.collectAsState()
	val loaded = remember(content) { content.toLibraryState() }
	val hasStopped = loaded.notices.any { it is ErrorFooter }
	// The only tip a source gives is that it was not added yet
	val canAdd = loaded.notices.any { it is TipModel }
	DeckScreen(
		items = (loaded.content as? LibraryContent.Covers)?.manga.orEmpty(),
		chosen = page.chosen,
		cards = page.models.viewModel("cards") { library.cardViewModel() },
		library = library,
		state = state,
		onChoose = { page.chosen = it.id },
		onNearEnd = list::loadNextPage,
		options = page.models.viewModel("options") { library.listConfigViewModel(ListConfigSection.General) },
		hasOptionsButton = false,
		emptyContent = { SourceNotice(loaded.content, list, page.query.trim(), library, state) },
	) { tools -> SourceHeader(page, list, hasStopped, canAdd, library, state, tools) }
	Box(Modifier.fillMaxSize().padding(bottom = 24.dp), Alignment.BottomCenter) { Messages(list.onActionDone, list.onError) }
}

/** @param hasStopped whether more manga could not be loaded */
@Composable
private fun SourceHeader(
	page: Page.Source,
	list: RemoteListViewModel,
	hasStopped: Boolean,
	canAdd: Boolean,
	library: Library,
	state: WindowState,
	tools: @Composable () -> Unit,
) {
	val filter = list.filterCoordinator
	val title = page.source.displayTitle()
	var isOptionsOpen by remember { mutableStateOf(false) }
	DeckHeader(
		state = state,
		searchHint = stringResource(Res.string.search_source, title).takeIf { filter.capabilities.isSearchSupported },
		tools = {
			tools()
			RoundButton(Icons.Tune, stringResource(SharedRes.string.filter), { state.panel = Panel.Filter(filter) })
		},
	) {
		BackButton(state)
		FilteredTitle(
			title = title,
			filter = filter,
			state = state,
			style = MaterialTheme.typography.headlineMedium,
			problem = if (hasStopped) stringResource(Res.string.more_failed) else null,
			menu = sourceMenu(page, list, state) { isOptionsOpen = true },
		) {
			if (isOptionsOpen) {
				val options = page.models.viewModel("options") { library.listConfigViewModel(ListConfigSection.General) }
				ListOptionsPanel(options, state) { isOptionsOpen = false }
			}
		}
		if (hasStopped) TonalButton(stringResource(Res.string.try_again), icon = null, list::onRetry)
		if (canAdd) TonalButton(stringResource(Res.string.add), Icons.Add, list::addSource)
	}
}

@Composable
private fun sourceMenu(
	page: Page.Source,
	list: RemoteListViewModel,
	state: WindowState,
	onOptions: () -> Unit,
): List<LibraryMenuItem> = listOfNotNull(
	page.query.trim().takeIf { it.isNotEmpty() }?.let { query ->
		LibraryMenuItem(stringResource(SharedRes.string.browse_search_everywhere), SharedRes.drawable.ic_search) {
			state.openPage(Page.Search(query))
		}
	},
	LibraryMenuItem(stringResource(SharedRes.string.source_random), SharedRes.drawable.ic_dice) { list.openRandom() },
	LibraryMenuItem(stringResource(SharedRes.string.deck_refresh), SharedRes.drawable.ic_refresh) { list.onRefresh() },
	list.website?.let(::webAddress)?.let {
		LibraryMenuItem(stringResource(SharedRes.string.source_website), SharedRes.drawable.ic_open_external) { openWebsite(it) }
	},
	LibraryMenuItem(stringResource(SharedRes.string.list_options), SharedRes.drawable.ic_grid, onClick = onOptions),
)

/** The text box and the filter both know what is searched, as a filter can end the search. */
@Composable
private fun SearchWhileTyping(page: Page.Source, list: RemoteListViewModel) {
	val filter = list.filterCoordinator
	LaunchedEffect(page.query, filter) {
		if (page.query.trim() != filter.query.value.orEmpty()) {
			delay(TYPING_PAUSE_MS)
			filter.setQuery(page.query)
		}
	}
	LaunchedEffect(filter) {
		var last = filter.query.value
		filter.query.collect { query ->
			if (query == null && last != null) page.query = ""
			last = query
		}
	}
}

/** What the screen says while the source has not given it any manga. */
@Composable
private fun SourceNotice(
	content: LibraryContent,
	list: RemoteListViewModel,
	query: String,
	library: Library,
	state: WindowState,
) {
	val name = list.source.displayTitle()
	when (content) {
		is LibraryContent.Failed -> SilentSource(list, content.state.exception, query, library, state)
		is LibraryContent.Empty -> Notice(
			title = if (query.isEmpty()) stringResource(Res.string.nothing_here, name) else stringResource(Res.string.nothing_found, query),
			text = null,
		) {
			if (list.filterCoordinator.isFilterApplied) {
				TonalButton(stringResource(SharedRes.string.reset_filter), icon = null, list.filterCoordinator::reset)
			}
		}

		else -> Notice(stringResource(Res.string.loading, name), text = null)
	}
}
