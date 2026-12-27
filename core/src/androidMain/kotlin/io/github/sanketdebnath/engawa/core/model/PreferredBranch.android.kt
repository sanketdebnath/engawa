package io.github.sanketdebnath.engawa.core.model

import android.os.LocaleList
import java.util.Locale

internal actual fun preferredLocales(): List<Locale> {
	val locales = LocaleList.getAdjustedDefault()
	return List(locales.size()) { locales[it] }
}
