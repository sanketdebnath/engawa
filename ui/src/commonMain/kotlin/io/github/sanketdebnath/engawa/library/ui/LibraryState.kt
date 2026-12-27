package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.ui.model.ButtonFooter
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorFooter
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.InfoModel
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingFooter
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.list.ui.model.QuickFilter
import io.github.sanketdebnath.engawa.list.ui.model.TipModel

@Immutable
sealed interface LibraryContent {

	data object Loading : LibraryContent

	data class Empty(val state: EmptyState) : LibraryContent

	data class Failed(val state: ErrorState) : LibraryContent

	/** [rows] also holds the group headers, which only the grid shows. */
	data class Covers(
		val rows: List<ListModel>,
		val manga: List<MangaListModel>,
	) : LibraryContent
}

/** @param footer what follows the last manga: more loading, or a way to go on from here */
@Immutable
data class LibraryState(
	val content: LibraryContent,
	val filters: List<ChipsView.ChipModel>,
	val notices: List<ListModel>,
	val footer: ListModel?,
) {

	/** A chip that can be closed stands for a filter that is in effect. */
	val hasActiveFilter: Boolean
		get() = filters.any { it.isChecked || it.isCloseable }
}

/** Splits the mixed list that the list view models produce into the parts the Deck and the grid draw. */
fun List<ListModel>.toLibraryState(): LibraryState {
	// Paging can repeat a title, and repeated keys crash lazy layouts
	val seenIds = HashSet<Long>(size)
	val rows = filter { it is ListHeader || (it is MangaListModel && seenIds.add(it.id)) }
	val manga = rows.filterIsInstance<MangaListModel>()
	val empty = firstNotNullOfOrNull { it as? EmptyState }
	val error = firstNotNullOfOrNull { it as? ErrorState }
	return LibraryState(
		content = when {
			manga.isNotEmpty() -> LibraryContent.Covers(rows, manga)
			error != null -> LibraryContent.Failed(error)
			empty != null -> LibraryContent.Empty(empty)
			else -> LibraryContent.Loading
		},
		filters = firstNotNullOfOrNull { it as? QuickFilter }?.items.orEmpty(),
		notices = filter { it is InfoModel || it is TipModel || it is ErrorFooter },
		footer = lastOrNull { it is ButtonFooter || it is LoadingFooter },
	)
}
