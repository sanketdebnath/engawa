package io.github.sanketdebnath.engawa.bookmarks.domain

import coil3.annotation.InternalCoilApi
import coil3.util.MimeTypeMap
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaPage
import java.time.Instant

data class Bookmark(
	val manga: Manga,
	val pageId: Long,
	val chapterId: Long,
	val page: Int,
	val scroll: Int,
	val imageUrl: String,
	val createdAt: Instant,
	val percent: Float,
) : ListModel {

	@OptIn(InternalCoilApi::class)
	fun toMangaPage()= MangaPage(
		id = pageId,
		url = imageUrl,
		preview = imageUrl.takeIf { MimeTypeMap.getMimeTypeFromUrl(it)?.startsWith("image/") == true },
		source = manga.source,
	)
}
