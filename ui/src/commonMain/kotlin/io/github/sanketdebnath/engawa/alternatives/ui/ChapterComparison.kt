package io.github.sanketdebnath.engawa.alternatives.ui

import io.github.sanketdebnath.engawa.core.model.getPreferredBranch
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.util.findById

/** @param first and [last] are null when the missing chapters do not follow one another */
data class MissingChapters(val count: Int, val first: String?, val last: String?)

/** The chapter being read, and the page in it counted from 1. */
data class ReadingPlace(val chapter: MangaChapter, val page: Int)

/** The translation that the chapter count of a manga stands for. */
fun Manga.longestBranch(): List<MangaChapter> =
	chapters.orEmpty().groupBy { it.branch }.values.maxByOrNull { it.size }.orEmpty()

/**
 * Compares by chapter number.
 *
 * @return null when the numbers cannot tell, because some are unknown or start over in each volume
 */
fun missingChapters(reference: List<MangaChapter>, other: List<MangaChapter>): MissingChapters? {
	if (reference.isEmpty() || other.isEmpty() || (reference + other).any { it.number <= 0f }) {
		return null
	}
	val wanted = reference.sortedBy { it.number }
	if (wanted.zipWithNext().any { (a, b) -> a.number == b.number }) {
		return null
	}
	val present = other.mapTo(HashSet()) { it.number }
	val missing = wanted.indices.filter { wanted[it].number !in present }
	val isOneRun = missing.isNotEmpty() && missing.last() - missing.first() == missing.size - 1
	return MissingChapters(
		count = missing.size,
		first = if (isOneRun) wanted[missing.first()].numberString() else null,
		last = if (isOneRun) wanted[missing.last()].numberString() else null,
	)
}

/** Whether moving lands on this very chapter. Follows how the move picks the translation and the chapter. */
fun Manga.hasChapterOf(place: ReadingPlace): Boolean {
	val chapter = place.chapter
	val all = chapters ?: return false
	if (chapter.number <= 0f) {
		return false
	}
	val branch = if (all.any { it.branch == chapter.branch }) chapter.branch else getPreferredBranch(null)
	return all.any { it.branch == branch && it.volume == chapter.volume && it.number == chapter.number }
}

fun Manga.findChapter(chapterId: Long): MangaChapter? = chapters?.findById(chapterId)
