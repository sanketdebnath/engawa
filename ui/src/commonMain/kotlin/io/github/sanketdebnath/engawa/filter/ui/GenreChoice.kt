package io.github.sanketdebnath.engawa.filter.ui

import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaTag

/** What the filter says about one genre. */
enum class GenreChoice {

	ANY, INCLUDED, EXCLUDED;

	/** Each tap moves on to the next choice. Not every source can leave genres out. */
	fun next(canExclude: Boolean): GenreChoice = when (this) {
		ANY -> INCLUDED
		INCLUDED -> if (canExclude) EXCLUDED else ANY
		EXCLUDED -> ANY
	}
}

fun MangaListFilter.choiceOf(genre: MangaTag): GenreChoice = when (genre) {
	in tags -> GenreChoice.INCLUDED
	in tagsExclude -> GenreChoice.EXCLUDED
	else -> GenreChoice.ANY
}

fun FilterCoordinator.chooseNext(genre: MangaTag) {
	val current = snapshot().listFilter.choiceOf(genre)
	when (current.next(capabilities.isTagsExclusionSupported)) {
		GenreChoice.INCLUDED -> toggleTag(genre, isSelected = true)
		GenreChoice.EXCLUDED -> toggleTagExclude(genre, isSelected = true)
		GenreChoice.ANY -> if (current == GenreChoice.EXCLUDED) {
			toggleTagExclude(genre, isSelected = false)
		} else {
			toggleTag(genre, isSelected = false)
		}
	}
}
