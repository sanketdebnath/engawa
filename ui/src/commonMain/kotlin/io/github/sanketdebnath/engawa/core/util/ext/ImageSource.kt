package io.github.sanketdebnath.engawa.core.util.ext

import coil3.Extras
import coil3.request.ImageRequest
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

val mangaKey = Extras.Key<Manga?>(null)
val mangaSourceKey = Extras.Key<MangaSource?>(null)

fun ImageRequest.Builder.mangaSourceExtra(source: MangaSource?): ImageRequest.Builder = apply {
	extras[mangaSourceKey] = source
}

fun ImageRequest.Builder.mangaExtra(manga: Manga?): ImageRequest.Builder = apply {
	extras[mangaKey] = manga
	mangaSourceExtra(manga?.source)
}
