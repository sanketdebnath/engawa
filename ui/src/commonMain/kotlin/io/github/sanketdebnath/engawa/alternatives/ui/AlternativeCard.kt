package io.github.sanketdebnath.engawa.alternatives.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.ui.resources.chapters
import io.github.sanketdebnath.engawa.ui.resources.favourites
import io.github.sanketdebnath.engawa.ui.resources.history
import io.github.sanketdebnath.engawa.ui.resources.ic_heart_outline
import io.github.sanketdebnath.engawa.ui.resources.ic_history
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.ic_storage
import io.github.sanketdebnath.engawa.ui.resources.migrate_confirmation
import io.github.sanketdebnath.engawa.ui.resources.move_action
import io.github.sanketdebnath.engawa.ui.resources.move_all_chapters
import io.github.sanketdebnath.engawa.ui.resources.move_current
import io.github.sanketdebnath.engawa.ui.resources.move_downloads_stay
import io.github.sanketdebnath.engawa.ui.resources.move_fewer
import io.github.sanketdebnath.engawa.ui.resources.move_missing_count
import io.github.sanketdebnath.engawa.ui.resources.move_missing_one
import io.github.sanketdebnath.engawa.ui.resources.move_missing_range
import io.github.sanketdebnath.engawa.ui.resources.move_more
import io.github.sanketdebnath.engawa.ui.resources.move_nothing_missing
import io.github.sanketdebnath.engawa.ui.resources.move_place_kept
import io.github.sanketdebnath.engawa.ui.resources.move_question
import io.github.sanketdebnath.engawa.ui.resources.move_same_count
import io.github.sanketdebnath.engawa.ui.resources.move_search_in
import io.github.sanketdebnath.engawa.ui.resources.move_you_are_at
import io.github.sanketdebnath.engawa.ui.resources.no_chapters
import io.github.sanketdebnath.engawa.ui.resources.on_device
import io.github.sanketdebnath.engawa.ui.resources.percent_string_pattern
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import kotlin.math.roundToInt
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private const val MAX_BARS = 60

/** How many chapters of the current source lie behind the reader. */
fun MangaAlternativeModel.readChapters(): Float =
	(mangaModel.progress?.percent ?: 0f).coerceIn(0f, 1f) * chaptersCount

@Composable
fun CurrentSource(item: MangaAlternativeModel, longest: Int, place: ReadingPlace?) {
	Surface(
		modifier = Modifier.fillMaxWidth(),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
				SourceMark(item.manga.source, 52.dp)
				Column(Modifier.weight(1f)) {
					SourceName(item.manga.source)
					SupportText(stringResource(R.string.move_current))
				}
			}
			ChapterStrip(item.chaptersCount, longest, item.readChapters())
			ChapterFigures(item, place)
		}
	}
}

/** @param movedTitle the result's own title is only shown when it differs from this one */
@Composable
fun AlternativeCard(
	item: MangaAlternativeModel,
	longest: Int,
	readChapters: Float,
	place: ReadingPlace?,
	movedTitle: String,
	listener: AlternativesListener,
	onMoveClick: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = { listener.onOpenDetails(item.manga) },
		corners = Corners(32.dp),
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
				SourceMark(item.manga.source, 52.dp)
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					SourceName(item.manga.source)
					comparisonText(item)?.let { SupportText(it) }
					if (!item.mangaModel.title.equals(movedTitle, ignoreCase = true)) {
						SupportText(item.mangaModel.title)
					}
					LibraryMarks(item)
				}
				MoveButton(onMoveClick)
			}
			ChapterStrip(item.chaptersCount, longest, readChapters)
			Row(verticalAlignment = Alignment.CenterVertically) {
				ChapterFigures(item, place, Modifier.weight(1f))
				val source = item.manga.source.displayTitle()
				HeaderButton(R.drawable.ic_search, stringResource(R.string.move_search_in, source)) {
					listener.onSearchInSource(item.manga)
				}
			}
		}
	}
}

@Composable
private fun SourceName(source: MangaSource) {
	Text(source.displayTitle(), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun SupportText(text: String) {
	Text(
		text = text,
		style = MaterialTheme.typography.bodyMedium,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

/** The chapter count and, below the strips, where the reader is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterFigures(item: MangaAlternativeModel, place: ReadingPlace?, modifier: Modifier = Modifier) {
	val count = item.chaptersCount
	val countText = when {
		count <= 0 -> stringResource(R.string.no_chapters)
		item.missing?.count == 0 -> pluralStringResource(R.plurals.move_all_chapters, count, count)
		else -> pluralStringResource(R.plurals.chapters, count, count)
	}
	FlowRow(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
	) {
		Text(countText, style = MaterialTheme.typography.labelMedium)
		val number = place?.chapter?.numberString()
		if (number != null && item.hasPlace) {
			Text(stringResource(R.string.move_you_are_at, number), style = MaterialTheme.typography.labelMedium)
		}
	}
}

/** What is missing in words, or how the counts differ when the numbers cannot be compared. */
@Composable
private fun comparisonText(item: MangaAlternativeModel): String? {
	val missing = item.missing
	val difference = item.chaptersDiff
	if (missing == null) {
		return when {
			difference == null -> null
			difference < 0 -> pluralStringResource(R.plurals.move_fewer, -difference, -difference)
			difference > 0 -> pluralStringResource(R.plurals.move_more, difference, difference)
			else -> stringResource(R.string.move_same_count)
		}
	}
	val first = missing.first
	val last = missing.last
	return when {
		missing.count == 0 -> if (difference != null && difference > 0) {
			pluralStringResource(R.plurals.move_more, difference, difference)
		} else {
			stringResource(R.string.move_nothing_missing)
		}

		first == null || last == null ->
			pluralStringResource(R.plurals.move_missing_count, missing.count, missing.count)

		first == last -> stringResource(R.string.move_missing_one, first)
		else -> stringResource(R.string.move_missing_range, first, last)
	}
}

@Composable
private fun MoveButton(onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(24.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Box(
			modifier = Modifier
				.heightIn(min = 48.dp)
				.padding(horizontal = 20.dp),
			contentAlignment = Alignment.Center,
		) {
			Text(stringResource(R.string.move_action), style = MaterialTheme.typography.labelLarge)
		}
	}
}

/** Tells apart a result that is already on the device, in favourites or partly read. */
@Composable
private fun LibraryMarks(item: MangaAlternativeModel) {
	val model = item.mangaModel
	val progress = model.progress
	if (!model.isSaved && !model.isFavorite && progress == null) {
		return
	}
	Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
		if (model.isSaved) {
			Mark(R.drawable.ic_storage, stringResource(R.string.on_device))
		}
		if (model.isFavorite) {
			Mark(R.drawable.ic_heart_outline, stringResource(R.string.favourites))
		}
		if (progress != null) {
			Mark(R.drawable.ic_history, stringResource(R.string.history))
			Text(
				text = stringResource(
					R.string.percent_string_pattern,
					ReadingProgress.percentToString(progress.percent),
				),
				style = MaterialTheme.typography.labelMedium,
			)
		}
	}
}

@Composable
private fun Mark(icon: DrawableResource, label: String) {
	Icon(painterResource(icon), contentDescription = label, Modifier.size(18.dp))
}

/** Chapters as bars on one scale for all sources: read, still to read, and missing. The text below says the same. */
@Composable
private fun ChapterStrip(count: Int, longest: Int, readChapters: Float) {
	if (longest == 0) {
		return
	}
	val colors = MaterialTheme.colorScheme
	val bars = longest.coerceAtMost(MAX_BARS)
	// The bar of the chapter the reader is at stands taller than the others
	val current = if (readChapters > 0f && readChapters < count) {
		(readChapters * bars / longest).roundToInt()
	} else {
		-1
	}
	Canvas(
		Modifier
			.fillMaxWidth()
			.height(26.dp),
	) {
		val step = size.width / bars
		// On a wide card a share of the step alone would pull the bars apart
		val gap = (step * 0.25f).coerceAtMost(3.dp.toPx())
		val barHeight = 16.dp.toPx()
		val corner = CornerRadius(2.dp.toPx())
		repeat(bars) { index ->
			val chapter = index.toFloat() * longest / bars
			val position = if (layoutDirection == LayoutDirection.Rtl) bars - 1 - index else index
			val height = if (index == current) size.height else barHeight
			drawRoundRect(
				color = when {
					chapter >= count -> colors.outlineVariant
					chapter < readChapters -> colors.onSurfaceVariant
					else -> colors.onSurface
				},
				topLeft = Offset(position * step, (size.height - height) / 2),
				size = Size(step - gap, height),
				cornerRadius = corner,
			)
		}
	}
}

/** Names the place that is kept only when the other source has that very chapter. */
@Composable
fun MoveDialog(
	manga: Manga,
	target: MangaAlternativeModel,
	place: ReadingPlace?,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit,
) {
	val targetSource = target.manga.source.displayTitle()
	val number = place?.chapter?.numberString()
	val whatMoves = if (place != null && number != null && target.hasPlace) {
		stringResource(R.string.move_place_kept, number, place.page)
	} else {
		stringResource(
			R.string.migrate_confirmation,
			manga.title,
			manga.source.displayTitle(),
			target.manga.title,
			targetSource,
		)
	}
	ConfirmDialog(
		title = stringResource(R.string.move_question, targetSource),
		text = whatMoves + "\n\n" + stringResource(R.string.move_downloads_stay),
		action = stringResource(R.string.move_action),
		onConfirm = onConfirm,
		onDismiss = onDismiss,
	)
}
