package io.github.sanketdebnath.engawa.library.ui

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.ui.compose.DeckActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCaption
import io.github.sanketdebnath.engawa.core.ui.compose.DeckFrame
import io.github.sanketdebnath.engawa.core.ui.compose.DeckThumbnailHeight
import io.github.sanketdebnath.engawa.core.ui.compose.DeckThumbnailWidth
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.ui.resources._continue
import io.github.sanketdebnath.engawa.ui.resources.chapter_number
import io.github.sanketdebnath.engawa.ui.resources.chapters
import io.github.sanketdebnath.engawa.ui.resources.deck_open_full
import io.github.sanketdebnath.engawa.ui.resources.deck_page
import io.github.sanketdebnath.engawa.ui.resources.deck_position
import io.github.sanketdebnath.engawa.ui.resources.deck_position_new
import io.github.sanketdebnath.engawa.ui.resources.deck_read_again
import io.github.sanketdebnath.engawa.ui.resources.deck_read_all
import io.github.sanketdebnath.engawa.ui.resources.deck_show_back
import io.github.sanketdebnath.engawa.ui.resources.deck_show_cover
import io.github.sanketdebnath.engawa.ui.resources.deck_show_title
import io.github.sanketdebnath.engawa.ui.resources.deck_start_reading
import io.github.sanketdebnath.engawa.ui.resources.deck_turn_over
import io.github.sanketdebnath.engawa.ui.resources.ic_images
import io.github.sanketdebnath.engawa.ui.resources.ic_list
import io.github.sanketdebnath.engawa.ui.resources.ic_play
import io.github.sanketdebnath.engawa.ui.resources.new_chapters
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R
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
	// With the details beside the Deck there is nothing to turn a card over for
	hasPane: Boolean = false,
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
				label = stringResource(deckReadLabel(itemProgress)),
				icon = painterResource(R.drawable.ic_play),
				onClick = { listener.onRead(item, itemProgress) },
				turnIcon = painterResource(if (isTurned) R.drawable.ic_images else R.drawable.ic_list),
				turnLabel = stringResource(if (isTurned) R.string.deck_show_cover else R.string.deck_show_back),
				onTurn = { onTurnedChange(!isTurned) }.takeUnless { hasPane },
			)
		},
		thumbnail = { item, isCurrent, onClick -> Thumbnail(item, isCurrent, onClick) },
		modifier = modifier,
	) { item ->
		DeckCard(
			item = item,
			isTurned = isTurned && isSettled,
			back = back,
			clickLabel = when {
				!isCurrent -> stringResource(R.string.deck_show_title, item.title)
				hasPane -> stringResource(R.string.deck_open_full)
				else -> stringResource(R.string.deck_turn_over, item.title)
			},
			onClick = {
				when {
					!isCurrent -> show()
					hasPane -> listener.onOpenDetails(item)
					else -> onTurnedChange(true)
				}
			},
			onLongClick = { onLongClick(item) },
			onRetry = onRetryBack,
			listener = listener,
		)
	}
}

/** @param progress null for a manga that was never opened */
fun deckReadLabel(progress: DeckProgress?): StringResource = when {
	progress == null -> R.string.deck_start_reading
	progress.isCompleted -> R.string.deck_read_again
	else -> R.string._continue
}

/** How far the reader is, or what the manga is about before that. */
@Composable
fun positionText(item: MangaListModel, progress: DeckProgress?): String {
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
		item.manga.tags.isNotEmpty() -> item.manga.genreNames.take(3).joinToString()
		else -> item.source.displayTitle()
	}
}

/** The number leads here, because a chapter's own name says little about how far the reader is. */
@Composable
private fun chapterLabel(chapter: MangaChapter): String =
	chapter.numberString()?.let { stringResource(R.string.chapter_number, it) }
		?: chapter.displayTitle()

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
					.offset(x = (-4).dp, y = 2.dp)
					.background(MaterialTheme.colorScheme.surface, CircleShape)
					.padding(3.dp)
					.size(12.dp)
					.background(MaterialTheme.colorScheme.onSurface, CircleShape),
			)
		}
	}
}
