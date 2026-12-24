package org.koitharu.kotatsu.alternatives.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.explore.ui.SourceMark
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.list.domain.ReadingProgress
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.settings.sources.catalog.ConfirmDialog
import kotlin.math.roundToInt

private const val MAX_BARS = 60

/** How many chapters of the current source lie behind the reader. */
fun MangaAlternativeModel.readChapters(): Float =
	(mangaModel.progress?.percent ?: 0f).coerceIn(0f, 1f) * chaptersCount

@Composable
fun CurrentSource(item: MangaAlternativeModel, longest: Int) {
	Surface(
		modifier = Modifier.fillMaxWidth(),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			SourceLine(item.manga.source, stringResource(R.string.move_current))
			ChapterStrip(item.chaptersCount, longest, item.readChapters())
			Text(chaptersText(item.chaptersCount), style = MaterialTheme.typography.labelMedium)
		}
	}
}

@Composable
fun AlternativeCard(
	item: MangaAlternativeModel,
	longest: Int,
	readChapters: Float,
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
			Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
				Cover(
					manga = item.manga,
					coverUrl = item.mangaModel.coverUrl,
					modifier = Modifier
						.size(68.dp, 97.dp)
						.clip(RoundedCornerShape(17.dp)),
				)
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
					Text(
						text = item.mangaModel.title,
						style = MaterialTheme.typography.titleSmall,
						maxLines = 3,
						overflow = TextOverflow.Ellipsis,
					)
					Text(chaptersText(item.chaptersCount), style = MaterialTheme.typography.labelMedium)
					differenceText(item.chaptersDiff)?.let {
						Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
					}
					LibraryMarks(item)
				}
			}
			ChapterStrip(item.chaptersCount, longest, readChapters)
			Row(
				horizontalArrangement = Arrangement.spacedBy(3.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				SourceButton(item.manga, Modifier.weight(1f)) { listener.onSearchInSource(item.manga) }
				MoveButton(onMoveClick)
			}
		}
	}
}

@Composable
private fun SourceLine(source: MangaSource, support: String) {
	Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
		SourceMark(source, 52.dp)
		Column(Modifier.weight(1f)) {
			Text(source.getTitle(LocalContext.current), style = MaterialTheme.typography.titleMedium)
			Text(
				text = support,
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
private fun SourceButton(manga: Manga, modifier: Modifier, onClick: () -> Unit) {
	val title = manga.source.getTitle(LocalContext.current)
	val label = stringResource(R.string.move_search_in, title)
	CardButton(
		corners = Corners.row(0, 2, 24.dp),
		onClick = onClick,
		modifier = modifier.semantics { contentDescription = label },
	) {
		SourceMark(manga.source, 32.dp)
		Text(
			text = title,
			modifier = Modifier.weight(1f),
			style = MaterialTheme.typography.labelLarge,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

@Composable
private fun MoveButton(onClick: () -> Unit) {
	CardButton(Corners.row(1, 2, 24.dp), onClick) {
		Icon(painterResource(R.drawable.ic_replace), contentDescription = null)
		Text(stringResource(R.string.move_action), style = MaterialTheme.typography.labelLarge)
	}
}

@Composable
private fun CardButton(
	corners: Corners,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	content: @Composable RowScope.() -> Unit,
) {
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = MaterialTheme.colorScheme.secondaryContainer,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = modifier,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 52.dp)
				.padding(horizontal = 14.dp, vertical = 6.dp),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalAlignment = Alignment.CenterVertically,
			content = content,
		)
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
private fun Mark(@DrawableRes icon: Int, label: String) {
	Icon(painterResource(icon), contentDescription = label, Modifier.size(18.dp))
}

@Composable
private fun chaptersText(count: Int): String = if (count > 0) {
	pluralStringResource(R.plurals.chapters, count, count)
} else {
	stringResource(R.string.no_chapters)
}

@Composable
private fun differenceText(difference: Int?): String? = when {
	difference == null -> null
	difference < 0 -> pluralStringResource(R.plurals.move_fewer, -difference, -difference)
	difference > 0 -> pluralStringResource(R.plurals.move_more, difference, difference)
	else -> stringResource(R.string.move_same_count)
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
				size = Size(step * 0.75f, height),
				cornerRadius = corner,
			)
		}
	}
}

@Composable
fun MoveDialog(manga: Manga, target: Manga, onConfirm: () -> Unit, onDismiss: () -> Unit) {
	val context = LocalContext.current
	val targetSource = target.source.getTitle(context)
	val whatMoves = stringResource(
		R.string.migrate_confirmation,
		manga.title,
		manga.source.getTitle(context),
		target.title,
		targetSource,
	)
	ConfirmDialog(
		title = stringResource(R.string.move_question, targetSource),
		text = whatMoves + "\n\n" + stringResource(R.string.move_downloads_stay),
		action = stringResource(R.string.move_action),
		onConfirm = onConfirm,
		onDismiss = onDismiss,
	)
}
