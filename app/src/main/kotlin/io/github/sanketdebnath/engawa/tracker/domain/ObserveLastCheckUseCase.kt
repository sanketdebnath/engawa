package io.github.sanketdebnath.engawa.tracker.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.core.util.ext.toInstantOrNull
import org.koitharu.kotatsu.parsers.model.Manga
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * @param time null when nothing has been checked yet
 * @param checkedCount manga that were checked on the same day as the last one
 * @param newChapters chapters that wait to be read, in all manga
 * @param manga those with new chapters first
 */
class LastCheck(
	val time: Instant?,
	val checkedCount: Int,
	val newChapters: Int,
	val manga: List<Manga>,
)

class ObserveLastCheckUseCase @Inject constructor(
	private val db: MangaDatabase,
) {

	operator fun invoke(): Flow<LastCheck> = db.getTracksDao().observeAll().map { tracks ->
		// Checks run in batches that can take minutes, so the day stands for one round
		val times = tracks.mapNotNull { it.track.lastCheckTime.toInstantOrNull() }
		val last = times.maxOrNull()
		LastCheck(
			time = last,
			checkedCount = times.count { it.toDate() == last?.toDate() },
			newChapters = tracks.sumOf { it.track.newChapters },
			manga = tracks.sortedByDescending { it.track.newChapters > 0 }
				.take(MAX_COVERS)
				.map { it.manga.toManga(emptySet(), null) },
		)
	}

	private fun Instant.toDate(): LocalDate = atZone(ZoneId.systemDefault()).toLocalDate()

	private companion object {

		const val MAX_COVERS = 8
	}
}
