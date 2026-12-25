package io.github.sanketdebnath.engawa.bookmarks.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.core.model.getLocalizedTitle
import io.github.sanketdebnath.engawa.core.ui.compose.DeckActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCaption
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.ui.compose.DeckFrame
import io.github.sanketdebnath.engawa.core.ui.compose.DeckThumbnailHeight
import io.github.sanketdebnath.engawa.core.ui.compose.DeckThumbnailWidth
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.hidesMainBar
import io.github.sanketdebnath.engawa.core.util.ext.bookmarkExtra
import io.github.sanketdebnath.engawa.core.util.ext.calculateTimeAgo
import io.github.sanketdebnath.engawa.core.util.ext.decodeRegion
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.CoverImage
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import org.koitharu.kotatsu.parsers.model.Manga

private const val MIN_COLUMNS = 3
private val PageWidth = 112.dp
private val PanelCorner = 36.dp

/** The page as it was bookmarked: a long strip is shown from where the reader stopped. */
@Composable
private fun PageImage(bookmark: Bookmark, modifier: Modifier) {
	val context = LocalContext.current
	val request = remember(bookmark) {
		ImageRequest.Builder(context)
			.data(bookmark.toMangaPage())
			.decodeRegion(bookmark.scroll)
			.bookmarkExtra(bookmark)
			.crossfade(true)
			.build()
	}
	CoverImage(request, bookmark.manga.source.cardColor(), (bookmark.page + 1).toString(), modifier)
}

/** @param latestBookmarks see [DeckFrame] */
@Composable
internal fun BookmarksDeck(
	bookmarks: List<Bookmark>,
	latestBookmarks: () -> List<Bookmark>,
	pagerState: PagerState,
	place: BookmarkPlace?,
	onLongClick: (Bookmark) -> Unit,
	listener: BookmarksListener,
	modifier: Modifier = Modifier,
) {
	DeckFrame(
		items = bookmarks,
		latestItems = latestBookmarks,
		key = { it.key },
		pagerState = pagerState,
		caption = { DeckCaption(it.manga.title, placeText(it, place?.takeIf { p -> p.bookmark == it })) },
		actions = {
			DeckActionRow(
				label = stringResource(R.string.bookmark_open_page, it.page + 1),
				onClick = { listener.onOpenPage(it) },
				turnIcon = R.drawable.ic_bookmark_added,
				turnLabel = stringResource(R.string.bookmark_remove),
				onTurn = { listener.onRemove(listOf(it)) },
			)
		},
		thumbnail = { item, isCurrent, onClick -> Thumbnail(item, isCurrent, onClick) },
		modifier = modifier,
	) { item ->
		val label = stringResource(R.string.bookmark_open_page, item.page + 1)
		Box(
			Modifier
				.fillMaxSize()
				.clip(DeckCardShape)
				.combinedClickable(
					onClickLabel = if (isCurrent) label else stringResource(R.string.deck_show_title, item.manga.title),
					role = Role.Button,
					onLongClickLabel = stringResource(R.string.deck_select),
					onLongClick = { onLongClick(item) },
					onClick = { if (isCurrent) listener.onOpenPage(item) else show() },
				),
		) {
			PageImage(item, Modifier.fillMaxSize())
			Surface(
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(14.dp),
				shape = CircleShape,
				color = MaterialTheme.colorScheme.surfaceContainerHigh,
				contentColor = MaterialTheme.colorScheme.onSurface,
			) {
				HeaderButton(R.drawable.ic_open_in_full, stringResource(R.string.deck_open_full)) {
					listener.onOpenManga(item.manga)
				}
			}
		}
	}
}

@Composable
private fun placeText(bookmark: Bookmark, place: BookmarkPlace?): String {
	val context = LocalContext.current
	val saved = remember(bookmark.createdAt) { calculateTimeAgo(bookmark.createdAt) }?.format(context).orEmpty()
	val chapter = place?.chapter ?: return stringResource(R.string.bookmark_saved, saved.replaceFirstChar { it.lowercase() })
	val chapterName = chapter.numberString()?.let { stringResource(R.string.chapter_number, it) }
		?: chapter.getLocalizedTitle(LocalResources.current)
	return stringResource(R.string.bookmark_saved_chapter, chapterName, saved.replaceFirstChar { it.lowercase() })
}

@Composable
private fun Thumbnail(item: Bookmark, isCurrent: Boolean, onClick: () -> Unit) {
	val label = stringResource(R.string.deck_position, item.manga.title, item.page + 1)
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
		PageImage(
			bookmark = item,
			modifier = Modifier
				.size(if (isCurrent) 40.dp else 30.dp, if (isCurrent) 58.dp else 44.dp)
				.alpha(if (isCurrent) 1f else 0.6f)
				.clip(RoundedCornerShape(if (isCurrent) 12.dp else 8.dp)),
		)
	}
}

@Composable
internal fun BookmarksGrid(
	groups: List<BookmarkGroup>,
	listState: LazyListState,
	gridScale: Float,
	selectedKeys: Set<String>,
	contentPadding: PaddingValues,
	onPageClick: (Bookmark) -> Unit,
	onPageLongClick: (Bookmark) -> Unit,
	onMangaClick: (Manga) -> Unit,
) {
	BoxWithConstraints {
		// Three pages fit on a phone at the usual size
		val minColumns = if (gridScale > 1f) 1 else MIN_COLUMNS
		val columns = (maxWidth / (PageWidth * gridScale)).toInt().coerceAtLeast(minColumns)
		val lines = remember(groups, columns) { groups.toLines(columns) }
		LazyColumn(Modifier.hidesMainBar(listState), listState, contentPadding = contentPadding) {
			items(lines, key = { it.key }, contentType = { it::class }) { line ->
				when (line) {
					is BookmarkLine.Title -> PanelTitle(line.group, onMangaClick)
					is BookmarkLine.Pages -> PanelPages(line, columns, selectedKeys, onPageClick, onPageLongClick)
				}
			}
		}
		FastScroller(listState, contentPadding) { index, _ ->
			when (val line = lines.getOrNull(index)) {
				is BookmarkLine.Title -> line.group.manga.title
				is BookmarkLine.Pages -> line.bookmarks.first().manga.title
				null -> null
			}
		}
	}
}

@Composable
private fun PanelTitle(group: BookmarkGroup, onClick: (Manga) -> Unit) {
	Surface(
		onClick = { onClick(group.manga) },
		shape = RoundedCornerShape(topStart = PanelCorner, topEnd = PanelCorner),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Row(
			modifier = Modifier.padding(14.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				manga = group.manga,
				coverUrl = group.manga.coverUrl,
				modifier = Modifier
					.size(48.dp, 69.dp)
					.clip(RoundedCornerShape(16.dp)),
			)
			Column(Modifier.weight(1f)) {
				Text(
					text = group.manga.title,
					modifier = Modifier.semantics { heading() },
					style = MaterialTheme.typography.titleMedium,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					text = pluralStringResource(R.plurals.bookmark_page_count, group.bookmarks.size, group.bookmarks.size),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
		}
	}
}

@Composable
private fun PanelPages(
	line: BookmarkLine.Pages,
	columns: Int,
	selectedKeys: Set<String>,
	onClick: (Bookmark) -> Unit,
	onLongClick: (Bookmark) -> Unit,
) {
	val bottomCorner = if (line.isLast) PanelCorner else 0.dp
	Surface(
		modifier = Modifier.padding(bottom = if (line.isLast) 22.dp else 0.dp),
		shape = RoundedCornerShape(bottomStart = bottomCorner, bottomEnd = bottomCorner),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Row(
			modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = if (line.isLast) 14.dp else 8.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
		) {
			for (bookmark in line.bookmarks) {
				PageCell(
					bookmark = bookmark,
					isSelected = bookmark.key in selectedKeys,
					onClick = { onClick(bookmark) },
					onLongClick = { onLongClick(bookmark) },
					modifier = Modifier.weight(1f),
				)
			}
			repeat(columns - line.bookmarks.size) { Spacer(Modifier.weight(1f)) }
		}
	}
}

@Composable
private fun PageCell(
	bookmark: Bookmark,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
	modifier: Modifier,
) {
	val colors = MaterialTheme.colorScheme
	val corner by animateDpAsState(if (isSelected) 34.dp else 22.dp, label = "pageCorner")
	val shape = RoundedCornerShape(corner)
	val label = stringResource(R.string.deck_page, bookmark.page + 1)
	Box(
		modifier = modifier
			.aspectRatio(0.7f)
			.clip(shape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(R.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics {
				contentDescription = label
				selected = isSelected
			}
			.then(if (isSelected) Modifier.border(4.dp, colors.onSurface, shape) else Modifier),
	) {
		PageImage(bookmark, Modifier.fillMaxSize())
		Surface(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.padding(8.dp),
			shape = RoundedCornerShape(12.dp),
			color = colors.onSurface,
			contentColor = colors.surface,
		) {
			Text(
				text = (bookmark.page + 1).toString(),
				modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
				style = MaterialTheme.typography.labelMedium,
			)
		}
	}
}
