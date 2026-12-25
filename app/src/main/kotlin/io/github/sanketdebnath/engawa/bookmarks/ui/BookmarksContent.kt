package io.github.sanketdebnath.engawa.bookmarks.ui

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter

@Immutable
data class BookmarkGroup(
	val manga: Manga,
	val bookmarks: List<Bookmark>,
)

@Immutable
sealed interface BookmarksContent {

	data object Loading : BookmarksContent

	data object Empty : BookmarksContent

	data class Failed(val state: ErrorState) : BookmarksContent

	data class Ready(val groups: List<BookmarkGroup>) : BookmarksContent {

		val bookmarks: List<Bookmark> = groups.flatMap { it.bookmarks }
	}
}

/** @param chapter null when the chapters of the manga are not stored on the device */
@Immutable
data class BookmarkPlace(
	val bookmark: Bookmark,
	val chapter: MangaChapter?,
)

/** One line of the grid. A panel around each manga is drawn from its lines, so that long ones stay lazy. */
@Immutable
sealed interface BookmarkLine {

	val key: String

	data class Title(val group: BookmarkGroup) : BookmarkLine {
		override val key: String
			get() = "title/${group.manga.id}"
	}

	data class Pages(val mangaId: Long, val index: Int, val bookmarks: List<Bookmark>, val isLast: Boolean) :
		BookmarkLine {
		override val key: String
			get() = "pages/$mangaId/$index"
	}
}

fun List<BookmarkGroup>.toLines(columns: Int): List<BookmarkLine> = flatMap { group ->
	val rows = group.bookmarks.chunked(columns)
	listOf(BookmarkLine.Title(group)) + rows.mapIndexed { index, row ->
		BookmarkLine.Pages(group.manga.id, index, row, isLast = index == rows.lastIndex)
	}
}

/** A page can be marked in two manga, so its own id is not enough. */
val Bookmark.key: String
	get() = "${manga.id}/$pageId"
