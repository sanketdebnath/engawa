package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.library.ui.DeckCardViewModel
import io.github.sanketdebnath.engawa.library.ui.positionText
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_new_count
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/** With this many manga left to look at, a website is asked for more. */
const val LOAD_AHEAD = 8

private val TileCorner = 24.dp
private val TileShape = RoundedCornerShape(TileCorner)

/** Between a cover and the ring that marks it as chosen. */
private val RingGap = 4.dp
private val RingWidth = 3.dp

/**
 * @param rows manga, and headers if they are grouped
 * @param topRoom what the header takes besides its first row
 * @param cards knows how far the reader is
 */
@Composable
fun CoverGrid(
	rows: List<ListModel>,
	current: MangaListModel,
	topRoom: Dp,
	cards: DeckCardViewModel,
	onNearEnd: () -> Unit,
	onClick: (MangaListModel) -> Unit,
) {
	val grid = rememberLazyGridState(
		rows.indexOf(current).let { if (rows.getOrNull(it - 1) is ListHeader) it - 1 else it }.coerceAtLeast(0),
	)
	LaunchedEffect(grid, rows.size) {
		snapshotFlow { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
			.filter { it >= rows.size - LOAD_AHEAD }
			.collect { onNearEnd() }
	}
	LazyVerticalGrid(
		columns = GridCells.Adaptive(170.dp),
		modifier = Modifier.fillMaxSize().padding(top = 112.dp + topRoom),
		state = grid,
		contentPadding = PaddingValues(start = 28.dp, top = 16.dp, end = 28.dp, bottom = 28.dp),
		horizontalArrangement = Arrangement.spacedBy(20.dp),
		verticalArrangement = Arrangement.spacedBy(24.dp),
	) {
		itemsIndexed(
			items = rows,
			key = { index, row -> if (row is MangaListModel) row.id else "header $index" },
			span = { _, row -> GridItemSpan(if (row is MangaListModel) 1 else maxLineSpan) },
			contentType = { _, row -> row is MangaListModel },
		) { _, row ->
			when (row) {
				is MangaListModel -> MangaMenu(row.manga) {
					Tile(row, isCurrent = row.id == current.id, cards) { onClick(row) }
				}

				is ListHeader -> Text(
					row.text(),
					Modifier.semantics { heading() },
					style = MaterialTheme.typography.titleMedium,
				)
			}
		}
	}
}

@Composable
private fun Tile(item: MangaListModel, isCurrent: Boolean, cards: DeckCardViewModel, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val interactions = remember { MutableInteractionSource() }
	// Wrapped, because null already means that the manga was never opened
	val progress by remember(cards, item.id) { cards.observeProgress(item.manga).map { listOf(it) } }.collectAsState(null)
	Column(
		Modifier
			// The ripple belongs to the cover only, while the title can be clicked too
			.clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
			.semantics { selected = isCurrent },
	) {
		Box(if (isCurrent) Modifier.chosenRing(colors.onSurface, TileCorner) else Modifier) {
			Cover(
				item.toMangaWithOverride(),
				Modifier.fillMaxWidth().aspectRatio(COVER_RATIO).clip(TileShape).indication(interactions, ripple()),
				hasTitle = false,
			)
			if (item.counter > 0) {
				Text(
					stringResource(Res.string.deck_new_count, item.counter),
					modifier = Modifier
						.align(Alignment.TopEnd)
						.offset(x = (-10).dp, y = 10.dp)
						.background(colors.onSurface, CircleShape)
						.padding(horizontal = 10.dp, vertical = 4.dp),
					color = colors.surface,
					style = MaterialTheme.typography.labelSmall,
				)
			}
		}
		Text(
			item.title,
			modifier = Modifier.padding(top = 10.dp),
			style = MaterialTheme.typography.labelLarge,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
		Text(
			progress?.let { positionText(item, it.single()) }.orEmpty(),
			modifier = Modifier.padding(top = 2.dp),
			color = colors.onSurfaceVariant,
			style = MaterialTheme.typography.bodyMedium,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

/** A line around the cover that leaves the ground visible in between. */
fun Modifier.chosenRing(color: Color, corner: Dp) = drawBehind {
	val outset = (RingGap + RingWidth / 2).toPx()
	drawRoundRect(
		color,
		topLeft = Offset(-outset, -outset),
		size = Size(size.width + 2 * outset, size.height + 2 * outset),
		cornerRadius = CornerRadius(corner.toPx() + outset),
		style = Stroke(RingWidth.toPx()),
	)
}
