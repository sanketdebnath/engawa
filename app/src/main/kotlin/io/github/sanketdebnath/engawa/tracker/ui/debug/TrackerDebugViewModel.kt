package io.github.sanketdebnath.engawa.tracker.ui.debug

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.toInstantOrNull
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.tracker.data.TrackWithManga
import io.github.sanketdebnath.engawa.tracker.domain.CheckNewChaptersUseCase
import javax.inject.Inject

@HiltViewModel
class TrackerDebugViewModel @Inject constructor(
	db: MangaDatabase,
	private val checkNewChaptersUseCase: CheckNewChaptersUseCase,
) : BaseViewModel() {

	/** Ids of the manga that are being checked again. */
	val retrying = MutableStateFlow(emptySet<Long>())

	val content = db.getTracksDao().observeAll()
		.map { it.toUiList() }
		.withErrorHandling()
		// Null until read, so that an empty log is not shown while loading
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	/** The result is stored, so it arrives through [content]. */
	fun retry(manga: Manga) {
		if (manga.id in retrying.value) {
			return
		}
		launchJob(Dispatchers.Default) {
			retrying.update { it + manga.id }
			try {
				checkNewChaptersUseCase(manga)
			} finally {
				retrying.update { it - manga.id }
			}
		}
	}

	private fun List<TrackWithManga>.toUiList(): List<TrackDebugItem> = map {
		TrackDebugItem(
			manga = it.manga.toManga(emptySet(), null),
			lastChapterId = it.track.lastChapterId,
			newChapters = it.track.newChapters,
			lastCheckTime = it.track.lastCheckTime.toInstantOrNull(),
			lastChapterDate = it.track.lastChapterDate.toInstantOrNull(),
			lastResult = it.track.lastResult,
			lastError = it.track.lastError,
		)
	}
}
