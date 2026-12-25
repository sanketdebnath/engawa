package io.github.sanketdebnath.engawa.stats.ui

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import java.time.LocalDate
import java.time.format.TextStyle

private const val MIN_BAR_SHARE = 0.05f
private const val SHORT_NAMES_MAX_FONT_SCALE = 1.3f

/** "1 h 26 min", short enough for a large figure or a label on a cover. */
fun formatReadingDuration(millis: Long, resources: Resources): String {
	val time = StatsRecord(null, millis).time
	return when {
		time.hours == 0 && time.minutes == 0 -> resources.getString(R.string.less_than_minute)
		time.hours == 0 -> resources.getString(R.string.stats_duration_minutes, time.minutes)
		time.minutes == 0 -> resources.getString(R.string.stats_duration_hours, time.hours)
		else -> resources.getString(R.string.stats_duration_hours_minutes, time.hours, time.minutes)
	}
}

/** Time read on each of the days up to today. Today is the last bar, in ink. */
@Composable
fun WeekBars(days: List<Long>, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	val resources = LocalResources.current
	val locale = LocalConfiguration.current.locales[0]
	// Seven short names no longer fit side by side at large font sizes
	val nameStyle = if (LocalDensity.current.fontScale <= SHORT_NAMES_MAX_FONT_SCALE) {
		TextStyle.SHORT
	} else {
		TextStyle.NARROW
	}
	val highest = days.maxOrNull()?.coerceAtLeast(1L) ?: return
	val today = LocalDate.now()
	Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
		days.forEachIndexed { index, time ->
			val day = today.minusDays((days.lastIndex - index).toLong()).dayOfWeek
			val read = if (time > 0L) {
				formatReadingDuration(time, resources)
			} else {
				resources.getString(R.string.stats_no_reading)
			}
			val label = day.getDisplayName(TextStyle.FULL_STANDALONE, locale) + ", " + read
			Column(
				modifier = Modifier
					.weight(1f)
					.clearAndSetSemantics { contentDescription = label },
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				Box(Modifier.height(124.dp), contentAlignment = Alignment.BottomCenter) {
					Box(
						Modifier
							.fillMaxWidth()
							.fillMaxHeight((time / highest.toFloat()).coerceAtLeast(MIN_BAR_SHARE))
							.background(
								color = if (index == days.lastIndex) colors.onSurface else colors.secondaryContainer,
								shape = RoundedCornerShape(12.dp),
							),
					)
				}
				Text(day.getDisplayName(nameStyle, locale), style = MaterialTheme.typography.labelMedium, maxLines = 1)
			}
		}
	}
}
