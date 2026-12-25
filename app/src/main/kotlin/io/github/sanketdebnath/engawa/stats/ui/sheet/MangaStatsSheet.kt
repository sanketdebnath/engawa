package io.github.sanketdebnath.engawa.stats.ui.sheet

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import org.koitharu.kotatsu.parsers.util.format
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import io.github.sanketdebnath.engawa.stats.ui.WeekBars
import io.github.sanketdebnath.engawa.stats.ui.formatReadingDuration
import kotlin.math.ceil

private const val MAX_BARS = 30
private const val MIN_BAR_SHARE = 0.03f

/** How much of one manga was read, and when. */
@AndroidEntryPoint
class MangaStatsSheet : ComposeSheet() {

	private val viewModel: MangaStatsViewModel by viewModels()

	@Composable
	override fun Content() {
		val loaded by viewModel.stats.collectAsStateWithLifecycle()
		val resources = LocalResources.current
		val stats = loaded
		val title = if (stats == null) {
			stringResource(R.string.reading_stats)
		} else {
			StatsRecord(null, stats.duration).time.format(resources)
		}
		SheetScaffold(title = title) {
			if (stats == null) {
				LoadingMark(Modifier.fillMaxWidth())
			} else {
				Text(
					text = stringResource(R.string.stats_time_with, viewModel.manga.title),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
				if (stats.week.any { it > 0L }) {
					WeekBars(stats.week)
				} else if (stats.pagesByDay.any { it > 0 }) {
					PagesChart(stats.pagesByDay, stats.startDate?.format(LocalContext.current).orEmpty())
				}
				Figures(figuresOf(stats))
			}
			ActionRow(
				title = stringResource(R.string.deck_open_full),
				corners = Corners(26.dp),
				onClick = { router.openDetails(viewModel.manga) },
				trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
			)
		}
	}
}

/** The figures that are known, each as its value and what it counts. */
@Composable
private fun figuresOf(stats: MangaStats): List<Pair<String, String>> {
	val context = LocalContext.current
	val resources = LocalResources.current
	return listOfNotNull(
		stats.pages?.let { it.format() to stringResource(R.string.stats_figure_pages) },
		stats.chaptersRead?.let { it.format() to stringResource(R.string.stats_figure_chapters) },
		stats.firstOpened?.let {
			val date = DateUtils.formatDateTime(context, it.toEpochMilli(), DateUtils.FORMAT_SHOW_DATE)
			date to stringResource(R.string.stats_figure_first_opened)
		},
		stats.timeLeft?.let {
			formatReadingDuration(it, resources) to stringResource(R.string.stats_figure_time_left)
		},
	)
}

@Composable
private fun Figures(figures: List<Pair<String, String>>) {
	if (figures.isEmpty()) {
		return
	}
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		for (pair in figures.chunked(2)) {
			Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				for ((value, label) in pair) {
					Surface(
						modifier = Modifier
							.weight(1f)
							.fillMaxHeight()
							.semantics(mergeDescendants = true) {},
						shape = RoundedCornerShape(26.dp),
						color = MaterialTheme.colorScheme.surfaceContainerHigh,
					) {
						Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
							Text(value, style = MaterialTheme.typography.titleLarge)
							Text(
								text = label,
								style = MaterialTheme.typography.bodyMedium,
								color = MaterialTheme.colorScheme.onSurfaceVariant,
							)
						}
					}
				}
			}
		}
	}
}

@Composable
private fun PagesChart(pagesByDay: List<Int>, startLabel: String) {
	val colors = MaterialTheme.colorScheme
	val bars = remember(pagesByDay) { pagesByDay.averagedInto(MAX_BARS) }
	val highest = bars.max().coerceAtLeast(1)
	val label = stringResource(R.string.sheet_stats_chart, highest)
	Column(
		modifier = Modifier.clearAndSetSemantics { contentDescription = label },
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.height(150.dp),
			horizontalArrangement = Arrangement.spacedBy(if (bars.size > 10) 3.dp else 6.dp),
			verticalAlignment = Alignment.Bottom,
		) {
			bars.forEachIndexed { index, pages ->
				Box(
					Modifier
						.weight(1f)
						.fillMaxHeight((pages / highest.toFloat()).coerceAtLeast(MIN_BAR_SHARE))
						.background(
							color = if (index == bars.lastIndex) colors.onSurface else colors.secondaryContainer,
							shape = RoundedCornerShape(if (bars.size > 10) 4.dp else 12.dp),
						),
				)
			}
		}
		Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
			if (bars.size > 1) {
				Text(startLabel, style = MaterialTheme.typography.labelMedium)
			}
			Text(stringResource(R.string.today), style = MaterialTheme.typography.labelMedium)
		}
	}
}

/** Joins neighbouring days when there are more of them than bars. Each bar is then their average, rounded up. */
fun List<Int>.averagedInto(maxBars: Int): List<Int> {
	if (size <= maxBars) {
		return this
	}
	val daysInBar = (size + maxBars - 1) / maxBars
	return chunked(daysInBar) { days -> ceil(days.average()).toInt() }
}
