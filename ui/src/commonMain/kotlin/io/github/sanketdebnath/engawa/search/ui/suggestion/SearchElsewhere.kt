package io.github.sanketdebnath.engawa.search.ui.suggestion

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.search.ui.suggestion.model.SearchContent
import io.github.sanketdebnath.engawa.ui.resources.authors
import io.github.sanketdebnath.engawa.ui.resources.genres
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.ic_user
import io.github.sanketdebnath.engawa.ui.resources.search_all_sources
import io.github.sanketdebnath.engawa.ui.resources.search_none_here
import io.github.sanketdebnath.engawa.ui.resources.search_none_here_hint
import io.github.sanketdebnath.engawa.ui.resources.suggested_queries
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

/**
 * Everything a query leads to beyond the manga in the library.
 *
 * @param onSearchAll searches for what is in the field now, which [content] can still be behind
 */
@Composable
fun SearchElsewhere(
	content: SearchContent,
	bottomPadding: Dp,
	onSearchAll: () -> Unit,
	onQueryFill: (String) -> Unit,
	onQueryRemove: (String) -> Unit,
	onClearRecent: () -> Unit,
	onSourceToggle: (MangaSource, Boolean) -> Unit,
	navigator: SearchNavigator,
	modifier: Modifier = Modifier,
) {
	LazyColumn(
		modifier = modifier.fillMaxSize(),
		contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 16.dp),
		verticalArrangement = Arrangement.spacedBy(3.dp),
	) {
		if (content.isLibrarySearched && content.manga.isEmpty()) {
			item(key = "none") { NoneHere(content.query) }
		}
		item(key = "searchAll") {
			PrimaryButton(
				title = stringResource(R.string.search_all_sources),
				onClick = onSearchAll,
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 8.dp),
			)
		}
		sourceRows(content.sources, navigator::openSource, onSourceToggle)
		queryRows(
			group = "author",
			title = { stringResource(R.string.authors) },
			icon = R.drawable.ic_user,
			queries = content.authors,
			onClick = { navigator.submit(it, SearchKind.AUTHOR) },
		)
		if (content.genres.isNotEmpty()) {
			item(key = "genreTitle") { ListSectionTitle(stringResource(R.string.genres)) }
			item(key = "genres") {
				FlowRow(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					for (genre in content.genres) {
						ChoiceChip(
							title = genre.tag.title,
							isSelected = null,
							onClick = { navigator.openGenre(genre.tag) },
						)
					}
				}
			}
		}
		queryRows(
			group = "suggested",
			title = { stringResource(R.string.suggested_queries) },
			icon = R.drawable.ic_search,
			queries = content.suggestedQueries,
			onClick = { navigator.submit(it) },
		)
		recentQueryRows(
			queries = content.recentQueries,
			onClick = { navigator.submit(it) },
			onFill = onQueryFill,
			onRemove = onQueryRemove,
			onClear = onClearRecent,
		)
		errorRow(content.error)
	}
}

/** Smaller than a card of the Deck, so that the button below stays above the keyboard. */
@Composable
private fun NoneHere(query: String) {
	val colors = MaterialTheme.colorScheme
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 8.dp)
			.padding(bottom = 13.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Box(
			modifier = Modifier
				.padding(bottom = 10.dp)
				.size(126.dp, 180.dp)
				.border(3.dp, colors.secondaryContainer, RoundedCornerShape(32.dp)),
			contentAlignment = Alignment.Center,
		) {
			Icon(
				painter = painterResource(R.drawable.ic_search),
				contentDescription = null,
				modifier = Modifier.size(56.dp),
				tint = colors.onSurfaceVariant,
			)
		}
		Text(
			text = stringResource(R.string.search_none_here, query),
			style = MaterialTheme.typography.headlineSmall,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.search_none_here_hint),
			style = MaterialTheme.typography.bodyLarge,
			textAlign = TextAlign.Center,
		)
	}
}
