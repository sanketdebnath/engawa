package io.github.sanketdebnath.engawa.details.domain

import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress.Companion.PROGRESS_NONE
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage

class ProgressUpdateUseCase(
	private val database: MangaDatabase,
	private val localMangaRepository: LocalMangaRepository,
	private val fetchDetails: suspend (Manga) -> Manga,
	private val fetchPages: suspend (MangaChapter) -> List<MangaPage>,
	private val isOnline: () -> Boolean = { true },
) {

	suspend operator fun invoke(manga: Manga): Float {
		val history = database.getHistoryDao().find(manga.id) ?: return PROGRESS_NONE
		val seed = if (manga.isLocal) {
			localMangaRepository.getRemoteManga(manga) ?: manga
		} else {
			manga
		}
		if (!seed.isLocal && !isOnline()) {
			return PROGRESS_NONE
		}
		val details = if (manga.source != seed.source || seed.chapters.isNullOrEmpty()) {
			fetchDetails(seed)
		} else {
			seed
		}
		val chapter = details.findChapterById(history.chapterId) ?: return PROGRESS_NONE
		val chapters = details.getChapters(chapter.branch)
		val chaptersCount = chapters.size
		if (chaptersCount == 0) {
			return PROGRESS_NONE
		}
		val chapterIndex = chapters.indexOfFirst { x -> x.id == history.chapterId }
		val pagesCount = fetchPages(chapter).size
		if (pagesCount == 0) {
			return PROGRESS_NONE
		}
		val pagePercent = (history.page + 1) / pagesCount.toFloat()
		val ppc = 1f / chaptersCount
		val result = ppc * chapterIndex + ppc * pagePercent
		if (result != history.percent) {
			database.getHistoryDao().update(
				history.copy(
					chapterId = chapter.id,
					percent = result,
				),
			)
		}
		return result
	}
}
