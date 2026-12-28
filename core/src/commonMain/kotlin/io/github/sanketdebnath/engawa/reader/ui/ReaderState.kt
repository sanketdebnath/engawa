package io.github.sanketdebnath.engawa.reader.ui

import io.github.sanketdebnath.engawa.core.model.MangaHistory
import org.koitharu.kotatsu.parsers.model.Manga
import java.io.Serializable

/** Serializable because Android hands it from one screen to the next. */
data class ReaderState(
	val chapterId: Long,
	val page: Int,
	val scroll: Int,
) : Serializable {

	constructor(history: MangaHistory) : this(
		chapterId = history.chapterId,
		page = history.page,
		scroll = history.scroll,
	)

	constructor(manga: Manga, branch: String?) : this(
		chapterId = manga.chapters?.let {
			it.firstOrNull { x -> x.branch == branch } ?: it.firstOrNull()
		}?.id ?: error("Cannot find first chapter"),
		page = 0,
		scroll = 0,
	)
}
