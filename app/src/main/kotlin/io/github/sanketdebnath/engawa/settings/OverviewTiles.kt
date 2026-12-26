package io.github.sanketdebnath.engawa.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

private val TWO_COLUMNS_WIDTH = 300.dp

/** @param art what the page is about, as a picture of its current state */
internal class OverviewTile(
	val title: String,
	val support: String?,
	val art: @Composable () -> Unit,
	val isOpen: Boolean = false,
	val onClick: () -> Unit,
)

@Composable
internal fun OverviewGrid(tiles: List<OverviewTile>) {
	BoxWithConstraints {
		// Half the width would break words in the narrow pane of a tablet, and with large letters
		val columns = if (maxWidth / LocalDensity.current.fontScale < TWO_COLUMNS_WIDTH) 1 else 2
		// Not a lazy grid: the page already scrolls
		Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
			tiles.chunked(columns).forEach { row ->
				Row(
					modifier = Modifier.height(IntrinsicSize.Min),
					horizontalArrangement = Arrangement.spacedBy(8.dp),
				) {
					row.forEach { tile ->
						Tile(
							tile,
							Modifier
								.weight(1f)
								.fillMaxHeight(),
						)
					}
				}
			}
		}
	}
}

@Composable
private fun Tile(tile: OverviewTile, modifier: Modifier) {
	val colors = MaterialTheme.colorScheme
	if (!tile.isOpen) {
		TileSurface(tile, modifier)
		return
	}
	val ground = colors.secondaryContainer
	val content = colors.onSecondaryContainer
	val raised = content.copy(alpha = 0.14f).compositeOver(ground)
	// The pictures on the tile use the colours of the theme, so they have to follow its other ground
	MaterialTheme(
		colors.copy(
			surfaceContainerLow = ground,
			surfaceContainerHighest = raised,
			secondaryContainer = raised,
			onSurface = content,
			onSurfaceVariant = content,
		),
	) {
		TileSurface(tile, modifier.semantics { selected = true })
	}
}

@Composable
private fun TileSurface(tile: OverviewTile, modifier: Modifier) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = tile.onClick,
		corners = Corners(32.dp),
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
		modifier = modifier,
	) {
		Column(
			modifier = Modifier
				.heightIn(min = 168.dp)
				.padding(16.dp),
			verticalArrangement = Arrangement.SpaceBetween,
		) {
			Box(Modifier.heightIn(min = 70.dp), contentAlignment = Alignment.CenterStart) { tile.art() }
			Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
				Text(tile.title, style = MaterialTheme.typography.titleMedium)
				if (tile.support != null) {
					Text(
						text = tile.support,
						style = MaterialTheme.typography.bodySmall,
						color = colors.onSurfaceVariant,
					)
				}
			}
		}
	}
}

@Composable
internal fun IconArt(@DrawableRes icon: Int) {
	Box(
		modifier = Modifier
			.size(60.dp)
			.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(22.dp)),
		contentAlignment = Alignment.Center,
	) {
		Icon(painterResource(icon), contentDescription = null, Modifier.size(30.dp))
	}
}

@Composable
internal fun CoverArt(manga: Manga) {
	Cover(
		manga = manga,
		coverUrl = manga.coverUrl,
		modifier = Modifier
			.size(52.dp, 74.dp)
			.clip(RoundedCornerShape(18.dp)),
	)
}

/** The palette, fanned like the covers elsewhere. */
@Composable
internal fun SwatchArt() {
	val colors = MaterialTheme.colorScheme
	Row(horizontalArrangement = Arrangement.spacedBy((-22).dp)) {
		listOf(colors.primary, colors.onSurface, colors.surfaceContainerHighest).forEach { swatch ->
			Box(
				Modifier
					.size(52.dp, 70.dp)
					.background(colors.surfaceContainerLow, RoundedCornerShape(18.dp))
					.padding(4.dp)
					.background(swatch, RoundedCornerShape(14.dp)),
			)
		}
	}
}

@Composable
internal fun SourcesArt(sources: List<MangaSource>) {
	val ground = MaterialTheme.colorScheme.surfaceContainerLow
	Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
		sources.take(3).forEach { source ->
			Box(
				Modifier
					.background(ground, RoundedCornerShape(22.dp))
					.padding(4.dp),
			) {
				SourceMark(source, 48.dp)
			}
		}
	}
}

/** One bar for each day. The tallest day fills the height, a day without reading stays as a dot. */
@Composable
internal fun DaysArt(days: List<Long>) {
	val max = days.max().coerceAtLeast(1L)
	Row(
		modifier = Modifier.height(60.dp),
		horizontalArrangement = Arrangement.spacedBy(5.dp),
		verticalAlignment = Alignment.Bottom,
	) {
		days.forEachIndexed { index, time ->
			val isToday = index == days.lastIndex
			Box(
				Modifier
					.size(12.dp, 6.dp + 54.dp * (time / max.toFloat()))
					.background(
						color = with(MaterialTheme.colorScheme) { if (isToday) onSurface else secondaryContainer },
						shape = CircleShape,
					),
			)
		}
	}
}
