package io.github.sanketdebnath.engawa.details.ui.pager.chapters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.sheetScroll
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark

private val MinCellWidth = 72.dp

/** @param message shown in place of an empty list. Null while the chapters are loading. */
@Composable
fun ChaptersTab(
	rows: List<ChapterSheetRow>,
	isGrid: Boolean,
	selectedIds: Set<Long>,
	message: String?,
	onClick: (ChapterListItem) -> Unit,
	onLongClick: (ChapterListItem) -> Unit,
	modifier: Modifier = Modifier,
	gridState: LazyGridState = rememberLazyGridState(),
) {
	if (rows.isEmpty()) {
		TabMessage(message, modifier)
		return
	}
	var isPlaced by rememberSaveable { mutableStateOf(false) }
	LaunchedEffect(gridState) {
		if (!isPlaced) {
			isPlaced = true
			// A chapter that was held down to get here matters more than the current one
			val target = rows.indexOfFirst { it is ChapterSheetRow.Chapter && it.item.chapter.id in selectedIds }
				.takeIf { it >= 0 }
				?: rows.indexOfFirst { it is ChapterSheetRow.Chapter && it.item.isCurrent }
			// One row of what was read before stays in view
			gridState.scrollToItem((target - 1).coerceAtLeast(0))
		}
	}
	Box(modifier.fillMaxSize()) {
		LazyVerticalGrid(
			columns = if (isGrid) GridCells.Adaptive(MinCellWidth) else GridCells.Fixed(1),
			modifier = Modifier
				.fillMaxSize()
				.sheetScroll(),
			state = gridState,
			horizontalArrangement = Arrangement.spacedBy(if (isGrid) 6.dp else 0.dp),
			verticalArrangement = Arrangement.spacedBy(if (isGrid) 6.dp else 3.dp),
		) {
			items(
				items = rows,
				key = { it.key },
				span = { row ->
					when (row) {
						is ChapterSheetRow.Header -> GridItemSpan(maxLineSpan)
						is ChapterSheetRow.Chapter -> GridItemSpan(1)
					}
				},
				contentType = { it is ChapterSheetRow.Chapter },
			) { row ->
				when (row) {
					is ChapterSheetRow.Header -> TabHeader(row.header.getText(LocalContext.current))
					is ChapterSheetRow.Chapter -> {
						val item = row.item
						val isSelected = item.chapter.id in selectedIds
						if (isGrid) {
							SelectableChapterCell(item, isSelected, { onClick(item) }, { onLongClick(item) })
						} else {
							SelectableChapterRow(row, isSelected, { onClick(item) }, { onLongClick(item) })
						}
					}
				}
			}
		}
		val context = LocalContext.current
		FastScroller(gridState) { index, _ ->
			// Chapter numbers start again in each volume, so with volumes their name says more
			val volume = rows.take(index + 1).lastOrNull { it is ChapterSheetRow.Header } as? ChapterSheetRow.Header
			volume?.header?.getText(context)?.toString()
				?: (rows.getOrNull(index) as? ChapterSheetRow.Chapter)?.item?.chapter?.numberString()
		}
	}
}

@Composable
fun TabHeader(text: CharSequence?) {
	Text(
		text = text?.toString().orEmpty(),
		modifier = Modifier
			.padding(start = 2.dp, top = 12.dp, bottom = 4.dp)
			.semantics { heading() },
		style = MaterialTheme.typography.titleSmall,
	)
}

@Composable
fun TabMessage(message: String?, modifier: Modifier = Modifier) {
	if (message == null) {
		LoadingMark(modifier.fillMaxSize())
		return
	}
	Box(
		modifier = modifier
			.fillMaxSize()
			.padding(24.dp),
		contentAlignment = Alignment.Center,
	) {
		Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
	}
}
