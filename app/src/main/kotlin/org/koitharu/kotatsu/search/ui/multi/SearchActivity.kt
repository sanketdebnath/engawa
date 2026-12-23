package org.koitharu.kotatsu.search.ui.multi

import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.library.ui.DeckCardViewModel
import org.koitharu.kotatsu.library.ui.LibraryContent
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.LibraryScreen
import org.koitharu.kotatsu.library.ui.LibraryState
import org.koitharu.kotatsu.library.ui.PlaceHeader
import org.koitharu.kotatsu.search.domain.SearchKind
import org.koitharu.kotatsu.search.ui.FoundMangaActions
import org.koitharu.kotatsu.search.ui.FoundMangaListener

@AndroidEntryPoint
class SearchActivity : ComposeActivity() {

	private val viewModel by viewModels<SearchViewModel>()
	private val cardViewModel by viewModels<DeckCardViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		title = when (viewModel.kind) {
			SearchKind.SIMPLE,
			SearchKind.TITLE -> viewModel.query

			SearchKind.AUTHOR -> getString(
				R.string.inline_preference_pattern,
				getString(R.string.author),
				viewModel.query,
			)

			SearchKind.TAG -> getString(R.string.inline_preference_pattern, getString(R.string.genre), viewModel.query)
		}
		setScreen { Screen() }
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}

	@Composable
	private fun Screen() {
		val state by viewModel.content.collectAsStateWithLifecycle()
		var isDeck by rememberSaveable { mutableStateOf(false) }
		val listener = remember { ResultsListener { isDeck = !isDeck } }
		val place = PlaceHeader(
			onBack = ::dispatchNavigateUp,
			subtitle = stringResource(R.string.search_results),
		)
		// The list also shows loading and errors, which the cards have no room for
		if (isDeck && state.manga.isNotEmpty()) {
			ResultsDeck(state.manga, place, listener)
		} else {
			SearchResultsScreen(title.toString(), menu(), place, state, listener)
		}
	}

	@Composable
	private fun ResultsDeck(manga: List<MergedManga>, place: PlaceHeader, listener: ResultsListener) {
		val context = LocalContext.current
		val progress by cardViewModel.progress.collectAsStateWithLifecycle()
		val back by cardViewModel.back.collectAsStateWithLifecycle()
		val mergedById = remember(manga) { manga.associateBy { it.id } }
		val libraryState = remember(manga) {
			val leads = manga.map { it.lead }
			LibraryState(
				content = LibraryContent.Covers(leads, leads),
				filters = emptyList(),
				notices = emptyList(),
				footer = null,
			)
		}
		LibraryScreen(
			title = title.toString(),
			menu = menu(),
			state = libraryState,
			isGrid = false,
			gridScale = settings.gridSize / 100f,
			actions = FoundMangaActions,
			progress = progress,
			back = back,
			scrollToStart = remember { emptyFlow<Unit>() },
			firstCoverAction = null,
			onCardChange = { item, isTurned -> cardViewModel.showCard(item?.toMangaWithOverride(), isTurned) },
			onRetryBack = cardViewModel::retry,
			listener = listener,
			place = place,
			captionOf = { item ->
				val merged = mergedById[item.id]
				if (merged != null && merged.versions.size > 1) {
					stringResource(R.string.search_found_at, sourceCount(merged))
				} else {
					item.source.getTitle(context)
				}
			},
		)
	}

	@Composable
	private fun menu(): List<LibraryMenuItem> {
		val isPinnedOnly by viewModel.isPinnedOnly.collectAsStateWithLifecycle()
		val isEmptyHidden by viewModel.isEmptyHidden.collectAsStateWithLifecycle()
		val kinds = SearchKind.entries.map { kind ->
			LibraryMenuItem(stringResource(kind.titleResId), isSelected = kind == viewModel.kind) { openKind(kind) }
		}
		return kinds + listOf(
			LibraryMenuItem(stringResource(R.string.pinned_sources_only), R.drawable.ic_pin, isPinnedOnly) {
				viewModel.setPinnedOnly(!isPinnedOnly)
			},
			LibraryMenuItem(stringResource(R.string.hide_empty_sources), R.drawable.ic_eye_off, isEmptyHidden) {
				viewModel.setHideEmpty(!isEmptyHidden)
			},
			LibraryMenuItem(stringResource(R.string.deck_refresh), R.drawable.ic_retry) { viewModel.retry() },
		)
	}

	@get:StringRes
	private val SearchKind.titleResId: Int
		get() = when (this) {
			SearchKind.SIMPLE -> R.string.simple
			SearchKind.TITLE -> R.string.name
			SearchKind.AUTHOR -> R.string.author
			SearchKind.TAG -> R.string.genre
		}

	private fun openKind(kind: SearchKind) {
		if (kind == viewModel.kind) {
			return
		}
		router.openSearch(viewModel.query, kind)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out, 0)
		} else {
			overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
		}
		finishAfterTransition()
	}

	private inner class ResultsListener(onDeckToggled: () -> Unit) :
		FoundMangaListener(snackbarHost, router, cardViewModel, onDeckToggled),
		SearchResultsListener {

		override fun onOpenList(result: SourceResult) {
			if (result.listFilter == null) {
				router.openSearch(result.source, viewModel.query)
			} else {
				router.openList(result.source, result.listFilter, result.sortOrder)
			}
		}

		override fun onRetry(failed: SourceResult) {
			val error = failed.error
			if (error == null || error.requiredActionResId == 0) {
				viewModel.retry(failed)
				return
			}
			lifecycleScope.launch {
				if (exceptionResolver.resolve(error)) {
					viewModel.retry(failed)
				}
			}
		}

		override fun onSearchDisabledSources() = viewModel.continueSearch()
	}
}
