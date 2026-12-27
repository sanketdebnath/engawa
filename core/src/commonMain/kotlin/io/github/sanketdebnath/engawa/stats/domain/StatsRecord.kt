package io.github.sanketdebnath.engawa.stats.domain

import io.github.sanketdebnath.engawa.details.data.ReadingTime
import org.koitharu.kotatsu.parsers.model.Manga
import java.util.concurrent.TimeUnit

data class StatsRecord(
	val manga: Manga?,
	val duration: Long,
) {

	val time: ReadingTime

	init {
		val minutes = TimeUnit.MILLISECONDS.toMinutes(duration).toInt()
		time = ReadingTime(
			minutes = minutes % 60,
			hours = minutes / 60,
			isContinue = false,
		)
	}
}

data class StatsData(
	val records: List<StatsRecord> = emptyList(),
	/** Empty when the chosen period is longer than the week the chart shows. */
	val days: List<Long> = emptyList(),
	/** False while nothing has ever been counted. */
	val hasStats: Boolean = false,
)
