package io.github.sanketdebnath.engawa.history.domain

import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage

class MarkAsReadUseCase(
	private val historyRepository: HistoryRepository,
	private val fetchDetails: suspend (Manga) -> Manga,
	private val fetchPages: suspend (MangaChapter) -> List<MangaPage>,
) {

	suspend operator fun invoke(manga: Manga) {
		val details = if (manga.chapters.isNullOrEmpty()) {
			fetchDetails(manga)
		} else {
			manga
		}
		val lastChapter = checkNotNull(details.chapters).last()
		val pages = fetchPages(lastChapter)
		historyRepository.addOrUpdate(
			manga = details,
			chapterId = lastChapter.id,
			page = pages.lastIndex,
			scroll = 0,
			percent = 1f,
			force = true,
		)
	}

	suspend operator fun invoke(manga: Collection<Manga>) {
		when (manga.size) {
			0 -> Unit
			1 -> invoke(manga.first())
			else -> supervisorScope {
				manga.map {
					launch {
						invoke(it)
					}
				}.joinAll()
			}
		}
	}
}
