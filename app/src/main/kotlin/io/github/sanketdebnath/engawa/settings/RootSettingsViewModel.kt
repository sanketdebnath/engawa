package io.github.sanketdebnath.engawa.settings

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.backups.domain.ExternalBackupStorage
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.scrobbling.common.domain.Scrobbler
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.tracker.domain.LastCheck
import io.github.sanketdebnath.engawa.tracker.domain.ObserveLastCheckUseCase
import java.util.Date
import javax.inject.Inject

/** What the tiles of the overview tell. Each value is null until it is known. */
@HiltViewModel
class RootSettingsViewModel @Inject constructor(
	sourcesRepository: MangaSourcesRepository,
	historyRepository: HistoryRepository,
	observeLastCheckUseCase: ObserveLastCheckUseCase,
	private val storageManager: LocalStorageManager,
	private val statsRepository: StatsRepository,
	private val backupStorage: ExternalBackupStorage,
	private val scrobblers: Set<@JvmSuppressWildcards Scrobbler>,
) : BaseViewModel() {

	val lastRead: StateFlow<Manga?> = historyRepository.observeLast().orNull()

	val enabledSources: StateFlow<List<MangaSource>?> = sourcesRepository.observeEnabledSources()
		.map { sources -> sources.map { it.mangaSource } }
		.orNull()

	val lastCheck: StateFlow<LastCheck?> = observeLastCheckUseCase().orNull()

	val savedBytes: StateFlow<Long?> = load { storageManager.computeStorageSize() }

	val cacheBytes: StateFlow<Long?> = load { storageManager.computeCacheSize() }

	val freeBytes: StateFlow<Long?> = load { storageManager.computeAvailableSize() }

	/** The last seven days, today at the end, in milliseconds. */
	val readingTime: StateFlow<List<Long>?> = load { statsRepository.getDailyReadingTime(DAYS_IN_WEEK) }

	val lastBackup: StateFlow<Date?> = load { backupStorage.getLastBackupDate() }

	/** Read again whenever the page is shown, because accounts are connected on other screens. */
	fun getConnectedServices(): List<ScrobblerService> = scrobblers
		.filter { it.isEnabled }
		.map { it.scrobblerService }
		.sorted()

	private fun <T : Any> load(block: suspend () -> T?): StateFlow<T?> = flow { emit(block()) }.orNull()

	private fun <T : Any> Flow<T?>.orNull(): StateFlow<T?> = withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

	private companion object {

		const val DAYS_IN_WEEK = 7
		const val STOP_TIMEOUT = 5_000L
	}
}
