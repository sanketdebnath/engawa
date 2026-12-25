package io.github.sanketdebnath.engawa.history.data

import io.github.sanketdebnath.engawa.favourites.domain.model.Cover

private const val COVERS_PER_GENRE = 2

/**
 * Covers for each genre, by the genre's name in lower case. One manga has many genres, so the covers that other
 * genres use least come first, and the tiles do not all show the same one.
 */
internal fun List<GenreCover>.toGenreCovers(): Map<String, List<Cover>> {
	val uses = HashMap<String, Int>()
	return groupBy { it.title.lowercase() }.mapValues { (_, rows) ->
		rows.distinctBy { it.coverUrl }
			.sortedBy { uses[it.coverUrl] ?: 0 }
			.take(COVERS_PER_GENRE)
			.onEach { uses[it.coverUrl] = (uses[it.coverUrl] ?: 0) + 1 }
			.map { Cover(it.coverUrl, it.source) }
	}
}
