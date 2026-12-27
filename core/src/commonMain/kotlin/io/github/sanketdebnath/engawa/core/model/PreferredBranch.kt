package io.github.sanketdebnath.engawa.core.model

import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.findById
import java.util.Locale

/** The languages the user reads, the favourite first. */
internal expect fun preferredLocales(): List<Locale>

/** The translation to show: the one being read, else one in a language of the user, else the longest. */
fun Manga.getPreferredBranch(history: MangaHistory?): String? {
	val chapters = chapters
	if (chapters.isNullOrEmpty()) {
		return null
	}
	if (history != null) {
		chapters.findById(history.chapterId)?.let { return it.branch }
	}
	val groups = chapters.groupBy { it.branch }
	if (groups.size == 1) {
		return groups.keys.first()
	}
	for (locale in preferredLocales()) {
		val language = locale.getDisplayLanguage(locale)
		val name = locale.getDisplayName(locale)
		groups.filterKeys {
			it != null && (it.contains(language, ignoreCase = true) || it.contains(name, ignoreCase = true))
		}.maxByOrNull { it.value.size }?.let { return it.key }
	}
	return groups.maxByOrNull { it.value.size }?.key
}
