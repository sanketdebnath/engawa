package org.koitharu.kotatsu.search.ui

import android.view.View
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.ReaderIntent
import org.koitharu.kotatsu.core.util.ShareHelper
import org.koitharu.kotatsu.library.ui.DeckBack
import org.koitharu.kotatsu.library.ui.DeckCardViewModel
import org.koitharu.kotatsu.library.ui.DeckProgress
import org.koitharu.kotatsu.library.ui.LibraryAction
import org.koitharu.kotatsu.library.ui.LibraryListener
import org.koitharu.kotatsu.list.domain.ListFilterOption
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.list.ui.model.MangaListModel
import org.koitharu.kotatsu.reader.ui.ReaderState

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
