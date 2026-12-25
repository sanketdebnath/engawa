package io.github.sanketdebnath.engawa.details.ui.pager.chapters

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel

/** A row of the chapter list. Chapters between two headers form one joined group. */
@Immutable
sealed interface ChapterSheetRow {

	val key: Any

	data class Header(override val key: String, val header: ListHeader) : ChapterSheetRow

	data class Chapter(val item: ChapterListItem, val index: Int, val groupSize: Int) : ChapterSheetRow {

		override val key: Any
			get() = item.chapter.id
	}
}

fun List<ListModel>.toChapterSheetRows(): List<ChapterSheetRow> {
	val result = ArrayList<ChapterSheetRow>(size)
	val group = ArrayList<ChapterListItem>()
	// A source can list a chapter twice, and repeated keys crash lazy layouts
	val seenIds = HashSet<Long>(size)
	fun closeGroup() {
		group.forEachIndexed { index, item -> result += ChapterSheetRow.Chapter(item, index, group.size) }
		group.clear()
	}
	for (row in this) {
		when (row) {
			is ListHeader -> {
				closeGroup()
				// The same volume can come up twice, so headers are keyed by place
				result += ChapterSheetRow.Header("header${result.size}", row)
			}

			is ChapterListItem -> if (seenIds.add(row.chapter.id)) {
				group += row
			}
		}
	}
	closeGroup()
	return result
}

@Immutable
data class ChapterActions(
	val canDownload: Boolean,
	val canDelete: Boolean,
	val canMarkCurrent: Boolean,
	val canSelectRange: Boolean,
)

fun List<ChapterListItem>.actionsFor(selectedIds: Set<Long>): ChapterActions {
	val places = indices.filter { this[it].chapter.id in selectedIds }
	val localCount = places.count { this[it].isDownloaded || this[it].chapter.source == LocalMangaSource }
	return ChapterActions(
		canDownload = places.isNotEmpty() && localCount == 0,
		canDelete = places.isNotEmpty() && localCount == places.size,
		canMarkCurrent = places.size == 1,
		canSelectRange = places.isNotEmpty() && places.last() - places.first() >= places.size,
	)
}

/** Everything from the first to the last selected chapter, in the order they are shown. */
fun List<ChapterListItem>.selectRange(selectedIds: Set<Long>): Set<Long> {
	val first = indexOfFirst { it.chapter.id in selectedIds }
	if (first < 0) {
		return selectedIds
	}
	val last = indexOfLast { it.chapter.id in selectedIds }
	// Chapters hidden by a search stay selected
	return subList(first, last + 1).mapTo(HashSet(selectedIds)) { it.chapter.id }
}
