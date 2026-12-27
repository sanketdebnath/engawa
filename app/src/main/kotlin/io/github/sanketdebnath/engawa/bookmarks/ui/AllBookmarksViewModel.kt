package io.github.sanketdebnath.engawa.bookmarks.ui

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
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.list.ui.model.toErrorState
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.reader.ui.PageSaveHelper
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.bookmark_removed
import io.github.sanketdebnath.engawa.ui.resources.bookmarks_removed
import io.github.sanketdebnath.engawa.ui.resources.page_saved
import io.github.sanketdebnath.engawa.ui.resources.pages_saved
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
			val message = if (ids.size == 1) Res.string.bookmark_removed else Res.string.bookmarks_removed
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
			val msg = if (dest.size == 1) Res.string.page_saved else Res.string.pages_saved
			onActionDone.call(ReversibleAction(msg, null))
		}
	}

	private suspend fun findChapter(bookmark: Bookmark) = runCatchingCancellable {
		mangaDataRepository.findMangaById(bookmark.manga.id, withChapters = true)
			?.findChapterById(bookmark.chapterId)
	}.getOrNull()
}
