package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.LibraryManga
import kotlinx.coroutines.flow.filter

/** With this many manga left to look at, a website is asked for more. */
const val LOAD_AHEAD = 8

private val TileShape = RoundedCornerShape(24.dp)

@Composable
fun CoverGrid(
	items: List<LibraryManga>,
	current: LibraryManga,
	onNearEnd: () -> Unit,
	onClick: (LibraryManga) -> Unit,
) {
	val grid = rememberLazyGridState(items.indexOf(current).coerceAtLeast(0))
	LaunchedEffect(grid, items.size) {
		snapshotFlow { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
			.filter { it >= items.size - LOAD_AHEAD }
			.collect { onNearEnd() }
	}
	LazyVerticalGrid(
		columns = GridCells.Adaptive(150.dp),
		modifier = Modifier.fillMaxSize().padding(top = 120.dp),
		state = grid,
		contentPadding = PaddingValues(start = 28.dp, end = 28.dp, bottom = 28.dp),
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		items(items, key = { it.id }) { item ->
			MangaMenu(item.manga) { Tile(item, isCurrent = item === current) { onClick(item) } }
		}
	}
}

@Composable
private fun Tile(item: LibraryManga, isCurrent: Boolean, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	Column(
		Modifier
			// The title runs into the lower corners
			.clip(RoundedCornerShape(24.dp, 24.dp, 6.dp, 6.dp))
			.clickable(role = Role.Button, onClick = onClick)
			.semantics { selected = isCurrent },
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Box {
			val outline = if (isCurrent) Modifier.border(3.dp, colors.onSurface, TileShape) else Modifier
			Cover(item.manga, Modifier.fillMaxWidth().aspectRatio(COVER_RATIO).clip(TileShape).then(outline), hasTitle = false)
			if (item.newChapters > 0) {
				Text(
					item.newChapters.toString(),
					modifier = Modifier
						.align(Alignment.TopEnd)
						.offset(x = (-8).dp, y = 8.dp)
						.background(colors.onSurface, CircleShape)
						.padding(horizontal = 9.dp, vertical = 3.dp),
					color = colors.surface,
					style = MaterialTheme.typography.labelSmall,
				)
			}
		}
		Text(
			item.manga.title,
			modifier = Modifier.padding(horizontal = 4.dp),
			style = MaterialTheme.typography.labelMedium,
			minLines = 2,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
		)
	}
}
