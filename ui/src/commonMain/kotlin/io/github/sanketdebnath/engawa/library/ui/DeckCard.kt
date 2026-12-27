package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.distinctByTitle
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.CardTab
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.ui.compose.FactRow
import io.github.sanketdebnath.engawa.core.ui.compose.FlipCard
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.details.ui.TagChips
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.withSafeLinks
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.title
import io.github.sanketdebnath.engawa.ui.resources.about
import io.github.sanketdebnath.engawa.ui.resources.author
import io.github.sanketdebnath.engawa.ui.resources.chapters
import io.github.sanketdebnath.engawa.ui.resources.collapse
import io.github.sanketdebnath.engawa.ui.resources.deck_favourite
import io.github.sanketdebnath.engawa.ui.resources.deck_favourite_add
import io.github.sanketdebnath.engawa.ui.resources.deck_hide_read
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.deck_new_count
import io.github.sanketdebnath.engawa.ui.resources.deck_no_chapters
import io.github.sanketdebnath.engawa.ui.resources.deck_open_full
import io.github.sanketdebnath.engawa.ui.resources.deck_page
import io.github.sanketdebnath.engawa.ui.resources.deck_select
import io.github.sanketdebnath.engawa.ui.resources.deck_show_read
import io.github.sanketdebnath.engawa.ui.resources.deck_status
import io.github.sanketdebnath.engawa.ui.resources.deck_tracking
import io.github.sanketdebnath.engawa.ui.resources.deck_tracking_value
import io.github.sanketdebnath.engawa.ui.resources.download
import io.github.sanketdebnath.engawa.ui.resources.expand
import io.github.sanketdebnath.engawa.ui.resources.genres
import io.github.sanketdebnath.engawa.ui.resources.ic_download
import io.github.sanketdebnath.engawa.ui.resources.ic_expand_more
import io.github.sanketdebnath.engawa.ui.resources.ic_heart
import io.github.sanketdebnath.engawa.ui.resources.ic_heart_outline
import io.github.sanketdebnath.engawa.ui.resources.ic_open_in_full
import io.github.sanketdebnath.engawa.ui.resources.ic_save_ok
import io.github.sanketdebnath.engawa.ui.resources.on_device
import io.github.sanketdebnath.engawa.ui.resources.try_again
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private const val DESCRIPTION_LINES = 5

@Composable
fun DeckCard(
	item: MangaListModel,
	isTurned: Boolean,
	back: DeckBack,
	clickLabel: String,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
	onRetry: () -> Unit,
	listener: LibraryListener,
	modifier: Modifier = Modifier,
) {
	FlipCard(
		isTurned = isTurned,
		modifier = modifier,
		front = { CardFront(item, clickLabel, onClick, onLongClick) },
		back = { CardBack(item, back, onRetry, listener) },
	)
}

@Composable
private fun CardFront(
	item: MangaListModel,
	clickLabel: String,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) {
	Box(
		Modifier
			.fillMaxSize()
			.clip(DeckCardShape)
			.combinedClickable(
				onClickLabel = clickLabel,
				role = Role.Button,
				onLongClickLabel = stringResource(R.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			),
	) {
		Cover(item, Modifier.fillMaxSize())
		if (item.counter > 0) {
			Surface(
				modifier = Modifier
					.align(Alignment.BottomEnd)
					.padding(16.dp),
				shape = CircleShape,
				color = MaterialTheme.colorScheme.onSurface,
				contentColor = MaterialTheme.colorScheme.surface,
			) {
				Text(
					text = stringResource(R.string.deck_new_count, item.counter),
					modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
					style = MaterialTheme.typography.labelLarge,
				)
			}
		}
	}
}

/** What the About side can follow where it has the room of a pane. */
interface PaneLinks {

	fun onTagClick(tag: MangaTag)

	fun onLinkClick(url: String)
}

@Composable
internal fun CardBack(
	item: MangaListModel,
	back: DeckBack,
	onRetry: () -> Unit,
	listener: LibraryListener,
	links: PaneLinks? = null,
) {
	var isAbout by rememberSaveable { mutableStateOf(false) }
	Column(Modifier.fillMaxSize()) {
		Row(
			modifier = Modifier.padding(10.dp),
			horizontalArrangement = Arrangement.spacedBy(3.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			CardTab(stringResource(R.string.chapters), 0, !isAbout, Modifier.weight(1f)) { isAbout = false }
			CardTab(stringResource(R.string.about), 1, isAbout, Modifier.weight(1f)) { isAbout = true }
			IconButton(onClick = { listener.onOpenDetails(item) }, modifier = Modifier.size(48.dp)) {
				Icon(painterResource(R.drawable.ic_open_in_full), stringResource(R.string.deck_open_full))
			}
		}
		when (back) {
			is DeckBack.Ready if back.mangaId == item.id -> if (isAbout) {
				AboutSide(item, back, listener, links)
			} else {
				ChaptersSide(item, back, listener)
			}

			is DeckBack.Failed -> BackMessage(stringResource(R.string.deck_load_failed), onRetry)
			else -> LoadingMark(Modifier.fillMaxSize())
		}
	}
}

@Composable
private fun ChaptersSide(item: MangaListModel, back: DeckBack.Ready, listener: LibraryListener) {
	var isReadShown by rememberSaveable { mutableStateOf(false) }
	val (unread, read) = remember(back.chapters, back.isFinished) {
		back.chapters.partition { it.isUnread && !back.isFinished }
	}
	// A finished manga has nothing left to read, so its chapters are never folded away
	val isFolded = !isReadShown && unread.isNotEmpty()
	val shown = remember(unread, read, isFolded) { if (isFolded) unread else unread + read.asReversed() }
	if (back.chapters.isEmpty()) {
		BackMessage(stringResource(R.string.deck_no_chapters), onRetry = null)
		return
	}
	LazyColumn(
		contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 14.dp),
		verticalArrangement = Arrangement.spacedBy(3.dp),
	) {
		itemsIndexed(shown, key = { _, it -> it.chapter.id }) { index, chapter ->
			ChapterRow(chapter, back, Corners.column(index, shown.size, 24.dp)) {
				listener.onChapterClick(item, chapter.chapter.id)
			}
		}
		if (read.isNotEmpty() && unread.isNotEmpty()) {
			item(key = "read") {
				PressableSurface(
					onClick = { isReadShown = !isReadShown },
					corners = Corners(26.dp),
					color = MaterialTheme.colorScheme.secondaryContainer,
					modifier = Modifier
						.padding(top = 4.dp)
						.fillMaxWidth()
						.heightIn(min = 52.dp),
				) {
					Row(
						modifier = Modifier.padding(horizontal = 18.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						Text(
							text = pluralStringResource(
								if (isReadShown) R.plurals.deck_hide_read else R.plurals.deck_show_read,
								read.size,
								read.size,
							),
							modifier = Modifier.weight(1f),
							style = MaterialTheme.typography.labelLarge,
						)
						Icon(
							painter = painterResource(R.drawable.ic_expand_more),
							contentDescription = null,
							modifier = Modifier.rotate(if (isReadShown) 180f else 0f),
						)
					}
				}
			}
		}
	}
}

@Composable
private fun ChapterRow(item: ChapterListItem, back: DeckBack.Ready, corners: Corners, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val number = item.chapter.numberString()
	val isInProgress = item.isCurrent && !back.isFinished
	val textColor = if (item.isUnread && !back.isFinished) colors.onSurface else colors.onSurfaceVariant
	val support = if (isInProgress && back.history != null) {
		stringResource(R.string.deck_page,back.history.page + 1)
	} else {
		item.uploadDateText() ?: item.chapter.scanlator
	}
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = if (isInProgress) colors.secondaryContainer else colors.surfaceContainerHigh,
		contentColor = textColor,
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 60.dp),
	) {
		Row(
			modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			if (number != null) {
				Text(
					text = number,
					modifier = Modifier.width(44.dp),
					style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontFeatureSettings = "tnum"),
					maxLines = 1,
				)
			}
			Column(Modifier.weight(1f)) {
				Text(
					text = item.chapter.displayTitle(),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				if (!support.isNullOrBlank()) {
					Text(
						text = support,
						style = MaterialTheme.typography.bodySmall,
						color = colors.onSurfaceVariant,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
			if (item.isDownloaded) {
				Icon(
					painter = painterResource(R.drawable.ic_save_ok),
					contentDescription = stringResource(R.string.on_device),
					modifier = Modifier.size(20.dp),
					tint = colors.onSurfaceVariant,
				)
			}
		}
	}
}

@Composable
private fun AboutSide(item: MangaListModel, back: DeckBack.Ready, listener: LibraryListener, links: PaneLinks?) {
	val manga = back.details.toManga()
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp),
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		back.details.description?.let { description ->
			if (links == null) {
				// A long one would push the facts and the buttons off the card
				var isOpen by rememberSaveable { mutableStateOf(false) }
				Text(
					text = description.toString(),
					modifier = Modifier.clickable(
						onClickLabel = stringResource(if (isOpen) R.string.collapse else R.string.expand),
						interactionSource = null,
						indication = null,
					) { isOpen = !isOpen },
					style = MaterialTheme.typography.bodyLarge,
					maxLines = if (isOpen) Int.MAX_VALUE else DESCRIPTION_LINES,
					overflow = TextOverflow.Ellipsis,
				)
			} else {
				val linked = remember(description, links) { description.withSafeLinks(links::onLinkClick) }
				SelectionContainer {
					Text(linked, style = MaterialTheme.typography.bodyLarge)
				}
			}
		}
		if (links != null && manga.tags.isNotEmpty()) {
			TagChips(manga.tags.distinctByTitle().map { ChipsView.ChipModel(title = it.title, data = it) }) { chip ->
				(chip.data as? MangaTag)?.let(links::onTagClick)
			}
		}
		Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
			val chapterCount = pluralStringResource(R.plurals.chapters, back.chapters.size, back.chapters.size)
			val state = manga.state?.let { stringResource(it.titleRes) }
			Fact(stringResource(R.string.author), manga.authors.joinToString())
			if (links == null) {
				Fact(stringResource(R.string.genres), manga.genreNames.joinToString())
			}
			Fact(stringResource(R.string.deck_status), listOfNotNull(state, chapterCount).joinToString())
			for (info in back.tracking) {
				Fact(
					stringResource(R.string.deck_tracking),
					stringResource(R.string.deck_tracking_value, stringResource(info.scrobbler.title), info.chapter),
				)
			}
		}
		Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
			BackAction(
				icon = painterResource(if (back.isFavourite) R.drawable.ic_heart else R.drawable.ic_heart_outline),
				title = stringResource(if (back.isFavourite) R.string.deck_favourite else R.string.deck_favourite_add),
				corners = Corners.row(0, if (item.manga.isLocal) 1 else 2, 26.dp),
				modifier = Modifier.weight(1f),
			) { listener.onFavouriteClick(item) }
			if (!item.manga.isLocal) {
				BackAction(
					icon = painterResource(R.drawable.ic_download),
					title = stringResource(R.string.download),
					corners = Corners.row(1, 2, 26.dp),
					modifier = Modifier.weight(1f),
				) { listener.onDownloadClick(item) }
			}
		}
	}
}

@Composable
private fun Fact(name: String, value: String) = FactRow(name, value, nameWidth = 66.dp)

@Composable
private fun BackAction(icon: Painter,title: String, corners: Corners, modifier: Modifier, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = MaterialTheme.colorScheme.secondaryContainer,
		modifier = modifier.height(52.dp),
	) {
		Row(
			modifier = Modifier.padding(horizontal = 8.dp),
			horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(icon, contentDescription = null)
			Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
		}
	}
}

@Composable
private fun BackMessage(text: String, onRetry: (() -> Unit)?) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.padding(24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
	) {
		Text(text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
		if (onRetry != null) {
			PressableSurface(onRetry, Corners(24.dp), MaterialTheme.colorScheme.secondaryContainer) {
				Text(
					text = stringResource(R.string.try_again),
					modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
					style = MaterialTheme.typography.labelLarge,
				)
			}
		}
	}
}
