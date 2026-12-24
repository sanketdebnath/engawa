package org.koitharu.kotatsu.settings.userdata.storage

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.koitharu.kotatsu.core.util.ext.computeSize
import org.koitharu.kotatsu.local.data.LocalMangaRepository
import org.koitharu.kotatsu.parsers.model.Manga
import java.io.File
import javax.inject.Inject

class SavedMangaSize(
	val manga: Manga,
	val file: File,
	val bytes: Long,
)

/** The manga on this device, the largest first. */
class GetSavedMangaSizesUseCase @Inject constructor(
	private val localMangaRepository: LocalMangaRepository,
) {

	suspend operator fun invoke(): List<SavedMangaSize> = localMangaRepository.getRawListAsFlow()
		.map { SavedMangaSize(it.manga, it.file, it.file.computeSize()) }
		.toList()
		.sortedByDescending { it.bytes }
}
