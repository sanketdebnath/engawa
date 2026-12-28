package io.github.sanketdebnath.engawa.reader.ui

import io.github.sanketdebnath.engawa.core.model.getPreferredBranch
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga

/** What the reader was asked to open. */
interface ReaderRequest {

	/** Null as long as only its address or number is known. */
	val manga: Manga?

	/** Null leaves the decision to the settings. */
	val isIncognito: Boolean?

	/** Whether [branch] was chosen, which can also be the translation without a name. */
	val hasBranch: Boolean
	val branch: String?

	/** Follows the reader, so that a restarted app opens the same page. */
	var state: ReaderState?
}

/** @return null while [manga] lacks the chapter to start with */
internal suspend fun ReaderRequest.findStart(manga: Manga, historyRepository: HistoryRepository): ReaderState? {
	if (manga.chapters.isNullOrEmpty()) {
		return null
	}
	state?.let { requested ->
		return requested.takeIf { manga.findChapterById(it.chapterId) != null }
	}
	val history = historyRepository.getOne(manga)
		?: return ReaderState(manga, branch ?: manga.getPreferredBranch(null))
	val chapter = manga.findChapterById(history.chapterId) ?: return null
	return if (hasBranch && chapter.branch != branch) {
		ReaderState(manga, branch)
	} else {
		ReaderState(history)
	}
}
