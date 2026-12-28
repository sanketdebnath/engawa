package io.github.sanketdebnath.engawa.reader.ui

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.nav.MangaIntent
import io.github.sanketdebnath.engawa.core.nav.ReaderIntent
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.requireValue
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.DetailsLoadUseCase
import io.github.sanketdebnath.engawa.download.ui.worker.DownloadWorker
import io.github.sanketdebnath.engawa.download.ui.worker.scheduleChapters
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.HistoryUpdateUseCase
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.reader.domain.ChaptersLoader
import io.github.sanketdebnath.engawa.reader.domain.DetectReaderModeUseCase
import io.github.sanketdebnath.engawa.reader.domain.PageLoader
import io.github.sanketdebnath.engawa.scrobbling.discord.ui.DiscordRpc
import io.github.sanketdebnath.engawa.stats.domain.ReaderStatsCollector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.SharedFlow
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

@HiltViewModel
class ReaderHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	dataRepository: MangaDataRepository,
	historyRepository: HistoryRepository,
	bookmarksRepository: BookmarksRepository,
	settings: AppSettings,
	pageLoader: PageLoader,
	chaptersLoader: ChaptersLoader,
	appShortcutManager: AppShortcutManager,
	detailsLoadUseCase: DetailsLoadUseCase,
	historyUpdateUseCase: HistoryUpdateUseCase,
	detectReaderModeUseCase: DetectReaderModeUseCase,
	statsCollector: ReaderStatsCollector,
	private val discordRpc: DiscordRpc,
	@LocalStorageChanges localStorageChanges: SharedFlow<LocalManga?>,
	interactor: DetailsInteractor,
	deleteLocalMangaUseCase: DeleteLocalMangaUseCase,
	downloadScheduler: DownloadWorker.Scheduler,
) : ReaderViewModel(
	request = SavedReaderRequest(savedStateHandle),
	loadDetails = { detailsLoadUseCase(MangaIntent(savedStateHandle), force = false) },
	detectReaderMode = detectReaderModeUseCase::invoke,
	prefetchPages = { pages -> if (pageLoader.isPrefetchApplicable()) pageLoader.prefetch(pages) },
	onMangaOpened = appShortcutManager::notifyMangaOpened,
	onPlaceChanged = discordRpc::updateRpc,
	dataRepository = dataRepository,
	historyRepository = historyRepository,
	bookmarksRepository = bookmarksRepository,
	settings = settings,
	chaptersLoader = chaptersLoader,
	historyUpdateUseCase = historyUpdateUseCase,
	statsCollector = statsCollector,
	localStorageChanges = localStorageChanges,
	interactor = interactor,
	deleteLocalMangaUseCase = deleteLocalMangaUseCase,
	startDownload = downloadScheduler::scheduleChapters,
) {

	val onPageSaved = MutableEventFlow<Collection<Uri>>()

	private var pageSaveJob: Job? = null

	fun onStop() {
		discordRpc.clearRpc()
	}

	fun onIdle() {
		discordRpc.setIdle()
	}

	fun saveCurrentPage(pageSaveHelper: PageSaveHelper) {
		val prevJob = pageSaveJob
		pageSaveJob = launchLoadingJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			val state = checkNotNull(getCurrentState())
			val currentManga = manga.requireValue()
			val task = PageSaveHelper.Task(
				manga = currentManga,
				chapterId = state.chapterId,
				pageNumber = state.page + 1,
				page = checkNotNull(getCurrentPage()) { "Cannot find current page" },
			)
			val dest = pageSaveHelper.save(setOf(task))
			onPageSaved.call(dest)
		}
	}
}

private class SavedReaderRequest(private val savedState: SavedStateHandle) : ReaderRequest {

	override val manga: Manga? = MangaIntent(savedState).manga

	override val isIncognito: Boolean?
		get() = savedState[ReaderIntent.EXTRA_INCOGNITO]

	override val hasBranch: Boolean
		get() = ReaderIntent.EXTRA_BRANCH in savedState

	override val branch: String?
		get() = savedState[ReaderIntent.EXTRA_BRANCH]

	override var state: ReaderState?
		get() = savedState[ReaderIntent.EXTRA_STATE]
		set(value) {
			savedState[ReaderIntent.EXTRA_STATE] = value
		}
}
