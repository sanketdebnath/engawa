package io.github.sanketdebnath.engawa.search.ui.suggestion.model

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

sealed interface SearchSuggestionItem : ListModel {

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
	) : SearchSuggestionItem {

		val isNsfw: Boolean
			get() = source.isNsfw()
	}

	data class Tags(
		val tags: List<ChipsView.ChipModel>,
	) : SearchSuggestionItem

	data class Text(
		@StringRes val textResId: Int,
		val error: Throwable?,
	) : SearchSuggestionItem
}
