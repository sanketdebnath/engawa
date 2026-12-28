package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.genre_hint
import io.github.sanketdebnath.engawa.filter.ui.GenreTile
import io.github.sanketdebnath.engawa.filter.ui.choiceOf
import io.github.sanketdebnath.engawa.filter.ui.chooseNext
import io.github.sanketdebnath.engawa.ui.resources.browse_find_genre
import io.github.sanketdebnath.engawa.ui.resources.browse_no_genre
import io.github.sanketdebnath.engawa.ui.resources.browse_show_results
import io.github.sanketdebnath.engawa.ui.resources.genres
import io.github.sanketdebnath.engawa.ui.resources.loading_
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** Every genre of a source, to include or to leave out. */
@Composable
fun GenresScreen(page: Page.Genres, library: Library, state: WindowState) {
	val model = page.models.viewModel("genres") { library.discovery.genresViewModel(page.filter) }
	LaunchedEffect(page.query) { model.searchQuery.value = page.query }
	val catalog by model.content.collectAsState()
	val covers by model.covers.collectAsState()
	val snapshot by remember(page) { page.filter.observe() }.collectAsState(page.filter.snapshot())
	val grid = rememberLazyGridState()
	Column(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp)) {
		PageHeader(stringResource(SharedRes.string.genres), state)
		Row(
			Modifier.padding(top = 20.dp, bottom = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(28.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			SearchField(
				query = page.query,
				placeholder = stringResource(SharedRes.string.browse_find_genre),
				requests = state.searchRequests,
				onQueryChange = { page.query = it },
				onFocusChange = { state.isSearchFocused = it },
				modifier = Modifier.width(420.dp),
			)
			if (page.filter.capabilities.isTagsExclusionSupported) Hint(stringResource(Res.string.genre_hint))
		}
		Box(Modifier.weight(1f)) {
			LazyVerticalGrid(
				columns = GridCells.Adaptive(210.dp),
				modifier = Modifier.fillMaxSize(),
				state = grid,
				// The ring around an included genre needs room at the top
				contentPadding = PaddingValues(top = 4.dp, end = 36.dp, bottom = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				items(catalog.tags, key = { it.title }) { tag ->
					GenreTile(
						genre = tag,
						choice = snapshot.listFilter.choiceOf(tag),
						onClick = { page.filter.chooseNext(tag) },
						modifier = Modifier.heightIn(min = 132.dp),
						covers = covers[tag.title.lowercase()].orEmpty(),
					)
				}
			}
			val error = catalog.error
			when {
				catalog.isLoading -> Hint(stringResource(SharedRes.string.loading_))
				catalog.tags.isNotEmpty() -> Unit
				error != null -> Hint(failureText(error))
				else -> Hint(stringResource(SharedRes.string.browse_no_genre))
			}
			VerticalScrollbar(
				rememberScrollbarAdapter(grid),
				Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 8.dp),
			)
		}
		PrimaryButton(
			stringResource(SharedRes.string.browse_show_results),
			onClick = state::closePage,
			modifier = Modifier.padding(vertical = 20.dp).width(400.dp),
		)
	}
}

@Composable
private fun Hint(text: String) = Text(
	text,
	color = MaterialTheme.colorScheme.onSurfaceVariant,
	style = MaterialTheme.typography.bodyLarge,
)
