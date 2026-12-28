package io.github.sanketdebnath.engawa.details.ui.pager.pages

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel

/** A row of the pages or bookmarks grid. */
@Immutable
sealed interface ThumbRow {

	/** Stays the same when earlier chapters are loaded in front, so that the grid keeps its place. */
	val key: String

	data class Header(override val key: String, val header: ListHeader) : ThumbRow

	data class Page(override val key: String, val thumbnail: PageThumbnail) : ThumbRow

	data class Mark(override val key: String, val bookmark: Bookmark) : ThumbRow
}

/** A page id, for selection. Null for headers. */
val ThumbRow.pageId: Long?
	get() = when (this) {
		is ThumbRow.Header -> null
		is ThumbRow.Page -> thumbnail.page.id
		is ThumbRow.Mark -> bookmark.pageId
	}

fun List<ListModel>.toThumbRows(): List<ThumbRow> {
	val result = ArrayList<ThumbRow>(size)
	val seenKeys = HashSet<String>(size)
	var header: ListHeader? = null
	fun add(chapterId: Long, page: Int, create: (key: String) -> ThumbRow) {
		val pending = header
		header = null
		val headerKey = "chapter:$chapterId"
		if (pending != null && seenKeys.add(headerKey)) {
			result += ThumbRow.Header(headerKey, pending)
		}
		val key = "$chapterId:$page"
		if (seenKeys.add(key)) {
			result += create(key)
		}
	}
	for (row in this) {
		when (row) {
			is ListHeader -> header = row
			is PageThumbnail -> add(row.page.chapterId, row.page.index) { ThumbRow.Page(it, row) }
			is Bookmark -> add(row.chapterId, row.page) { ThumbRow.Mark(it, row) }
		}
	}
	return result
}

/** A header always has a line of its own. */
fun List<ThumbRow>.toThumbLines(columns: Int): List<List<ThumbRow>> {
	val lines = ArrayList<MutableList<ThumbRow>>()
	for (row in this) {
		val last = lines.lastOrNull()
		if (row is ThumbRow.Header || last == null || last.first() is ThumbRow.Header || last.size == columns) {
			lines += mutableListOf(row)
		} else {
			last += row
		}
	}
	return lines
}
