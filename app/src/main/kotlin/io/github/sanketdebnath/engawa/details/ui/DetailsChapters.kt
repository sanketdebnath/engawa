package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.details.ui.dialog.SheetSearchField
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.pager.EmptyMangaReason
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.ChapterSheetRow
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.SelectableChapterCell
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.TabHeader
import io.github.sanketdebnath.engawa.details.ui.pager.msgResId
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_current_chapter
import io.github.sanketdebnath.engawa.ui.resources.ic_grid
import io.github.sanketdebnath.engawa.ui.resources.ic_language
import io.github.sanketdebnath.engawa.ui.resources.ic_select_group
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_desc
import io.github.sanketdebnath.engawa.ui.resources.ic_storage

private val MinCellWidth = 72.dp
private val CellGap = 6.dp

/** What the reader chose in the chapter list. A null [query] means that the search field is closed. */
data class ChaptersView(
	val isReadShown: Boolean = false,
	val query: String? = null,
)

/** A grid puts several chapters on one line. A volume header always has a line of its own. */
fun List<ChapterSheetRow>.toLines(columns: Int): List<List<ChapterSheetRow>> {
	val result = ArrayList<List<ChapterSheetRow>>(size)
	var line = ArrayList<ChapterSheetRow>(columns)
	fun closeLine() {
		if (line.isNotEmpty()) {
			result += line
			line = ArrayList(columns)
		}
	}
	for (row in this) {
		when (row) {
			is ChapterSheetRow.Header -> {
				closeLine()
				result += listOf(row)
			}

			is ChapterSheetRow.Chapter -> {
				line += row
				if (line.size == columns) {
					closeLine()
				}
			}
		}
	}
	closeLine()
	return result
}

/** How many grid cells fit on a line of this width. */
fun gridColumns(width: Dp): Int = ((width + CellGap) / (MinCellWidth + CellGap)).toInt().coerceAtLeast(1)

/**
 * @param lines the shown chapters and their volume headers, up to [columns] chapters on a line
 * @param isTablet the pages and bookmarks have tabs of their own, so nothing here has to lead to them
 */
fun LazyListScope.chapterItems(
	state: DetailsState,
	groups: ChapterGroups,
	lines: List<List<ChapterSheetRow>>,
	columns: Int,
	view: ChaptersView,
	onViewChange: (ChaptersView) -> Unit,
	isTablet: Boolean,
	listener: DetailsListener,
) {
	val isSearching = !view.query.isNullOrBlank()
	val closeSearch = {
		onViewChange(view.copy(query = null))
		listener.onChapterSearch("")
	}
	item(key = "chapters_header", contentType = "chapters_header") {
		if (view.query == null) {
			ChaptersHeader(state, groups.unread.size, { onViewChange(view.copy(query = "")) }, isTablet, listener)
		} else {
			ChapterSearch(view.query, { onViewChange(view.copy(query = it)) }, closeSearch)
		}
	}
	items(
		items = lines,
		key = { it.first().key },
		contentType = { it.first() is ChapterSheetRow.Header },
	) { line ->
		val onLongClick = { item: ChapterListItem ->
			// The sheet searches in the same list, so a search left open here would show unfiltered
			closeSearch()
			listener.onChapterLongClick(item)
		}
		when (val first = line.first()) {
			is ChapterSheetRow.Header -> TabHeader(first.header.text())
			is ChapterSheetRow.Chapter -> if (state.isGrid) {
				ChapterGridLine(line, columns, listener::onChapterClick, onLongClick)
			} else {
				ChapterRow(
					item = first.item,
					isFinished = state.isFinished,
					currentPage = state.history.history?.page,
					corners = Corners.column(first.index, first.groupSize, 24.dp),
					onClick = { listener.onChapterClick(first.item) },
					onLongClick = { onLongClick(first.item) },
					modifier = Modifier.padding(bottom = 3.dp),
					isWide = isTablet,
				)
			}
		}
	}
	if (lines.isEmpty()) {
		item(key = "chapters_empty") { EmptyChapters(state, isSearching, listener::onRefresh) }
	} else if (!isSearching && groups.read.isNotEmpty() && groups.unread.isNotEmpty()) {
		item(key = "chapters_read") {
			ReadToggle(view.isReadShown, groups.read.size) {
				onViewChange(view.copy(isReadShown = !view.isReadShown))
			}
		}
	}
}

@Composable
private fun ChapterGridLine(
	line: List<ChapterSheetRow>,
	columns: Int,
	onClick: (ChapterListItem) -> Unit,
	onLongClick: (ChapterListItem) -> Unit,
) {
	Row(
		modifier = Modifier.padding(bottom = CellGap),
		horizontalArrangement = Arrangement.spacedBy(CellGap),
	) {
		for (row in line.filterIsInstance<ChapterSheetRow.Chapter>()) {
			Box(Modifier.weight(1f)) {
				SelectableChapterCell(row.item, false, { onClick(row.item) }, { onLongClick(row.item) })
			}
		}
		repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
	}
}

@Composable
private fun ChaptersHeader(
	state: DetailsState,
	unreadCount: Int,
	onSearchClick: () -> Unit,
	isTablet: Boolean,
	listener: DetailsListener,
) {
	var isMenuOpen by remember { mutableStateOf(false) }
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(start = 4.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = when {
				state.chapters.isEmpty() -> stringResource(R.string.chapters)
				unreadCount == 0 -> stringResource(R.string.details_all_read)
				else -> pluralStringResource(R.plurals.details_to_read, unreadCount, unreadCount)
			},
			modifier = Modifier
				.weight(1f)
				.semantics { heading() },
			style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
		)
		HeaderButton(R.drawable.ic_search, stringResource(R.string.details_find_chapter), onClick = onSearchClick)
		if (!isTablet) {
			HeaderButton(
				icon = R.drawable.ic_images,
				label = stringResource(R.string.details_pages_and_bookmarks),
				onClick = listener::onPagesClick,
			)
		}
		Box {
			HeaderButton(
				icon = R.drawable.ic_tune,
				label = stringResource(R.string.details_chapter_options),
				isActive = state.isDownloadedOnly,
			) { isMenuOpen = true }
			LibraryMenu(chapterMenu(state, listener), isMenuOpen) { isMenuOpen = false }
		}
	}
}

@Composable
private fun chapterMenu(state: DetailsState, listener: DetailsListener): List<LibraryMenuItem> {
	val branches = if (state.branches.size > 1) {
		state.branches.map { branch ->
			LibraryMenuItem(
				title = stringResource(
					R.string.details_translation_count,
					branch.name ?: stringResource(R.string.system_default),
					branch.count,
				),
				icon = if (branch.isCurrent) Res.drawable.ic_current_chapter else Res.drawable.ic_language,
				isSelected = branch.isSelected,
			) { listener.onBranchClick(branch) }
		}
	} else {
		emptyList()
	}
	return branches + listOfNotNull(
		LibraryMenuItem(
			title = stringResource(R.string.details_newest_first),
			icon = Res.drawable.ic_sort_desc,
			isSelected = state.isReversed,
		) { listener.onReversedChange(!state.isReversed) },
		LibraryMenuItem(
			title = stringResource(R.string.chapters_grid_view),
			icon = Res.drawable.ic_grid,
			isSelected = state.isGrid,
		) { listener.onGridChange(!state.isGrid) },
		LibraryMenuItem(
			title = stringResource(R.string.details_on_device_only),
			icon = Res.drawable.ic_storage,
			isSelected = state.isDownloadedOnly,
		) { listener.onDownloadedOnlyChange(!state.isDownloadedOnly) }.takeIf { state.details.local != null },
		LibraryMenuItem(stringResource(R.string.details_select_chapters), Res.drawable.ic_select_group) {
			listener.onSelectChaptersClick()
		},
	)
}

@Composable
private fun ChapterSearch(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
	val focusRequester = remember { FocusRequester() }
	LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
	SheetSearchField(
		query = query,
		hint = stringResource(R.string.details_find_chapter_hint),
		clearLabel = stringResource(R.string.close),
		onQueryChange = onQueryChange,
		onClear = onClose,
		modifier = Modifier
			.padding(bottom = 8.dp)
			.focusRequester(focusRequester),
	)
}

@Composable
private fun EmptyChapters(state: DetailsState, isSearching: Boolean, onRetry: () -> Unit) {
	val message = when {
		isSearching -> stringResource(R.string.details_find_nothing)
		state.emptyReason != null -> stringResource(state.emptyReason.msgResId)
		state.isLoading -> null
		else -> stringResource(R.string.deck_no_chapters)
	}
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 140.dp)
			.padding(16.dp),
		contentAlignment = Alignment.Center,
	) {
		if (message == null) {
			LoadingMark()
		} else {
			Column(
				verticalArrangement = Arrangement.spacedBy(14.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
			) {
				Text(message, style = MaterialTheme.typography.bodyLarge)
				if (!isSearching && state.emptyReason == EmptyMangaReason.LOADING_ERROR) {
					TonalButton(stringResource(R.string.try_again), onRetry)
				}
			}
		}
	}
}

@Composable
private fun ReadToggle(isReadShown: Boolean, count: Int, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(26.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		modifier = Modifier
			.padding(top = 4.dp)
			.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 52.dp)
				.padding(horizontal = 18.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Text(
				text = pluralStringResource(
					if (isReadShown) R.plurals.deck_hide_read else R.plurals.deck_show_read,
					count,
					count,
				),
				modifier = Modifier.weight(1f),
				style = MaterialTheme.typography.labelLarge,
			)
			Icon(
				painter = painterResource(if (isReadShown) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
				contentDescription = null,
			)
		}
	}
}
