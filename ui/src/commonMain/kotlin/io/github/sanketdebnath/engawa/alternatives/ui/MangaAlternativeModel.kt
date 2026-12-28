package io.github.sanketdebnath.engawa.alternatives.ui

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.model.chaptersCount
import io.github.sanketdebnath.engawa.list.ui.model.MangaGridModel
import org.koitharu.kotatsu.parsers.model.Manga

@Immutable
data class MangaAlternativeModel(
	val mangaModel: MangaGridModel,
	private val referenceChapters: Int,
	/** Null when the chapter numbers cannot be compared. */
	val missing: MissingChapters? = null,
	/** Whether the chapter being read exists here under the same number. */
	val hasPlace: Boolean = false,
) {

	val manga: Manga
		get() = mangaModel.manga

	val chaptersCount = manga.chaptersCount()

	/** Null when one of the sides has no chapters, because then there is nothing to compare. */
	val chaptersDiff: Int?
		get() = if (referenceChapters == 0 || chaptersCount == 0) null else chaptersCount - referenceChapters
}

/** @param current the manga that is being moved, null until its details are read */
@Immutable
data class AlternativesState(
	val current: MangaAlternativeModel?,
	val results: List<MangaAlternativeModel>,
	val isLoading: Boolean,
	val isMoving: Boolean,
	val canSearchMore: Boolean,
	val place: ReadingPlace? = null,
	val progress: SearchProgress? = null,
)

/** How many sources have answered or failed, out of all that are asked. */
@Immutable
data class SearchProgress(val searched: Int, val total: Int)
