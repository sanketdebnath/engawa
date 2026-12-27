package io.github.sanketdebnath.engawa.bookmarks.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.library.ui.CoverBackdrop
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.FailedDeck
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.HeaderListener
import io.github.sanketdebnath.engawa.library.ui.LibraryHeader
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.PlaceHeader
import io.github.sanketdebnath.engawa.library.ui.SelectionHeader
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_explore_sources
import io.github.sanketdebnath.engawa.ui.resources.empty_bookmarks_hint
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.no_bookmarks_yet
import org.koitharu.kotatsu.parsers.model.Manga

/** The bottom inset includes the main bar, and the selection bar takes that bar's place. */
private val SelectionBarHeight = 64.dp

interface BookmarksListener : HeaderListener {

	fun onExploreClick()

	fun onCardChange(bookmark: Bookmark?)

	fun onOpenPage(bookmark: Bookmark)

	fun onOpenManga(manga: Manga)

	fun onRemove(bookmarks: List<Bookmark>)

	fun onSavePages(bookmarks: List<Bookmark>)

	fun onSelectionModeChanged(isSelecting: Boolean)
}

/** @param header null in the main section */
@Composable
fun BookmarksScreen(
	content: BookmarksContent,
	place: BookmarkPlace?,
	menu: List<LibraryMenuItem>,
	isGrid: Boolean,
	gridScale: Float,
	header: PlaceHeader?,
	scrollToStart: Flow<Unit>,
	listener: BookmarksListener,
) {
	val groups = (content as? BookmarksContent.Ready)?.groups.orEmpty()
	val bookmarks = (content as? BookmarksContent.Ready)?.bookmarks.orEmpty()
	val latestBookmarks by rememberUpdatedState(bookmarks)
	val pagerState = rememberPagerState { latestBookmarks.size }
	val listState = rememberLazyListState()
	var selection by rememberSaveable { mutableStateOf(emptyList<String>()) }
	val selected = remember(bookmarks, selection) { bookmarks.filter { it.key in selection } }
	val isSelecting = selected.isNotEmpty()
	val showsGrid = isGrid || isSelecting
	LaunchedEffect(isSelecting) { listener.onSelectionModeChanged(isSelecting) }
	LaunchedEffect(scrollToStart) {
		scrollToStart.collect {
			pagerState.animateScrollToPage(0)
			listState.animateScrollToItem(0)
		}
	}
	val current = bookmarks.getOrNull(pagerState.settledPage)
	LaunchedEffect(current, showsGrid) { listener.onCardChange(current.takeUnless { showsGrid }) }
	BackHandler(enabled = isSelecting) { selection = emptyList() }

	val toggle = { bookmark: Bookmark ->
		selection = if (bookmark.key in selection) selection - bookmark.key else selection + bookmark.key
	}
	val bottomInset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
	val topInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
	Surface(
		Modifier
			.fillMaxSize()
			.glassSource(),
		color = MaterialTheme.colorScheme.surface,
	) {
		if (!showsGrid) {
			// Pages are mostly white, so the cover gives the colour
			val shownManga = bookmarks.getOrNull(pagerState.currentPage)?.manga
			CoverBackdrop(
				manga = shownManga,
				coverUrl = shownManga?.coverUrl,
				modifier = Modifier
					.fillMaxWidth()
					.fillMaxHeight(0.8f),
			)
		}
		Column(Modifier.windowInsetsPadding(topInsets)) {
			if (isSelecting) {
				SelectionHeader(
					count = selected.size,
					overflow = emptyList(),
					onClose = { selection = emptyList() },
					onSelectAll = { selection = bookmarks.map { it.key } },
				)
			} else {
				LibraryHeader(stringResource(R.string.bookmarks), menu, isGrid, listener, place = header)
			}
			val bottomPadding = Modifier.padding(bottom = bottomInset)
			when (content) {
				BookmarksContent.Loading -> LoadingMark(bottomPadding.fillMaxSize())

				BookmarksContent.Empty -> EmptyDeck(
					state = EmptyState(
						icon = Res.drawable.ic_bookmark,
						textPrimary = Res.string.no_bookmarks_yet,
						textSecondary = Res.string.empty_bookmarks_hint,
						action = Res.string.deck_explore_sources,
					),
					firstCoverAction = null,
					onAction = listener::onExploreClick,
					modifier = bottomPadding,
				)

				is BookmarksContent.Failed -> FailedDeck(content.state, onRetry = {}, modifier = bottomPadding)

				is BookmarksContent.Ready -> if (showsGrid) {
					BookmarksGrid(
						groups = groups,
						listState = listState,
						gridScale = gridScale,
						selectedKeys = selection.toSet(),
						contentPadding = PaddingValues(
							start = 16.dp,
							end = 16.dp,
							top = 4.dp,
							bottom = bottomInset + 16.dp +
								if (isSelecting && header != null) SelectionBarHeight else 0.dp,
						),
						onPageClick = { if (isSelecting) toggle(it) else listener.onOpenPage(it) },
						onPageLongClick = toggle,
						onMangaClick = listener::onOpenManga,
					)
				} else {
					BookmarksDeck(
						bookmarks = bookmarks,
						latestBookmarks = { latestBookmarks },
						pagerState = pagerState,
						place = place,
						onLongClick = toggle,
						listener = listener,
						modifier = bottomPadding,
					)
				}
			}
		}
	}
	if (isSelecting) {
		SelectedPagesBar(
			bottomPadding = if (header == null) {
				(bottomInset - SelectionBarHeight).coerceAtLeast(12.dp)
			} else {
				bottomInset + 12.dp
			},
			onSave = {
				listener.onSavePages(selected)
				selection = emptyList()
			},
			onRemove = {
				listener.onRemove(selected)
				selection = emptyList()
			},
		)
	}
}

@Composable
private fun SelectedPagesBar(bottomPadding: Dp, onSave: () -> Unit, onRemove: () -> Unit) {
	Box(
		modifier = Modifier
			.fillMaxSize()
			.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
			.padding(horizontal = 24.dp)
			.padding(bottom = bottomPadding),
		contentAlignment = Alignment.BottomCenter,
	) {
		GlassSurface(shape = CircleShape) {
			Row(
				modifier = Modifier
					.height(SelectionBarHeight)
					.padding(horizontal = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(24.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				HeaderButton(R.drawable.ic_save, stringResource(R.string.save), onClick = onSave)
				HeaderButton(R.drawable.ic_delete, stringResource(R.string.remove), onClick = onRemove)
			}
		}
	}
}
