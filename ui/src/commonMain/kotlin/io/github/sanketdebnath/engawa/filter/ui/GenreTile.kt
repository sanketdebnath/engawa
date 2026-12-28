package io.github.sanketdebnath.engawa.filter.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.library.ui.CoverImage
import io.github.sanketdebnath.engawa.library.ui.JacketLetter
import io.github.sanketdebnath.engawa.library.ui.jacketLetter
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.browse_genre_excluded
import io.github.sanketdebnath.engawa.ui.resources.browse_genre_included
import io.github.sanketdebnath.engawa.ui.resources.ic_block
import io.github.sanketdebnath.engawa.ui.resources.ic_check_circle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaTag

/** Fixed colours from the design. White text is readable on each of them. */
private val GenreColors = listOf(
	Color(0xFF8A3C1F),
	Color(0xFF1D6B4D),
	Color(0xFF8A5A12),
	Color(0xFF4D6B2A),
	Color(0xFF3A3480),
	Color(0xFF8A2744),
	Color(0xFF5B3F9C),
	Color(0xFF356A8A),
	Color(0xFFA34A1C),
)

private const val COVER_TILT = 11f

/** Stronger than on a cover, because the letter is all the tile has. */
const val TILE_INK_ALPHA = 0.22f

/** The same genre has the same colour in every source. */
fun MangaTag.tileColor(): Color = GenreColors[title.lowercase().hashCode().mod(GenreColors.size)]

@Composable
private fun GenreTileCover(cover: Cover, modifier: Modifier) {
	val context = LocalPlatformContext.current
	val request = remember(cover) {
		ImageRequest.Builder(context)
			.data(cover.url)
			.mangaSourceExtra(cover.mangaSource)
			.crossfade(true)
			.build()
	}
	CoverImage(
		request = request,
		jacketColor = Color.Black.copy(alpha = 0.3f),
		letter = "",
		modifier = modifier
			.rotate(COVER_TILT)
			.size(56.dp, 80.dp)
			.clip(RoundedCornerShape(10.dp)),
	)
}

@Composable
fun GenreTile(
	genre: MangaTag,
	choice: GenreChoice,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	covers: List<Cover> = emptyList(),
) {
	val colors = MaterialTheme.colorScheme
	val isIncluded = choice == GenreChoice.INCLUDED
	val isExcluded = choice == GenreChoice.EXCLUDED
	val corner = if (isIncluded) 44.dp else 28.dp
	val choiceName = when (choice) {
		GenreChoice.ANY -> null
		GenreChoice.INCLUDED -> stringResource(Res.string.browse_genre_included)
		GenreChoice.EXCLUDED -> stringResource(Res.string.browse_genre_excluded)
	}
	PressableSurface(
		onClick = onClick,
		corners = Corners(corner),
		// A genre that is left out loses its colour
		color = if (isExcluded) colors.surfaceContainerHigh else genre.tileColor(),
		contentColor = if (isExcluded) colors.onSurfaceVariant else Color.White,
		modifier = modifier
			.then(
				if (isIncluded) {
					Modifier.border(4.dp, colors.onSurface, RoundedCornerShape(corner))
				} else {
					Modifier
				},
			)
			.semantics {
				selected = choice != GenreChoice.ANY
				if (choiceName != null) {
					stateDescription = choiceName
				}
			},
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.heightIn(min = 112.dp),
			contentAlignment = Alignment.TopStart,
		) {
			if (covers.isNotEmpty()) {
				covers.getOrNull(1)?.let {
					GenreTileCover(it, Modifier.align(Alignment.BottomEnd).offset(x = (-42).dp, y = 34.dp))
				}
				GenreTileCover(covers.first(), Modifier.align(Alignment.BottomEnd).offset(x = (-4).dp, y = 22.dp))
			} else {
				JacketLetter(
					letter = genre.title.jacketLetter(),
					size = 96.dp,
					color = LocalContentColor.current.copy(alpha = TILE_INK_ALPHA),
					modifier = Modifier
						.align(Alignment.BottomEnd)
						.offset(x = 4.dp, y = 26.dp),
				)
			}
			Row(
				// The covers stay clear of the name, however many lines that takes
				modifier = Modifier.padding(16.dp).padding(bottom = if (covers.isNotEmpty()) 48.dp else 0.dp),
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				when (choice) {
					GenreChoice.ANY -> Unit
					GenreChoice.INCLUDED -> Icon(painterResource(Res.drawable.ic_check_circle), contentDescription = null)
					GenreChoice.EXCLUDED -> Icon(painterResource(Res.drawable.ic_block), contentDescription = null)
				}
				Text(
					text = genre.title,
					style = MaterialTheme.typography.titleSmall,
					maxLines = 3,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}
