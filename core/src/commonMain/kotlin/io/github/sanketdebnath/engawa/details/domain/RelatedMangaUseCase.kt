package io.github.sanketdebnath.engawa.details.domain

import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable

class RelatedMangaUseCase(private val openSource: (MangaSource) -> MangaRepository) {

	suspend operator fun invoke(seed: Manga) = runCatchingCancellable {
		// A website can suggest the same manga twice, and repeated keys crash lazy lists
		openSource(seed.source).getRelated(seed).distinctBy { it.id }
	}.onFailure {
		it.printStackTraceDebug()
	}.getOrNull()
}
