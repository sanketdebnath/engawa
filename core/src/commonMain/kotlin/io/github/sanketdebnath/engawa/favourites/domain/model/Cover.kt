package io.github.sanketdebnath.engawa.favourites.domain.model

import io.github.sanketdebnath.engawa.core.model.MangaSource

data class Cover(
	val url: String?,
	val source: String,
) {
	val mangaSource by lazy { MangaSource(source) }
}
