package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.all_languages
import io.github.sanketdebnath.engawa.ui.resources.various_languages
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.util.toTitleCase
import java.util.Locale

/** In the language itself, so that its readers find it whatever language the app is in. */
@Composable
fun Locale?.languageName(): String = when (this) {
	null -> stringResource(Res.string.all_languages)
	Locale.ROOT -> stringResource(Res.string.various_languages)
	else -> getDisplayLanguage(this).toTitleCase(this)
}
