package io.github.sanketdebnath.engawa.download.ui.dialog

import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import io.github.sanketdebnath.engawa.core.util.ext.computeSize
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.input.LocalMangaParser
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import javax.inject.Inject

/** A few manga of a source are enough for an average, and measuring each one reads all its files. */
private const val SOURCE_SAMPLE = 3

/** The average size of a chapter, from what is already saved of this manga or of its source. */
class EstimateChapterSizeUseCase @Inject constructor(
	private val localMangaRepository: LocalMangaRepository,
) {

	/** @return null when nothing comparable is saved */
	suspend operator fun invoke(manga: Manga): Long? = runCatchingCancellable {
		averageOf(listOfNotNull(localMangaRepository.findSavedManga(manga, withDetails = true)))
			?: averageOf(
				localMangaRepository.getRawListAsFlow()
					// By name, because the source of an open manga may be a wrapper around the stored one
					.filter { localMangaRepository.getRemoteManga(it.manga)?.source?.name == manga.source.name }
					.take(SOURCE_SAMPLE)
					.toList(),
			)
	}.getOrNull()

	private suspend fun averageOf(saved: List<LocalManga>): Long? {
		var bytes = 0L
		var chapters = 0
		for (item in saved) {
			val count = item.manga.chapters?.size
				?: LocalMangaParser(item.file).getManga(withDetails = true).manga.chapters?.size
				?: 0
			if (count > 0) {
				bytes += item.file.computeSize()
				chapters += count
			}
		}
		return if (chapters > 0 && bytes > 0) bytes / chapters else null
	}
}
