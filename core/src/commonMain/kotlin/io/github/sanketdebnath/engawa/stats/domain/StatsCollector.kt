package io.github.sanketdebnath.engawa.stats.domain

import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.stats.data.StatsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable

/** Counts the time spent in the reader and the pages turned there. */
open class StatsCollector(
	private val db: MangaDatabase,
	private val scope: CoroutineScope,
	private val isEnabled: () -> Boolean,
) {

	private val sessions = HashMap<Long, Session>(1)

	@Synchronized
	fun onStateChanged(mangaId: Long, chapterId: Long, page: Int) {
		if (!isEnabled()) {
			return
		}
		val now = System.currentTimeMillis()
		val session = sessions[mangaId]
		if (session == null) {
			sessions[mangaId] = Session(chapterId, page, startedAt = now, pages = 0)
			return
		}
		val isTurned = session.page != page || session.chapterId != chapterId
		// The place stays the one where the session began, as it always has
		val changed = session.copy(pages = session.pages + if (isTurned) 1 else 0)
		sessions[mangaId] = changed
		commit(StatsEntity(mangaId, startedAt = changed.startedAt, duration = now - changed.startedAt, pages = changed.pages))
	}

	@Synchronized
	fun onPause(mangaId: Long) {
		sessions.remove(mangaId)
	}

	private fun commit(entity: StatsEntity) {
		scope.launch(Dispatchers.Default) {
			// Reading goes on when a session cannot be counted
			runCatchingCancellable { db.getStatsDao().upsert(entity) }
		}
	}

	private data class Session(
		val chapterId: Long,
		val page: Int,
		val startedAt: Long,
		val pages: Int,
	)
}
