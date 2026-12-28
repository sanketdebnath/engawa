package io.github.sanketdebnath.engawa.core.util

import java.util.Locale

/** The languages the reader has chosen in the system, the preferred one first. */
expect fun systemLocales(): List<Locale>

/** Puts the languages of the reader before all others. */
class LocaleComparator : Comparator<Locale> {

	private val deviceLocales: List<String> = (listOf("") + systemLocales().map { it.language }).distinct()

	override fun compare(a: Locale, b: Locale): Int {
		val indexA = deviceLocales.indexOf(a.language)
		val indexB = deviceLocales.indexOf(b.language)
		return when {
			indexA < 0 && indexB < 0 -> compareValues(a.language, b.language)
			indexA < 0 -> 1
			indexB < 0 -> -1
			else -> compareValues(indexA, indexB)
		}
	}
}
