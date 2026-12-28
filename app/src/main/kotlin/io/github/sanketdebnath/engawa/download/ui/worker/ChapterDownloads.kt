package io.github.sanketdebnath.engawa.download.ui.worker

import org.koitharu.kotatsu.parsers.model.Manga

/** Downloads some chapters, or all without any ids, to the usual folder and in the usual format. */
suspend fun DownloadWorker.Scheduler.scheduleChapters(
	manga: Manga,
	chapterIds: Set<Long>?,
	allowMeteredNetwork: Boolean,
) {
	val task = DownloadTask(
		mangaId = manga.id,
		isPaused = false,
		isSilent = false,
		chaptersIds = chapterIds?.toLongArray(),
		destination = null,
		format = null,
		allowMeteredNetwork = allowMeteredNetwork,
	)
	schedule(setOf(manga to task))
}
