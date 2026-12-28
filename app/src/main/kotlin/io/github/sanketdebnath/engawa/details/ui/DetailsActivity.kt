package io.github.sanketdebnath.engawa.details.ui

import android.app.assist.AssistContent
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.ReaderIntent
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.core.util.ext.copyToClipboard
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.toUriOrNull
import io.github.sanketdebnath.engawa.details.service.MangaPrefetchService
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.model.MangaBranch
import io.github.sanketdebnath.engawa.details.ui.pager.ChaptersPagesSheet
import io.github.sanketdebnath.engawa.details.ui.pager.SheetTab
import io.github.sanketdebnath.engawa.details.ui.pager.bookmarks.BookmarksHiltViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PagesHiltViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.download.ui.worker.DownloadStartedObserver
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.local.domain.GetFreedSpaceUseCase
import io.github.sanketdebnath.engawa.main.ui.owners.BottomSheetOwner
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.reader.ui.ReaderState
import javax.inject.Inject

@AndroidEntryPoint
class DetailsActivity : ComposeActivity(), DetailsListener, BottomSheetOwner {

	@Inject
	lateinit var shortcutManager: AppShortcutManager

	@Inject
	lateinit var getFreedSpace: GetFreedSpaceUseCase

	private var deleteQuestion: Job? = null
	private val viewModel: DetailsHiltViewModel by viewModels()

	// The chapters sheet has its own two, because it is also used by the reader
	private val pagesViewModel: PagesHiltViewModel by viewModels()
	private val bookmarksViewModel: BookmarksHiltViewModel by viewModels()
	private val editLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
		if (result.resultCode == RESULT_OK) {
			viewModel.reload()
		}
	}

	/** Snackbars sit above the floating bar. */
	override var bottomSheet: View? = null
		private set

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
			DetailsScreen(
				state = collectDetailsState(viewModel),
				isLoading = isLoading,
				isDescriptionExpanded = settings.isDescriptionExpanded,
				thumbs = remember {
					DetailsThumbs(
						arePagesEnabled = settings.isPagesTabEnabled,
						firstTab = DetailsTab.entries.find { it.sheetTab?.id == settings.defaultDetailsTab }
							?: DetailsTab.CHAPTERS,
						onTabClick = { tab -> tab.sheetTab?.let { settings.lastDetailsTab = it.id } },
					) { tab ->
						if (tab == DetailsTab.PAGES) {
							collectPages(viewModel, pagesViewModel)
						} else {
							collectBookmarks(viewModel, bookmarksViewModel)
						}
					}
				},
				actionBarAnchor = { modifier ->
					AndroidView(
						factory = { context -> View(context).also { bottomSheet = it } },
						modifier = modifier,
						onRelease = { bottomSheet = null },
					)
				},
				listener = this,
			)
		}
		observeEvents()
	}

	private fun observeEvents() {
		val appRouter = router
		viewModel.manga.observe(this) { title = it?.title }
		viewModel.onMangaRemoved.observeEvent(this, ::onMangaRemoved)
		val errorObserver = DetailsErrorObserver(this, snackbarHost, viewModel, exceptionResolver)
		viewModel.onError
			.filterNot { appRouter.isChapterPagesSheetShown() }
			.observeEvent(this, errorObserver)
		pagesViewModel.onError.observeEvent(this, errorObserver)
		bookmarksViewModel.onError.observeEvent(this, errorObserver)
		viewModel.onActionDone
			.filterNot { appRouter.isChapterPagesSheetShown() }
			.observeEvent(this, ReversibleActionObserver(snackbarHost))
		viewModel.onDownloadStarted
			.filterNot { appRouter.isChapterPagesSheetShown() }
			.observeEvent(this, DownloadStartedObserver(snackbarHost))
		viewModel.chapters.observe(this, PrefetchObserver(this))
	}

	override fun onProvideAssistContent(outContent: AssistContent) {
		super.onProvideAssistContent(outContent)
		viewModel.getMangaOrNull()?.publicUrl?.toUriOrNull()?.let { outContent.webUri = it }
	}

	override fun isNsfwContent(): Flow<Boolean> = viewModel.manga.map { it?.contentRating == ContentRating.ADULT }

	override fun onBack() = dispatchNavigateUp()

	override fun onMenuClick() = DetailsMenuSheet.show(supportFragmentManager)

	override fun onRefresh() = viewModel.reload()

	override fun onCoverClick() {
		val manga = viewModel.getMangaOrNull() ?: return
		router.openImage(url = viewModel.coverUrl.value ?: return, source = manga.source)
	}

	override fun onTitleClick() {
		val title = viewModel.getMangaOrNull()?.title?.takeIf { it.isNotEmpty() } ?: return
		showDialog(
			title = null,
			message = title,
			actions = listOf(
				DialogAction(getString(R.string.close)),
				DialogAction(getString(androidx.preference.R.string.copy), isPrimary = true) {
					copyToClipboard(getString(R.string.content_type_manga), title)
				},
			),
		)
	}

	override fun onAuthorClick(author: String) {
		router.showAuthorDialog(author, viewModel.getMangaOrNull()?.source ?: return)
	}

	override fun onSourceClick() {
		router.openList(viewModel.getMangaOrNull()?.source ?: return, null, null)
	}

	override fun onTagClick(tag: ChipsView.ChipModel) {
		router.showTagDialog(tag.data as? MangaTag ?: return)
	}

	override fun onLinkClick(url: String) {
		if (!router.openExternalBrowser(url)) {
			showMessage(R.string.operation_not_supported)
		}
	}

	override fun onFavouriteClick() {
		router.showFavoriteDialog(viewModel.getMangaOrNull() ?: return)
	}

	override fun onTrackingClick(index: Int?) {
		if (index == null) {
			router.showScrobblingSelectorSheet(viewModel.getMangaOrNull() ?: return, null)
		} else {
			router.showScrobblingInfoSheet(index)
		}
	}

	override fun onLocalFilesClick() {
		router.showLocalInfoDialog(viewModel.getMangaOrNull() ?: return)
	}

	override fun onReadClick() = openReader(isIncognito = false)

	override fun onReadIncognitoClick() = openReader(isIncognito = true)

	override fun onForgetClick() = viewModel.removeFromHistory()

	override fun onDownloadClick() {
		router.showDownloadDialog(viewModel.getMangaOrNull() ?: return, snackbarHost)
	}

	override fun onChapterClick(chapter: ChapterListItem) {
		// Reopening the chapter in progress continues at its page
		val current = viewModel.history.value?.takeIf { it.chapterId == chapter.chapter.id }
		openReader(current?.let(::ReaderState) ?: ReaderState(chapter.chapter.id, 0, 0))
	}

	override fun onChapterLongClick(chapter: ChapterListItem) = router.showChapterSelection(chapter.chapter.id)

	override fun onChapterSearch(query: String) = viewModel.performChapterSearch(query)

	override fun onPagesClick() = router.showChapterPagesSheet(
		if (settings.isPagesTabEnabled) ChaptersPagesSheet.TAB_PAGES else ChaptersPagesSheet.TAB_BOOKMARKS,
	)

	override fun onSelectChaptersClick() = router.showChapterPagesSheet(ChaptersPagesSheet.TAB_CHAPTERS)

	override fun onSelectThumbs(tab: SheetTab) = router.showChapterPagesSheet(tab.id)

	override fun onThumbClick(row: ThumbRow) {
		val intent = ReaderIntent.Builder(this).manga(viewModel.getMangaOrNull() ?: return)
		when (row) {
			is ThumbRow.Header -> return
			is ThumbRow.Page -> intent.state(ReaderState(row.thumbnail.page.chapterId, row.thumbnail.page.index, 0))
			is ThumbRow.Mark -> intent.bookmark(row.bookmark).incognito()
		}
		router.openReader(intent.build())
	}

	override fun onBranchClick(branch: MangaBranch) = viewModel.setSelectedBranch(branch.name)

	override fun onReversedChange(isReversed: Boolean) = viewModel.setChaptersReversed(isReversed)

	override fun onGridChange(isGrid: Boolean) = viewModel.setChaptersInGridView(isGrid)

	override fun onDownloadedOnlyChange(isDownloadedOnly: Boolean) {
		viewModel.isDownloadedOnly.value = isDownloadedOnly
	}

	override fun onRelatedClick(item: MangaListModel) = router.openDetails(item.toMangaWithOverride())

	override fun onAllRelatedClick() {
		router.openRelated(viewModel.getMangaOrNull() ?: return)
	}

	fun onMenuAction(action: DetailsAction) {
		val manga = viewModel.getMangaOrNull() ?: return
		when (action) {
			DetailsAction.INCOGNITO -> onReadIncognitoClick()
			DetailsAction.DOWNLOAD -> onDownloadClick()
			DetailsAction.CATEGORIES -> onFavouriteClick()
			DetailsAction.SHARE -> router.showShareDialog(manga)
			DetailsAction.RELATED -> router.openRelated(manga)
			DetailsAction.SEARCH -> router.openSearch(manga.title)
			DetailsAction.MOVE -> router.openAlternatives(manga)
			DetailsAction.STATISTICS -> router.showStatisticSheet(manga)
			DetailsAction.EDIT -> {
				val original = viewModel.mangaDetails.value?.withoutOverride() ?: return
				editLauncher.launch(AppRouter.overrideEditIntent(this, original))
			}
			DetailsAction.FILES -> router.showLocalInfoDialog(manga)
			DetailsAction.WEBSITE -> router.openBrowser(manga)
			DetailsAction.ONLINE -> router.openDetails(viewModel.remoteManga.value ?: return)
			DetailsAction.HOME_SCREEN -> requestShortcut(manga)
			DetailsAction.TRACKING -> router.showScrobblingSelectorSheet(manga, null)
			DetailsAction.FORGET -> onForgetClick()
			DetailsAction.DELETE -> confirmDelete(manga)
		}
	}

	private fun openReader(isIncognito: Boolean) {
		val info = viewModel.historyInfo.value
		if (info.isChapterMissing) {
			showMessage(R.string.chapter_is_missing)
			return
		}
		val firstChapter = viewModel.mangaDetails.value?.chapters?.get(viewModel.selectedBranchValue)?.firstOrNull()
		if (info.isFinished && firstChapter != null) {
			// Continuing would open the last page of the last chapter
			openReader(ReaderState(firstChapter.id, 0, 0), isIncognito)
		} else {
			openReader(state = null, isIncognito = isIncognito)
		}
	}

	private fun openReader(state: ReaderState?, isIncognito: Boolean = false) {
		val intent = ReaderIntent.Builder(this)
			.manga(viewModel.getMangaOrNull() ?: return)
			.branch(viewModel.selectedBranchValue)
		if (state != null) {
			intent.state(state)
		}
		if (isIncognito) {
			intent.incognito()
			Toast.makeText(this, R.string.incognito_mode, Toast.LENGTH_SHORT).show()
		}
		router.openReader(intent.build())
	}

	private fun requestShortcut(manga: Manga) {
		lifecycleScope.launch {
			if (!shortcutManager.requestPinShortcut(manga)) {
				showMessage(R.string.operation_not_supported)
			}
		}
	}

	private fun confirmDelete(manga: Manga) {
		// A second tap while the size is being measured would stack two dialogs
		if (deleteQuestion?.isActive == true) {
			return
		}
		deleteQuestion = lifecycleScope.launch {
			val freed = getFreedSpace(manga)
			askToDeleteManga(
				name = manga.title,
				isLocal = manga.isLocal && viewModel.remoteManga.value == null,
				freed = freed,
				delete = DialogAction(getString(R.string.delete), isPrimary = true) { viewModel.deleteLocal() },
			)
		}
	}

	private fun onMangaRemoved(manga: Manga) {
		Toast.makeText(
			this,
			getString(R.string._s_deleted_from_local_storage, manga.title),
			Toast.LENGTH_SHORT,
		).show()
		// The source still has it, so there is something left to show. This page may have been opened from the
		// file that is gone now, and could not load itself again
		viewModel.getMangaOrNull()?.takeUnless { it.isLocal }?.let { router.openDetails(it) }
		finishAfterTransition()
	}

	private fun showMessage(messageRes: Int) {
		Snackbar.make(snackbarHost, messageRes, Snackbar.LENGTH_SHORT)
			.setAnchorView(bottomSheet)
			.show()
	}

	/** Loads the pages of the next chapter early, once, so that reading starts at once. */
	private class PrefetchObserver(
		private val context: Context,
	) : FlowCollector<List<ChapterListItem>?> {

		private var isCalled = false

		override suspend fun emit(value: List<ChapterListItem>?) {
			if (value.isNullOrEmpty() || isCalled) {
				return
			}
			isCalled = true
			val item = value.find { it.isCurrent } ?: value.first()
			MangaPrefetchService.prefetchPages(context, item.chapter)
		}
	}
}
