package io.github.sanketdebnath.engawa.core.util.ext

fun String.isHttpUrl() = startsWith("https://", ignoreCase = true) || startsWith("http://", ignoreCase = true)

fun Collection<CharSequence?>.contains(element: CharSequence?, ignoreCase: Boolean): Boolean = any { x ->
	(x == null && element == null) || (x != null && element != null && x.contains(element, ignoreCase))
}

fun <E : Enum<E>> Collection<E>.sortedByOrdinal() = sortedBy { it.ordinal }

/** Every value of [mapper] once, the most common first. */
fun <T, R> Collection<T>.mapSortedByCount(mapper: (T) -> R): List<R> =
	groupBy(mapper).entries.sortedByDescending { it.value.size }.map { it.key }

/** Sorting fails if [comparator] contradicts itself, and then the old order is better than no list. */
fun <T> Iterable<T>.sortedWithSafe(comparator: Comparator<in T>): List<T> = try {
	sortedWith(comparator)
} catch (e: IllegalArgumentException) {
	if (isDebugLogEnabled) {
		throw e
	} else {
		toList()
	}
}

fun Collection<CharSequence?>.indexOfContains(element: CharSequence?, ignoreCase: Boolean): Int = indexOfFirst { x ->
	(x == null && element == null) || (x != null && element != null && x.contains(element, ignoreCase))
}
