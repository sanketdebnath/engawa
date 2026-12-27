package io.github.sanketdebnath.engawa.stats.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.OutlinedDeck
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import io.github.sanketdebnath.engawa.ui.resources.all_time
import io.github.sanketdebnath.engawa.ui.resources.day
import io.github.sanketdebnath.engawa.ui.resources.empty_stats_text
import io.github.sanketdebnath.engawa.ui.resources.ic_timelapse
import io.github.sanketdebnath.engawa.ui.resources.month
import io.github.sanketdebnath.engawa.ui.resources.other_manga
import io.github.sanketdebnath.engawa.ui.resources.stats_in_last_days
import io.github.sanketdebnath.engawa.ui.resources.stats_none_text
import io.github.sanketdebnath.engawa.ui.resources.stats_none_title
import io.github.sanketdebnath.engawa.ui.resources.stats_off_text
import io.github.sanketdebnath.engawa.ui.resources.stats_off_title
import io.github.sanketdebnath.engawa.ui.resources.stats_period_title
import io.github.sanketdebnath.engawa.ui.resources.stats_turn_on
import io.github.sanketdebnath.engawa.ui.resources.three_months
import io.github.sanketdebnath.engawa.ui.resources.week
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

/** Above this font scale five joined choices cut their names off, so they wrap as chips. */
private const val JOINED_MAX_FONT_SCALE = 1.3f

/** The width that a small phone gives them. The first column of a small window is narrower. */
private val JoinedMinWidth = 320.dp

/**
 * @param first the share of the width that the time and its chart get beside the covers
 * @param margin added on both sides to the margin of a phone
 */
enum class StatsSizes(val chart: Dp, val coverRow: Dp, val maxWidth: Dp, val first: Float, val margin: Dp) {

	PHONE(chart = 124.dp, coverRow = 62.dp, maxWidth = 480.dp, first = 1f, margin = 0.dp),
	TABLET(chart = 236.dp, coverRow = 80.dp, maxWidth = Dp.Unspecified, first = 0.76f, margin = 20.dp),

	/** The window sets its margins itself, as they depend on its rail. */
	WINDOW(chart = 305.dp, coverRow = 92.dp, maxWidth = Dp.Unspecified, first = 0.76f, margin = 0.dp),
}

private val StatsPeriod.title: StringResource
	get() = when (this) {
		StatsPeriod.DAY -> R.string.day
		StatsPeriod.WEEK -> R.string.week
		StatsPeriod.MONTH -> R.string.month
		StatsPeriod.MONTHS_3 -> R.string.three_months
		StatsPeriod.ALL -> R.string.all_time
	}

@Composable
fun StatsContent(state: StatsState, listener: StatsListener, large: StatsSizes = StatsSizes.TABLET) {
	val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
	val records = state.data?.records.orEmpty()
	val days = state.data?.days.orEmpty()
	val total = records.sumOf { it.duration }
	BoxWithConstraints {
		val isWide = maxWidth >= 600.dp && maxWidth > maxHeight
		// A tablet is high enough for the time and its chart, so the covers stand above their list
		val window = LocalWindowInfo.current.containerDpSize
		val isTablet = hasRoomForPane(window.width.value.toInt(), window.height.value.toInt())
		val sizes = if (isWide && isTablet) large else StatsSizes.PHONE
		val padding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 24.dp)
		val mosaic: LazyListScope.(Alignment) -> Unit = { alignment ->
			if (records.isNotEmpty()) {
				item("mosaic") {
					Box(Modifier.fillMaxWidth(), contentAlignment = alignment) {
						CoverMosaic(
							records = records,
							onClick = listener::onMangaClick,
							modifier = Modifier
								.widthIn(max = sizes.maxWidth)
								.padding(top = if (sizes == StatsSizes.PHONE) 22.dp else 0.dp),
							row = sizes.coverRow,
						)
					}
				}
			}
		}
		val week: LazyListScope.(Alignment) -> Unit = { alignment ->
			if (days.any { it > 0L }) {
				item("week") { WeekCard(days, sizes, alignment) }
			}
		}
		if (isWide && records.isNotEmpty()) {
			Row(Modifier.padding(horizontal = sizes.margin)) {
				LazyColumn(Modifier.weight(sizes.first).fillMaxSize(), contentPadding = padding) {
					header(state, total, listener)
					if (!isTablet) {
						mosaic(Alignment.CenterStart)
					}
					week(Alignment.CenterStart)
				}
				LazyColumn(Modifier.weight(1f).fillMaxSize(), contentPadding = padding) {
					if (isTablet) {
						mosaic(Alignment.CenterStart)
					}
					records(records, listener)
				}
			}
		} else {
			LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
				header(state, total, listener)
				mosaic(Alignment.Center)
				week(Alignment.Center)
				records(records, listener)
				if (records.isEmpty()) {
					item("empty") { Empty(state, listener) }
				}
			}
		}
	}
}

/** Why there is nothing to see, and what would change that. */
@Composable
private fun LazyItemScope.Empty(state: StatsState, listener: StatsListener) {
	val data = state.data
	if (data == null) {
		LoadingMark(Modifier.fillParentMaxHeight(0.6f).fillMaxWidth())
		return
	}
	val (title, text) = when {
		!state.isEnabled -> R.string.stats_off_title to R.string.stats_off_text
		!data.hasStats -> R.string.stats_none_title to R.string.stats_none_text
		else -> R.string.stats_period_title to R.string.empty_stats_text
	}
	OutlinedDeck(
		icon = painterResource(R.drawable.ic_timelapse),
		title = stringResource(title),
		text = stringResource(text),
		action = if (state.isEnabled) null else stringResource(R.string.stats_turn_on),
		onAction = listener::onEnableClick,
		modifier = Modifier.fillParentMaxHeight(0.7f),
	)
}

private fun LazyListScope.header(state: StatsState, total: Long, listener: StatsListener) {
	val data = state.data ?: return
	if (data.records.isNotEmpty()) {
		item("total") { Total(total, state.period) }
	} else if (!data.hasStats) {
		// There is no period to choose while nothing has been counted at all
		return
	}
	item("period") { PeriodChoice(state.period, listener::onPeriodClick) }
	if (state.categories.isNotEmpty()) {
		item("categories") {
			Row(
				modifier = Modifier
					.horizontalScroll(rememberScrollState())
					.padding(top = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
			) {
				for (category in state.categories) {
					val isSelected = category.id in state.selectedCategories
					ChoiceChip(
						title = category.title,
						isSelected = isSelected,
						onClick = { listener.onCategoryClick(category.id, !isSelected) },
					)
				}
			}
		}
	}
}

@Composable
private fun Total(total: Long, period: StatsPeriod) {
	Column(Modifier.padding(bottom = 18.dp)) {
		Text(
			text = readingDuration(total),
			style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-0.035).em),
		)
		Text(
			text = if (period == StatsPeriod.ALL) {
				stringResource(period.title)
			} else {
				pluralStringResource(R.plurals.stats_in_last_days, period.days, period.days)
			},
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun WeekCard(days: List<Long>, sizes: StatsSizes, alignment: Alignment) {
	Box(Modifier.fillMaxWidth(), contentAlignment = alignment) {
		Surface(
			modifier = Modifier
				.widthIn(max = sizes.maxWidth)
				.padding(top = 22.dp),
			shape = RoundedCornerShape(32.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		) {
			WeekBars(days, Modifier.padding(18.dp), sizes.chart)
		}
	}
}

@Composable
private fun PeriodChoice(selected: StatsPeriod, onClick: (StatsPeriod) -> Unit) = BoxWithConstraints {
	if (LocalDensity.current.fontScale <= JOINED_MAX_FONT_SCALE && maxWidth >= JoinedMinWidth) {
		SegmentedRow(
			items = StatsPeriod.entries,
			isSelected = { it == selected },
			nameOf = { stringResource(it.title) },
			onClick = onClick,
		)
	} else {
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			for (period in StatsPeriod.entries) {
				ChoiceChip(stringResource(period.title), period == selected, { onClick(period) })
			}
		}
	}
}

private fun LazyListScope.records(records: List<StatsRecord>, listener: StatsListener) {
	itemsIndexed(records, key = { _, item -> item.manga?.id ?: "other" }) { index, item ->
		val corners = Corners.column(index, records.size, 26.dp)
		val modifier = Modifier
			.fillMaxWidth()
			.padding(top = if (index == 0) 22.dp else 3.dp)
		val color = MaterialTheme.colorScheme.surfaceContainerLow
		val manga = item.manga
		if (manga == null) {
			Surface(modifier, shape = corners.toShape(), color = color) { RecordContent(item) }
		} else {
			PressableSurface(
				onClick = { listener.onMangaClick(manga) },
				corners = corners,
				color = color,
				modifier = modifier,
			) { RecordContent(item) }
		}
	}
}

@Composable
private fun RecordContent(record: StatsRecord) {
	Row(
		modifier = Modifier
			.heightIn(min = 60.dp)
			.padding(horizontal = 16.dp, vertical = 11.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Column(Modifier.weight(1f)) {
			Text(
				text = record.manga?.title ?: stringResource(R.string.other_manga),
				style = MaterialTheme.typography.titleSmall,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				text = record.time.text(),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}
