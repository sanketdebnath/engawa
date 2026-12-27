package io.github.sanketdebnath.engawa.stats.data

import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.stats.domain.StatsData
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

private const val CHART_DAYS = 7

/** A session belongs to the day on which it began. Sessions outside of the days are left out. */
fun List<StatsEntity>.sumByDay(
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

class StatsRepository(private val db: MangaDatabase) {

	/** Everything the Statistics screen shows. */
	suspend fun load(period: StatsPeriod, categories: Set<Long>): StatsData {
		val days = if (period.days <= CHART_DAYS) {
			getDailyReadingTime(CHART_DAYS, categories)
		} else {
			emptyList()
		}
		return StatsData(
			records = getReadingStats(period, categories),
			days = days,
			hasStats = db.getStatsDao().hasAny(),
		)
	}

	private suspend fun getReadingStats(period: StatsPeriod, categories: Set<Long>): List<StatsRecord> {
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

	suspend fun getTimePerPage(mangaId: Long): Long {
		val dao = db.getStatsDao()
		val pages = dao.getReadPagesCount(mangaId)
		return if (pages >= 10) {
			dao.getAverageTimePerPage(mangaId)
		} else {
			dao.getAverageTimePerPage()
		}
	}

	/** Like [getDailyReadingTime], but only what [getReadingStats] counts for these categories. */
	private suspend fun getDailyReadingTime(days: Int, categories: Set<Long>): List<Long> {
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val fromDate = today.minusDays(days - 1L).atStartOfDay(zone).toInstant().toEpochMilli()
		return db.getStatsDao().findVisibleSince(fromDate, categories).sumByDay(today, days, zone)
	}

	/** All reading sessions of one manga, the oldest first. */
	suspend fun getSessions(mangaId: Long): List<StatsEntity> = db.getStatsDao().findAll(mangaId)

	suspend fun clearStats() {
		db.getStatsDao().clear()
	}

	fun observeHasStats(mangaId: Long): Flow<Boolean> =
		db.getStatsDao().observeRowCount(mangaId).map { it > 0 }.distinctUntilChanged()
}
