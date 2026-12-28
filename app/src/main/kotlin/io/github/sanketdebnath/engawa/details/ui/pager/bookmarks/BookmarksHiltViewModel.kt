package io.github.sanketdebnath.engawa.details.ui.pager.bookmarks

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.requireValue
import io.github.sanketdebnath.engawa.reader.ui.PageSaveHelper
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.page_saved
import io.github.sanketdebnath.engawa.ui.resources.pages_saved
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

@HiltViewModel
class BookmarksHiltViewModel @Inject constructor(
	bookmarksRepository: BookmarksRepository,
	settings: AppSettings,
) : BookmarksViewModel(bookmarksRepository, settings) {

	fun savePages(pageSaveHelper: PageSaveHelper, ids: Set<Long>) {
		launchLoadingJob(Dispatchers.Default) {
			val m = manga.requireValue()
			val tasks = content.value.mapNotNull {
				if (it !is Bookmark || it.pageId !in ids) return@mapNotNull null
				PageSaveHelper.Task(
					manga = m,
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
