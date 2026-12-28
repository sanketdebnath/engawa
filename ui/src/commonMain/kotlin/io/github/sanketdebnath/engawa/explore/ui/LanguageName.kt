package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.runtime.Composable
import io.github.sanketdebnath.engawa.core.model.getLocale
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.catalogue_many_languages
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaSource

@Composable
fun MangaSource.languageName(): String =
	getLocale()?.languageName() ?: stringResource(Res.string.catalogue_many_languages)
