package io.github.sanketdebnath.engawa.core.util.ext

fun String.isHttpUrl() = startsWith("https://", ignoreCase = true) || startsWith("http://", ignoreCase = true)

fun Collection<CharSequence?>.contains(element: CharSequence?, ignoreCase: Boolean): Boolean = any { x ->
	(x == null && element == null) || (x != null && element != null && x.contains(element, ignoreCase))
}

fun Collection<CharSequence?>.indexOfContains(element: CharSequence?, ignoreCase: Boolean): Int = indexOfFirst { x ->
	(x == null && element == null) || (x != null && element != null && x.contains(element, ignoreCase))
}
