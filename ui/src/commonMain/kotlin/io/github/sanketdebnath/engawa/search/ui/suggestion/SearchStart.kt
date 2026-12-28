package io.github.sanketdebnath.engawa.search.ui.suggestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.reachIntoMargins
import io.github.sanketdebnath.engawa.core.ui.compose.shrinkToFit
import io.github.sanketdebnath.engawa.filter.ui.TILE_INK_ALPHA
import io.github.sanketdebnath.engawa.filter.ui.tileColor
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.JacketLetter
import io.github.sanketdebnath.engawa.library.ui.jacketLetter
import io.github.sanketdebnath.engawa.search.ui.FoundCover
import io.github.sanketdebnath.engawa.search.ui.suggestion.model.GenreTile
import io.github.sanketdebnath.engawa.search.ui.suggestion.model.SearchContent
import io.github.sanketdebnath.engawa.ui.resources.genres
import io.github.sanketdebnath.engawa.ui.resources.suggestions
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private const val COVER_TILT = 9f
private const val MIN_COLUMNS = 2
private const val LONG_WORD_LETTERS = 9
private val RecentWidth = 392.dp

/** How large the tile of a genre is at least, and the cover on it. */
class GenreTileSize(val width: Dp = 170.dp, val height: Dp = 96.dp, val cover: Dp = 72.dp)

/**
 * What there is to choose from before anything is typed.
 *
 * @param hasTwoColumns whether what was searched before stands beside the genres
 */
@Composable
fun SearchStart(
	content: SearchContent,
	hasTwoColumns: Boolean,
	bottomPadding: Dp,
	onQueryFill: (String) -> Unit,
	onQueryRemove: (String) -> Unit,
	onClearRecent: () -> Unit,
	navigator: SearchNavigator,
	modifier: Modifier = Modifier,
	tileSize: GenreTileSize = GenreTileSize(),
) {
	val recent: LazyListScope.() -> Unit = {
		recentQueryRows(
			queries = content.recentQueries,
			onClick = { navigator.submit(it) },
			onFill = onQueryFill,
			onRemove = onQueryRemove,
			onClear = onClearRecent,
		)
	}
	BoxWithConstraints(modifier.fillMaxSize()) {
		val isBeside = hasTwoColumns && (content.recentQueries.isNotEmpty() || content.recentSources.isNotEmpty())
		val columns = ((if (isBeside) maxWidth - RecentWidth else maxWidth) / tileSize.width).toInt()
			.coerceAtLeast(MIN_COLUMNS)
		val padding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding + 16.dp)
		if (isBeside) {
			LazyColumn(
				modifier = Modifier
					.width(RecentWidth)
					.fillMaxHeight(),
				contentPadding = padding,
				verticalArrangement = Arrangement.spacedBy(3.dp),
			) {
				recent()
				recentSourceRows(content.recentSources, navigator::openSource)
			}
		}
		LazyColumn(
			modifier = Modifier.padding(start = if (isBeside) RecentWidth else 0.dp),
			contentPadding = padding,
			verticalArrangement = Arrangement.spacedBy(3.dp),
		) {
			if (!isBeside) {
				recent()
			}
			if (content.genres.isNotEmpty()) {
				item(key = "genreTitle") { ListSectionTitle(stringResource(R.string.genres)) }
				items(content.genres.chunked(columns), key = { row -> "genre/${row.first().tag.title}" }) { row ->
					Row(
						modifier = Modifier.padding(bottom = 5.dp),
						horizontalArrangement = Arrangement.spacedBy(8.dp),
					) {
						for (tile in row) {
							GenreTileCard(tile, tileSize, Modifier.weight(1f)) { navigator.openGenre(tile.tag) }
						}
						repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
					}
				}
			}
			if (content.manga.isNotEmpty()) {
				item(key = "suggestionTitle") { ListSectionTitle(stringResource(R.string.suggestions)) }
				item(key = "suggestions") {
					LazyRow(
						modifier = Modifier.reachIntoMargins(16.dp),
						contentPadding = PaddingValues(horizontal = 16.dp),
						horizontalArrangement = Arrangement.spacedBy(12.dp),
					) {
						items(content.manga, key = { it.id }) { manga ->
							FoundCover(manga, onClick = { navigator.openManga(manga) })
						}
					}
				}
			}
			if (!isBeside) {
				recentSourceRows(content.recentSources, navigator::openSource)
			}
			errorRow(content.error)
		}
	}
}

@Composable
private fun GenreTileCard(tile: GenreTile, size: GenreTileSize, modifier: Modifier, onClick: () -> Unit) {
	// Beside the cover such a word would be split, so it gets the full width and the cover sits below it
	val hasLongWord = tile.tag.title.split(' ').any { it.length > LONG_WORD_LETTERS }
	val isLow = size.height < size.cover * 1.7f
	PressableSurface(
		onClick = onClick,
		corners = Corners(28.dp),
		color = tile.tag.tileColor(),
		contentColor = Color.White,
		modifier = modifier.heightIn(min = size.height),
	) {
		Box(Modifier.heightIn(min = size.height)) {
			// Taller than the card, but must not stretch it, or neighbours differ in height
			Box(Modifier.matchParentSize().wrapContentSize(Alignment.BottomEnd, unbounded = true)) {
				val cover = tile.cover
				if (cover != null) {
					Cover(
						manga = cover,
						coverUrl = cover.coverUrl,
						modifier = Modifier
							.offset(x = (-2).dp, y = if (hasLongWord && isLow) 54.dp else 30.dp)
							.rotate(COVER_TILT)
							.size(size.cover, size.cover * 1.43f)
							.clip(RoundedCornerShape(14.dp)),
					)
				} else {
					JacketLetter(
						letter = tile.tag.title.jacketLetter(),
						size = 96.dp,
						color = Color.White.copy(alpha = TILE_INK_ALPHA),
						modifier = Modifier.offset(x = 4.dp, y = 26.dp),
					)
				}
			}
			Text(
				text = tile.tag.title,
				modifier = Modifier.padding(
					start = 16.dp,
					top = 14.dp,
					bottom = 14.dp,
					end = if (tile.cover != null && !hasLongWord && isLow) 80.dp else 16.dp,
				),
				autoSize = shrinkToFit(MaterialTheme.typography.titleSmall),
				style = MaterialTheme.typography.titleSmall,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}
