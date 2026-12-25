package io.github.sanketdebnath.engawa.core.parser

import org.koitharu.kotatsu.parsers.model.MangaChapter

private val NumberedTitle = Regex("""^(?:chapter|chap\.?|ch\.?|episode|ep\.?|глава)\s*(\d+(?:\.\d+)?)\b""", RegexOption.IGNORE_CASE)

/**
 * Many sources only count their chapters, so that "Chapter 67" of a manga whose first chapters were taken down
 * arrives as number 5. The number in the title is the one a reader and a tracker know.
 */
fun List<MangaChapter>.withNumbersFromTitles(): List<MangaChapter> {
	val fixed = groupBy { it.branch }.values.flatMap { it.numbersOfBranch() }.toMap()
	return if (fixed.isEmpty()) this else map { chapter -> fixed[chapter.id]?.let { chapter.copy(number = it) } ?: chapter }
}

private fun List<MangaChapter>.numbersOfBranch(): List<Pair<Long, Float>> {
	val isOnlyCounted = withIndex().all { (index, chapter) -> chapter.number == index + 1f }
	if (!isOnlyCounted) {
		return emptyList()
	}
	val numbers = map { chapter ->
		chapter.title?.trim()?.let(NumberedTitle::find)?.groupValues?.get(1)?.toFloatOrNull() ?: return emptyList()
	}
	// Numbers that start again with each season would mix the chapters up
	val isRising = numbers.zipWithNext().all { (a, b) -> a <= b }
	return if (isRising) mapIndexed { index, chapter -> chapter.id to numbers[index] } else emptyList()
}
