package io.github.sanketdebnath.engawa.local.data.output

import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.local.data.localFileOf
import org.koitharu.kotatsu.parsers.model.Manga

class LocalMangaUtil(
	private val manga: Manga,
) {

	init {
		require(manga.isLocal) { "Expected LOCAL source but ${manga.source} found" }
	}

	suspend fun deleteChapters(ids: Set<Long>) {
		val file = localFileOf(manga.url)
		if (file.isDirectory) {
			LocalMangaDirOutput(file, manga).use { output ->
				output.deleteChapters(ids)
				output.finish()
			}
		} else {
			LocalMangaZipOutput.filterChapters(file, manga, ids)
		}
	}
}
