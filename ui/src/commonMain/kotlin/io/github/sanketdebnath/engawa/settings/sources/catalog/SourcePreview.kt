package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable

private const val COVER_COUNT = 3

/** @param covers null while the source has not answered yet */
@Immutable
data class SourcePreview(
	val covers: List<Cover>?,
	val error: Throwable? = null,
)

/** The first manga of the source's own list stand for what it has. */
suspend fun MangaRepository.loadPreview(): SourcePreview {
	val result = runCatchingCancellable {
		getList(0, null, null)
			.take(COVER_COUNT)
			.map { Cover(it.coverUrl, source.name) }
	}
	return SourcePreview(result.getOrDefault(emptyList()), result.exceptionOrNull())
}
