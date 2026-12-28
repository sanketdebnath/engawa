package io.github.sanketdebnath.engawa.search.ui.suggestion.model

import io.github.sanketdebnath.engawa.core.model.isNsfw
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag

sealed interface SearchSuggestionItem {

	data class MangaList(
		val items: List<Manga>,
	) : SearchSuggestionItem

	data class RecentQuery(
		val query: String,
	) : SearchSuggestionItem

	data class Hint(
		val query: String,
	) : SearchSuggestionItem

	data class Author(
		val name: String,
	) : SearchSuggestionItem

	data class Source(
		val source: MangaSource,
		val isEnabled: Boolean,
	) : SearchSuggestionItem {

		val isNsfw: Boolean
			get() = source.isNsfw()
	}

	data class SourceTip(
		val source: MangaSource,
	) : SearchSuggestionItem

	data class Tags(
		val tags: List<MangaTag>,
	) : SearchSuggestionItem

	data class Failure(
		val error: Throwable,
	) : SearchSuggestionItem
}
