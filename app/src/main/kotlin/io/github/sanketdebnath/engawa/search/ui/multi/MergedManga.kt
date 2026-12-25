package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga
import java.text.Normalizer
import java.util.Locale

/** One manga with every source that has it. The first version stands for all of them. */
@Immutable
data class MergedManga(
	val versions: List<MangaListModel>,
) {

	val lead: MangaListModel
		get() = versions.first()

	val id: Long
		get() = lead.id
}

/**
 * Puts the same manga from different sources together, in the order they were found.
 *
 * Manga are the same when their titles match and their authors do not disagree. A source tells its own manga apart,
 * so two manga from one source are never merged. Repeated ids are dropped: a manga that was read before is found both
 * in the history and on its source.
 */
fun mergeSameManga(found: List<MangaListModel>): List<MergedManga> {
	val groups = ArrayList<MutableList<MangaListModel>>(found.size)
	val groupsByTitle = HashMap<String, MutableList<MutableList<MangaListModel>>>(found.size)
	for (item in found.distinctBy { it.id }) {
		val title = comparableText(item.manga.title)
		val sameTitle = groupsByTitle.getOrPut(title) { ArrayList(1) }
		// Titles without a single letter say nothing about what they belong to
		val group = sameTitle.takeIf { title.isNotEmpty() }
			?.find { versions -> versions.all { canBeSame(it.manga, item.manga) } }
		if (group != null) {
			group.add(item)
		} else {
			val newGroup = mutableListOf(item)
			sameTitle.add(newGroup)
			groups.add(newGroup)
		}
	}
	return groups.map { MergedManga(it) }
}

/** The manga whose title is closest to [query]. Null when no title contains it, because sources also guess. */
fun List<MergedManga>.findBestMatch(query: String): MergedManga? {
	val comparableQuery = comparableText(query)
	if (comparableQuery.isEmpty()) {
		return null
	}
	return mapNotNull { merged ->
		val shortestTitle = merged.versions
			.flatMap { it.manga.altTitles + it.manga.title }
			.map(::comparableText)
			.filter { comparableQuery in it }
			.minOfOrNull { it.length }
		shortestTitle?.let { it to merged }
	}.minWithOrNull(
		compareBy<Pair<Int, MergedManga>> { it.first }.thenByDescending { it.second.versions.size },
	)?.second
}

private fun canBeSame(first: Manga, second: Manga): Boolean {
	if (first.source.name == second.source.name) {
		return false
	}
	val firstAuthors = first.authors.map(::comparableText).filter { it.isNotEmpty() }
	val secondAuthors = second.authors.map(::comparableText).filter { it.isNotEmpty() }
	return firstAuthors.isEmpty() || secondAuthors.isEmpty() || firstAuthors.any { it in secondAuthors }
}

/**
 * Ignores case, spaces and most punctuation. The marks in "!?" stay, because some series differ in nothing else.
 */
private fun comparableText(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)
	.lowercase(Locale.ROOT)
	.filterNot { it.isWhitespace() || it.isIgnoredPunctuation() }

private fun Char.isIgnoredPunctuation(): Boolean = when (category) {
	CharCategory.DASH_PUNCTUATION,
	CharCategory.START_PUNCTUATION,
	CharCategory.END_PUNCTUATION,
	CharCategory.CONNECTOR_PUNCTUATION,
	CharCategory.INITIAL_QUOTE_PUNCTUATION,
	CharCategory.FINAL_QUOTE_PUNCTUATION,
	CharCategory.CONTROL,
	CharCategory.FORMAT -> true

	CharCategory.OTHER_PUNCTUATION -> this != '!' && this != '?'
	else -> false
}
