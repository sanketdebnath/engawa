package io.github.sanketdebnath.engawa.favourites.domain

import kotlinx.coroutines.flow.Flow
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.core.db.entity.toMangaTags
import io.github.sanketdebnath.engawa.favourites.data.FavouriteManga
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import io.github.sanketdebnath.engawa.local.domain.LocalObserveMapper
import org.koitharu.kotatsu.parsers.model.Manga

class LocalFavoritesObserver(
	localMangaIndex: LocalMangaIndex,
	private val db: MangaDatabase,
) : LocalObserveMapper<FavouriteManga, Manga>(localMangaIndex) {

	/** @param categoryId null for all of them */
	fun observeAll(
		categoryId: Long?,
		order: ListSortOrder,
		filterOptions: Set<ListFilterOption>,
		limit: Int,
	): Flow<List<Manga>> {
		val dao = db.getFavouritesDao()
		return if (categoryId == null) {
			dao.observeAll(order, filterOptions, limit)
		} else {
			dao.observeAll(categoryId, order, filterOptions, limit)
		}.mapToLocal()
	}

	override fun toManga(e: FavouriteManga) = e.manga.toManga(e.tags.toMangaTags(), null)

	override fun toResult(e: FavouriteManga, manga: Manga) = manga
}
