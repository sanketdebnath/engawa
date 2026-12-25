package io.github.sanketdebnath.engawa.search.ui

import android.view.View
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.ReaderIntent
import io.github.sanketdebnath.engawa.core.util.ShareHelper
import io.github.sanketdebnath.engawa.library.ui.DeckBack
import io.github.sanketdebnath.engawa.library.ui.DeckCardViewModel
import io.github.sanketdebnath.engawa.library.ui.DeckProgress
import io.github.sanketdebnath.engawa.library.ui.LibraryAction
import io.github.sanketdebnath.engawa.library.ui.LibraryListener
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.reader.ui.ReaderState

/** What can be selected and done with search results. */
val FoundMangaActions = listOf(LibraryAction.FAVOURITE, LibraryAction.DOWNLOAD, LibraryAction.SHARE)

/** Actions on the cards of search results, which have no filters, notices or paging. */
open class FoundMangaListener(
	private val view: View,
	private val router: AppRouter,
	private val cardViewModel: DeckCardViewModel,
	private val onGridToggled: () -> Unit,
) : LibraryListener {

	override fun onSearchClick() = Unit

	override fun onSettingsClick() = Unit

	override fun onGridToggle() = onGridToggled()

	override fun onLoadMore() = Unit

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
			ReaderIntent.Builder(view.context)
				.manga(item.toMangaWithOverride())
				.state(current?.let(::ReaderState) ?: ReaderState(chapterId, 0, 0))
				.build(),
		)
	}

	override fun onOpenDetails(item: MangaListModel) = router.openDetails(item.toMangaWithOverride())

	override fun onFavouriteClick(item: MangaListModel) = router.showFavoriteDialog(item.manga)

	override fun onDownloadClick(item: MangaListModel) = router.showDownloadDialog(item.manga, view)

	override fun onFilterClick(option: ListFilterOption) = Unit

	override fun onEmptyActionClick(state: EmptyState) = Unit

	override fun onRetryClick(error: Throwable) = Unit

	override fun onNoticePrimaryClick() = Unit

	override fun onNoticeSecondaryClick() = Unit

	override fun onSelectionModeChanged(isSelecting: Boolean) = Unit

	override fun onSelectionAction(action: LibraryAction, items: List<MangaListModel>) {
		val manga = items.mapTo(LinkedHashSet(items.size)) { it.manga }
		when (action) {
			LibraryAction.FAVOURITE -> router.showFavoriteDialog(manga)
			LibraryAction.DOWNLOAD -> router.showDownloadDialog(manga, view)
			LibraryAction.SHARE -> ShareHelper(view.context).shareMangaLinks(manga)
			LibraryAction.MARK_READ,
			LibraryAction.REMOVE,
			LibraryAction.EDIT,
			LibraryAction.FIX -> Unit
		}
	}
}
