package io.github.sanketdebnath.engawa.remotelist.ui

import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.util.ext.getCauseUrl
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.withArgs
import io.github.sanketdebnath.engawa.library.ui.FailedDeck
import io.github.sanketdebnath.engawa.library.ui.FilterableLibraryFragment
import io.github.sanketdebnath.engawa.library.ui.LibraryAction
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.OfflineSource
import io.github.sanketdebnath.engawa.library.ui.SilentSource
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_dice
import io.github.sanketdebnath.engawa.ui.resources.ic_refresh
import io.github.sanketdebnath.engawa.ui.resources.ic_settings
import io.github.sanketdebnath.engawa.ui.resources.ic_web
import org.jetbrains.compose.resources.stringResource

/** What one source offers. */
@AndroidEntryPoint
class RemoteListFragment : FilterableLibraryFragment() {

	override val viewModel by viewModels<RemoteListHiltViewModel>()
	private val offlineViewModel by viewModels<OfflineHiltViewModel>()
	override val isRefreshable = true
	override val marksFavourites = true
	override val hasDetailsPane = true
	override val actions = listOf(LibraryAction.FAVOURITE, LibraryAction.DOWNLOAD, LibraryAction.SHARE)
	override val listConfigSection = ListConfigSection.General

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onOpenManga.observeEvent(viewLifecycleOwner) { router.openDetails(it) }
		viewModel.onSourceBroken.observeEvent(viewLifecycleOwner) {
			Snackbar.make(view, R.string.source_broken_warning, Snackbar.LENGTH_INDEFINITE)
				.setAction(R.string.got_it) { }
				.show()
		}
	}

	@Composable
	override fun title() = viewModel.source.getTitle(LocalContext.current)

	@Composable
	override fun sectionMenu(): List<LibraryMenuItem> = filterMenu() + listOfNotNull(
		LibraryMenuItem(stringResource(R.string.source_random), Res.drawable.ic_dice) { viewModel.openRandom() },
		LibraryMenuItem(stringResource(R.string.deck_refresh), Res.drawable.ic_refresh) { viewModel.onRefresh() },
		viewModel.website?.let { url ->
			LibraryMenuItem(stringResource(R.string.source_website), Res.drawable.ic_web) { openInBrowser(url) }
		},
		LibraryMenuItem(stringResource(R.string.settings), Res.drawable.ic_settings) {
			router.openSourceSettings(viewModel.source)
		},
	)

	/** Most sources only tell how many chapters there are once the manga is opened. Its genres say more than the source. */
	@Composable
	override fun caption(item: MangaListModel): String? {
		val chapters = item.manga.chapters?.size ?: 0
		if (chapters == 0) {
			return item.manga.genreNames.take(3).joinToString().ifEmpty { null }
		}
		val count = pluralStringResource(R.plurals.chapters, chapters, chapters)
		val state = item.manga.state?.let { stringResource(it.titleRes).lowercase() } ?: return count
		return stringResource(R.string.browse_chapters_state, count, state)
	}

	@Composable
	override fun failure(): @Composable (ErrorState) -> Unit {
		val covers by viewModel.covers.collectAsStateWithLifecycle()
		val savedOffline by offlineViewModel.savedCount.collectAsStateWithLifecycle()
		return { state ->
			val onRetry = { onRetryClick(state.exception) }
			val onSecondary = { onErrorSecondaryClick(state.exception) }
			val savedCount = savedOffline
			if (savedCount != null) {
				val onReadSaved = { router.openList(LocalMangaSource, null, null) }
				OfflineSource(viewModel.source, covers, savedCount, onReadSaved, onRetry)
			} else if (ExceptionResolver.canResolve(state.exception)) {
				// The site did answer when it asks for a check or a sign-in
				FailedDeck(state, onRetry, onSecondary = onSecondary)
			} else {
				// Only a search names a title that could be looked for in other sources
				val query = filterCoordinator.snapshot().listFilter.query
				SilentSource(
					source = viewModel.source,
					covers = covers,
					state = state,
					onRetry = onRetry,
					onSecondary = onSecondary,
					onFindElsewhere = query?.takeIf { it.isNotBlank() }?.let {
						{ router.openSearch(it, SearchKind.SIMPLE) }
					},
				)
			}
		}
	}

	override fun onLoadMore() = viewModel.loadNextPage()

	override fun onNoticePrimaryClick() = viewModel.addSource()

	override fun onNoticeSecondaryClick() = openInBrowser(viewModel.website)

	override fun onErrorSecondaryClick(error: Throwable) = openInBrowser(error.getCauseUrl())

	override fun onRemove(items: List<MangaListModel>) = Unit

	private fun openInBrowser(url: String?) {
		if (url?.isHttpUrl() == true) {
			router.openBrowser(url, viewModel.source, viewModel.source.getTitle(requireContext()))
		} else {
			Snackbar.make(requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	companion object {

		const val ARG_SOURCE = "provider"

		fun newInstance(source: MangaSource) = RemoteListFragment().withArgs(1) {
			putString(ARG_SOURCE, source.name)
		}
	}
}
