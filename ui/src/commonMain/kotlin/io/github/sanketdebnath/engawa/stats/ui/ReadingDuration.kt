package io.github.sanketdebnath.engawa.stats.ui

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.details.data.ReadingTime
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import io.github.sanketdebnath.engawa.ui.resources.hours
import io.github.sanketdebnath.engawa.ui.resources.less_than_minute
import io.github.sanketdebnath.engawa.ui.resources.minutes
import io.github.sanketdebnath.engawa.ui.resources.remaining_time_pattern
import io.github.sanketdebnath.engawa.ui.resources.stats_duration_hours
import io.github.sanketdebnath.engawa.ui.resources.stats_duration_hours_minutes
import io.github.sanketdebnath.engawa.ui.resources.stats_duration_minutes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

/** "1 hour 26 minutes", for places with room. */
@Composable
fun ReadingTime.text(): String = when {
	hours == 0 && minutes == 0 -> stringResource(R.string.less_than_minute)
	hours == 0 -> pluralStringResource(R.plurals.minutes, minutes, minutes)
	minutes == 0 -> pluralStringResource(R.plurals.hours, hours, hours)
	else -> stringResource(
		R.string.remaining_time_pattern,
		pluralStringResource(R.plurals.hours, hours, hours),
		pluralStringResource(R.plurals.minutes, minutes, minutes),
	)
}

/** "1 h 26 min", short enough for a large figure or a label on a cover. */
@Composable
fun readingDuration(millis: Long): String {
	val time = StatsRecord(null, millis).time
	return when {
		time.hours == 0 && time.minutes == 0 -> stringResource(R.string.less_than_minute)
		time.hours == 0 -> stringResource(R.string.stats_duration_minutes, time.minutes)
		time.minutes == 0 -> stringResource(R.string.stats_duration_hours, time.hours)
		else -> stringResource(R.string.stats_duration_hours_minutes, time.hours, time.minutes)
	}
}
