package io.github.sanketdebnath.engawa.core.util

import android.os.LocaleList
import java.util.Locale

actual fun systemLocales(): List<Locale> {
	val locales = LocaleList.getAdjustedDefault()
	return List(locales.size()) { locales[it] }
}
