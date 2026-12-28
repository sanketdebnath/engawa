package io.github.sanketdebnath.engawa.details.ui.pager.pages

import android.net.Uri
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.requireValue
import io.github.sanketdebnath.engawa.reader.domain.ChaptersLoader
import io.github.sanketdebnath.engawa.reader.ui.PageSaveHelper
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

@HiltViewModel
class PagesHiltViewModel @Inject constructor(
	chaptersLoader: ChaptersLoader,
	settings: AppSettings,
) : PagesViewModel(chaptersLoader, settings) {

	val onPageSaved = MutableEventFlow<Collection<Uri>>()

	fun savePages(
		pageSaveHelper: PageSaveHelper,
		pages: Set<ReaderPage>,
	) {
		launchLoadingJob(Dispatchers.Default) {
			val manga = state.requireValue().details.toManga()
			val tasks = pages.map {
				PageSaveHelper.Task(
					manga = manga,
					chapterId = it.chapterId,
					pageNumber = it.index + 1,
					page = it.toMangaPage(),
				)
			}
			val dest = pageSaveHelper.save(tasks)
			onPageSaved.call(dest)
		}
	}
}
