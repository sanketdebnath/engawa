package io.github.sanketdebnath.engawa.reader.ui.engine

import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage

/** What is on screen together: one page, two side by side, or the card at the end of a chapter. */
internal data class Spread(
	/** Position of the first page in all loaded pages. */
	val start: Int,
	val pages: List<ReaderPage>,
	/** The card after [pages], which are then those on the screen before it. */
	val isChapterEnd: Boolean = false,
) {

	val end: Int
		get() = start + pages.lastIndex

	val key: String
		get() = if (isChapterEnd) "end:${pages.first().chapterId}" else pages.first().key
}

/** Page ids repeat when a chapter shows the same image twice, the place in the chapter does not. */
internal val ReaderPage.key: String
	get() = "$chapterId:$index"

/**
 * Two pages are paired within their chapter. The pairs then stay the same when the chapter before is loaded, even if
 * that one has an odd number of pages.
 */
internal fun List<ReaderPage>.toSpreads(isDouble: Boolean): List<Spread> {
	val result = ArrayList<Spread>(size + 2)
	var position = 0
	while (position < size) {
		val first = this[position]
		val second = getOrNull(position + 1)?.takeIf {
			isDouble && first.index % 2 == 0 && it.chapterId == first.chapterId
		}
		val spread = Spread(position, listOfNotNull(first, second))
		result += spread
		position = spread.end + 1
		if (getOrNull(position)?.chapterId != first.chapterId) {
			result += spread.copy(isChapterEnd = true)
		}
	}
	return result
}

/** The card at the end of a chapter shares its position with the last page, which comes first. */
internal fun List<Spread>.indexOfPage(position: Int): Int = indexOfFirst { position in it.start..it.end }
