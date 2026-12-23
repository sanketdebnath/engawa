package org.koitharu.kotatsu.bookmarks.ui

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.bookmarks.domain.Bookmark
import org.koitharu.kotatsu.bookmarks.domain.BookmarksRepository
import org.koitharu.kotatsu.core.parser.MangaDataRepository
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.ui.util.ReversibleAction
import org.koitharu.kotatsu.core.util.ext.MutableEventFlow
import org.koitharu.kotatsu.core.util.ext.call
import org.koitharu.kotatsu.list.ui.model.toErrorState
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.reader.ui.PageSaveHelper
import javax.inject.Inject

@HiltViewModel
class AllBookmarksViewModel @Inject constructor(
	private val repository: BookmarksRepository,
	private val mangaDataRepository: MangaDataRepository,
) : BaseViewModel() {

	val onActionDone = MutableEventFlow<ReversibleAction>()

	private val current = MutableStateFlow<Bookmark?>(null)

	val content: StateFlow<BookmarksContent> = repository.observeBookmarks()
		.map { bookmarksByManga ->
			val groups = bookmarksByManga
				.map { (manga, bookmarks) -> BookmarkGroup(manga, bookmarks) }
				.filter { it.bookmarks.isNotEmpty() }
			if (groups.isEmpty()) BookmarksContent.Empty else BookmarksContent.Ready(groups)
		}
		.catch { e -> emit(BookmarksContent.Failed(e.toErrorState(canRetry = false))) }
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, BookmarksContent.Loading)

	/** Where the bookmark on the current card is. */
	val place: StateFlow<BookmarkPlace?> = current.mapLatest { bookmark ->
		bookmark?.let { BookmarkPlace(it, findChapter(it)) }
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), null)

	fun showCard(bookmark: Bookmark?) {
		current.value = bookmark
	}

	fun removeBookmarks(ids: Set<Long>) {
		launchJob(Dispatchers.Default) {
			val handle = repository.removeBookmarks(ids)
			val message = if (ids.size == 1) R.string.bookmark_removed else R.string.bookmarks_removed
			onActionDone.call(ReversibleAction(message, handle))
		}
	}

	fun savePages(pageSaveHelper: PageSaveHelper, bookmarks: List<Bookmark>) {
		launchLoadingJob(Dispatchers.Default) {
			val tasks = bookmarks.map {
				PageSaveHelper.Task(
					manga = it.manga,
					chapterId = it.chapterId,
					pageNumber = it.page + 1,
					page = it.toMangaPage(),
				)
			}
			val dest = pageSaveHelper.save(tasks)
			val msg = if (dest.size == 1) R.string.page_saved else R.string.pages_saved
			onActionDone.call(ReversibleAction(msg, null))
		}
	}

	private suspend fun findChapter(bookmark: Bookmark) = runCatchingCancellable {
		mangaDataRepository.findMangaById(bookmark.manga.id, withChapters = true)
			?.findChapterById(bookmark.chapterId)
	}.getOrNull()
}
