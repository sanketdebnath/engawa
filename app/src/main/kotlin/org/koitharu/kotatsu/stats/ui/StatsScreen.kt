package org.koitharu.kotatsu.stats.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.FavouriteCategory
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.SegmentedRow
import org.koitharu.kotatsu.core.util.KotatsuColors
import org.koitharu.kotatsu.library.ui.EmptyDeck
import org.koitharu.kotatsu.library.ui.HeaderButton
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.settings.sources.catalog.ConfirmDialog
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen
import org.koitharu.kotatsu.stats.domain.StatsPeriod
import org.koitharu.kotatsu.stats.domain.StatsRecord

/** Above this font scale five joined choices cut their names off, so they wrap as chips. */
private const val JOINED_MAX_FONT_SCALE = 1.3f

interface StatsListener {

	fun onBack()

	fun onPeriodClick(period: StatsPeriod)

	fun onCategoryClick(category: FavouriteCategory, isChecked: Boolean)

	fun onMangaClick(manga: Manga)

	fun onClearClick()
}

data class StatsState(
	val records: List<StatsRecord>,
	val period: StatsPeriod,
	val categories: List<FavouriteCategory>,
	val selectedCategories: Set<Long>,
	val isLoading: Boolean,
)

@Composable
fun StatsScreen(state: StatsState, listener: StatsListener) {
	var isConfirmShown by rememberSaveable { mutableStateOf(false) }
	SourceScreen(
		title = stringResource(R.string.stats_title),
		onBack = listener::onBack,
		actions = {
			HeaderButton(R.drawable.ic_delete_all, stringResource(R.string.clear_stats)) { isConfirmShown = true }
		},
	) {
		val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
		val padding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 24.dp)
		val context = LocalContext.current
		val colors = remember(state.records) {
			state.records.map { Color(KotatsuColors.ofManga(context, it.manga)) }
		}
		val total = state.records.sumOf { it.duration }
		val shares = remember(state.records) {
			state.records.map { it.duration.toFloat() / total.coerceAtLeast(1) }
		}
		val chart: LazyListScope.() -> Unit = {
			if (state.records.isNotEmpty()) {
				item("chart") {
					Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
						StatsChart(
							shares = shares,
							colors = colors,
							onSegmentClick = { state.records.getOrNull(it)?.manga?.let(listener::onMangaClick) },
							modifier = Modifier
								.widthIn(max = 360.dp)
								.padding(vertical = 16.dp),
						)
					}
				}
			}
		}
		// With nothing on screen yet, the list shows its own loading mark
		if (state.isLoading && state.records.isNotEmpty()) {
			LinearProgressIndicator(Modifier.fillMaxWidth())
		}
		BoxWithConstraints {
			val isWide = maxWidth >= 600.dp && maxWidth > maxHeight
			if (isWide && state.records.isNotEmpty()) {
				Row {
					LazyColumn(Modifier.weight(1f).fillMaxSize(), contentPadding = padding) {
						header(state, total, listener)
						chart()
					}
					LazyColumn(Modifier.weight(1f).fillMaxSize(), contentPadding = padding) {
						records(state.records, colors, listener)
					}
				}
			} else {
				LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
					header(state, total, listener)
					chart()
					records(state.records, colors, listener)
					if (state.records.isEmpty()) {
						item("empty") {
							if (state.isLoading) {
								LoadingMark(Modifier.fillParentMaxHeight(0.6f).fillMaxWidth())
							} else {
								EmptyDeck(
									state = EmptyState(
										icon = R.drawable.ic_empty_history,
										textPrimary = R.string.text_empty_holder_primary,
										textSecondary = R.string.empty_stats_text,
										actionStringRes = 0,
									),
									firstCoverAction = null,
									onAction = {},
									modifier = Modifier.fillParentMaxHeight(0.7f),
								)
							}
						}
					}
				}
			}
		}
	}
	if (isConfirmShown) {
		ConfirmDialog(
			title = stringResource(R.string.clear_stats),
			text = stringResource(R.string.clear_stats_confirm),
			action = stringResource(R.string.clear),
			onConfirm = {
				isConfirmShown = false
				listener.onClearClick()
			},
			onDismiss = { isConfirmShown = false },
		)
	}
}

private fun LazyListScope.header(state: StatsState, total: Long, listener: StatsListener) {
	if (state.records.isNotEmpty()) {
		item("total") { Total(total, state.period) }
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
						onClick = { listener.onCategoryClick(category, !isSelected) },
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
			text = StatsRecord(null, total).time.format(LocalResources.current),
			style = MaterialTheme.typography.headlineSmall.copy(fontSize = 62.sp, lineHeight = 64.sp),
		)
		Text(
			text = if (period == StatsPeriod.ALL) {
				stringResource(period.titleResId)
			} else {
				pluralStringResource(R.plurals.stats_in_last_days, period.days, period.days)
			},
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun PeriodChoice(selected: StatsPeriod, onClick: (StatsPeriod) -> Unit) {
	if (LocalDensity.current.fontScale <= JOINED_MAX_FONT_SCALE) {
		SegmentedRow(
			items = StatsPeriod.entries,
			isSelected = { it == selected },
			nameOf = { stringResource(it.titleResId) },
			onClick = onClick,
		)
	} else {
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			for (period in StatsPeriod.entries) {
				ChoiceChip(stringResource(period.titleResId), period == selected, { onClick(period) })
			}
		}
	}
}

private fun LazyListScope.records(records: List<StatsRecord>, colors: List<Color>, listener: StatsListener) {
	itemsIndexed(records, key = { _, item -> item.manga?.id ?: "other" }) { index, item ->
		val corners = Corners.column(index, records.size, 26.dp)
		val modifier = Modifier
			.fillMaxWidth()
			.padding(top = if (index == 0) 0.dp else 3.dp)
		val color = MaterialTheme.colorScheme.surfaceContainerLow
		val manga = item.manga
		val badge = colors.getOrElse(index) { Color.Gray }
		if (manga == null) {
			Surface(modifier, shape = corners.toShape(), color = color) { RecordContent(item, badge) }
		} else {
			PressableSurface(
				onClick = { listener.onMangaClick(manga) },
				corners = corners,
				color = color,
				modifier = modifier,
			) { RecordContent(item, badge) }
		}
	}
}

@Composable
private fun RecordContent(record: StatsRecord, badge: Color) {
	Row(
		modifier = Modifier
			.heightIn(min = 60.dp)
			.padding(horizontal = 16.dp, vertical = 11.dp),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Box(
			Modifier
				.size(20.dp)
				.background(badge, RoundedCornerShape(6.dp)),
		)
		Column(Modifier.weight(1f)) {
			Text(
				text = record.manga?.title ?: stringResource(R.string.other_manga),
				style = MaterialTheme.typography.titleSmall,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				text = record.time.format(LocalResources.current),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}
