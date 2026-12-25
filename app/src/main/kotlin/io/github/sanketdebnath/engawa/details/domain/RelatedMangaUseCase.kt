package io.github.sanketdebnath.engawa.details.domain

import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import javax.inject.Inject

class RelatedMangaUseCase @Inject constructor(
	private val mangaRepositoryFactory: MangaRepository.Factory,
) {

	suspend operator fun invoke(seed: Manga) = runCatchingCancellable {
		// A website can suggest the same manga twice, and repeated keys crash lazy lists
		mangaRepositoryFactory.create(seed.source).getRelated(seed).distinctBy { it.id }
	}.onFailure {
		it.printStackTraceDebug()
	}.getOrNull()
}
