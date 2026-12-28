package io.github.sanketdebnath.engawa.filter.ui.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.filter.ui.GenreTile
import io.github.sanketdebnath.engawa.filter.ui.choiceOf
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.PrivateTextInput
import io.github.sanketdebnath.engawa.library.ui.searchFieldColors
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaTag

/** Every genre of a source, to include or to leave out. */
@Composable
fun TagsCatalogScreen(
	isFullWindow: Boolean,
	catalog: TagsCatalog,
	selection: MangaListFilter,
	canExclude: Boolean,
	query: String,
	isIncognito: Boolean,
	onQueryChange: (String) -> Unit,
	onTagClick: (MangaTag) -> Unit,
	onClose: () -> Unit,
	covers: Map<String, List<Cover>> = emptyMap(),
) {
	// Large letters need wider tiles, or long genre names break inside a word
	val columnWidth = (if (isFullWindow) 210.dp else 150.dp) * LocalDensity.current.fontScale.coerceIn(1f, 1.8f)
	val isHintBesideSearch = isFullWindow && canExclude
	val error = catalog.error
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Column(
			Modifier
				// A sheet stays clear of the status bar itself
				.then(if (isFullWindow) Modifier.statusBarsPadding() else Modifier)
				.navigationBarsPadding()
				.imePadding(),
		) {
			Row(
				modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = onClose)
				Text(
					text = stringResource(R.string.genres),
					modifier = Modifier.semantics { heading() },
					style = MaterialTheme.typography.titleLarge,
				)
			}
			Row(
				modifier = Modifier.padding(horizontal = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(28.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				GenreSearchField(
					query = query,
					isIncognito = isIncognito,
					onQueryChange = onQueryChange,
					modifier = if (isFullWindow) Modifier.widthIn(max = 420.dp) else Modifier,
				)
				if (isHintBesideSearch) {
					Message(stringResource(R.string.browse_genre_hint))
				}
			}
			Box(Modifier.weight(1f)) {
				val gridState = rememberLazyGridState()
				LazyVerticalGrid(
					columns = GridCells.Adaptive(columnWidth),
					modifier = Modifier.fillMaxSize(),
					state = gridState,
					contentPadding = PaddingValues(16.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					if (canExclude && !isHintBesideSearch) {
						item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
							Message(stringResource(R.string.browse_genre_hint))
						}
					}
					items(catalog.tags, key = { "tag_" + it.title }) { tag ->
						GenreTile(
							genre = tag,
							choice = selection.choiceOf(tag),
							onClick = { onTagClick(tag) },
							modifier = Modifier.heightIn(min = 132.dp),
							covers = covers[tag.title.lowercase()].orEmpty(),
						)
					}
					when {
						catalog.isLoading -> item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
							LoadingMark(Modifier.padding(32.dp))
						}

						error != null -> item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
							Message(error.getDisplayMessage(LocalResources.current))
						}

						catalog.tags.isEmpty() -> item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
							Message(stringResource(R.string.browse_no_genre))
						}
					}
				}
				FastScroller(gridState) { index, _ ->
					val tagIndex = if (canExclude && !isHintBesideSearch) index - 1 else index
					catalog.tags.getOrNull(tagIndex.coerceAtLeast(0))?.title?.take(1)?.uppercase()
				}
			}
			PrimaryButton(
				title = stringResource(R.string.browse_show_results),
				onClick = onClose,
				modifier = Modifier
					.widthIn(max = if (isFullWindow) 432.dp else Dp.Infinity)
					.fillMaxWidth()
					.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
			)
		}
	}
}

@Composable
private fun GenreSearchField(
	query: String,
	isIncognito: Boolean,
	onQueryChange: (String) -> Unit,
	modifier: Modifier,
) {
	val focusManager = LocalFocusManager.current
	PrivateTextInput(isIncognito) {
		TextField(
			value = query,
			onValueChange = onQueryChange,
			modifier = modifier.fillMaxWidth(),
			textStyle = MaterialTheme.typography.bodyLarge,
			placeholder = { Text(stringResource(R.string.browse_find_genre)) },
			leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
			trailingIcon = if (query.isNotEmpty()) {
				{ HeaderButton(R.drawable.ic_close, stringResource(R.string.clear)) { onQueryChange("") } }
			} else {
				null
			},
			keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
			keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
			singleLine = true,
			shape = RoundedCornerShape(18.dp),
			colors = searchFieldColors(),
		)
	}
}

@Composable
private fun Message(text: String) {
	Text(
		text = text,
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}
