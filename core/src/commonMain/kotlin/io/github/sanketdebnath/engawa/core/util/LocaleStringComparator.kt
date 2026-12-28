package io.github.sanketdebnath.engawa.core.util

import io.github.sanketdebnath.engawa.core.model.preferredLocales
import io.github.sanketdebnath.engawa.core.util.ext.indexOfContains

/** Puts what is named after a language of the user first. */
class LocaleStringComparator : Comparator<String?> {

	private val deviceLocales: List<String?> =
		(listOf(null) + preferredLocales().map { it.getDisplayLanguage(it) }).distinct()

	override fun compare(a: String?, b: String?): Int {
		val indexA = deviceLocales.indexOfContains(a, true)
		val indexB = deviceLocales.indexOfContains(b, true)
		return when {
			indexA < 0 && indexB < 0 -> compareValues(a, b)
			indexA < 0 -> 1
			indexB < 0 -> -1
			else -> compareValues(indexA, indexB)
		}
	}
}
