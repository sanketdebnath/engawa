package io.github.sanketdebnath.engawa.scrobbling.common.domain

import io.github.sanketdebnath.engawa.history.data.HistoryEntity
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingStatus
import org.koitharu.kotatsu.parsers.model.Manga

/** Links the entries of every signed in service to [new] instead of [old]. */
suspend fun Collection<Scrobbler>.moveTracking(old: Manga, new: Manga, history: HistoryEntity?) {
	for (scrobbler in this) {
		if (!scrobbler.isEnabled) {
			continue
		}
		val prevInfo = scrobbler.getScrobblingInfoOrNull(old.id) ?: continue
		scrobbler.unregisterScrobbling(old.id)
		scrobbler.linkManga(new.id, prevInfo.targetId)
		scrobbler.updateScrobblingInfo(
			mangaId = new.id,
			rating = prevInfo.rating,
			status = prevInfo.status ?: when {
				history == null -> ScrobblingStatus.PLANNED
				history.percent == 1f -> ScrobblingStatus.COMPLETED
				else -> ScrobblingStatus.READING
			},
			comment = prevInfo.comment,
		)
		if (history != null) {
			scrobbler.scrobble(manga = new, chapterId = history.chapterId)
		}
	}
}
