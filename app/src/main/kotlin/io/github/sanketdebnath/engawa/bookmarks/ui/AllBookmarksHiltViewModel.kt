package io.github.sanketdebnath.engawa.bookmarks.ui

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.reader.ui.PageSaveHelper
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.page_saved
import io.github.sanketdebnath.engawa.ui.resources.pages_saved
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

@HiltViewModel
class AllBookmarksHiltViewModel @Inject constructor(
	repository: BookmarksRepository,
	mangaDataRepository: MangaDataRepository,
) : AllBookmarksViewModel(repository, mangaDataRepository) {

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
}
