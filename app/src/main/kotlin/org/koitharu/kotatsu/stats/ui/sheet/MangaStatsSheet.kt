package org.koitharu.kotatsu.stats.ui.sheet

import androidx.collection.IntList
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.parsers.util.format
import kotlin.math.ceil

private const val MAX_BARS = 30
private const val MIN_BAR_SHARE = 0.03f

/** How much of one manga was read, and when. */
@AndroidEntryPoint
class MangaStatsSheet : ComposeSheet() {

	private val viewModel: MangaStatsViewModel by viewModels()

	@Composable
	override fun Content() {
		val pagesByDay by viewModel.stats.collectAsStateWithLifecycle()
		val startDate by viewModel.startDate.collectAsStateWithLifecycle()
		val totalPages by viewModel.totalPagesRead.collectAsStateWithLifecycle()
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		SheetScaffold(title = stringResource(R.string.reading_stats)) {
			Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
				if (isLoading && totalPages == 0) {
					LoadingMark()
				} else {
					Text(
						text = totalPages.format(),
						style = MaterialTheme.typography.headlineSmall.copy(fontSize = 52.sp, lineHeight = 56.sp),
					)
				}
				Text(
					text = stringResource(R.string.sheet_stats_pages_of, viewModel.manga.title),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			if (pagesByDay.isNotEmpty()) {
				PagesChart(pagesByDay, startDate?.format(LocalContext.current).orEmpty())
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

@Composable
private fun PagesChart(pagesByDay: IntList, startLabel: String) {
	val colors = MaterialTheme.colorScheme
	val bars = remember(pagesByDay) {
		val days = ArrayList<Int>(pagesByDay.size)
		pagesByDay.forEach { days += it }
		days.averagedInto(MAX_BARS)
	}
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
