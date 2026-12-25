package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.annotation.PluralsRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val SIDE_TILT = 11f
private const val PAIR_TILT = 7f

/** What to do with a genre or an author: look in the same source, or everywhere. */
@Composable
fun SearchChoices(
	title: String,
	source: MangaSource,
	matches: List<Manga>,
	@PluralsRes matchesText: Int,
	onSourceClick: () -> Unit,
	onEverywhereClick: () -> Unit,
) {
	SheetScaffold(title = title) {
		if (matches.isNotEmpty()) {
			MatchCovers(matches, source)
			Text(
				text = pluralStringResource(matchesText, matches.size, matches.size),
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
		Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
			PrimaryButton(
				title = stringResource(R.string.sheet_more_on, source.getTitle(LocalContext.current)),
				onClick = onSourceClick,
				modifier = Modifier.fillMaxWidth(),
			)
			TonalButton(
				title = stringResource(R.string.sheet_search_all_sources),
				onClick = onEverywhereClick,
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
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
