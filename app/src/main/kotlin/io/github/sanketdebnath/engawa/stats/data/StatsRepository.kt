package io.github.sanketdebnath.engawa.stats.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** A session belongs to the day on which it began. Sessions outside of the days are left out. */
internal fun List<StatsEntity>.sumByDay(
	today: LocalDate,
	days: Int,
	zone: ZoneId,
	valueOf: (StatsEntity) -> Long = StatsEntity::duration,
): List<Long> {
	val result = LongArray(days)
	for (session in this) {
		val date = Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDate()
		val index = days - 1 - ChronoUnit.DAYS.between(date, today)
		if (index in 0L until days) {
			result[index.toInt()] += valueOf(session)
		}
	}
	return result.asList()
}

class StatsRepository @Inject constructor(
	private val settings: AppSettings,
	private val db: MangaDatabase,
) {

	suspend fun getReadingStats(period: StatsPeriod, categories: Set<Long>): List<StatsRecord> {
		val fromDate = if (period == StatsPeriod.ALL) {
			0L
		} else {
			System.currentTimeMillis() - TimeUnit.DAYS.toMillis(period.days.toLong())
		}
		val stats = db.getStatsDao().getDurationStats(fromDate, null, categories)
		val result = ArrayList<StatsRecord>(stats.size)
		var other = StatsRecord(null, 0)
		val total = stats.values.sum()
		for ((mangaEntity, duration) in stats) {
			val manga = mangaEntity.toManga(emptySet(), null)
			val percent = duration.toDouble() / total
			if (percent < 0.05) {
				other = other.copy(duration = other.duration + duration)
			} else {
				result += StatsRecord(
					manga = manga,
					duration = duration,
				)
			}
		}
		if (other.duration != 0L) {
			result += other
		}
		return result
	}

	/** Milliseconds read on each of the last [days], today at the end. */
	suspend fun getDailyReadingTime(days: Int): List<Long> {
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val fromDate = today.minusDays(days - 1L).atStartOfDay(zone).toInstant().toEpochMilli()
		return db.getStatsDao().findSince(fromDate).sumByDay(today, days, zone)
	}

	suspend fun getTimePerPage(mangaId: Long): Long = db.withTransaction {
		val dao = db.getStatsDao()
		val pages = dao.getReadPagesCount(mangaId)
		val time = if (pages >= 10) {
			dao.getAverageTimePerPage(mangaId)
		} else {
			dao.getAverageTimePerPage()
		}
		time
	}

	/** Like [getDailyReadingTime], but only what [getReadingStats] counts for these categories. */
	suspend fun getDailyReadingTime(days: Int, categories: Set<Long>): List<Long> {
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val fromDate = today.minusDays(days - 1L).atStartOfDay(zone).toInstant().toEpochMilli()
		return db.getStatsDao().findVisibleSince(fromDate, categories).sumByDay(today, days, zone)
	}

	suspend fun hasStats(): Boolean = db.getStatsDao().hasAny()

	/** All reading sessions of one manga, the oldest first. */
	suspend fun getSessions(mangaId: Long): List<StatsEntity> = db.getStatsDao().findAll(mangaId)

	suspend fun clearStats() {
		db.getStatsDao().clear()
	}

	fun observeHasStats(mangaId: Long): Flow<Boolean> = settings.observeAsFlow(AppSettings.KEY_STATS_ENABLED) {
		isStatsEnabled
	}.flatMapLatest { isEnabled ->
		if (isEnabled) {
			db.getStatsDao().observeRowCount(mangaId).map { it > 0 }
		} else {
			flowOf(false)
		}
	}.distinctUntilChanged()
}
