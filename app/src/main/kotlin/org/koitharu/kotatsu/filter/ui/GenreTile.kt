package org.koitharu.kotatsu.filter.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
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

/** The same genre has the same colour in every source. */
private fun MangaTag.tileColor(): Color = GenreColors[title.lowercase().hashCode().mod(GenreColors.size)]

@Composable
fun GenreTile(genre: MangaTag, choice: GenreChoice, onClick: () -> Unit, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	val isIncluded = choice == GenreChoice.INCLUDED
	val isExcluded = choice == GenreChoice.EXCLUDED
	val corner = if (isIncluded) 44.dp else 28.dp
	val choiceName = when (choice) {
		GenreChoice.ANY -> null
		GenreChoice.INCLUDED -> stringResource(R.string.browse_genre_included)
		GenreChoice.EXCLUDED -> stringResource(R.string.browse_genre_excluded)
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
				.heightIn(min = 112.dp)
				.padding(16.dp),
			contentAlignment = Alignment.TopStart,
		) {
			Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
				when (choice) {
					GenreChoice.ANY -> Unit
					GenreChoice.INCLUDED -> Icon(painterResource(R.drawable.ic_check), contentDescription = null)
					GenreChoice.EXCLUDED -> Icon(painterResource(R.drawable.ic_block), contentDescription = null)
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
