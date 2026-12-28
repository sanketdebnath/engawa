package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.change_category
import io.github.sanketdebnath.engawa.desktop.resources.files_stay
import io.github.sanketdebnath.engawa.desktop.resources.remove_favourite
import io.github.sanketdebnath.engawa.desktop.resources.search_manga
import io.github.sanketdebnath.engawa.desktop.resources.turn_on_suggestions
import io.github.sanketdebnath.engawa.favourites.ui.list.FavouritesListViewModel
import io.github.sanketdebnath.engawa.favourites.ui.list.NO_ID
import io.github.sanketdebnath.engawa.history.ui.HistoryListViewModel
import io.github.sanketdebnath.engawa.library.ui.LibraryContent
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.toLibraryState
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.domain.QuickFilterListener
import io.github.sanketdebnath.engawa.list.ui.MangaListViewModel
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.local.ui.LocalListViewModel
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.suggestions.ui.SuggestionsViewModel
import io.github.sanketdebnath.engawa.tracker.ui.updates.UpdatesViewModel
import io.github.sanketdebnath.engawa.ui.resources._import
import io.github.sanketdebnath.engawa.ui.resources.all_favourites
import io.github.sanketdebnath.engawa.ui.resources.deck_edit_categories
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.deck_refresh
import io.github.sanketdebnath.engawa.ui.resources.delete
import io.github.sanketdebnath.engawa.ui.resources.delete_manga
import io.github.sanketdebnath.engawa.ui.resources.details_forget
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_turn_on
import io.github.sanketdebnath.engawa.ui.resources.filter
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import io.github.sanketdebnath.engawa.ui.resources.ic_filter_menu
import io.github.sanketdebnath.engawa.ui.resources.ic_history
import io.github.sanketdebnath.engawa.ui.resources.ic_refresh
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.remove
import io.github.sanketdebnath.engawa.ui.resources.remove_from_history
import io.github.sanketdebnath.engawa.ui.resources.search_all_sources
import io.github.sanketdebnath.engawa.ui.resources.search_none_here
import io.github.sanketdebnath.engawa.ui.resources.search_none_here_hint
import io.github.sanketdebnath.engawa.ui.resources.suggestion_reason_one
import io.github.sanketdebnath.engawa.ui.resources.suggestion_reason_two
import io.github.sanketdebnath.engawa.ui.resources.suggestions_updating
import io.github.sanketdebnath.engawa.ui.resources.text_delete_local_manga
import io.github.sanketdebnath.engawa.ui.resources.text_delete_local_manga_batch
import io.github.sanketdebnath.engawa.ui.resources.update
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** How long a list may take to answer with its next part. */
private const val LOADING_PAUSE_MS = 100L
private const val LOADING_ATTEMPTS = 5

/**
 * The history, the favourites, the manga with new chapters, or the suggestions.
 *
 * @param models keeps the lists while other screens are open
 */
@Composable
fun LibraryScreen(section: Section, library: Library, models: ViewModelStore, state: WindowState) {
	val list = models.listOf(section, library, state.category)
	val content by list.content.collectAsState()
	val loaded = remember(content) { content.toLibraryState() }
	val covers = loaded.content as? LibraryContent.Covers
	val query = state.query.trim()
	val options = models.viewModel("options $section ${state.category}") {
		library.listConfigViewModel(section.configSection(state.category))
	}
	val mode by list.listMode.collectAsState()
	// The list changes when one of its manga does, which the search may have found as well
	val found by produceState<List<MangaListModel>?>(null, section, query, mode, content) {
		value = when {
			query.isEmpty() -> null
			section == Section.HISTORY || section == Section.FAVOURITES -> library.search(section, query, mode)
			// The other lists are loaded as a whole
			else -> covers?.manga.orEmpty().filter { it.title.contains(query, ignoreCase = true) }
		}
	}
	val items = if (query.isEmpty()) covers?.manga.orEmpty() else found.orEmpty()
	val isWaiting = isLoadingChosen(section, items, state, list::requestMoreItems)
	val filters = loaded.filters.takeIf { query.isEmpty() && (state.isGrid || loaded.hasActiveFilter) }.orEmpty()
	val filter = list as? QuickFilterListener
	var deletedIds by remember { mutableStateOf(emptySet<Long>()) }
	if (list is LocalListViewModel && deletedIds.isNotEmpty()) {
		DeleteFilesDialog(items.filter { it.id in deletedIds }, onDismiss = { deletedIds = emptySet() }) {
			list.delete(deletedIds)
			deletedIds = emptySet()
		}
	}
	DeckScreen(
		items = if (isWaiting) emptyList() else items,
		rows = if (query.isEmpty()) covers?.rows.orEmpty() else items,
		chosen = state.chosen[section],
		cards = models.viewModel("cards") { library.cardViewModel() },
		library = library,
		state = state,
		onChoose = { state.chosen[section] = it.id },
		onNearEnd = { if (query.isEmpty()) list.requestMoreItems() },
		filters = filters,
		onFilter = { chip -> (chip.data as? ListFilterOption)?.let { filter?.toggleFilterOption(it) } },
		caption = { item -> (list as? SuggestionsViewModel)?.let { reasonFor(item.id, it) } },
		actions = remember(list) { list.actions(onDeleteFiles = { deletedIds = it }) },
		options = options,
		emptyContent = {
			val shown = loaded.content
			val isFinding by library.isFindingSuggestions.collectAsState()
			when {
				query.isNotEmpty() -> if (found != null) NoneHere(query, state)
				list is SuggestionsViewModel && isFinding ->
					Notice(stringResource(SharedRes.string.suggestions_updating), text = null)

				shown is LibraryContent.Failed ->
					Notice(stringResource(SharedRes.string.deck_load_failed), failureText(shown.state.exception))

				shown is LibraryContent.Empty -> EmptyDeck(shown.state.withoutSettings()) {
					when {
						loaded.hasActiveFilter -> filter?.clearFilter()
						list is UpdatesViewModel -> list.checkNow()
						list is SuggestionsViewModel -> list.updateSuggestions()
						list is LocalListViewModel -> state.panel = Panel.Import
						else -> state.open(Section.EXPLORE)
					}
				}
			}
		},
	) { tools ->
		val hasManga = covers != null || query.isNotEmpty()
		DeckHeader(
			state = state,
			searchHint = stringResource(Res.string.search_manga).takeIf { hasManga },
			tools = {
				if (query.isNotEmpty()) {
					TonalButton(
						stringResource(SharedRes.string.search_all_sources),
						Icons.Search,
						{ state.openPage(Page.Search(query)) },
					)
				} else if (hasManga) {
					if (list is SuggestionsViewModel) UpdateButton(library, list)
					tools()
				}
			},
		) {
			section.parent?.let { BackButton(it, state) }
			when {
				section == Section.FAVOURITES -> FavouritesTitle(library, state)
				list is LocalListViewModel -> FilteredTitle(
					title = stringResource(section.title),
					filter = list.filterCoordinator,
					state = state,
					style = MaterialTheme.typography.headlineLarge,
					menu = listOf(
						LibraryMenuItem(stringResource(SharedRes.string.filter), SharedRes.drawable.ic_filter_menu) {
							state.panel = Panel.Filter(list.filterCoordinator)
						},
						LibraryMenuItem(stringResource(SharedRes.string._import), SharedRes.drawable.ic_add) {
							state.panel = Panel.Import
						},
						LibraryMenuItem(stringResource(SharedRes.string.deck_refresh), SharedRes.drawable.ic_refresh) {
							list.onRefresh()
						},
					),
				)

				else -> ScreenTitle(stringResource(section.title))
			}
		}
	}
	Box(Modifier.fillMaxSize().padding(bottom = 24.dp), Alignment.BottomCenter) { Messages(list.onActionDone, list.onError) }
}

@Composable
private fun NoneHere(query: String, state: WindowState) = SourceProblem(
	card = { height -> EmptyCard(height, SharedRes.drawable.ic_search) },
	title = stringResource(SharedRes.string.search_none_here, query),
	text = stringResource(SharedRes.string.search_none_here_hint),
	actions = listOf(
		WayOut(stringResource(SharedRes.string.search_all_sources)) { state.openPage(Page.Search(query)) },
	),
)

private fun Section.configSection(category: Long): ListConfigSection = when (this) {
	Section.HISTORY -> ListConfigSection.History
	Section.FAVOURITES -> ListConfigSection.Favorites(category)
	Section.UPDATED -> ListConfigSection.Updated
	Section.SUGGESTIONS -> ListConfigSection.Suggestions
	Section.ON_DEVICE, Section.EXPLORE, Section.FEED, Section.BOOKMARKS -> ListConfigSection.General
}

@Composable
private fun DeleteFilesDialog(manga: List<MangaListModel>, onDismiss: () -> Unit, onConfirm: () -> Unit) {
	CloseOnEscape(onDismiss)
	ConfirmDialog(
		title = stringResource(SharedRes.string.delete_manga),
		text = manga.singleOrNull()?.let { stringResource(SharedRes.string.text_delete_local_manga, it.title) }
			?: stringResource(SharedRes.string.text_delete_local_manga_batch),
		action = stringResource(SharedRes.string.delete),
		onConfirm = onConfirm,
		onDismiss = onDismiss,
	)
}

private fun MangaListViewModel.actions(onDeleteFiles: (Set<Long>) -> Unit): MangaActions = when (this) {
	is HistoryListViewModel -> MangaActions(
		markAsRead = ::markAsRead,
		removal = Removal(
			title = SharedRes.string.remove_from_history,
			shortTitle = SharedRes.string.details_forget,
			menuIcon = SharedRes.drawable.ic_history,
			support = Res.string.files_stay,
			remove = ::removeFromHistory,
		),
	)

	is FavouritesListViewModel -> MangaActions(
		markAsRead = ::markAsRead,
		removal = Removal(Res.string.remove_favourite, support = Res.string.files_stay, remove = ::removeFromFavourites),
	)

	is UpdatesViewModel -> MangaActions(removal = Removal(SharedRes.string.remove, remove = ::remove))
	is LocalListViewModel -> MangaActions(removal = Removal(SharedRes.string.delete_manga, remove = onDeleteFiles))
	else -> MangaActions()
}

private fun ViewModelStore.listOf(section: Section, library: Library, category: Long): MangaListViewModel =
	when (section) {
		Section.HISTORY -> viewModel("history") { library.historyViewModel() }
		Section.UPDATED -> viewModel("updated") { library.updatesViewModel() }
		Section.FAVOURITES -> viewModel("favourites $category") { library.favouritesViewModel(category) }
		Section.SUGGESTIONS -> viewModel("suggestions") { library.suggestionsViewModel() }
		Section.ON_DEVICE -> viewModel("on device") { library.discovery.onDeviceViewModel() }
		Section.EXPLORE, Section.FEED, Section.BOOKMARKS -> error("$section is no list of manga")
	}

/** Android leads to the settings there. Here the button turns the suggestions on by itself. */
private fun EmptyState.withoutSettings(): EmptyState =
	if (action == SharedRes.string.empty_suggestions_turn_on) copy(action = Res.string.turn_on_suggestions) else this

@Composable
fun BackButton(target: Section, state: WindowState) = RoundButton(
	Icons.ArrowBack, stringResource(Res.string.back), { state.open(target) }, Modifier.offset(x = (-12).dp),
)

@Composable
private fun UpdateButton(library: Library, suggestions: SuggestionsViewModel) {
	val isFinding by library.isFindingSuggestions.collectAsState()
	RoundButton(
		vectorResource(SharedRes.drawable.ic_refresh),
		stringResource(if (isFinding) SharedRes.string.suggestions_updating else SharedRes.string.update),
		suggestions::updateSuggestions,
		isEnabled = !isFinding,
	)
}

/** The genres it shares with what was read lately. */
@Composable
private fun reasonFor(mangaId: Long, suggestions: SuggestionsViewModel): String? {
	val genres by suggestions.sharedGenres.collectAsState()
	val shared = genres[mangaId].orEmpty()
	return when (shared.size) {
		0 -> null
		1 -> stringResource(SharedRes.string.suggestion_reason_one, shared[0])
		else -> stringResource(SharedRes.string.suggestion_reason_two, shared[0], shared[1])
	}
}

/** Another screen can choose a manga that the list has not reached yet. */
@Composable
private fun isLoadingChosen(
	section: Section,
	items: List<MangaListModel>,
	state: WindowState,
	loadMore: () -> Unit,
): Boolean {
	// Once it was there, a manga is only missing because it was removed
	var isSettled by remember { mutableStateOf(false) }
	val chosen = state.chosen[section]
	val isMissing = !isSettled && chosen != null && state.query.isBlank() && items.none { it.id == chosen }
	LaunchedEffect(isMissing, items.size) {
		if (isMissing) {
			repeat(LOADING_ATTEMPTS) {
				loadMore()
				delay(LOADING_PAUSE_MS)
			}
		}
		if (items.isNotEmpty()) isSettled = true
	}
	return isMissing
}

@Composable
fun RowScope.ScreenTitle(title: String) = Text(
	title,
	Modifier.weight(1f),
	style = MaterialTheme.typography.headlineLarge,
	maxLines = 1,
	overflow = TextOverflow.Ellipsis,
)

/** The name of the category, which opens the others. */
@Composable
private fun RowScope.FavouritesTitle(library: Library, state: WindowState) {
	val categories by library.categories.collectAsState(emptyList())
	val sizes by library.categorySizes.collectAsState(emptyMap())
	val count by library.favouriteCount.collectAsState(0)
	var isMenuOpen by remember { mutableStateOf(false) }
	val current = categories.find { it.id == state.category }
	Text(
		current?.title ?: stringResource(Section.FAVOURITES.title),
		Modifier.weight(1f, fill = false),
		style = MaterialTheme.typography.headlineLarge,
		maxLines = 1,
		overflow = TextOverflow.Ellipsis,
	)
	Box(Modifier.weight(1f)) {
		RoundButton(Icons.ExpandMore, stringResource(Res.string.change_category), onClick = { isMenuOpen = true })
		val all = LibraryMenuItem(
			title = stringResource(SharedRes.string.all_favourites),
			isSelected = current == null,
			count = count,
			onClick = { state.showCategory(NO_ID) },
		)
		LibraryMenu(
			items = listOf(all) + categories.map { category ->
				LibraryMenuItem(
					title = category.title,
					isSelected = category == current,
					count = sizes[category.id] ?: 0,
					onClick = { state.showCategory(category.id) },
				)
			} + LibraryMenuItem(stringResource(SharedRes.string.deck_edit_categories), SharedRes.drawable.ic_edit) {
				state.openPage(Page.Categories())
			},
			isOpen = isMenuOpen,
			onDismiss = { isMenuOpen = false },
		)
	}
}
