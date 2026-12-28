package io.github.sanketdebnath.engawa.details.ui

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.nav.MangaIntent
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.DetailsLoadUseCase
import io.github.sanketdebnath.engawa.details.domain.ProgressUpdateUseCase
import io.github.sanketdebnath.engawa.details.domain.ReadingTimeUseCase
import io.github.sanketdebnath.engawa.details.domain.RelatedMangaUseCase
import io.github.sanketdebnath.engawa.download.ui.worker.DownloadWorker
import io.github.sanketdebnath.engawa.download.ui.worker.scheduleChapters
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.scrobbling.common.domain.Scrobbler
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingStatus
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject

@HiltViewModel
class DetailsHiltViewModel @Inject constructor(
	historyRepository: HistoryRepository,
	bookmarksRepository: BookmarksRepository,
	settings: AppSettings,
	private val scrobblers: Set<@JvmSuppressWildcards Scrobbler>,
	@LocalStorageChanges localStorageChanges: SharedFlow<LocalManga?>,
	downloadScheduler: DownloadWorker.Scheduler,
	interactor: DetailsInteractor,
	savedStateHandle: SavedStateHandle,
	deleteLocalMangaUseCase: DeleteLocalMangaUseCase,
	relatedMangaUseCase: RelatedMangaUseCase,
	mangaListMapper: MangaListMapper,
	detailsLoadUseCase: DetailsLoadUseCase,
	progressUpdateUseCase: ProgressUpdateUseCase,
	readingTimeUseCase: ReadingTimeUseCase,
	statsRepository: StatsRepository,
) : DetailsViewModel(
	seed = MangaIntent(savedStateHandle).manga,
	mangaId = MangaIntent(savedStateHandle).mangaId,
	loadDetails = { force -> detailsLoadUseCase(MangaIntent(savedStateHandle), force) },
	historyRepository = historyRepository,
	bookmarksRepository = bookmarksRepository,
	settings = settings,
	localStorageChanges = localStorageChanges,
	startDownload = downloadScheduler::scheduleChapters,
	interactor = interactor,
	deleteLocalMangaUseCase = deleteLocalMangaUseCase,
	relatedMangaUseCase = relatedMangaUseCase,
	mangaListMapper = mangaListMapper,
	progressUpdateUseCase = progressUpdateUseCase,
	readingTimeUseCase = readingTimeUseCase,
	statsRepository = statsRepository,
) {

	override val isScrobblingAvailable: Boolean
		get() = scrobblers.any { it.isEnabled }

	fun updateScrobbling(index: Int, rating: Float, status: ScrobblingStatus?) {
		val scrobbler = getScrobbler(index) ?: return
		launchJob(Dispatchers.Default) {
			scrobbler.updateScrobblingInfo(
				mangaId = mangaId,
				rating = rating,
				status = status,
				comment = null,
			)
		}
	}

	fun unregisterScrobbling(index: Int) {
		val scrobbler = getScrobbler(index) ?: return
		launchJob(Dispatchers.Default) {
			scrobbler.unregisterScrobbling(
				mangaId = mangaId,
			)
		}
	}

	private fun getScrobbler(index: Int): Scrobbler? {
		val info = scrobblingInfo.value.getOrNull(index)
		val scrobbler = if (info != null) {
			scrobblers.find { it.scrobblerService == info.scrobbler && it.isEnabled }
		} else {
			null
		}
		if (scrobbler == null) {
			errorEvent.call(IllegalStateException("Scrobbler [$index] is not available"))
		}
		return scrobbler
	}
}
