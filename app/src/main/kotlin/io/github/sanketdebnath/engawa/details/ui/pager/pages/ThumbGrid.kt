package io.github.sanketdebnath.engawa.details.ui.pager.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.ui.compose.sheetScroll
import io.github.sanketdebnath.engawa.core.util.ext.bookmarkExtra
import io.github.sanketdebnath.engawa.core.util.ext.decodeRegion
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.TabHeader
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.TabMessage
import io.github.sanketdebnath.engawa.library.ui.LoadingMark

private const val EDGE_ITEMS = 3
private val MinCellWidth = 104.dp

/**
 * Pages or bookmarks, grouped by chapter.
 *
 * @param message shown in place of an empty list. Null while it is loading.
 * @param onReachStart asks for what comes before the first row, [onReachEnd] for what comes after the last one
 */
@Composable
fun ThumbGrid(
	rows: List<ThumbRow>,
	scale: Float,
	selectedIds: Set<Long>,
	message: String?,
	onClick: (ThumbRow) -> Unit,
	onLongClick: (ThumbRow) -> Unit,
	modifier: Modifier = Modifier,
	isLoadingBefore: Boolean = false,
	isLoadingAfter: Boolean = false,
	onReachStart: () -> Unit = {},
	onReachEnd: () -> Unit = {},
	gridState: LazyGridState = rememberLazyGridState(),
	cornerRadius: Dp = 20.dp,
	gap: Dp = 10.dp,
) {
	if (rows.isEmpty()) {
		TabMessage(message, modifier)
		return
	}
	PlaceAndLoadMore(gridState, rows, onReachStart, onReachEnd)
	Box(modifier.fillMaxSize()) {
		LazyVerticalGrid(
			columns = GridCells.Adaptive(MinCellWidth * scale),
			modifier = Modifier
				.fillMaxSize()
				.sheetScroll(),
			state = gridState,
			horizontalArrangement = Arrangement.spacedBy(gap),
			verticalArrangement = Arrangement.spacedBy(gap),
		) {
			items(
				items = rows,
				key = { it.key },
				span = { if (it is ThumbRow.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
				contentType = { it is ThumbRow.Header },
			) { row ->
				if (row is ThumbRow.Header) {
					TabHeader(row.header.getText(LocalContext.current))
				} else {
					Thumb(
						row = row,
						isSelected = row.pageId?.let { it in selectedIds } == true,
						cornerRadius = cornerRadius,
						onClick = { onClick(row) },
						onLongClick = { onLongClick(row) },
					)
				}
			}
		}
		val context = LocalContext.current
		FastScroller(gridState) { index, _ ->
			val header = rows.take(index + 1).lastOrNull { it is ThumbRow.Header } as? ThumbRow.Header
			header?.header?.getText(context)?.toString()
		}
		// They lie over the grid, because a row of their own would move the pages under the finger
		if (isLoadingBefore) {
			LoadingMark(Modifier.align(Alignment.TopCenter))
		}
		if (isLoadingAfter) {
			LoadingMark(Modifier.align(Alignment.BottomCenter))
		}
	}
}

@Composable
private fun PlaceAndLoadMore(
	gridState: LazyGridState,
	rows: List<ThumbRow>,
	onReachStart: () -> Unit,
	onReachEnd: () -> Unit,
) {
	var isPlaced by rememberSaveable { mutableStateOf(false) }
	val loadBefore by rememberUpdatedState(onReachStart)
	val loadAfter by rememberUpdatedState(onReachEnd)
	LaunchedEffect(gridState) {
		// First go to the current page. The top of the grid would otherwise ask for the chapter before it at once.
		if (!isPlaced) {
			isPlaced = true
			val current = rows.indexOfFirst { it is ThumbRow.Page && it.thumbnail.isCurrent }
			if (current > EDGE_ITEMS) {
				gridState.scrollToItem(current)
			}
		}
		snapshotFlow {
			val visible = gridState.layoutInfo.visibleItemsInfo
			Triple(visible.firstOrNull()?.index, visible.lastOrNull()?.index, gridState.layoutInfo.totalItemsCount)
		}.collect { (first, last, total) ->
			if (first != null && first <= EDGE_ITEMS) {
				loadBefore()
			}
			if (last != null && last >= total - 1 - EDGE_ITEMS) {
				loadAfter()
			}
		}
	}
}

@Composable
internal fun Thumb(
	row: ThumbRow,
	isSelected: Boolean,
	cornerRadius: Dp,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	// Selected items get rounder
	val shape = RoundedCornerShape(if (isSelected) cornerRadius + 8.dp else cornerRadius)
	val isMarked = isSelected || (row is ThumbRow.Page && row.thumbnail.isCurrent)
	val label = row.label()
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.aspectRatio(13f / 18f)
			.clip(shape)
			.background(colors.surfaceContainerHigh)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(R.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics {
				contentDescription = label
				selected = isSelected
			},
	) {
		AsyncImage(
			model = rememberThumbRequest(row),
			contentDescription = null,
			imageLoader = LocalCoverLoader.current,
			modifier = Modifier
				.fillMaxSize()
				.then(if (isMarked) Modifier.border(4.dp, colors.onSurface, shape) else Modifier),
			contentScale = ContentScale.Crop,
		)
		Surface(
			modifier = Modifier
				.align(Alignment.BottomEnd)
				.padding(8.dp)
				.clearAndSetSemantics { },
			shape = CircleShape,
			color = if (isMarked) colors.onSurface else colors.surface,
			contentColor = if (isMarked) colors.surface else colors.onSurface,
		) {
			Box(
				modifier = Modifier
					.height(26.dp)
					.padding(horizontal = 8.dp),
				contentAlignment = Alignment.Center,
			) {
				if (isSelected) {
					Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(18.dp))
				} else {
					Text(row.badge(), style = MaterialTheme.typography.labelMedium)
				}
			}
		}
	}
}

@Composable
private fun rememberThumbRequest(row: ThumbRow): ImageRequest {
	val context = LocalContext.current
	return remember(row.key, context) {
		val builder = ImageRequest.Builder(context).crossfade(true)
		when (row) {
			is ThumbRow.Header -> builder
			is ThumbRow.Page -> builder
				.data(row.thumbnail.page.toMangaPage())
				.mangaSourceExtra(row.thumbnail.page.source)

			is ThumbRow.Mark -> builder
				.data(row.bookmark.toMangaPage())
				.decodeRegion(row.bookmark.scroll)
				.bookmarkExtra(row.bookmark)
		}.build()
	}
}

@Composable
private fun ThumbRow.badge(): String = when (this) {
	is ThumbRow.Header -> ""
	is ThumbRow.Page -> thumbnail.number.toString()
	is ThumbRow.Mark -> (bookmark.page + 1).toString()
}

@Composable
private fun ThumbRow.label(): String = when (this) {
	is ThumbRow.Header -> ""
	is ThumbRow.Page -> stringResource(R.string.deck_page, thumbnail.number)
	is ThumbRow.Mark -> stringResource(R.string.deck_page, bookmark.page + 1)
}
