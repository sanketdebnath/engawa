package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getLocale
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import org.koitharu.kotatsu.parsers.model.MangaSource

@Composable
internal fun MangaSource.languageName(): String =
	getLocale()?.getDisplayName(LocalContext.current) ?: stringResource(R.string.catalogue_many_languages)
