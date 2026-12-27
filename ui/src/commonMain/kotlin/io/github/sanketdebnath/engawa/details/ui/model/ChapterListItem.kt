package io.github.sanketdebnath.engawa.details.ui.model

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.core.ui.compose.relativeDateText
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import org.koitharu.kotatsu.parsers.model.MangaChapter
import kotlin.experimental.and

data class ChapterListItem(
	val chapter: MangaChapter,
	val flags: Byte,
) : ListModel {

	val isCurrent: Boolean
		get() = hasFlag(FLAG_CURRENT)

	val isUnread: Boolean
		get() = hasFlag(FLAG_UNREAD)

	val isDownloaded: Boolean
		get() = hasFlag(FLAG_DOWNLOADED)

	val isBookmarked: Boolean
		get() = hasFlag(FLAG_BOOKMARKED)

	val isNew: Boolean
		get() = hasFlag(FLAG_NEW)

	val isGrid: Boolean
		get() = hasFlag(FLAG_GRID)

	@Composable
	fun uploadDateText(): String? = if (chapter.uploadDate == 0L) null else relativeDateText(chapter.uploadDate)

	operator fun contains(query: String): Boolean = with(chapter) {
		title?.contains(query, ignoreCase = true) == true
			|| numberString()?.contains(query) == true
			|| volumeString()?.contains(query) == true
	}

	private fun hasFlag(flag: Byte): Boolean {
		return (flags and flag) == flag
	}

	companion object {

		const val FLAG_UNREAD: Byte = 2
		const val FLAG_CURRENT: Byte = 4
		const val FLAG_NEW: Byte = 8
		const val FLAG_BOOKMARKED: Byte = 16
		const val FLAG_DOWNLOADED: Byte = 32
		const val FLAG_GRID: Byte = 64
	}
}
