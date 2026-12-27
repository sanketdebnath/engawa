package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.a_to_z
import io.github.sanketdebnath.engawa.desktop.resources.add
import io.github.sanketdebnath.engawa.desktop.resources.add_sources
import io.github.sanketdebnath.engawa.desktop.resources.added
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.find_source
import io.github.sanketdebnath.engawa.desktop.resources.for_adults
import io.github.sanketdebnath.engawa.desktop.resources.many_languages
import io.github.sanketdebnath.engawa.desktop.resources.many_languages_title
import io.github.sanketdebnath.engawa.desktop.resources.sources_found
import io.github.sanketdebnath.engawa.desktop.resources.sources_in
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.util.Locale

/** Fixed colours from the design. White text is readable on each of them. */
private val SourceColors = listOf(
	Color(0xFF8A3C1F),
	Color(0xFF1D6B4D),
	Color(0xFF7A1F33),
	Color(0xFF2B4F86),
	Color(0xFF8A5A12),
	Color(0xFF5A3F8A),
	Color(0xFF2C6480),
	Color(0xFF4D6B2A),
)

/** All working sources in the reader's language. A search looks through every language. */
@Composable
fun SourcesScreen(library: Library, state: WindowState) {
	val added by remember(library) { library.addedSources }.collectAsState(initial = null)
	val language = Locale.getDefault()
	val shown by remember(library) { derivedStateOf { library.sources.matching(state.query, language.language) } }
	val scope = rememberCoroutineScope()
	val grid = rememberLazyGridState()
	val (adult, general) = shown.partition { it.isNsfw() }
	val (shared, own) = general.partition { it.locale.isEmpty() }
	val groups = listOf(
		Res.string.many_languages_title to shared,
		Res.string.a_to_z to own,
		Res.string.for_adults to adult,
	)
	Box(Modifier.fillMaxSize().padding(start = RailWidth, top = TitleBarHeight)) {
		LazyVerticalGrid(
			columns = GridCells.Adaptive(280.dp),
			modifier = Modifier.fillMaxSize(),
			state = grid,
			contentPadding = PaddingValues(start = 28.dp, end = 36.dp, bottom = 28.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			item(span = { GridItemSpan(maxLineSpan) }) {
				Heading(
					count = if (state.query.isBlank()) {
						stringResource(Res.string.sources_in, shown.size, language.getDisplayLanguage(language))
					} else {
						stringResource(Res.string.sources_found, shown.size)
					},
					state = state,
				)
			}
			// Without the added ones a card would offer to add what is there already
			added?.let { names ->
				for ((title, sources) in groups) {
					if (sources.isEmpty()) {
						continue
					}
					item(span = { GridItemSpan(maxLineSpan) }) {
						Text(
							stringResource(title),
							modifier = Modifier.padding(start = 2.dp, top = 14.dp, bottom = 4.dp),
							style = MaterialTheme.typography.titleSmall,
						)
					}
					items(sources, key = { it.name }) { source ->
						val isAdded = source.name in names
						SourceTile(source, isAdded) { scope.launch { library.setAdded(source, !isAdded) } }
					}
				}
			}
		}
		VerticalScrollbar(
			rememberScrollbarAdapter(grid),
			Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 8.dp, bottom = 16.dp),
		)
	}
}

internal fun List<ParserMangaSource>.matching(query: String, language: String): List<ParserMangaSource> {
	val words = query.trim()
	return if (words.isEmpty()) {
		filter { it.locale.isEmpty() || Locale.forLanguageTag(it.locale.replace('_', '-')).language == language }
	} else {
		filter { it.title.contains(words, ignoreCase = true) }
	}
}

@Composable
private fun Heading(count: String, state: WindowState) {
	Column(Modifier.padding(top = 16.dp)) {
		Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
			if (state.isAddingSources) {
				RoundButton(
					Icons.ArrowBack, stringResource(Res.string.back), { state.open(Section.EXPLORE) },
					Modifier.offset(x = (-12).dp),
				)
			}
			Text(stringResource(Res.string.add_sources), Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
			SearchField(
				query = state.query,
				placeholder = stringResource(Res.string.find_source),
				requests = state.searchRequests,
				onQueryChange = { state.query = it },
				onFocusChange = { state.isSearchFocused = it },
				modifier = Modifier.width(320.dp),
			)
		}
		Text(count, Modifier.padding(top = 24.dp), style = MaterialTheme.typography.headlineSmall)
	}
}

@Composable
private fun SourceTile(source: ParserMangaSource, isAdded: Boolean, onToggle: () -> Unit) {
	Column(
		Modifier
			.background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(32.dp))
			.padding(14.dp),
	) {
		Mark(source)
		Text(
			source.title,
			modifier = Modifier.padding(top = 12.dp),
			style = MaterialTheme.typography.labelLarge,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
		Text(
			languageName(source) ?: stringResource(Res.string.many_languages),
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			style = MaterialTheme.typography.bodyMedium,
			maxLines = 1,
		)
		TonalButton(
			label = stringResource(if (isAdded) Res.string.added else Res.string.add),
			icon = Icons.Check.takeIf { isAdded },
			onClick = onToggle,
			modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
			isOn = isAdded,
		)
	}
}

@Composable
fun Mark(source: ParserMangaSource, modifier: Modifier = Modifier, size: Dp = 64.dp) {
	Box(
		modifier.size(size).background(sourceColor(source), RoundedCornerShape(size * 0.36f)),
		contentAlignment = Alignment.Center,
	) {
		Text(
			source.letter,
			color = Color.White,
			style = if (size < 48.dp) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall,
		)
	}
}

/** The same source always gets the same colour, on Android too. */
fun sourceColor(source: ParserMangaSource): Color = SourceColors[source.name.hashCode().mod(SourceColors.size)]

val ParserMangaSource.letter: String
	get() = title.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty()

fun languageName(source: ParserMangaSource): String? = source.locale.takeIf { it.isNotEmpty() }
	?.let { Locale.forLanguageTag(it.replace('_', '-')).getDisplayName(Locale.getDefault()) }
