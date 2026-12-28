package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.ui.compose.stayAtTop
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.LibraryAction
import io.github.sanketdebnath.engawa.library.ui.LibraryHeader
import io.github.sanketdebnath.engawa.library.ui.LibraryListener
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.PlaceHeader
import io.github.sanketdebnath.engawa.library.ui.SelectionBar
import io.github.sanketdebnath.engawa.library.ui.SelectionHeader
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.search.ui.FoundMangaActions
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import io.github.sanketdebnath.engawa.ui.resources.search_disabled_sources
import io.github.sanketdebnath.engawa.ui.resources.text_search_holder_secondary

private val SelectionBarSpace = 76.dp

/** From here on, the best match and the other results are both wide enough beside each other. */
private val TwoColumnsWidth = 840.dp

interface SearchResultsListener : LibraryListener {

	/** Opens the full list of one source, with the same query. */
	fun onOpenList(result: SourceResult)

	fun onRetry(failed: SourceResult)

	fun onSearchDisabledSources()
}

/** The best match with its sources first, then what else each source found. */
@Composable
fun SearchResultsScreen(
	title: String,
	menu: List<LibraryMenuItem>,
	place: PlaceHeader,
	state: SearchResultsState,
	listener: SearchResultsListener,
) {
	var selection by rememberSaveable { mutableStateOf(emptyList<Long>()) }
	val selected = remember(state.manga, selection) {
		state.manga.filter { it.id in selection }.map { it.lead }
	}
	val isSelecting = selected.isNotEmpty()
	val toggle = { manga: MergedManga ->
		selection = if (manga.id in selection) selection - manga.id else selection + manga.id
	}
	BackHandler(enabled = isSelecting) { selection = emptyList() }
	val bottomInset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
	val topInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
	Surface(
		Modifier
			.fillMaxSize()
			.glassSource(),
		color = MaterialTheme.colorScheme.surface,
	) {
		Column(Modifier.windowInsetsPadding(topInsets)) {
			if (isSelecting) {
				SelectionHeader(
					count = selected.size,
					overflow = emptyList(),
					onClose = { selection = emptyList() },
					onSelectAll = { selection = state.manga.map { it.id } },
				)
			} else {
				// Without results there are no cards to switch to
				LibraryHeader(title, menu, isGrid = true.takeIf { state.manga.isNotEmpty() }, listener, place = place)
			}
			if (state.manga.isEmpty() && state.failed.isEmpty() && state.groups.isEmpty()) {
				if (state.isLoading) {
					LoadingMark(Modifier.fillMaxSize())
				} else {
					NothingFound(state.canSearchDisabled, listener, Modifier.padding(bottom = bottomInset + 16.dp))
				}
			} else {
				val placeNames = state.groups.associate { it.itemKey as Any? to it.result.displayTitle() }
				val listState = rememberLazyListState()
				listState.stayAtTop()
				val listPadding = PaddingValues(
					start = 16.dp,
					end = 16.dp,
					top = 4.dp,
					bottom = bottomInset + 16.dp + if (isSelecting) SelectionBarSpace else 0.dp,
				)
				val onClick = { manga: MergedManga ->
					if (isSelecting) toggle(manga) else listener.onOpenDetails(manga.lead)
				}
				BoxWithConstraints {
					val isBestBeside = maxWidth >= TwoColumnsWidth && state.best != null
					Row {
						if (isBestBeside) {
							LazyColumn(
								modifier = Modifier
									.weight(1f)
									.fillMaxHeight(),
								contentPadding = listPadding,
								verticalArrangement = Arrangement.spacedBy(3.dp),
							) {
								bestMatch(state, selection, onClick, toggle, listener)
							}
						}
						Box(Modifier.weight(1f)) {
							LazyColumn(
								modifier = Modifier.fillMaxSize(),
								state = listState,
								contentPadding = listPadding,
								verticalArrangement = Arrangement.spacedBy(3.dp),
							) {
								if (!isBestBeside) {
									bestMatch(state, selection, onClick, toggle, listener)
								}
								groups(state, selection, onClick, toggle, listener, isFirst = isBestBeside)
								failures(state, listener)
								ending(state, listener)
							}
							FastScroller(listState, listPadding) { _, key ->
								placeNames[key]
							}
						}
					}
				}
			}
		}
	}
	if (isSelecting) {
		val barSides = WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
		Box(
			modifier = Modifier
				.fillMaxSize()
				.windowInsetsPadding(WindowInsets.systemBars.only(barSides))
				.padding(horizontal = 24.dp, vertical = 12.dp),
			contentAlignment = Alignment.BottomCenter,
		) {
			val hasLocal = selected.any { it.manga.isLocal }
			SelectionBar(
				actions = FoundMangaActions.filterNot { hasLocal && it == LibraryAction.DOWNLOAD },
				onAction = { action ->
					listener.onSelectionAction(action, selected)
					selection = emptyList()
				},
			)
		}
	}
}

@Composable
private fun NothingFound(canSearchDisabled: Boolean, listener: SearchResultsListener, modifier: Modifier) {
	EmptyDeck(
		state = EmptyState(
			icon = Res.drawable.ic_search,
			textPrimary = Res.string.nothing_found,
			textSecondary = Res.string.text_search_holder_secondary,
			action = if (canSearchDisabled) Res.string.search_disabled_sources else null,
		),
		firstCoverAction = null,
		onAction = listener::onSearchDisabledSources,
		modifier = modifier,
	)
}

private fun LazyListScope.bestMatch(
	state: SearchResultsState,
	selection: List<Long>,
	onClick: (MergedManga) -> Unit,
	onLongClick: (MergedManga) -> Unit,
	listener: SearchResultsListener,
) {
	val best = state.best ?: return
	item(key = "bestTitle") {
		SectionTitle(stringResource(R.string.search_best_match), Modifier.padding(bottom = 7.dp))
	}
	item(key = "best") {
		Box(Modifier.padding(bottom = 9.dp)) {
			BestMatchCard(
				manga = best,
				isSelected = best.id in selection,
				onClick = { onClick(best) },
				onLongClick = { onLongClick(best) },
			)
		}
	}
	val read = state.bestVersions.find { it.isRead }
	itemsIndexed(state.bestVersions, key = { _, version -> "version/${version.item.id}" }) { index, version ->
		VersionRow(version, read, Corners.column(index, state.bestVersions.size, 26.dp)) {
			listener.onOpenDetails(version.item)
		}
	}
}

private val ResultGroup.itemKey: String
	get() = "group/${result.key}"

private fun LazyListScope.groups(
	state: SearchResultsState,
	selection: List<Long>,
	onClick: (MergedManga) -> Unit,
	onLongClick: (MergedManga) -> Unit,
	listener: SearchResultsListener,
	isFirst: Boolean,
) {
	if (state.best != null && state.groups.any { it.manga.isNotEmpty() || it.result.hasList }) {
		item(key = "groupTitle") {
			SectionTitle(
				text = stringResource(R.string.search_also_found),
				modifier = Modifier.padding(top = if (isFirst) 0.dp else 19.dp, bottom = 7.dp),
			)
		}
	}
	val selectedIds = selection.toSet()
	// Places with something to show come before those that only repeat what is above
	itemsIndexed(
		items = state.groups.sortedBy { it.manga.isEmpty() },
		key = { _, group -> group.itemKey },
	) { _, group ->
		Box(Modifier.padding(bottom = 7.dp)) {
			GroupPanel(
				group = group,
				selectedIds = selectedIds,
				onOpenList = { listener.onOpenList(group.result) },
				onMangaClick = onClick,
				onVersionClick = listener::onOpenDetails,
				onLongClick = onLongClick,
			)
		}
	}
}

private fun LazyListScope.failures(state: SearchResultsState, listener: SearchResultsListener) {
	itemsIndexed(state.failed, key = { _, result -> "failed/${result.key}" }) { index, result ->
		Box(Modifier.padding(top = if (index == 0) 12.dp else 0.dp)) {
			FailedRow(
				result = result,
				corners = Corners.column(index, state.failed.size, 32.dp),
				reason = failureText(result.error),
				action = failureAction(result.error),
				onAction = { listener.onRetry(result) },
			)
		}
	}
}

private fun LazyListScope.ending(state: SearchResultsState, listener: SearchResultsListener) {
	when {
		state.isLoading -> item(key = "loading") {
			LoadingMark(
				Modifier
					.fillMaxWidth()
					.height(96.dp),
			)
		}

		state.canSearchDisabled -> item(key = "disabled") {
			TonalButton(
				title = stringResource(R.string.search_disabled_sources),
				onClick = listener::onSearchDisabledSources,
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 19.dp),
			)
		}
	}
}
