package org.koitharu.kotatsu.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.getLocalizedTitle
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.ui.compose.DeckActionRow
import org.koitharu.kotatsu.core.ui.compose.DeckCaption
import org.koitharu.kotatsu.core.ui.compose.DeckFrame
import org.koitharu.kotatsu.core.ui.compose.DeckThumbnailHeight
import org.koitharu.kotatsu.core.ui.compose.DeckThumbnailWidth
import org.koitharu.kotatsu.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.MangaChapter

/** @param latestItems see [DeckFrame] */
@Composable
fun Deck(
	items: List<MangaListModel>,
	latestItems: () -> List<MangaListModel>,
	pagerState: PagerState,
	isTurned: Boolean,
	progress: DeckProgress?,
	back: DeckBack,
	onTurnedChange: (Boolean) -> Unit,
	onLongClick: (MangaListModel) -> Unit,
	onRetryBack: () -> Unit,
	listener: LibraryListener,
	modifier: Modifier = Modifier,
	captionOf: (@Composable (MangaListModel) -> String?)? = null,
) {
	DeckFrame(
		items = items,
		latestItems = latestItems,
		key = { it.id },
		pagerState = pagerState,
		caption = {
			val support = captionOf?.invoke(it) ?: positionText(it, progress?.takeIf { p -> p.mangaId == it.id })
			DeckCaption(it.title, support)
		},
		actions = { item ->
			val itemProgress = progress?.takeIf { it.mangaId == item.id }
			DeckActionRow(
				label = stringResource(
					when {
						itemProgress == null -> R.string.deck_start_reading
						itemProgress.isCompleted -> R.string.deck_read_again
						else -> R.string._continue
					},
				),
				icon = R.drawable.ic_play,
				onClick = { listener.onRead(item, itemProgress) },
				turnIcon = if (isTurned) R.drawable.ic_images else R.drawable.ic_list,
				turnLabel = stringResource(if (isTurned) R.string.deck_show_cover else R.string.deck_show_back),
				onTurn = { onTurnedChange(!isTurned) },
			)
		},
		thumbnail = { item, isCurrent, onClick -> Thumbnail(item, isCurrent, onClick) },
		modifier = modifier,
	) { item ->
		DeckCard(
			item = item,
			isTurned = isTurned && isSettled,
			back = back,
			clickLabel = stringResource(
				if (isCurrent) R.string.deck_turn_over else R.string.deck_show_title,
				item.title,
			),
			onClick = { if (isCurrent) onTurnedChange(true) else show() },
			onLongClick = { onLongClick(item) },
			onRetry = onRetryBack,
			listener = listener,
		)
	}
}

@Composable
private fun positionText(item: MangaListModel, progress: DeckProgress?): String {
	val chapter = progress?.chapter?.let { chapterLabel(it) }
	return when {
		progress?.isCompleted == true && progress.totalChapters > 0 -> stringResource(
			R.string.deck_read_all,
			pluralStringResource(R.plurals.chapters, progress.totalChapters, progress.totalChapters),
		)

		chapter != null && item.counter > 0 -> stringResource(R.string.deck_position_new, chapter, item.counter)
		chapter != null -> stringResource(R.string.deck_position, chapter, progress.page)
		progress != null -> stringResource(R.string.deck_page, progress.page)
		item.counter > 0 -> pluralStringResource(R.plurals.new_chapters, item.counter, item.counter)
		item.manga.tags.isNotEmpty() -> item.manga.tags.take(3).joinToString { it.title }
		else -> item.source.getTitle(LocalContext.current)
	}
}

/** The number leads here, because a chapter's own name says little about how far the reader is. */
@Composable
private fun chapterLabel(chapter: MangaChapter): String =
	chapter.numberString()?.let { stringResource(R.string.chapter_number, it) }
		?: chapter.getLocalizedTitle(LocalResources.current)

@Composable
private fun Thumbnail(item: MangaListModel, isCurrent: Boolean, onClick: () -> Unit) {
	val label = if (item.counter > 0) {
		stringResource(R.string.deck_position_new, item.title, item.counter)
	} else {
		item.title
	}
	Box(
		modifier = Modifier
			.size(DeckThumbnailWidth, DeckThumbnailHeight)
			.clickable(role = Role.Button, onClick = onClick)
			.semantics {
				contentDescription = label
				selected = isCurrent
			},
		contentAlignment = Alignment.Center,
	) {
		Cover(
			item = item,
			modifier = Modifier
				.size(if (isCurrent) 34.dp else 26.dp, if (isCurrent) 50.dp else 38.dp)
				.alpha(if (isCurrent) 1f else 0.62f)
				.clip(RoundedCornerShape(if (isCurrent) 12.dp else 8.dp)),
			showTitleOnError = false,
		)
		if (item.counter > 0) {
			Box(
				Modifier
					.align(Alignment.TopEnd)
					.offset(x = (-6).dp, y = 3.dp)
					.background(MaterialTheme.colorScheme.surface, CircleShape)
					.padding(3.dp)
					.size(10.dp)
					.background(MaterialTheme.colorScheme.onSurface, CircleShape),
			)
		}
	}
}
