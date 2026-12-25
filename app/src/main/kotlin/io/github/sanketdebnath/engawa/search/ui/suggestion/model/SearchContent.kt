package io.github.sanketdebnath.engawa.search.ui.suggestion.model

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag

/** @param cover a manga of the reader's own in this genre, or null if there is none to show */
@Immutable
data class GenreTile(
	val tag: MangaTag,
	val cover: Manga?,
)

/**
 * What the search overlay shows for [query].
 *
 * @param isLibrarySearched false when manga are turned off in the search settings, so that no match proves nothing
 * @param manga matches in the library, or suggestions while [query] is empty
 */
@Immutable
data class SearchContent(
	val query: String,
	val isLibrarySearched: Boolean,
	val manga: List<MangaListModel>,
	val recentQueries: List<String>,
	val suggestedQueries: List<String>,
	val genres: List<GenreTile>,
	val authors: List<String>,
	val sources: List<SearchSuggestionItem.Source>,
	val recentSources: List<MangaSource>,
	val error: Throwable?,
)
