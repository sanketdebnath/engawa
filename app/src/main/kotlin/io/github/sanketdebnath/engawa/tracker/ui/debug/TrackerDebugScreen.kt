package io.github.sanketdebnath.engawa.tracker.ui.debug

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.RowTitleStyle
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.settings.compose.formatDayAndTime
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen
import io.github.sanketdebnath.engawa.tracker.data.TrackEntity
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_sync
import io.github.sanketdebnath.engawa.ui.resources.tracker_log_empty
import java.time.Instant
import java.time.ZoneId

private const val QUIET_ALPHA = 0.6f

/** The manga whose last check was on the same day, those with new chapters first. */
internal class CheckedDay(val time: Instant, val items: List<TrackDebugItem>) {

	val newChapters = items.sumOf { it.newChapters }
}

internal fun List<TrackDebugItem>.groupByDay(zone: ZoneId = ZoneId.systemDefault()): List<CheckedDay> =
	filter { it.lastCheckTime != null && it.lastResult != TrackEntity.RESULT_FAILED }
		.groupBy { checkNotNull(it.lastCheckTime).atZone(zone).toLocalDate() }
		.values
		.map { items ->
			CheckedDay(
				time = items.maxOf { checkNotNull(it.lastCheckTime) },
				items = items.sortedByDescending { it.newChapters > 0 },
			)
		}
		.sortedByDescending { it.time }

private val HttpStatus = Regex("""[Ss]tatus(?: code)?[=: ]+(\d{3})""")

/** The log keeps an error as text only. Null for one that is not known here, which is then shown as it is. */
@StringRes
internal fun problemText(error: String?): Int? {
	val status = error?.let { HttpStatus.find(it) }?.groupValues?.get(1)?.toInt()
	return when {
		error == null -> null
		status == 404 || status == 410 || "NotFoundException" in error -> R.string.problem_not_found
		status == 401 || status == 403 || status == 429 || "CloudFlare" in error -> R.string.problem_refused
		status != null && status >= 500 -> R.string.problem_site
		listOf("UnknownHost", "Timeout", "ConnectException", "SocketException").any { it in error } ->
			R.string.problem_no_answer

		else -> null
	}
}

/**
 * @param items null while the log is being read
 * @param retrying ids of the manga that are being checked again
 */
@Composable
internal fun TrackerDebugScreen(
	items: List<TrackDebugItem>?,
	retrying: Set<Long>,
	onBack: () -> Unit,
	onRetry: (TrackDebugItem) -> Unit,
	onClick: (TrackDebugItem) -> Unit,
) {
	val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
	SourceScreen(title = stringResource(R.string.tracker_debug_info), onBack = onBack) {
		when {
			items == null -> LoadingMark(Modifier.fillMaxSize())

			items.isEmpty() -> EmptyDeck(
				state = EmptyState(
					icon = Res.drawable.ic_sync,
					textPrimary = Res.string.tracker_log_empty,
				),
				firstCoverAction = null,
				onAction = {},
			)

			else -> {
				val days = remember(items) { items.groupByDay() }
				val failed = remember(items) { items.filter { it.lastResult == TrackEntity.RESULT_FAILED } }
				val waiting = remember(items) { items.filter { it.lastCheckTime == null } }
				LazyColumn(
					modifier = Modifier.fillMaxSize(),
					contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = bottomInset + 24.dp),
				) {
					items(days, key = { it.time.toEpochMilli() }) { day ->
						DayCard(day, onClick, Modifier.padding(bottom = 22.dp))
					}
					trackRows(R.string.problems, failed, onClick) { item ->
						ChoiceChip(
							title = stringResource(if (item.manga.id in retrying) R.string.checking else R.string.retry),
							isSelected = null,
							onClick = { onRetry(item) },
						)
					}
					trackRows(R.string.not_checked_yet, waiting, onClick, trailing = null)
				}
			}
		}
	}
}

@Composable
private fun DayCard(day: CheckedDay, onClick: (TrackDebugItem) -> Unit, modifier: Modifier) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(vertical = 18.dp)) {
			Text(
				text = if (day.newChapters > 0) {
					pluralStringResource(R.plurals.new_chapters, day.newChapters, day.newChapters)
				} else {
					stringResource(R.string.nothing_new)
				},
				modifier = Modifier.padding(horizontal = 18.dp),
				style = MaterialTheme.typography.titleMedium,
			)
			Text(
				text = LocalContext.current.formatDayAndTime(day.time).replaceFirstChar { it.titlecase() },
				modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 14.dp),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			LazyRow(
				contentPadding = PaddingValues(horizontal = 18.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalAlignment = Alignment.Bottom,
			) {
				items(day.items, key = { it.manga.id }) { item ->
					val hasNew = item.newChapters > 0
					Cover(
						manga = item.manga,
						coverUrl = item.manga.coverUrl,
						modifier = Modifier
							.then(if (hasNew) Modifier.size(78.dp, 112.dp) else Modifier.size(48.dp, 68.dp))
							.clip(RoundedCornerShape(if (hasNew) 22.dp else 15.dp))
							.alpha(if (hasNew) 1f else QUIET_ALPHA)
							.clickable { onClick(item) }
							.semantics { contentDescription = item.manga.title },
					)
				}
			}
		}
	}
}

private fun LazyListScope.trackRows(
	title: Int,
	items: List<TrackDebugItem>,
	onClick: (TrackDebugItem) -> Unit,
	trailing: (@Composable (TrackDebugItem) -> Unit)?,
) {
	if (items.isEmpty()) {
		return
	}
	item("title_$title") {
		SectionTitle(stringResource(title), Modifier.padding(bottom = 10.dp))
	}
	itemsIndexed(items, key = { _, item -> item.manga.id }) { index, item ->
		TrackRow(
			item = item,
			corners = Corners.column(index, items.size, 26.dp),
			onClick = { onClick(item) },
			trailing = trailing,
			modifier = Modifier.padding(bottom = if (index == items.lastIndex) 22.dp else 3.dp),
		)
	}
}

@Composable
private fun TrackRow(
	item: TrackDebugItem,
	corners: Corners,
	onClick: () -> Unit,
	trailing: (@Composable (TrackDebugItem) -> Unit)?,
	modifier: Modifier,
) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
		modifier = modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(10.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				manga = item.manga,
				coverUrl = item.manga.coverUrl,
				modifier = Modifier
					.size(44.dp, 62.dp)
					.clip(RoundedCornerShape(14.dp)),
			)
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(item.manga.title, style = RowTitleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
				if (item.lastResult == TrackEntity.RESULT_FAILED) {
					Text(
						text = problemText(item.lastError)?.let { stringResource(it) }
							?: item.lastError
							?: stringResource(R.string.error),
						style = MaterialTheme.typography.bodyMedium,
						color = colors.error,
						maxLines = 3,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
			trailing?.invoke(item)
		}
	}
}
