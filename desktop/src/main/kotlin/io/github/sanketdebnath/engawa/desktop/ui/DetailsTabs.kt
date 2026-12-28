package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.desktop.DetailsTab
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.like_this_one
import io.github.sanketdebnath.engawa.desktop.resources.read_from_here
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.details.ui.ChapterMarks
import io.github.sanketdebnath.engawa.details.ui.DetailsState
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.pager.EmptyMangaReason
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbLines
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbRows
import io.github.sanketdebnath.engawa.details.ui.toChapterGroups
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.bookmark_remove
import io.github.sanketdebnath.engawa.ui.resources.browse_shares
import io.github.sanketdebnath.engawa.ui.resources.browse_shares_two
import io.github.sanketdebnath.engawa.ui.resources.chapters_load_failed
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.details_all_read
import io.github.sanketdebnath.engawa.ui.resources.details_find_chapter_hint
import io.github.sanketdebnath.engawa.ui.resources.details_find_nothing
import io.github.sanketdebnath.engawa.ui.resources.details_read_incognito
import io.github.sanketdebnath.engawa.ui.resources.details_to_read
import io.github.sanketdebnath.engawa.ui.resources.ic_current_chapter
import io.github.sanketdebnath.engawa.ui.resources.ic_incognito
import io.github.sanketdebnath.engawa.ui.resources.loading_
import io.github.sanketdebnath.engawa.ui.resources.manga_restricted_description
import io.github.sanketdebnath.engawa.ui.resources.mark_as_current
import io.github.sanketdebnath.engawa.ui.resources.no_chapters_in_manga
import io.github.sanketdebnath.engawa.ui.resources.show_all
import kotlinx.coroutines.flow.onStart
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

private const val PAGE_RATIO = 0.7f
private const val RELATED_SHOWN = 4

private val ThumbWidth = 134.dp
private val ThumbGap = 12.dp
private val RelatedGap = 16.dp
private val RelatedWidth = 160.dp

private val EmptyMangaReason.text: StringResource
	get() = when (this) {
		EmptyMangaReason.NO_CHAPTERS -> Res.string.no_chapters_in_manga
		EmptyMangaReason.LOADING_ERROR -> Res.string.chapters_load_failed
		EmptyMangaReason.RESTRICTED -> Res.string.manga_restricted_description
	}

/**
 * Items of a list, because the header above the tabs scrolls with them.
 *
 * @param width what the items have for themselves
 */
@Composable
fun detailsTab(
	page: Page.Details,
	details: DetailsState,
	model: DetailsViewModel,
	library: Library,
	sources: Sources,
	state: WindowState,
	width: Dp,
): LazyListScope.() -> Unit = when (page.tab) {
	DetailsTab.CHAPTERS -> chaptersTab(page, details, model, state)
	DetailsTab.PAGES -> pagesTab(page, details, model, library, sources, state, width)
	DetailsTab.BOOKMARKS -> bookmarksTab(page, details, model, library, sources, state, width)
	DetailsTab.RELATED -> relatedTab(details, state, width)
}

@Composable
private fun chaptersTab(
	page: Page.Details,
	details: DetailsState,
	model: DetailsViewModel,
	state: WindowState,
): LazyListScope.() -> Unit {
	val isSearching = !page.chapterQuery.isNullOrBlank()
	val groups = remember(details.chapters, details.isFinished) { details.chapters.toChapterGroups(details.isFinished) }
	val shown = if (isSearching) details.chapters else groups.shown(page.isReadShown, details.isReversed)
	return {
		item(key = "chapters_header") {
			if (page.chapterQuery != null) {
				ChapterSearch(page, state)
			} else if (details.chapters.isNotEmpty()) {
				val count = groups.unread.size
				TabTitle(
					if (count == 0) {
						stringResource(Res.string.details_all_read)
					} else {
						pluralStringResource(Res.plurals.details_to_read, count, count)
					},
				)
			}
		}
		itemsIndexed(shown, key = { _, item -> "chapter ${item.chapter.id}" }) { index, item ->
			val isInProgress = item.isCurrent && !details.isFinished
			ContextMenu({ chapterEntries(item, details, model, state) }) {
				Box(Modifier.padding(bottom = 3.dp)) {
					ChapterRow(
						chapter = item.chapter,
						page = if (isInProgress) details.history.history?.page else null,
						index = index,
						count = shown.size,
						marks = { ChapterMarks(item) },
						isRead = !item.isUnread || details.isFinished,
					) { details.readerAt(item.chapter.id)?.let(state::read) }
				}
			}
		}
		if (shown.isEmpty()) {
			item(key = "chapters_empty") {
				val reason = details.emptyReason
				val text = when {
					isSearching -> Res.string.details_find_nothing
					reason != null -> reason.text
					details.isLoading -> Res.string.loading_
					else -> Res.string.no_chapters_in_manga
				}
				TabMessage(
					stringResource(text),
					onRetry = model::reload.takeIf { !isSearching && reason == EmptyMangaReason.LOADING_ERROR },
				)
			}
		}
	}
}

@Composable
private fun chapterEntries(
	item: ChapterListItem,
	details: DetailsState,
	model: DetailsViewModel,
	state: WindowState,
): List<MenuEntry> {
	val id = item.chapter.id
	return listOfNotNull(
		MenuEntry(stringResource(DesktopRes.string.read_from_here), Icons.Play) {
			details.readerAt(id)?.let(state::read)
		},
		MenuEntry(stringResource(Res.string.details_read_incognito), vectorResource(Res.drawable.ic_incognito)) {
			details.readerAt(id, isIncognito = true)?.let(state::read)
		}.takeUnless { details.history.isIncognitoMode },
		MenuEntry(
			stringResource(Res.string.mark_as_current),
			vectorResource(Res.drawable.ic_current_chapter),
			startsGroup = true,
		) { model.markChapterAsCurrent(id) }.takeUnless { item.isCurrent },
	)
}

/** Has the keyboard as soon as it opens. */
@Composable
private fun ChapterSearch(page: Page.Details, state: WindowState) {
	val requests = remember(state) { state.searchRequests.onStart { emit(Unit) } }
	SearchField(
		query = page.chapterQuery.orEmpty(),
		placeholder = stringResource(Res.string.details_find_chapter_hint),
		requests = requests,
		onQueryChange = { page.chapterQuery = it },
		onFocusChange = {},
		modifier = Modifier.padding(bottom = 12.dp).widthIn(max = 420.dp).fillMaxWidth(),
	)
}

@Composable
private fun pagesTab(
	page: Page.Details,
	details: DetailsState,
	model: DetailsViewModel,
	library: Library,
	sources: Sources,
	state: WindowState,
	width: Dp,
): LazyListScope.() -> Unit {
	val pages = page.models.viewModel("pages") { library.pagesViewModel() }
	LaunchedEffect(model, pages) { model.pagesState.collect(pages::updateState) }
	val content by pages.thumbnails.collectAsState()
	val scale by pages.gridScale.collectAsState()
	val isLoading by pages.isLoading.collectAsState()
	val isLoadingAfter by pages.isLoadingDown.collectAsState()
	val isInitFinished by pages.isInitFinished.collectAsState()
	val rows = remember(content) { content.toThumbRows() }
	val reason = details.emptyReason
	return {
		if (rows.isEmpty()) {
			item(key = "pages_empty") {
				val text = when {
					reason != null -> reason.text
					isLoading || !isInitFinished -> Res.string.loading_
					else -> Res.string.deck_load_failed
				}
				TabMessage(stringResource(text))
			}
		} else {
			thumbLines(rows, columnsIn(width, ThumbWidth * scale, ThumbGap), details, sources, state)
			// A new last page is a new item, so each chapter asks for the next one once it is scrolled to
			item(key = "pages_end ${rows.last().key}") {
				LaunchedEffect(Unit) { pages.loadNextChapter() }
				if (isLoadingAfter) TabMessage(stringResource(Res.string.loading_))
			}
		}
	}
}

@Composable
private fun bookmarksTab(
	page: Page.Details,
	details: DetailsState,
	model: DetailsViewModel,
	library: Library,
	sources: Sources,
	state: WindowState,
	width: Dp,
): LazyListScope.() -> Unit {
	val bookmarks = page.models.viewModel("bookmarks") { library.bookmarksOfMangaViewModel() }
	LaunchedEffect(model, bookmarks) { model.mangaDetails.collect(bookmarks) }
	val content by bookmarks.content.collectAsState()
	val scale by bookmarks.gridScale.collectAsState()
	val rows = remember(content) { content.toThumbRows() }
	val empty = content.firstNotNullOfOrNull { it as? EmptyState }
	return {
		if (rows.isEmpty()) {
			item(key = "bookmarks_empty") {
				TabMessage(
					if (empty == null) {
						stringResource(details.emptyReason?.text ?: Res.string.loading_)
					} else {
						listOfNotNull(empty.textPrimary, empty.textSecondary).map { stringResource(it) }.joinToString("\n")
					},
				)
			}
		} else {
			val columns = columnsIn(width, ThumbWidth * scale, ThumbGap)
			thumbLines(rows, columns, details, sources, state) { bookmarks.removeBookmarks(setOf(it.bookmark.pageId)) }
		}
	}
}

/** @param onRemove null for pages, which have no menu */
private fun LazyListScope.thumbLines(
	rows: List<ThumbRow>,
	columns: Int,
	details: DetailsState,
	sources: Sources,
	state: WindowState,
	onRemove: ((ThumbRow.Mark) -> Unit)? = null,
) = items(rows.toThumbLines(columns), key = { it.first().key }) { line ->
	val first = line.first()
	if (first is ThumbRow.Header) {
		TabTitle(first.header.text())
		return@items
	}
	Row(Modifier.padding(bottom = ThumbGap), Arrangement.spacedBy(ThumbGap)) {
		val tile = Modifier.fillMaxWidth().aspectRatio(PAGE_RATIO)
		for (row in line) {
			Box(Modifier.weight(1f)) {
				when (row) {
					is ThumbRow.Header -> Unit
					is ThumbRow.Page -> {
						val shown = row.thumbnail.page
						val open = { details.readerAt(shown.chapterId, shown.index)?.let(state::read) }
						PageTile(
							shown.toMangaPage(), row.thumbnail.number, row.thumbnail.isCurrent, sources, { open() }, tile,
							Alignment.BottomEnd,
						)
					}

					is ThumbRow.Mark -> {
						val mark = row.bookmark
						// A look at a kept page must not move the place in the history
						val open = { details.readerAt(mark.chapterId, mark.page, isIncognito = true)?.let(state::read) }
						val remove = stringResource(Res.string.bookmark_remove)
						ContextMenu({ listOf(MenuEntry(remove, Icons.Delete) { onRemove?.invoke(row) }) }) {
							PageTile(
								mark.toMangaPage(), mark.page + 1, isCurrent = false, sources, { open() }, tile,
								Alignment.BottomEnd,
							)
						}
					}
				}
			}
		}
		repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
	}
}

@Composable
private fun relatedTab(details: DetailsState, state: WindowState, width: Dp): LazyListScope.() -> Unit {
	val manga = details.details.toManga()
	return {
		item(key = "related") {
			Column {
				Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
					TabTitle(stringResource(DesktopRes.string.like_this_one, manga.source.displayTitle()), Modifier.weight(1f))
					TonalButton(stringResource(Res.string.show_all), icon = null, { state.openPage(Page.Related(manga)) })
				}
				Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(RelatedGap)) {
					val columns = columnsIn(width, RelatedWidth, RelatedGap).coerceAtMost(RELATED_SHOWN)
					val shown = details.related.take(columns)
					for (item in shown) {
						RelatedCover(item, manga, Modifier.weight(1f)) { state.openPage(Page.Details(item.manga)) }
					}
					repeat(columns - shown.size) { Spacer(Modifier.weight(1f)) }
				}
			}
		}
	}
}

@Composable
private fun RelatedCover(item: MangaListModel, seed: Manga, modifier: Modifier, onClick: () -> Unit) = Box(modifier) {
	MangaMenu(item.manga) {
		// Only the cover is round. The same corners below would cut into the text.
		val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
		Column(Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick)) {
			Cover(
				item.toMangaWithOverride(),
				Modifier.fillMaxWidth().aspectRatio(COVER_RATIO).clip(RoundedCornerShape(28.dp)),
			)
			Text(
				item.title,
				Modifier.padding(top = 10.dp),
				style = MaterialTheme.typography.labelMedium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				sharedWith(item.manga, seed).orEmpty(),
				Modifier.padding(top = 2.dp, bottom = 8.dp),
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				style = MaterialTheme.typography.bodySmall,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

/** Why [manga] is said to be like [seed], or what it is about. */
@Composable
fun sharedWith(manga: Manga, seed: Manga): String? {
	val shared = manga.tags.filter { it in seed.tags }.map { it.title }
	return when (shared.size) {
		0 -> manga.genreNames.take(3).joinToString().ifEmpty { null }
		1 -> stringResource(Res.string.browse_shares, shared[0])
		else -> stringResource(Res.string.browse_shares_two, shared[0], shared[1])
	}
}

private fun columnsIn(width: Dp, item: Dp, gap: Dp): Int = ((width + gap) / (item + gap)).toInt().coerceAtLeast(1)

@Composable
private fun TabTitle(text: String, modifier: Modifier = Modifier) = Text(
	text,
	modifier.padding(start = 4.dp, bottom = 12.dp).semantics { heading() },
	style = MaterialTheme.typography.titleSmall,
)

@Composable
private fun TabMessage(text: String, onRetry: (() -> Unit)? = null) = Column(
	Modifier.fillMaxWidth().heightIn(min = 140.dp).padding(16.dp),
	verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
	horizontalAlignment = Alignment.CenterHorizontally,
) {
	Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
	onRetry?.let { TonalButton(stringResource(DesktopRes.string.try_again), icon = null, it) }
}
