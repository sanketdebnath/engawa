package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.bookmarks.ui.BookmarkGroup
import io.github.sanketdebnath.engawa.bookmarks.ui.BookmarkLine
import io.github.sanketdebnath.engawa.bookmarks.ui.BookmarkPlace
import io.github.sanketdebnath.engawa.bookmarks.ui.BookmarksContent
import io.github.sanketdebnath.engawa.bookmarks.ui.key
import io.github.sanketdebnath.engawa.bookmarks.ui.toLines
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.util.ext.calculateTimeAgo
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.find_bookmark
import io.github.sanketdebnath.engawa.desktop.resources.nothing_found
import io.github.sanketdebnath.engawa.desktop.resources.page_label
import io.github.sanketdebnath.engawa.library.ui.DeckBack
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.bookmark_open_page
import io.github.sanketdebnath.engawa.ui.resources.bookmark_page_count
import io.github.sanketdebnath.engawa.ui.resources.bookmark_remove
import io.github.sanketdebnath.engawa.ui.resources.bookmark_saved
import io.github.sanketdebnath.engawa.ui.resources.bookmark_saved_chapter
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.explore
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark_checked
import io.github.sanketdebnath.engawa.ui.resources.no_bookmarks_summary
import io.github.sanketdebnath.engawa.ui.resources.no_bookmarks_yet
import okio.IOException
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

private val TileGap = 8.dp
private val MinimumTileWidth = 170.dp
private val TileCorner = 22.dp
private val PanelCorner = 36.dp
private const val PAGE_RATIO = 398f / 582f

/** The marked pages, together for each manga, with the chosen one beside them. */
@Composable
fun BookmarksScreen(library: Library, sources: Sources, models: ViewModelStore, state: WindowState) {
	val model = models.viewModel("bookmarks") { library.bookmarksViewModel() }
	val cards = models.viewModel("cards") { library.cardViewModel() }
	val content by model.content.collectAsState()
	val place by model.place.collectAsState()
	val query = state.query.trim()
	val all = (content as? BookmarksContent.Ready)?.groups.orEmpty()
	val groups = remember(all, query) { all.filter { it.manga.title.contains(query, ignoreCase = true) } }
	val bookmarks = remember(groups) { groups.flatMap { it.bookmarks } }
	val current = bookmarks.find { it.key == state.chosenBookmark } ?: bookmarks.firstOrNull()
	LaunchedEffect(current) {
		model.showCard(current)
		cards.showCard(current?.manga, isTurned = true)
	}
	val latest by rememberUpdatedState(bookmarks to current)
	LaunchedEffect(state) {
		state.steps.collect { step ->
			val (shown, chosen) = latest
			shown.getOrNull(shown.indexOf(chosen) + step)?.let { state.chosenBookmark = it.key }
		}
	}
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val hasPane = maxWidth >= RoomForPane
		val paneRoom = if (hasPane) PaneWidth + PaneMargin else 0.dp
		val end = if (current == null) 0.dp else paneRoom
		Box(Modifier.fillMaxSize().padding(start = RailWidth, end = end)) {
			val shown = content
			when {
				current != null -> Groups(groups, current, sources) {
					state.chosenBookmark = it.key
					state.isPaneOpen = true
				}

				shown is BookmarksContent.Failed ->
					Notice(stringResource(Res.string.deck_load_failed), failureText(shown.state.exception))

				shown is BookmarksContent.Empty -> EmptyDeck(NoBookmarks) { state.open(Section.EXPLORE) }
				query.isNotEmpty() -> Notice(stringResource(DesktopRes.string.nothing_found, query), text = null)
			}
			Messages(model.onActionDone, model.onError, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
		}
		Box(Modifier.padding(start = RailWidth, end = paneRoom)) {
			DeckHeader(
				state = state,
				searchHint = stringResource(DesktopRes.string.find_bookmark).takeIf { all.isNotEmpty() },
				tools = {},
			) {
				BackButton(Section.EXPLORE, state)
				ScreenTitle(stringResource(Section.BOOKMARKS.title))
			}
		}
		if (current != null && (hasPane || state.isPaneOpen)) {
			val latestBack by cards.back.collectAsState()
			PagePane(
				bookmark = current,
				place = place?.takeIf { it.bookmark == current },
				back = latestBack,
				sources = sources,
				onOpen = { state.read(it) },
				onRemove = {
					val index = bookmarks.indexOf(current)
					state.chosenBookmark = (bookmarks.getOrNull(index + 1) ?: bookmarks.getOrNull(index - 1))?.key
					model.removeBookmarks(setOf(current.pageId))
				},
				onClose = { state.isPaneOpen = false }.takeUnless { hasPane },
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(top = TitleBarHeight + 8.dp, end = PaneMargin, bottom = PaneMargin)
					.width(PaneWidth)
					.fillMaxHeight(),
			)
		}
	}
}

private val NoBookmarks = EmptyState(
	textPrimary = Res.string.no_bookmarks_yet,
	textSecondary = Res.string.no_bookmarks_summary,
	action = Res.string.explore,
	icon = Res.drawable.ic_bookmark,
)

@Composable
private fun Groups(groups: List<BookmarkGroup>, current: Bookmark, sources: Sources, onChoose: (Bookmark) -> Unit) =
	BoxWithConstraints(Modifier.fillMaxSize().padding(top = 112.dp)) {
		val room = maxWidth - 28.dp * 2 - 14.dp * 2
		val columns = ((room + TileGap) / (MinimumTileWidth + TileGap)).toInt().coerceAtLeast(2)
		val lines = remember(groups, columns) { groups.toLines(columns) }
		val list = rememberLazyListState()
		LaunchedEffect(current.key) {
			val index = lines.indexOfFirst { it is BookmarkLine.Pages && current in it.bookmarks }
			if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
				list.scrollToItem(index.coerceAtLeast(0))
			}
		}
		LazyColumn(state = list, contentPadding = PaddingValues(start = 28.dp, top = 16.dp, end = 28.dp, bottom = 12.dp)) {
			items(lines, key = { it.key }) { line ->
				when (line) {
					is BookmarkLine.Title -> GroupTitle(line.group)
					is BookmarkLine.Pages -> PageRow(line, columns, current, sources, onChoose)
				}
			}
		}
	}

@Composable
private fun GroupTitle(group: BookmarkGroup) = Row(
	Modifier
		.fillMaxWidth()
		.clip(RoundedCornerShape(topStart = PanelCorner, topEnd = PanelCorner))
		.background(MaterialTheme.colorScheme.surfaceContainerLow)
		.padding(14.dp),
	horizontalArrangement = Arrangement.spacedBy(14.dp),
	verticalAlignment = Alignment.CenterVertically,
) {
	Cover(group.manga, Modifier.size(48.dp, 69.dp).clip(RoundedCornerShape(16.dp)), hasTitle = false)
	Column {
		Text(
			group.manga.title,
			Modifier.semantics { heading() },
			style = MaterialTheme.typography.titleMedium,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
		Text(
			pluralStringResource(Res.plurals.bookmark_page_count, group.bookmarks.size, group.bookmarks.size),
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			style = MaterialTheme.typography.bodyMedium,
		)
	}
}

@Composable
private fun PageRow(
	line: BookmarkLine.Pages,
	columns: Int,
	current: Bookmark,
	sources: Sources,
	onChoose: (Bookmark) -> Unit,
) {
	val corner = if (line.isLast) PanelCorner else 0.dp
	Row(
		Modifier
			.padding(bottom = if (line.isLast) 16.dp else 0.dp)
			.background(
				MaterialTheme.colorScheme.surfaceContainerLow,
				RoundedCornerShape(bottomStart = corner, bottomEnd = corner),
			)
			.padding(start = 14.dp, end = 14.dp, bottom = if (line.isLast) 14.dp else TileGap),
		horizontalArrangement = Arrangement.spacedBy(TileGap),
	) {
		for (bookmark in line.bookmarks) {
			Box(Modifier.weight(1f)) {
				PageTile(bookmark, isCurrent = bookmark.key == current.key, sources) { onChoose(bookmark) }
			}
		}
		repeat(columns - line.bookmarks.size) { Spacer(Modifier.weight(1f)) }
	}
}

@Composable
private fun PageTile(bookmark: Bookmark, isCurrent: Boolean, sources: Sources, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	MangaMenu(bookmark.manga) {
		Box(
			Modifier
				.fillMaxWidth()
				.height(150.dp)
				.then(if (isCurrent) Modifier.chosenRing(colors.onSurface, TileCorner) else Modifier)
				.clip(RoundedCornerShape(TileCorner))
				.clickable(role = Role.Button, onClick = onClick)
				.semantics(mergeDescendants = true) { selected = isCurrent },
		) {
			PageImage(bookmark, sources, Modifier.fillMaxSize())
			Text(
				(bookmark.page + 1).toString(),
				Modifier
					.align(Alignment.BottomStart)
					.padding(8.dp)
					.background(colors.onSurface, CircleShape)
					.padding(horizontal = 9.dp, vertical = 3.dp),
				color = colors.surface,
				style = MaterialTheme.typography.labelSmall,
			)
		}
	}
}

/** Its ground stays empty when the page cannot be loaded, as its number still says which one it is. */
@Composable
private fun PageImage(bookmark: Bookmark, sources: Sources, modifier: Modifier) {
	val request by produceState<ImageRequest?>(null, bookmark, sources) {
		value = try {
			imageRequest(sources.pageUrl(bookmark.toMangaPage()), bookmark.manga.source)
		} catch (_: IOException) {
			null
		}
	}
	Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
		request?.let {
			AsyncImage(
				model = it,
				contentDescription = stringResource(DesktopRes.string.page_label, bookmark.page + 1),
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier.fillMaxSize(),
				alignment = Alignment.TopCenter,
				contentScale = ContentScale.Crop,
			)
		}
	}
}

@Composable
private fun PagePane(
	bookmark: Bookmark,
	place: BookmarkPlace?,
	back: DeckBack,
	sources: Sources,
	onOpen: (ReaderState) -> Unit,
	onRemove: () -> Unit,
	onClose: (() -> Unit)?,
	modifier: Modifier,
) = Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
	Column(
		Modifier.padding(start = 24.dp, top = 28.dp, end = 24.dp, bottom = 24.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		PageImage(
			bookmark,
			sources,
			Modifier
				.align(Alignment.CenterHorizontally)
				.weight(1f, fill = false)
				.heightIn(max = 582.dp)
				.aspectRatio(PAGE_RATIO, matchHeightConstraintsFirst = true)
				.clip(RoundedCornerShape(28.dp)),
		)
		Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(
				bookmark.manga.title,
				style = MaterialTheme.typography.headlineSmall,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				if (back is DeckBack.Failed) failureText(back.error) else placeText(bookmark, place),
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				style = MaterialTheme.typography.bodyLarge,
			)
		}
		val reader = remember(bookmark, back) { (back as? DeckBack.Ready)?.let { readerAt(bookmark, it) } }
		Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
			PrimaryButton(
				label = stringResource(Res.string.bookmark_open_page, bookmark.page + 1),
				onClick = { reader?.let(onOpen) },
				modifier = Modifier.weight(1f),
				isEnabled = reader != null,
				shape = RoundedCornerShape(topStart = 32.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 32.dp),
			)
			Box(
				Modifier
					.size(72.dp, 64.dp)
					.clip(RoundedCornerShape(topStart = 12.dp, topEnd = 32.dp, bottomEnd = 32.dp, bottomStart = 12.dp))
					.background(MaterialTheme.colorScheme.surfaceContainerHighest)
					.clickable(role = Role.Button, onClick = onRemove),
				contentAlignment = Alignment.Center,
			) {
				Icon(vectorResource(Res.drawable.ic_bookmark_checked), stringResource(Res.string.bookmark_remove))
			}
		}
	}
	onClose?.let {
		Box(Modifier.fillMaxSize().padding(16.dp), Alignment.TopEnd) {
			RoundButton(Icons.Close, stringResource(DesktopRes.string.close), it, isOn = true)
		}
	}
}

@Composable
private fun placeText(bookmark: Bookmark, place: BookmarkPlace?): String {
	val saved = remember(bookmark.createdAt) { calculateTimeAgo(bookmark.createdAt) }?.text().orEmpty()
		.replaceFirstChar { it.lowercase() }
	val chapter = place?.chapter ?: return stringResource(Res.string.bookmark_saved, saved)
	return stringResource(Res.string.bookmark_saved_chapter, chapterName(chapter), saved).replaceFirstChar { it.uppercase() }
}

/**
 * Looks at the page without moving the place in the history, as the Android app does.
 *
 * @return null if the manga is another one or no longer has the chapter
 */
private fun readerAt(bookmark: Bookmark, card: DeckBack.Ready): ReaderState? {
	if (card.mangaId != bookmark.manga.id) {
		return null
	}
	val manga = card.details.toManga()
	val chapters = manga.chapters.orEmpty()
	val chapter = chapters.find { it.id == bookmark.chapterId } ?: return null
	return ReaderState(
		manga = manga,
		chapters = chapters.filter { it.branch == chapter.branch },
		startChapterId = chapter.id,
		startPage = bookmark.page,
		isIncognito = true,
	)
}
