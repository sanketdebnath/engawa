package io.github.sanketdebnath.engawa.stats.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord

private val TallTile = 266.dp
private val MiddleTile = 198.dp
private val SmallTile = 130.dp
private val TileGap = 6.dp

/** The most read manga as covers. The longer one was read, the larger its cover tends to be. */
@Composable
fun CoverMosaic(records: List<StatsRecord>, onClick: (Manga) -> Unit, modifier: Modifier = Modifier) {
	val shown = records.filter { it.manga != null }.take(6)

	@Composable
	fun Tile(index: Int, height: Dp) {
		shown.getOrNull(index)?.let { MosaicTile(it, height, onClick) }
	}
	Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TileGap)) {
		Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TileGap)) {
				Tile(0, TallTile)
				Tile(3, MiddleTile)
			}
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TileGap)) {
				Tile(1, MiddleTile)
				Tile(2, SmallTile)
				Tile(4, SmallTile)
			}
		}
		Tile(5, SmallTile)
	}
}

@Composable
private fun MosaicTile(record: StatsRecord, height: Dp, onClick: (Manga) -> Unit) {
	val manga = record.manga ?: return
	val time = formatReadingDuration(record.duration, LocalResources.current)
	val label = "${manga.title}, $time"
	Box(
		Modifier
			.fillMaxWidth()
			.height(height)
			.clip(RoundedCornerShape(30.dp))
			.clickable(role = Role.Button) { onClick(manga) }
			.semantics { contentDescription = label },
	) {
		Cover(manga, manga.coverUrl, Modifier.fillMaxSize(), titleOnError = manga.title)
		Surface(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.padding(9.dp),
			shape = RoundedCornerShape(14.dp),
			color = MaterialTheme.colorScheme.onSurface,
			contentColor = MaterialTheme.colorScheme.surface,
		) {
			Text(
				text = time,
				modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
				style = MaterialTheme.typography.labelMedium,
			)
		}
	}
}
