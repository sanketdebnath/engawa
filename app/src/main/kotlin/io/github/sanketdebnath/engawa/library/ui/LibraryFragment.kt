package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.alternatives.ui.AutoFixService
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.nav.ReaderIntent
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.core.util.ShareHelper
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.domain.QuickFilterListener
import io.github.sanketdebnath.engawa.list.ui.MangaListViewModel
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty
import io.github.sanketdebnath.engawa.reader.ui.ReaderState
import io.github.sanketdebnath.engawa.search.ui.MangaListActivity
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_explore_sources
import io.github.sanketdebnath.engawa.ui.resources.ic_list_detailed

/** Shows one main section as a Deck or a grid. Sections differ only in their list, menu and actions. */
abstract class LibraryFragment : SectionFragment(), LibraryListener, PaneListener {

	protected abstract val viewModel: MangaListViewModel

	protected abstract val actions: List<LibraryAction>

	protected abstract val listConfigSection: ListConfigSection

	protected open val isExploreOffered = true

	/** Whether wide windows show the details beside this list. */
	protected open val hasDetailsPane = false

	/** Whether pulling the grid down loads the list again. */
	protected open val isRefreshable = false

	/** Whether covers in the grid show that they are favourites already. */
	protected open val marksFavourites = false

	private val cardViewModel by viewModels<DeckCardHiltViewModel>()
	private var isSearchShown by mutableStateOf(false)

	@Composable
	protected abstract fun title(): String

	/** Entries of this section. The entries every section shares are added after them. */
	@Composable
	protected abstract fun sectionMenu(): List<LibraryMenuItem>

	protected abstract fun onRemove(items: List<MangaListModel>)

	/** The header of a list that was opened from another screen. Null in the main sections. */
	@Composable
	protected open fun place(): PlaceHeader? = if (libraryHost == null) {
		PlaceHeader(onBack = ::goBack, onSearch = { isSearchShown = true })
	} else {
		null
	}

	/** The line under the title of a card. Null shows how far the reader is. */
	@Composable
	protected open fun caption(item: MangaListModel): String? = null

	/** Replaces the usual header while it is not null. */
	@Composable
	protected open fun header(): (@Composable () -> Unit)? = if (isSearchShown) {
		{
			SearchHeader(
				initialQuery = "",
				hint = stringResource(R.string.search_manga),
				isIncognito = settings.isIncognitoModeEnabled,
				onSearch = { query ->
					isSearchShown = false
					if (query.isNotBlank()) {
						router.openSearch(query.trim())
					}
				},
				onClose = { isSearchShown = false },
			)
		}
	} else {
		null
	}

	/** Replaces the usual message for a list that did not load. */
	@Composable
	protected open fun failure(): (@Composable (ErrorState) -> Unit)? = null

	/** Chips above the list. Null keeps those that come with the list itself. */
	@Composable
	protected open fun filterChips(): List<ChipsView.ChipModel>? = null

	/** Another value means another list, which starts from its first manga again. */
	@Composable
	protected open fun listKey(): Any? = null

	/** Opens the last manga from a button over the grid. Null shows no button. */
	@Composable
	protected open fun continueReading(): (() -> Unit)? = null

	protected fun goBack() = requireActivity().finishAfterTransition()

	@Composable
	override fun Section() {
		val listViewModel = viewModel
		val content by listViewModel.content.collectAsStateWithLifecycle()
		val chips = filterChips()
		val state = remember(content, chips) {
			content.toLibraryState().let { if (chips == null) it else it.copy(filters = chips) }
		}
		val gridScale by listViewModel.gridScale.collectAsStateWithLifecycle()
		val isGrid by isGridState()
		val isLoading by listViewModel.isLoading.collectAsStateWithLifecycle()
		val progress by cardViewModel.progress.collectAsStateWithLifecycle()
		val back by cardViewModel.back.collectAsStateWithLifecycle()
		val window = LocalConfiguration.current
		val hasNothingToChoose = state.content is LibraryContent.Empty || state.content is LibraryContent.Failed
		// On a phone on its side, the list of a source has a side card of its own
		val hasSideCard = (activity as? MangaListActivity)?.hasSideCard == true
		val isPaneShown = hasDetailsPane && !hasNothingToChoose && !hasSideCard &&
			hasRoomForPane(window.screenWidthDp, window.screenHeightDp)
		EventEffects(listViewModel.onError, listViewModel.onActionDone)
		// Another list means another deck: place, turned side and selection must not carry over
		// Saved state is filed under this key, so it must not change when the process is recreated
		key(listKey()) {
			var tappedId by rememberSaveable { mutableStateOf(NO_SELECTION) }
			var paneItem by remember { mutableStateOf<MangaListModel?>(null) }
			val pane: (@Composable () -> Unit)? = if (isPaneShown) {
				{
					DetailsPane(
						item = paneItem,
						back = back,
						progress = progress,
						width = paneWidthDp(window.screenWidthDp),
						// The Deck keeps a manga in front, so only a choice made in the grid can be undone
						onClose = { tappedId = NO_SELECTION }.takeIf { isGrid },
						onRetry = cardViewModel::retry,
						listener = this,
						paneListener = this,
					)
				}
			} else {
				null
			}
			BesidePane(pane) {
				LibraryScreen(
					title = title(),
					menu = sectionMenu() + LibraryMenuItem(
						title = stringResource(R.string.list_options),
						icon = Res.drawable.ic_list_detailed,
					) { router.showListConfigSheet(listConfigSection) } + commonMenu(),
					state = state,
					isGrid = isGrid,
					gridScale = gridScale,
					actions = actions,
					progress = progress,
					back = back,
					scrollToStart = scrollToStartRequests,
					firstCoverAction = if (isExploreOffered && libraryHost != null) {
						{ libraryHost?.openExplore() }
					} else {
						null
					},
					onCardChange = { item, isTurned ->
						paneItem = item
						cardViewModel.showCard(item?.toMangaWithOverride(), isTurned)
					},
					onRetryBack = cardViewModel::retry,
					listener = this,
					place = place(),
					captionOf = { caption(it) },
					header = header(),
					failure = failure(),
					isRefreshing = isLoading,
					onRefresh = if (isRefreshable) listViewModel::onRefresh else null,
					onContinue = continueReading(),
					pane = PaneSelection(isPaneShown, tappedId) { tappedId = it },
					marksFavourites = marksFavourites,
				)
			}
		}
	}

	override fun onAuthorClick(manga: Manga) {
		router.showAuthorDialog(manga.authors.firstOrNull() ?: return, manga.source)
	}

	override fun onCoverClick(manga: Manga) {
		router.openImage(
			url = manga.largeCoverUrl.ifNullOrEmpty { manga.coverUrl } ?: return,
			source = manga.source,
			anchor = view,
		)
	}

	override fun onTagClick(tag: MangaTag) {
		// A list that can be filtered narrows down in place, the others open the source
		val filter = (this as? FilterCoordinator.Owner)?.filterCoordinator
		if (filter == null) {
			router.openList(tag)
		} else {
			filter.toggleTag(tag, true)
		}
	}

	override fun onLinkClick(url: String) {
		if (!router.openExternalBrowser(url)) {
			Snackbar.make(requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	override fun onRead(item: MangaListModel, progress: DeckProgress?) {
		val firstChapterId = progress?.firstChapterId
		if (progress?.isCompleted == true && firstChapterId != null) {
			onChapterClick(item, firstChapterId)
		} else {
			router.openReader(item.toMangaWithOverride())
		}
	}

	override fun onChapterClick(item: MangaListModel, chapterId: Long) {
		// Reopening the chapter in progress continues at its page
		val current = (cardViewModel.back.value as? DeckBack.Ready)
			?.takeIf { it.mangaId == item.id && !it.isFinished }
			?.history
			?.takeIf { it.chapterId == chapterId }
		router.openReader(
			ReaderIntent.Builder(requireContext())
				.manga(item.toMangaWithOverride())
				.state(current?.let(::ReaderState) ?: ReaderState(chapterId, 0, 0))
				.build(),
		)
	}

	override fun onOpenDetails(item: MangaListModel) {
		val manga = item.toMangaWithOverride()
		// Wide screens have room for the details beside the list
		if ((activity as? MangaListActivity)?.showPreview(manga) != true) {
			router.openDetails(manga)
		}
	}

	override fun onFavouriteClick(item: MangaListModel) = router.showFavoriteDialog(item.manga)

	override fun onDownloadClick(item: MangaListModel) = router.showDownloadDialog(item.manga, view)

	override fun onFilterClick(option: ListFilterOption) {
		(viewModel as? QuickFilterListener)?.toggleFilterOption(option)
	}

	override fun onEmptyActionClick(state: EmptyState) {
		if (state.action == Res.string.deck_explore_sources) {
			// Screens opened from another one have no Explore section to switch to
			libraryHost?.openExplore() ?: router.openSourcesCatalog()
		} else {
			(viewModel as? QuickFilterListener)?.clearFilter()
		}
	}

	override fun onRetryClick(error: Throwable) {
		if (!ExceptionResolver.canResolve(error)) {
			viewModel.onRetry()
			return
		}
		viewLifecycleScope.launch {
			if (exceptionResolver.resolve(error)) {
				viewModel.onRetry()
			}
		}
	}

	override fun onNoticePrimaryClick() = Unit

	override fun onNoticeSecondaryClick() = Unit

	override fun onSelectionModeChanged(isSelecting: Boolean) {
		libraryHost?.setMainBarVisible(!isSelecting)
	}

	override fun onSelectionAction(action: LibraryAction, items: List<MangaListModel>) {
		val manga = items.mapTo(LinkedHashSet(items.size)) { it.manga }
		when (action) {
			LibraryAction.FAVOURITE -> router.showFavoriteDialog(manga)
			LibraryAction.DOWNLOAD -> router.showDownloadDialog(manga, view)
			LibraryAction.SHARE -> onShare(manga)
			LibraryAction.REMOVE -> onRemove(items)
			LibraryAction.EDIT -> router.openMangaOverrideConfig(manga.first())
			LibraryAction.MARK_READ -> confirm(
				title = R.string.mark_as_completed,
				message = R.string.mark_as_completed_prompt,
				action = R.string.mark_as_completed,
			) {
				onMarkRead(manga)
			}

			LibraryAction.FIX -> confirm(R.string.fix, R.string.manga_fix_prompt, R.string.move_action) {
				AutoFixService.start(requireContext(), manga.mapTo(HashSet()) { it.id })
			}
		}
	}

	protected open fun onShare(manga: Set<Manga>) = ShareHelper(requireContext()).shareMangaLinks(manga)

	protected open fun onMarkRead(manga: Set<Manga>) = Unit

	protected fun confirm(title: Int, message: Int, action: Int, onConfirm: () -> Unit) {
		requireContext().showDialog(
			title = getString(title),
			message = getString(message),
			actions = listOf(
				DialogAction(getString(android.R.string.cancel)),
				DialogAction(getString(action), isPrimary = true, onClick = onConfirm),
			),
		)
	}
}
