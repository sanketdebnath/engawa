package io.github.sanketdebnath.engawa.download.ui.dialog

import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter

enum class DownloadChoice {

	NEXT,
	UNREAD,
	WHOLE,
	FIRST,
	BRANCH,
}

fun ChapterSelectOptions.macroOf(choice: DownloadChoice): ChaptersSelectMacro? = when (choice) {
	DownloadChoice.NEXT -> nextChapters
	DownloadChoice.UNREAD -> unreadChapters
	DownloadChoice.WHOLE -> wholeManga
	DownloadChoice.FIRST -> firstChapters
	DownloadChoice.BRANCH -> wholeBranch
}

/** How many chapters each choice would really download, over all of [manga]. */
fun ChapterSelectOptions.counts(manga: List<Manga>): Map<DownloadChoice, Int> =
	DownloadChoice.entries.associateWith { choice ->
		val macro = macroOf(choice) ?: return@associateWith 0
		manga.sumOf {
			val chapters = it.chapters.orEmpty()
			macro.getChaptersIds(it.id, chapters)?.size ?: chapters.size
		}
	}

/** The choice to start with: the first that yields chapters. The history chapter may be gone from the list. */
fun defaultChoice(counts: Map<DownloadChoice, Int>): DownloadChoice = listOf(
	DownloadChoice.NEXT,
	DownloadChoice.UNREAD,
	DownloadChoice.FIRST,
).firstOrNull { (counts[it] ?: 0) > 0 } ?: DownloadChoice.WHOLE

/** Round numbers to choose from, further apart as they grow. The last one is [max] itself. */
fun chapterCounts(max: Int): List<Int> = buildList {
	if (max < 1) {
		return@buildList
	}
	add(1)
	var seed = 5
	var step = 5
	while (seed + step <= max) {
		add(seed)
		step = when {
			seed < 20 -> 5
			seed < 60 -> 10
			else -> 20
		}
		seed += step
	}
	if (last() < max) {
		add(max)
	}
}

/** @param ids null means all [chapters] */
class ChosenChapters(chapters: List<MangaChapter>, ids: Set<Long>?) {

	private val chosen = if (ids == null) chapters else chapters.filter { it.id in ids }

	// Other translations repeat the same chapters, so they would only blur the picture
	private val around = if (ids == null) {
		chapters
	} else {
		val branches = chosen.mapTo(HashSet()) { it.branch }
		chapters.filter { it.branch in branches }
	}

	val count: Int = chosen.size

	/** Numbers of the first and the last chosen chapter. Null when either of them has no number. */
	val range: Pair<String, String>? = run {
		val first = chosen.firstOrNull()?.numberString()
		val last = chosen.lastOrNull()?.numberString()
		if (first != null && last != null) first to last else null
	}

	/** Where the chosen chapters are among the others, squeezed into at most [maxBars] bars. */
	fun toBars(maxBars: Int): List<ChapterBar> {
		if (around.isEmpty()) {
			return emptyList()
		}
		val chosenIds = chosen.mapTo(HashSet(chosen.size)) { it.id }
		val barSize = (around.size + maxBars - 1) / maxBars
		var isBehind = true
		return around.chunked(barSize) { chunk ->
			when {
				chunk.any { it.id in chosenIds } -> ChapterBar.CHOSEN.also { isBehind = false }
				isBehind -> ChapterBar.BEFORE
				else -> ChapterBar.AFTER
			}
		}
	}
}

enum class ChapterBar { BEFORE, CHOSEN, AFTER }
