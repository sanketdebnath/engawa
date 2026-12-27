package io.github.sanketdebnath.engawa.core.prefs

enum class ReaderBackground {

	DEFAULT, LIGHT, DARK, WHITE, BLACK;

	fun isLight(isDarkTheme: Boolean): Boolean = when (this) {
		DEFAULT -> !isDarkTheme

		LIGHT,
		WHITE -> true

		DARK,
		BLACK -> false
	}
}
