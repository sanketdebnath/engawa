package io.github.sanketdebnath.engawa.details.ui.pager

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R

@get:StringRes
val EmptyMangaReason.msgResId: Int
	get() = when (this) {
		EmptyMangaReason.NO_CHAPTERS -> R.string.no_chapters_in_manga
		EmptyMangaReason.LOADING_ERROR -> R.string.chapters_load_failed
		EmptyMangaReason.RESTRICTED -> R.string.manga_restricted_description
	}
