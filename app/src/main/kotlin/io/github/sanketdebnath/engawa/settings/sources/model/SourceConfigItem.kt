package io.github.sanketdebnath.engawa.settings.sources.model

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.move

@Immutable
data class SourceConfigItem(
	val source: MangaSource,
	val isPinned: Boolean,
)

/** @param canRemove false when a setting keeps every source added */
@Immutable
data class SourcesManageState(
	val items: List<SourceConfigItem>,
	val order: SourcesSortOrder,
	val isSearch: Boolean,
	val isTipShown: Boolean,
	val canRemove: Boolean,
) {

	val canReorder: Boolean
		get() = order == SourcesSortOrder.MANUAL && !isSearch
}

/** Null when the move is not possible. Pinned sources always come first, so neither kind can pass the other. */
fun List<SourceConfigItem>.moved(from: Int, to: Int): List<SourceConfigItem>? {
	val item = getOrNull(from)
	val target = getOrNull(to)
	if (item == null || target == null || from == to || item.isPinned != target.isPinned) {
		return null
	}
	return toMutableList().apply { move(from, to) }
}
