package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.details.ui.pager.bookmarks.BookmarksViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.TabHeader
import io.github.sanketdebnath.engawa.details.ui.pager.msgResId
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PagesViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.pages.Thumb
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbRows
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import org.jetbrains.compose.resources.stringResource

private val ThumbWidth = 150.dp
private val ThumbGap = 12.dp

/**
 * Where the page gets pages and bookmarks from. They are only loaded once their tab is open.
 *
 * @param firstTab what the reader chose in the settings, or the tab used last
 */
class DetailsThumbs(
	val arePagesEnabled: Boolean,
	val firstTab: DetailsTab,
	val onTabClick: (DetailsTab) -> Unit,
	val contentOf: @Composable (DetailsTab) -> ThumbContent,
)

/**
 * @param message shown in place of an empty list. Null while it is loading.
 * @param onReachEnd asks for what comes after the last row
 */
class ThumbContent(
	val rows: List<ThumbRow>,
	val scale: Float,
	val message: String?,
	val isLoadingAfter: Boolean = false,
	val onReachEnd: () -> Unit = {},
)

@Composable
internal fun collectPages(viewModel: DetailsViewModel, pagesViewModel: PagesViewModel): ThumbContent {
	// Pages come from the network, so they are loaded only when someone wants to see them
	LaunchedEffect(viewModel, pagesViewModel) { viewModel.pagesState.collect(pagesViewModel::updateState) }
	val content by pagesViewModel.thumbnails.collectAsStateWithLifecycle()
	val scale by pagesViewModel.gridScale.collectAsStateWithLifecycle()
	val isLoading by pagesViewModel.isLoading.collectAsStateWithLifecycle()
	val isLoadingAfter by pagesViewModel.isLoadingDown.collectAsStateWithLifecycle()
	val isInitFinished by pagesViewModel.isInitFinished.collectAsStateWithLifecycle()
	val emptyReason by viewModel.emptyReason.collectAsStateWithLifecycle()
	val reason = emptyReason
	return ThumbContent(
		rows = remember(content, reason) { if (reason == null) content.toThumbRows() else emptyList() },
		scale = scale,
		message = when {
			reason != null -> stringResource(reason.msgResId)
			isLoading || !isInitFinished -> null
			else -> stringResource(R.string.deck_load_failed)
		},
		isLoadingAfter = isLoadingAfter,
		onReachEnd = pagesViewModel::loadNextChapter,
	)
}

@Composable
internal fun collectBookmarks(viewModel: DetailsViewModel, bookmarksViewModel: BookmarksViewModel): ThumbContent {
	LaunchedEffect(viewModel, bookmarksViewModel) { viewModel.mangaDetails.collect(bookmarksViewModel) }
	val content by bookmarksViewModel.content.collectAsStateWithLifecycle()
	val scale by bookmarksViewModel.gridScale.collectAsStateWithLifecycle()
	val emptyReason by viewModel.emptyReason.collectAsStateWithLifecycle()
	val empty = content.firstNotNullOfOrNull { it as? EmptyState }
	return ThumbContent(
		rows = remember(content) { content.toThumbRows() },
		scale = scale,
		message = if (empty != null) {
			listOfNotNull(empty.textPrimary, empty.textSecondary).map { stringResource(it) }.joinToString("\n")
		} else {
			emptyReason?.let { stringResource(it.msgResId) }
		},
	)
}

/** Rows of a list, because the page around them scrolls. Selecting and saving stay in the sheet. */
internal fun LazyListScope.thumbItems(
	content: ThumbContent,
	width: Dp,
	listener: DetailsListener,
	onSelect: () -> Unit,
) {
	if (content.rows.isEmpty()) {
		item(key = "thumbs_empty") {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(min = 200.dp),
				contentAlignment = Alignment.Center,
			) {
				if (content.message == null) {
					LoadingMark()
				} else {
					Text(content.message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
				}
			}
		}
		return
	}
	item(key = "thumbs_select") {
		TonalButton(stringResource(R.string.details_select_pages), onSelect, icon = R.drawable.ic_select_group)
	}
	val columns = ((width + ThumbGap) / (ThumbWidth * content.scale + ThumbGap)).toInt().coerceAtLeast(1)
	items(content.rows.toThumbLines(columns), key = { it.first().key }) { line ->
		val first = line.first()
		if (first is ThumbRow.Header) {
			TabHeader(first.header.text())
		} else {
			Row(Modifier.padding(bottom = ThumbGap), horizontalArrangement = Arrangement.spacedBy(ThumbGap)) {
				for (row in line) {
					Box(Modifier.weight(1f)) {
						Thumb(
							row = row,
							isSelected = false,
							cornerRadius = 22.dp,
							onClick = { listener.onThumbClick(row) },
							onLongClick = onSelect,
						)
					}
				}
				repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
			}
		}
	}
	// A new last page is a new item, so each chapter asks for the next one once it is scrolled to
	item(key = "thumbs_end_${content.rows.last().key}") {
		LaunchedEffect(Unit) { content.onReachEnd() }
		if (content.isLoadingAfter) {
			LoadingMark(
				Modifier
					.fillMaxWidth()
					.heightIn(min = 64.dp),
			)
		}
	}
}

/** A header always has a line of its own. */
internal fun List<ThumbRow>.toThumbLines(columns: Int): List<List<ThumbRow>> {
	val lines = ArrayList<MutableList<ThumbRow>>()
	for (row in this) {
		val last = lines.lastOrNull()
		if (row is ThumbRow.Header || last == null || last.first() is ThumbRow.Header || last.size == columns) {
			lines += mutableListOf(row)
		} else {
			last += row
		}
	}
	return lines
}
