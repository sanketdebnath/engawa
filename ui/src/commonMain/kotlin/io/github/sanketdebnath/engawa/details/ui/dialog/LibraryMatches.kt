package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.sheet_author_in_library
import io.github.sanketdebnath.engawa.ui.resources.sheet_genre_in_library
import org.jetbrains.compose.resources.pluralStringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val SIDE_TILT = 11f
private const val PAIR_TILT = 7f

/** The covers of what the library has with the same author or genre, and how many there are. Nothing without any. */
@Composable
fun LibraryMatches(matches: List<Manga>, kind: SearchKind, source: MangaSource) {
	if (matches.isEmpty()) {
		return
	}
	MatchCovers(matches, source)
	val text = if (kind == SearchKind.AUTHOR) Res.plurals.sheet_author_in_library else Res.plurals.sheet_genre_in_library
	Text(
		text = pluralStringResource(text, matches.size, matches.size),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

@Composable
private fun MatchCovers(matches: List<Manga>, source: MangaSource) {
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(150.dp)
			.clip(RoundedCornerShape(34.dp))
			.background(source.cardColor()),
		contentAlignment = Alignment.TopCenter,
	) {
		if (matches.size == 2) {
			MatchCover(matches[1], Modifier.offset((-40).dp, 30.dp).rotate(-PAIR_TILT))
			MatchCover(matches[0], Modifier.offset(40.dp, 24.dp).rotate(PAIR_TILT))
			return@Box
		}
		matches.getOrNull(1)?.let { MatchCover(it, Modifier.offset((-46).dp, 34.dp).rotate(-SIDE_TILT)) }
		matches.getOrNull(2)?.let { MatchCover(it, Modifier.offset(46.dp, 34.dp).rotate(SIDE_TILT)) }
		MatchCover(matches.first(), Modifier.offset(y = 24.dp))
	}
}

@Composable
private fun MatchCover(manga: Manga, modifier: Modifier) = Cover(
	manga = manga,
	coverUrl = manga.coverUrl,
	modifier = modifier
		.size(96.dp, 138.dp)
		.clip(RoundedCornerShape(15.dp)),
)
