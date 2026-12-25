package io.github.sanketdebnath.engawa.local.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.util.ext.computeSize
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.MangaIndex
import io.github.sanketdebnath.engawa.local.data.output.LocalMangaOutput.Companion.ENTRY_NAME_INDEX
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.io.File
import java.util.zip.ZipFile
import javax.inject.Inject

/** How many bytes deleting a saved manga, or some of its chapters, gives back. */
class GetFreedSpaceUseCase @Inject constructor(
	private val localMangaRepository: LocalMangaRepository,
) {

	/**
	 * @param chapterIds null for the whole manga
	 * @return null when it cannot be told
	 */
	suspend operator fun invoke(manga: Manga, chapterIds: Set<Long>? = null): Long? = withContext(Dispatchers.IO) {
		runCatchingCancellable {
			val saved = if (manga.isLocal) {
				LocalManga(manga)
			} else {
				localMangaRepository.findSavedManga(manga, withDetails = false)
			}
			val file = saved?.file ?: return@runCatchingCancellable null
			if (chapterIds == null) {
				return@runCatchingCancellable file.computeSize()
			}
			val chapters = manga.chapters.orEmpty().filter { it.id in chapterIds }
			if (file.isDirectory) sizeInFolder(file, chapters) else sizeInArchive(file, chapters)
		}.getOrNull()?.takeIf { it > 0L }
	}

	private suspend fun sizeInFolder(folder: File, chapters: List<MangaChapter>): Long? {
		val index = MangaIndex.read(File(folder, ENTRY_NAME_INDEX)) ?: return null
		var bytes = 0L
		for (chapter in chapters) {
			val name = index.getChapterFileName(chapter.id) ?: return null
			bytes += File(folder, name).computeSize()
		}
		return bytes
	}

	// One archive holds every chapter, so only the entries of the chosen ones count
	private suspend fun sizeInArchive(file: File, chapters: List<MangaChapter>): Long? =
		runInterruptible(Dispatchers.IO) {
			ZipFile(file).use { zip ->
				val entry = zip.getEntry(ENTRY_NAME_INDEX) ?: return@use null
				val index = MangaIndex(zip.getInputStream(entry).bufferedReader().use { it.readText() })
				val patterns = chapters.map { index.getChapterNamesPattern(it) }
				zip.entries().asSequence()
					.filter { x -> patterns.any { x.name.substringBefore('.').matches(it) } }
					.sumOf { it.compressedSize }
			}
		}
}
