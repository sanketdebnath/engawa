package io.github.sanketdebnath.engawa.stats.ui.sheet

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.model.DateTimeAgo
import io.github.sanketdebnath.engawa.core.util.ext.calculateTimeAgo
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.stats.data.StatsEntity
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.stats.data.sumByDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val CHART_DAYS = 7

/** The estimate on the details page assumes the same, so that both say the same. */
private const val PAGES_PER_CHAPTER = 20

/** A figure that is null cannot be told from what was recorded. */
data class MangaStats(
	val duration: Long,
	val week: List<Long>,
	/** Pages read on each day since the first session, for a manga not read in the last week. */
	val pagesByDay: List<Int>,
	val startDate: DateTimeAgo?,
	val pages: Int?,
	val chaptersRead: Int?,
	val firstOpened: Instant?,
	val timeLeft: Long?,
)

@HiltViewModel
class MangaStatsViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val repository: StatsRepository,
	private val historyRepository: HistoryRepository,
	private val settings: AppSettings,
) : BaseViewModel() {

	val manga = savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga

	/** Null until loaded. */
	val stats = MutableStateFlow<MangaStats?>(null)

	init {
		launchLoadingJob(Dispatchers.Default) {
			stats.value = load()
		}
	}

	private suspend fun load(): MangaStats {
		val sessions = repository.getSessions(manga.id)
		val history = historyRepository.getOne(manga)
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val first = sessions.firstOrNull()?.let { Instant.ofEpochMilli(it.startedAt) }
		val chapters = history
			?.takeIf { it.chaptersCount > 0 && ReadingProgress.isValid(it.percent) }
			?.let { ReadingProgress(it.percent, it.chaptersCount, settings.progressIndicatorMode) }
		val chaptersRead = chapters?.chapters
		return MangaStats(
			duration = sessions.sumOf { it.duration },
			week = sessions.sumByDay(today, CHART_DAYS, zone),
			pagesByDay = first?.let { pagesByDay(sessions, it, today, zone) }.orEmpty(),
			startDate = first?.let { calculateTimeAgo(it) },
			pages = sessions.sumOf { it.pages }.takeIf { it > 0 },
			chaptersRead = chaptersRead?.takeIf { it > 0 },
			firstOpened = history?.createdAt,
			timeLeft = chapters?.let { timeLeft(it.totalChapters - it.chapters) },
		)
	}

	private fun pagesByDay(sessions: List<StatsEntity>, first: Instant, today: LocalDate, zone: ZoneId): List<Int> {
		val start = first.atZone(zone).toLocalDate()
		val days = ChronoUnit.DAYS.between(start, today).toInt().coerceAtLeast(0) + 1
		return sessions.sumByDay(today, days, zone) { it.pages.toLong() }.map { it.toInt() }
	}

	private suspend fun timeLeft(chaptersLeft: Int): Long? {
		if (!settings.isReadingTimeEstimationEnabled || chaptersLeft <= 0) {
			return null
		}
		val secondsPerPage = TimeUnit.MILLISECONDS.toSeconds(repository.getTimePerPage(manga.id))
		return TimeUnit.SECONDS.toMillis(secondsPerPage * PAGES_PER_CHAPTER * chaptersLeft)
			.takeIf { it >= TimeUnit.MINUTES.toMillis(1) }
	}
}
