package io.github.sanketdebnath.engawa.core.util.ext

import java.util.Locale

fun String.toLocale(): Locale = Locale.forLanguageTag(this)

fun String.toLocaleOrNull() = if (isEmpty()) {
	null
} else {
	toLocale().takeUnless { it.displayName == this }
}
