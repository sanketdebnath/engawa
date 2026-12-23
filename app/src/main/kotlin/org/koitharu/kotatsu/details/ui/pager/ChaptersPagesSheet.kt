package org.koitharu.kotatsu.details.ui.pager

import android.content.DialogInterface
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.bookmarks.domain.Bookmark
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.model.isLocal
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.ReaderIntent
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.ui.dialog.buildAlertDialog
import org.koitharu.kotatsu.core.ui.util.ReversibleActionObserver
import org.koitharu.kotatsu.core.util.ext.findParentCallback
import org.koitharu.kotatsu.core.util.ext.getQuantityStringSafe
import org.koitharu.kotatsu.core.util.ext.observe
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.details.ui.dialog.SheetSearchField
import org.koitharu.kotatsu.details.ui.model.ChapterListItem
import org.koitharu.kotatsu.details.ui.pager.bookmarks.BookmarksViewModel
import org.koitharu.kotatsu.details.ui.pager.chapters.ChaptersTab
import org.koitharu.kotatsu.details.ui.pager.chapters.actionsFor
import org.koitharu.kotatsu.details.ui.pager.chapters.selectRange
import org.koitharu.kotatsu.details.ui.pager.chapters.toChapterSheetRows
import org.koitharu.kotatsu.details.ui.pager.pages.PagesSavedObserver
import org.koitharu.kotatsu.details.ui.pager.pages.PagesViewModel
import org.koitharu.kotatsu.details.ui.pager.pages.ThumbGrid
import org.koitharu.kotatsu.details.ui.pager.pages.ThumbRow
import org.koitharu.kotatsu.details.ui.pager.pages.pageId
import org.koitharu.kotatsu.details.ui.pager.pages.toThumbRows
import org.koitharu.kotatsu.details.ui.withVolumeHeaders
import org.koitharu.kotatsu.download.ui.worker.DownloadStartedObserver
import org.koitharu.kotatsu.library.ui.FilterChips
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.SelectionHeader
import org.koitharu.kotatsu.list.domain.ListFilterOption
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.local.ui.LocalChaptersRemoveService
import org.koitharu.kotatsu.reader.ui.PageSaveHelper
import org.koitharu.kotatsu.reader.ui.ReaderNavigationCallback
import org.koitharu.kotatsu.reader.ui.ReaderState
import org.koitharu.kotatsu.reader.ui.pager.ReaderPage
import javax.inject.Inject

enum class SheetTab(val id: Int, @StringRes val title: Int) {

	CHAPTERS(ChaptersPagesSheet.TAB_CHAPTERS, R.string.chapters),
	PAGES(ChaptersPagesSheet.TAB_PAGES, R.string.pages),
	BOOKMARKS(ChaptersPagesSheet.TAB_BOOKMARKS, R.string.bookmarks),
}

/** Chapters, pages and bookmarks of the open manga. It opens over the Details page and over the reader. */
@AndroidEntryPoint
class ChaptersPagesSheet : ComposeSheet() {

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var pageSaveHelperFactory: PageSaveHelper.Factory

	private val viewModel by ChaptersPagesViewModel.ActivityVMLazy(this)
	private val pagesViewModel by viewModels<PagesViewModel>()
	private val bookmarksViewModel by viewModels<BookmarksViewModel>()
	private lateinit var pageSaveHelper: PageSaveHelper
	private var arePagesRequested = false

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		pageSaveHelper = pageSaveHelperFactory.create(this)
		viewModel.mangaDetails.observe(this, bookmarksViewModel)
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		disableFitToContents()
		val host = binding.root
		val errorObserver = SnackbarErrorObserver(host, this, exceptionResolver, null)
		val actionObserver = ReversibleActionObserver(host)
		viewModel.onError.observeEvent(viewLifecycleOwner, errorObserver)
		viewModel.onActionDone.observeEvent(viewLifecycleOwner, actionObserver)
		viewModel.onDownloadStarted.observeEvent(viewLifecycleOwner, DownloadStartedObserver(host))
		pagesViewModel.onError.observeEvent(viewLifecycleOwner, errorObserver)
		pagesViewModel.onPageSaved.observeEvent(viewLifecycleOwner, PagesSavedObserver(host))
		bookmarksViewModel.onError.observeEvent(viewLifecycleOwner, errorObserver)
		bookmarksViewModel.onActionDone.observeEvent(viewLifecycleOwner, actionObserver)
	}

	override fun onDismiss(dialog: DialogInterface) {
		super.onDismiss(dialog)
		// The page below shows the same chapter list, which must not stay filtered
		viewModel.performChapterSearch(null)
	}

	@Composable
	override fun Content() {
		val tabs = remember { SheetTab.entries.filter { it != SheetTab.PAGES || settings.isPagesTabEnabled } }
		var tab by rememberSaveable { mutableStateOf(initialTab(tabs)) }
		var query by rememberSaveable { mutableStateOf<String?>(null) }
		var isSelecting by rememberSaveable { mutableStateOf(false) }
		var selection by rememberSaveable { mutableStateOf(emptyList<Long>()) }
		val selectedIds = remember(selection) { selection.toSet() }
		val newChaptersCount by viewModel.newChaptersCount.collectAsStateWithLifecycle()

		val stopSelecting = {
			isSelecting = false
			selection = emptyList()
		}
		val controls = SelectionControls(
			isSelecting = isSelecting,
			ids = selectedIds,
			set = { selection = it.toList() },
			start = { isSelecting = true },
			toggle = { id ->
				selection = if (id in selection) selection - id else selection + id
				isSelecting = selection.isNotEmpty()
			},
			stop = stopSelecting,
		)
		LaunchedEffect(tab) {
			settings.lastDetailsTab = tab.id
			if (tab == SheetTab.PAGES) {
				requestPages()
			}
		}
		LaunchedEffect(query) { viewModel.performChapterSearch(query) }
		BackHandler(enabled = query != null) { query = null }
		BackHandler(enabled = isSelecting, onBack = stopSelecting)
		KeepExpanded(isSelecting || query != null)

		val header: @Composable (onSelectAll: () -> Unit) -> Unit = { onSelectAll ->
			if (isSelecting) {
				SelectionHeader(selection.size, emptyList(), stopSelecting, onSelectAll)
			} else {
				SheetTabs(tabs, tab, newChaptersCount) { tab = it }
			}
		}
		when (tab) {
			SheetTab.CHAPTERS -> Chapters(controls, query, { query = it }, header)
			SheetTab.PAGES -> Pages(controls, header)
			SheetTab.BOOKMARKS -> Bookmarks(controls, header)
		}
	}

	@Composable
	private fun Chapters(
		controls: SelectionControls,
		query: String?,
		onQueryChange: (String?) -> Unit,
		header: @Composable (onSelectAll: () -> Unit) -> Unit,
	) {
		val chapters by viewModel.chapters.collectAsStateWithLifecycle()
		val rows by remember {
			val context = requireContext()
			viewModel.chapters
				.map { it.withVolumeHeaders(context).toChapterSheetRows() }
				.flowOn(Dispatchers.Default)
		}.collectAsStateWithLifecycle(emptyList())
		val isGrid by viewModel.isChaptersInGridView.collectAsStateWithLifecycle()
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val emptyReason by viewModel.emptyReason.collectAsStateWithLifecycle()
		val isDownloadedOnly by viewModel.isDownloadedOnly.collectAsStateWithLifecycle()
		val branches by viewModel.quickFilter.collectAsStateWithLifecycle(emptyList())
		val message = when {
			!query.isNullOrBlank() -> stringResource(R.string.details_find_nothing)
			emptyReason != null -> emptyReason?.let { stringResource(it.msgResId) }
			// The rows are ready a moment after the chapters
			isLoading || chapters.isNotEmpty() -> null
			else -> stringResource(R.string.deck_no_chapters)
		}
		TabScaffold(controls, chapterActions(chapters, controls)) {
			header { controls.set(chapters.mapTo(LinkedHashSet(chapters.size)) { it.chapter.id }) }
			if (query != null) {
				SheetSearchField(
					query = query,
					hint = stringResource(R.string.details_find_chapter_hint),
					clearLabel = stringResource(R.string.close),
					onQueryChange = onQueryChange,
					onClear = { onQueryChange(null) },
				)
			} else if (!controls.isSelecting) {
				ChapterTools(chapters.size, chapterMenu(controls), isDownloadedOnly) { onQueryChange("") }
				if (branches.isNotEmpty()) {
					FilterChips(
						filters = branches.map { chip ->
							val name = chip.title?.toString() ?: stringResource(chip.titleResId)
							chip.copy(title = stringResource(R.string.details_translation_count, name, chip.counter))
						},
						onClick = { option ->
							if (option is ListFilterOption.Branch) {
								viewModel.setSelectedBranch(option.titleText)
							}
						},
					)
				}
			}
			ChaptersTab(
				rows = rows,
				isGrid = isGrid,
				selectedIds = controls.ids,
				message = message,
				onClick = { controls.toggleOr(it.chapter.id) { openChapter(it) } },
				onLongClick = { controls.toggle(it.chapter.id) },
			)
		}
	}

	@Composable
	private fun Pages(controls: SelectionControls, header: @Composable (onSelectAll: () -> Unit) -> Unit) {
		val content by pagesViewModel.thumbnails.collectAsStateWithLifecycle()
		val scale by pagesViewModel.gridScale.collectAsStateWithLifecycle()
		val isLoading by pagesViewModel.isLoading.collectAsStateWithLifecycle()
		val isLoadingBefore by pagesViewModel.isLoadingUp.collectAsStateWithLifecycle()
		val isLoadingAfter by pagesViewModel.isLoadingDown.collectAsStateWithLifecycle()
		val emptyReason by viewModel.emptyReason.collectAsStateWithLifecycle()
		val rows = remember(content) { content.toThumbRows() }
		// Loading starts only when the details of the manga are known
		var hasStarted by rememberSaveable { mutableStateOf(false) }
		LaunchedEffect(isLoading) { hasStarted = hasStarted || isLoading }
		val reason = emptyReason
		val message = when {
			reason != null -> stringResource(reason.msgResId)
			isLoading || !hasStarted -> null
			else -> stringResource(R.string.deck_load_failed)
		}
		val save = SelectionAction(stringResource(R.string.save), R.drawable.ic_save) {
			pagesViewModel.savePages(pageSaveHelper, rows.selectedPages(controls.ids))
			controls.stop()
		}
		TabScaffold(controls, listOf(save)) {
			header { controls.set(rows.mapNotNullTo(LinkedHashSet()) { it.pageId }) }
			if (!controls.isSelecting) {
				GridSizeSlider(settings.gridSizePages) { settings.gridSizePages = it }
			}
			ThumbGrid(
				rows = if (reason == null) rows else emptyList(),
				scale = scale,
				selectedIds = controls.ids,
				message = message,
				onClick = { row -> row.pageId?.let { id -> controls.toggleOr(id) { openThumb(row) } } },
				onLongClick = { row -> row.pageId?.let(controls.toggle) },
				isLoadingBefore = isLoadingBefore,
				isLoadingAfter = isLoadingAfter,
				onReachStart = pagesViewModel::loadPrevChapter,
				onReachEnd = pagesViewModel::loadNextChapter,
			)
		}
	}

	@Composable
	private fun Bookmarks(controls: SelectionControls, header: @Composable (onSelectAll: () -> Unit) -> Unit) {
		val content by bookmarksViewModel.content.collectAsStateWithLifecycle()
		val scale by bookmarksViewModel.gridScale.collectAsStateWithLifecycle()
		val emptyReason by viewModel.emptyReason.collectAsStateWithLifecycle()
		val rows = remember(content) { content.toThumbRows() }
		val empty = content.firstNotNullOfOrNull { it as? EmptyState }
		val message = if (empty != null) {
			stringResource(empty.textPrimary) + "\n" + stringResource(empty.textSecondary)
		} else {
			emptyReason?.let { stringResource(it.msgResId) }
		}
		val actions = listOf(
			SelectionAction(stringResource(R.string.remove), R.drawable.ic_delete) {
				bookmarksViewModel.removeBookmarks(controls.ids)
				controls.stop()
			},
			SelectionAction(stringResource(R.string.save), R.drawable.ic_save) {
				bookmarksViewModel.savePages(pageSaveHelper, controls.ids)
				controls.stop()
			},
		)
		TabScaffold(controls, actions) {
			header { controls.set(rows.mapNotNullTo(LinkedHashSet()) { it.pageId }) }
			if (!controls.isSelecting && rows.isNotEmpty()) {
				GridSizeSlider(settings.gridSizePages) { settings.gridSizePages = it }
			}
			ThumbGrid(
				rows = rows,
				scale = scale,
				selectedIds = controls.ids,
				message = message,
				onClick = { row -> row.pageId?.let { id -> controls.toggleOr(id) { openThumb(row) } } },
				onLongClick = { row -> row.pageId?.let(controls.toggle) },
			)
		}
	}

	@Composable
	private fun TabScaffold(
		controls: SelectionControls,
		actions: List<SelectionAction>,
		content: @Composable () -> Unit,
	) {
		SheetScaffold(
			title = null,
			modifier = Modifier.fillMaxHeight(),
			isScrollable = false,
			footer = if (controls.ids.isNotEmpty() && actions.isNotEmpty()) {
				{ SelectionActions(actions) }
			} else {
				null
			},
		) { content() }
	}

	@Composable
	private fun chapterMenu(controls: SelectionControls): List<LibraryMenuItem> {
		val isReversed by viewModel.isChaptersReversed.collectAsStateWithLifecycle()
		val isGrid by viewModel.isChaptersInGridView.collectAsStateWithLifecycle()
		val isDownloadedOnly by viewModel.isDownloadedOnly.collectAsStateWithLifecycle()
		val details by viewModel.mangaDetails.collectAsStateWithLifecycle()
		return listOfNotNull(
			LibraryMenuItem(stringResource(R.string.details_newest_first), R.drawable.ic_sort_desc, isReversed) {
				viewModel.setChaptersReversed(!isReversed)
			},
			LibraryMenuItem(stringResource(R.string.chapters_grid_view), R.drawable.ic_grid, isGrid) {
				viewModel.setChaptersInGridView(!isGrid)
			},
			LibraryMenuItem(stringResource(R.string.details_on_device_only), R.drawable.ic_storage, isDownloadedOnly) {
				viewModel.isDownloadedOnly.value = !isDownloadedOnly
			}.takeIf { details?.local != null },
			LibraryMenuItem(stringResource(R.string.details_select_chapters), R.drawable.ic_select_group) {
				controls.start()
			},
		)
	}

	@Composable
	private fun chapterActions(chapters: List<ChapterListItem>, controls: SelectionControls): List<SelectionAction> {
		val available = remember(chapters, controls.ids) { chapters.actionsFor(controls.ids) }
		return listOfNotNull(
			SelectionAction(stringResource(R.string.download), R.drawable.ic_download) {
				val ids = controls.ids
				controls.stop()
				router.askForDownloadOverMeteredNetwork { viewModel.download(ids, it) }
			}.takeIf { available.canDownload },
			SelectionAction(stringResource(R.string.delete), R.drawable.ic_delete) {
				confirmDelete(controls.ids, controls.stop)
			}.takeIf { available.canDelete },
			SelectionAction(stringResource(R.string.mark_as_current), R.drawable.ic_eye_check) {
				controls.ids.singleOrNull()?.let(viewModel::markChapterAsCurrent)
				controls.stop()
			}.takeIf { available.canMarkCurrent },
			SelectionAction(stringResource(R.string.select_range), R.drawable.ic_select_range) {
				controls.set(chapters.selectRange(controls.ids))
			}.takeIf { available.canSelectRange },
		)
	}

	/** A swipe must not close the sheet and lose a selection. */
	@Composable
	private fun KeepExpanded(isLocked: Boolean) {
		DisposableEffect(isLocked) {
			if (isLocked) {
				expandAndLock()
			}
			onDispose {
				if (isLocked) {
					unlock()
				}
			}
		}
	}

	private fun initialTab(tabs: List<SheetTab>): SheetTab {
		val id = arguments?.getInt(AppRouter.KEY_TAB, settings.defaultDetailsTab) ?: settings.defaultDetailsTab
		return tabs.find { it.id == id } ?: SheetTab.CHAPTERS
	}

	/** Pages come from the network, so they are loaded only when someone wants to see them. */
	private fun requestPages() {
		if (arePagesRequested) {
			return
		}
		arePagesRequested = true
		combine(viewModel.mangaDetails, viewModel.readingState, viewModel.selectedBranch) { details, state, branch ->
			if (details != null && (details.isLoaded || details.chapters.isNotEmpty())) {
				PagesViewModel.State(details.filterChapters(branch), state, branch)
			} else {
				null
			}
		}.flowOn(Dispatchers.Default)
			.observe(this, pagesViewModel::updateState)
	}

	private fun openChapter(item: ChapterListItem) {
		if (readerCallback?.onChapterSelected(item.chapter) == true) {
			dismiss()
			return
		}
		openReader { state(ReaderState(item.chapter.id, 0, 0)) }
	}

	private fun openThumb(row: ThumbRow) = when (row) {
		is ThumbRow.Header -> Unit
		is ThumbRow.Page -> openPage(row.thumbnail.page)
		is ThumbRow.Mark -> openBookmark(row.bookmark)
	}

	private fun openPage(page: ReaderPage) {
		if (readerCallback?.onPageSelected(page) == true) {
			dismiss()
			return
		}
		openReader { state(ReaderState(page.chapterId, page.index, 0)) }
	}

	private fun openBookmark(item: Bookmark) {
		if (readerCallback?.onBookmarkSelected(item) == true) {
			dismiss()
			return
		}
		openReader { bookmark(item).incognito() }
	}

	private fun openReader(configure: ReaderIntent.Builder.() -> ReaderIntent.Builder) {
		val manga = viewModel.getMangaOrNull() ?: return
		router.openReader(ReaderIntent.Builder(requireContext()).manga(manga).configure().build())
	}

	private val readerCallback: ReaderNavigationCallback?
		get() = findParentCallback(ReaderNavigationCallback::class.java)

	private fun confirmDelete(ids: Set<Long>, onConfirmed: () -> Unit) {
		val manga = viewModel.getMangaOrNull() ?: return
		val activityContext = requireContext()
		buildAlertDialog(activityContext) {
			setTitle(resources.getQuantityStringSafe(R.plurals.sheet_delete_chapters, ids.size, ids.size))
			setMessage(if (manga.isLocal) R.string.sheet_delete_forever else R.string.sheet_delete_hint)
			setNegativeButton(android.R.string.cancel, null)
			setPositiveButton(R.string.delete) { _, _ ->
				onConfirmed()
				if (ids.size == manga.chapters?.size) {
					viewModel.deleteLocal()
				} else {
					LocalChaptersRemoveService.start(activityContext, manga, ids)
					view?.let { host ->
						Snackbar.make(host, R.string.chapters_will_removed_background, Snackbar.LENGTH_LONG).show()
					}
				}
			}
		}.show()
	}

	companion object {

		const val TAB_CHAPTERS = 0
		const val TAB_PAGES = 1
		const val TAB_BOOKMARKS = 2
	}
}

private class SelectionControls(
	val isSelecting: Boolean,
	val ids: Set<Long>,
	val set: (Set<Long>) -> Unit,
	val start: () -> Unit,
	val toggle: (Long) -> Unit,
	val stop: () -> Unit,
) {

	/** A tap selects while selecting, and opens otherwise. */
	fun toggleOr(id: Long, open: () -> Unit) = if (isSelecting) toggle(id) else open()
}

private fun List<ThumbRow>.selectedPages(ids: Set<Long>): Set<ReaderPage> = mapNotNullTo(LinkedHashSet()) { row ->
	(row as? ThumbRow.Page)?.thumbnail?.page?.takeIf { it.id in ids }
}
